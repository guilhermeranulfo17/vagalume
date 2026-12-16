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

    private fun podeInstalar() = runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)

    /** Procura em segundo plano. Chamado ao abrir o app, a cada 6 horas e pelo painel. */
    override fun verificar() {
        thread(name = "vagalume-atualizacao", isDaemon = true) { verificarAgora() }
    }

    fun verificarAgora() {
        runCatching {
            val c = (URL(API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000; readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Vagalume-TV")
            }
            try {
                if (c.responseCode != 200) return
                val r = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
                val versao = r.getString("tag_name").removePrefix("v")
                val assets = r.optJSONArray("assets")
                val apk = (0 until (assets?.length() ?: 0)).map { assets!!.getJSONObject(it) }
                    .firstOrNull { it.optString("name") == "vagalume.apk" }?.optString("browser_download_url")
                verificadoEm = System.currentTimeMillis()
                if (apk != null && maisNova(versao, atual)) {
                    urlApk = apk
                    notas = r.optString("body").take(4000)
                    nova = versao
                } else {
                    nova = null
                }
            } finally { c.disconnect() }
        }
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

        const val API = "https://api.github.com/repos/guilhermeranulfo17/vagalume/releases/latest"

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
