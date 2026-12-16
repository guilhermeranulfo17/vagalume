package app.vagalume.sistema

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import app.vagalume.BuildConfig
import app.vagalume.painel.Atualizacoes
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * Procura versão nova no GitHub (Releases do próprio projeto) e instala quando o pai pede pelo painel.
 * Antes de instalar confere se o arquivo foi assinado com a MESMA chave do app instalado.
 */
class Atualizador(private val context: Context) : Atualizacoes {

    /** Versão nova encontrada (a tela do painel na TV mostra um aviso). */
    var nova by mutableStateOf<String?>(null)
        private set

    @Volatile private var urlApk: String? = null
    @Volatile private var notas: String = ""
    @Volatile private var verificadoEm = 0L
    @Volatile private var baixando = false
    @Volatile private var progresso = 0
    @Volatile private var erro: String? = null
    @Volatile private var procurando = false
    @Volatile private var falhaBusca: String? = null

    val atual: String get() = BuildConfig.VERSION_NAME

    override fun estado(): JSONObject = JSONObject()
        .put("atual", atual)
        .put("nova", nova ?: JSONObject.NULL)
        .put("notas", notas)
        .put("baixando", baixando)
        .put("progresso", progresso)
        .put("erro", erro ?: JSONObject.NULL)
        .put("podeInstalar", podeInstalar())
        .put("verificadoEm", verificadoEm)
        .put("procurando", procurando)
        .put("falhaBusca", falhaBusca ?: JSONObject.NULL)

    private fun podeInstalar() = runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)

    /** Procura em segundo plano. Chamado ao abrir o app, a cada 6 horas e pelo painel. */
    override fun verificar() {
        thread(name = "vagalume-atualizacao", isDaemon = true) { verificarAgora() }
    }

    /** O que achou no GitHub. */
    internal class Achado(val versao: String, val apk: String?, val notas: String)

    /**
     * Procura pela API do GitHub; se falhar (limite de pedidos, certificado, rede), tenta pela página
     * de "última versão" do site. Se as duas falharem, guarda o motivo para o painel mostrar
     * (antes dizia "É a mais nova" mesmo sem ter conseguido procurar).
     */
    fun verificarAgora() {
        procurando = true
        try {
            val achado = try { pelaApi() } catch (e1: Exception) {
                try { pelaPagina() } catch (e2: Exception) {
                    falhaBusca = motivo(e1) + " / " + motivo(e2)
                    return
                }
            }
            falhaBusca = null
            if (achado.apk != null && maisNova(achado.versao, atual)) {
                urlApk = achado.apk
                notas = achado.notas
                nova = achado.versao
            } else {
                nova = null
            }
        } finally {
            verificadoEm = System.currentTimeMillis()
            procurando = false
        }
    }

    private fun pelaApi(): Achado {
        val c = (URL(API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000; readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Vagalume-TV")
        }
        try {
            if (c.responseCode != 200) throw java.io.IOException("GitHub respondeu ${c.responseCode}")
            val r = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val assets = r.optJSONArray("assets")
            val apk = (0 until (assets?.length() ?: 0)).map { assets!!.getJSONObject(it) }
                .firstOrNull { it.optString("name") == "vagalume.apk" }?.optString("browser_download_url")
            return Achado(r.getString("tag_name").removePrefix("v"), apk, r.optString("body").take(4000))
        } finally { c.disconnect() }
    }

    /** github.com/…/releases/latest manda para …/releases/tag/vX.Y.Z: a versão vem no endereço. */
    private fun pelaPagina(): Achado {
        val c = (URL(PAGINA).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000; readTimeout = 10_000; instanceFollowRedirects = false
            requestMethod = "HEAD"
            setRequestProperty("User-Agent", "Vagalume-TV")
        }
        try {
            val versao = versaoDoEndereco(c.getHeaderField("Location"))
                ?: throw java.io.IOException("site respondeu ${c.responseCode}")
            return Achado(versao, "https://github.com/$REPO/releases/download/v$versao/vagalume.apk", "")
        } finally { c.disconnect() }
    }

    override fun instalar(): String? {
        val url = urlApk ?: return "Não tem versão nova agora."
        if (baixando) return null
        if (!podeInstalar()) {
            // Abre na TV a tela para liberar a instalação (só precisa uma vez).
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            return "Falta liberar uma vez na TV: Configurações → Minha Fire TV → Opções do desenvolvedor → " +
                "Instalar apps desconhecidos → Vagalume (Ligado). Depois toque em Atualizar de novo."
        }
        baixando = true; progresso = 0; erro = null
        thread(name = "vagalume-baixar", isDaemon = true) {
            try {
                val arquivo = baixar(url)
                if (!mesmaAssinatura(arquivo)) { erro = "O arquivo baixado não é do Vagalume original. Não instalei."; arquivo.delete(); return@thread }
                val uri = FileProvider.getUriForFile(context, context.packageName + ".arquivos", arquivo)
                context.startActivity(
                    Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (e: Exception) {
                erro = "Não consegui baixar. Confira a internet da TV e tente de novo."
            } finally { baixando = false }
        }
        return null
    }

    private fun baixar(url: String): File {
        val pasta = File(context.cacheDir, "atualizacao").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val destino = File(pasta, "vagalume.apk")
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 30_000; instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Vagalume-TV")
        }
        try {
            val total = c.contentLengthLong
            var lido = 0L
            c.inputStream.use { entrada ->
                destino.outputStream().use { saida ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = entrada.read(buf)
                        if (n < 0) break
                        saida.write(buf, 0, n)
                        lido += n
                        if (total > 0) progresso = (lido * 100 / total).toInt()
                    }
                }
            }
        } finally { c.disconnect() }
        return destino
    }

    @Suppress("DEPRECATION")
    internal fun mesmaAssinatura(apk: File): Boolean {
        val pm = context.packageManager
        val baixado = pm.getPackageArchiveInfo(apk.path, FLAGS_ASSINATURA) ?: return false
        if (baixado.packageName != context.packageName) return false
        val instalado = pm.getPackageInfo(context.packageName, FLAGS_ASSINATURA)
        val a = assinaturas(baixado)
        return a.isNotEmpty() && a == assinaturas(instalado)
    }

    companion object {
        /**
         * No Android 9 (o Fire Stick), um APK baixado só tem a assinatura lida com GET_SIGNATURES;
         * com GET_SIGNING_CERTIFICATES sozinho ela vem vazia e a atualização era recusada.
         */
        @Suppress("DEPRECATION")
        val FLAGS_ASSINATURA = PackageManager.GET_SIGNATURES or PackageManager.GET_SIGNING_CERTIFICATES

        @Suppress("DEPRECATION")
        fun assinaturas(info: android.content.pm.PackageInfo): Set<String> =
            (info.signingInfo?.apkContentsSigners ?: info.signatures ?: emptyArray()).map { it.toCharsString() }.toSet()

        const val REPO = "guilhermeranulfo17/vagalume"
        const val API = "https://api.github.com/repos/$REPO/releases/latest"
        const val PAGINA = "https://github.com/$REPO/releases/latest"

        fun versaoDoEndereco(endereco: String?): String? =
            endereco?.let { Regex("""/releases/tag/v(\d+(?:\.\d+){1,3})/?$""").find(it)?.groupValues?.get(1) }

        /** Motivo curto, para o painel (o pai pode mandar print). */
        fun motivo(e: Exception): String = when (e) {
            is javax.net.ssl.SSLException -> "certificado"
            is java.net.UnknownHostException -> "sem internet"
            is java.net.SocketTimeoutException -> "demorou demais"
            else -> e.message?.take(60) ?: e.javaClass.simpleName
        }

        fun maisNova(nova: String, atual: String): Boolean {
            val a = nova.split('.').map { it.toIntOrNull() ?: 0 }
            val b = atual.split('.').map { it.toIntOrNull() ?: 0 }
            for (i in 0 until maxOf(a.size, b.size)) {
                val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
                if (x != y) return x > y
            }
            return false
        }
    }
}
