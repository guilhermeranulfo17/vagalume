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
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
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

    @Test fun inicio() { abrir(Tela.Inicio); foto("1-inicio") }
    @Test fun inicioOutraCapa() { abrir(Tela.Inicio); teclas(Key.DirectionRight.keyCode, Key.DirectionRight.keyCode); foto("2-inicio-terceira-capa") }
    @Test fun inicioOutraFileira() { abrir(Tela.Inicio); teclas(Key.DirectionDown.keyCode, Key.DirectionRight.keyCode); foto("3-inicio-fileira-bichos") }
    @Test fun inicioBarra() { abrir(Tela.Inicio); teclas(Key.DirectionLeft.keyCode); foto("4-inicio-barra-icones") }
    @Test fun inicioDestaque() { abrir(Tela.Inicio); teclas(Key.DirectionUp.keyCode); foto("5-inicio-botao-assistir") }
    @Test fun perfis() { abrir(Tela.Perfis); foto("6-perfis") }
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
}
