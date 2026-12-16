package app.vagalume

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.input.key.Key
import androidx.activity.ComponentActivity
import androidx.test.core.app.ApplicationProvider
import app.vagalume.dados.Repositorio
import coil3.ImageLoader
import coil3.SingletonImageLoader
import kotlinx.coroutines.Dispatchers
import app.vagalume.ui.AppVagalume
import app.vagalume.ui.Tela
import app.vagalume.ui.TelaFim
import app.vagalume.ui.Aviso
import app.vagalume.ui.Icones
import app.vagalume.ui.InfoPainel
import app.vagalume.ui.TelaPainel
import androidx.compose.ui.test.onNodeWithText
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Fotos das telas em 1920x1080, para conferir o visual sem precisar do aparelho. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-land-xhdpi")
class TelasTest {

    @get:Rule val regra = createAndroidComposeRule<ComponentActivity>()

    private fun abrir(tela: Tela) {
        val app = prepararImagens()
        regra.setContent { TelaDeTV { AppVagalume(app.repositorio, aoSair = {}, telaInicial = tela) } }
        esperar(1_500)
    }

    private fun prepararImagens(): VagalumeApp {
        val app = ApplicationProvider.getApplicationContext<VagalumeApp>()
        // Nos testes as imagens carregam na hora, para a foto sair completa.
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(app)
                .coroutineContext(Dispatchers.Unconfined)
                .fetcherCoroutineContext(Dispatchers.Unconfined)
                .decoderCoroutineContext(Dispatchers.Unconfined)
                .interceptorCoroutineContext(Dispatchers.Unconfined)
                .build(),
        )
        return app
    }

    /** Dá tempo das imagens carregarem (elas carregam fora da linha principal). */
    private fun esperar(ms: Long) {
        repeat(6) { regra.mainClock.advanceTimeBy(ms / 6); Thread.sleep(250); regra.waitForIdle() }
    }

    private fun teclas(vararg k: Long) {
        k.forEach { key -> regra.onRoot().performKeyInput { pressKey(Key(key)) }; regra.mainClock.advanceTimeBy(200) }
        esperar(1_200)
    }

    private fun foto(nome: String) = regra.onRoot().captureRoboImage("build/telas/$nome.png")

    // A TV abre no destaque escolhido pelo pai; seta para baixo vai para as fileiras.
    @Test fun inicio() { abrir(Tela.Inicio); foto("1-inicio-destaque") }
    @Test fun inicioOutraCapa() { abrir(Tela.Inicio); teclas(Key.DirectionDown.keyCode, Key.DirectionRight.keyCode, Key.DirectionRight.keyCode); foto("2-inicio-terceira-capa") }
    @Test fun inicioOutraFileira() { abrir(Tela.Inicio); teclas(Key.DirectionDown.keyCode, Key.DirectionDown.keyCode, Key.DirectionRight.keyCode); foto("3-inicio-segunda-fileira") }
    @Test fun inicioBarra() { abrir(Tela.Inicio); teclas(Key.DirectionDown.keyCode, Key.DirectionLeft.keyCode); foto("4-inicio-barra-icones") }
    @Test fun inicioDestaque() { abrir(Tela.Inicio); teclas(Key.DirectionDown.keyCode, Key.DirectionUp.keyCode); foto("5-inicio-botao-assistir") }
    @Test fun botaoMenuAbreOPainel() {
        val app = prepararImagens()
        regra.setContent { TelaDeTV { AppVagalume(app.repositorio, aoSair = {}, telaInicial = Tela.Inicio, infoPainel = { InfoPainel("192.168.0.12:8765", "K7PQ2M", "0.4.0", null) }) } }
        esperar(1_000)
        teclas(Key.Menu.keyCode)
        regra.onNodeWithText("Painel dos pais").assertExists()
        foto("10-painel-dos-pais")
    }
    @Test fun painelComVersaoNova() {
        prepararImagens()
        regra.setContent { TelaDeTV { TelaPainel({ InfoPainel("192.168.0.12:8765", "K7PQ2M", "0.4.0", "0.5.0") }, aoVoltar = {}) } }
        esperar(500)
        foto("11-painel-versao-nova")
    }
    // O pai estava na barra de ícones, na segunda fileira: subir tem que chegar no Assistir e no coração.
    @Test fun barraSobeAteOCurtir() {
        val app = prepararImagens()
        regra.setContent { TelaDeTV { AppVagalume(app.repositorio, aoSair = {}, telaInicial = Tela.Inicio) } }
        esperar(1_500)
        val perfil = app.repositorio.perfisAtivos.first().id
        teclas(Key.DirectionDown.keyCode, Key.DirectionDown.keyCode, Key.DirectionLeft.keyCode,
            Key.DirectionUp.keyCode, Key.DirectionUp.keyCode, Key.DirectionRight.keyCode)
        foto("14-barra-subiu-no-curtir")
        teclas(Key.Enter.keyCode)
        assertTrue(app.repositorio.memoria.favoritos(perfil).isNotEmpty())
    }
    @Test fun nomeNaTela() {
        val app = prepararImagens()
        app.repositorio.loja.mudar { it.copy(nome = "Minha TV") }
        regra.setContent { TelaDeTV { AppVagalume(app.repositorio, aoSair = {}, telaInicial = Tela.Inicio) } }
        esperar(1_500)
        regra.onNodeWithText("Minha TV").assertExists()
        foto("13-nome-na-tela")
    }
    @Test fun perfis() { abrir(Tela.Perfis); foto("6-perfis") }
    // Antes do vídeo começar aparece a capa escurecida (não uma tela preta).
    @Test fun playerCarregando() { abrir(Tela.Player("wing-it")); foto("16-player-carregando") }
    @Test fun fimDoVideo() {
        val app = prepararImagens()
        val v = app.repositorio.catalogo.video("gran-dillama")!!
        regra.setContent { TelaDeTV { TelaFim(v, app.repositorio.sugestoes("p1", v), 0) } }
        esperar(1_000)
        foto("8-fim-do-video")
    }

    @Test fun semInternet() {
        prepararImagens()
        regra.setContent { TelaDeTV { Aviso(Icones.Lua, "Já, já volta…") } }
        esperar(500)
        foto("9-sem-internet")
    }

    /** Regra de ouro: o foco nunca some. Aperta 400 teclas aleatórias e confere. */
    @Test fun focoNuncaSome() {
        abrir(Tela.Inicio)
        val teclas = listOf(Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight)
        val sorte = java.util.Random(42)
        repeat(400) {
            val k = teclas[sorte.nextInt(teclas.size)]
            regra.onRoot().performKeyInput { pressKey(k) }
            regra.mainClock.advanceTimeBy(30)
        }
        regra.waitForIdle()
        regra.onNode(androidx.compose.ui.test.isFocused()).assertExists()
    }

    @Test fun serie() { abrir(Tela.Serie("caminandes")); foto("7-serie") }
    // Já viu o primeiro episódio: a série abre no próximo, com o selo "Próximo" e "Episódio X de N".
    @Test fun serieComProximo() {
        val app = prepararImagens()
        val eps = app.repositorio.catalogo.episodios("caminandes")
        app.repositorio.salvarProgresso(app.repositorio.perfisAtivos.first().id, eps.first().id, 100_000, 100_000)
        regra.setContent { TelaDeTV { AppVagalume(app.repositorio, aoSair = {}, telaInicial = Tela.Serie("caminandes")) } }
        esperar(1_500)
        regra.onNodeWithText("Próximo").assertExists()
        regra.onNodeWithText("Episódio ${eps[1].episodio} · 2 de ${eps.size}").assertExists()
        foto("15-serie-proximo")
    }
}
