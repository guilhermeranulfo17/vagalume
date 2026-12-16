package app.vagalume

import android.app.Application
import android.os.Build
import android.os.Handler
import android.os.Looper
import app.vagalume.dados.Repositorio
import app.vagalume.painel.Painel
import app.vagalume.painel.Seguranca
import app.vagalume.painel.Youtube
import app.vagalume.sistema.Atualizador
import app.vagalume.sistema.Conexao
import app.vagalume.ui.Imagens
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import java.io.File
import java.io.InputStream
import kotlin.concurrent.thread

class VagalumeApp : Application(), SingletonImageLoader.Factory {

    lateinit var repositorio: Repositorio
        private set
    lateinit var seguranca: Seguranca
        private set
    lateinit var atualizador: Atualizador
        private set
    /** Voz que fala o nome das capas (nula nos testes). */
    var falador: app.vagalume.sistema.Falador? = null
        private set

    /** Porta em que o painel está respondendo (0 = ainda não ligou). */
    @Volatile var portaPainel = 0
        private set

    override fun onCreate() {
        super.onCreate()
        // O navegador do player do YouTube pede as coisas em português (vídeo dublado começa no português),
        // mesmo se a Fire TV estiver em inglês.
        val pt = java.util.Locale.forLanguageTag("pt-BR")
        java.util.Locale.setDefault(pt)
        android.os.LocaleList.setDefault(android.os.LocaleList(pt, java.util.Locale.forLanguageTag("pt")))
        if (Build.FINGERPRINT != "robolectric") app.vagalume.sistema.Diagnostico.instalar(this, BuildConfig.VERSION_NAME)
        repositorio = Repositorio.criar(this)
        // Vídeos do pai (Hora de brincar): só aqui dentro da TV, fora do backup do Android.
        repositorio.pastaPai = File(noBackupFilesDir, "pai")
        seguranca = Seguranca(File(noBackupFilesDir, "seguranca.json"))
        atualizador = Atualizador(this)
        // O painel muda o catálogo em outra linha de execução: a TV se redesenha na linha principal.
        val principal = Handler(Looper.getMainLooper())
        repositorio.loja.aoMudar { principal.post { repositorio.avisarMudanca() } }

        if (Build.FINGERPRINT != "robolectric") {
            Conexao.ligar(this)
            app.vagalume.sistema.ServicoPainel.ligar(this)
            falador = runCatching { app.vagalume.sistema.Fala(this) }.getOrNull()
            ligarPainel()
            // Procura versão nova um pouco depois de abrir e depois a cada 6 horas.
            thread(name = "vagalume-versao", isDaemon = true) {
                Thread.sleep(20_000)
                while (true) { atualizador.verificarAgora(); Thread.sleep(6 * 3_600_000L) }
            }
        }
    }

    /** Liga o painel dos pais (se a porta estiver ocupada, tenta a próxima). */
    fun ligarPainel() = thread(name = "vagalume-painel", isDaemon = true) {
        for (porta in Painel.PORTA until Painel.PORTA + 6) {
            val p = Painel(
                porta, repositorio.loja, seguranca, Youtube(), Imagens.pasta(this),
                BuildConfig.VERSION_NAME, ::abrirRecurso, atualizador,
                diagnostico = { apagar ->
                    if (apagar) app.vagalume.sistema.Diagnostico.apagarErro(this)
                    app.vagalume.sistema.Diagnostico.resumo(this, BuildConfig.VERSION_NAME)
                },
                tempo = app.vagalume.painel.TempoPainel(repositorio, avisar = {
                    Handler(Looper.getMainLooper()).post { repositorio.avisarMudanca() }
                }),
                pastaPai = repositorio.pastaPai,
                testarBrincar = { Handler(Looper.getMainLooper()).post { repositorio.pedirTesteBrincar() } },
            )
            if (runCatching { p.start(15_000, true) }.isSuccess) { portaPainel = porta; return@thread }
        }
    }

    fun abrirRecurso(nome: String): InputStream? = runCatching {
        if (nome == "painel/nunito.ttf") resources.openRawResource(R.font.nunito) else assets.open(nome)
    }.getOrNull()

    // O Stick tem pouca memória e pouco espaço: limita os caches de imagens.
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
            .diskCache { DiskCache.Builder().directory(File(cacheDir, "capas")).maxSizeBytes(60L * 1024 * 1024).build() }
            // Registrado à mão (não depende de descoberta automática, que o encolhimento do APK pode apagar).
            .components { add(OkHttpNetworkFetcherFactory()) }
            .crossfade(180)
            .build()
}
