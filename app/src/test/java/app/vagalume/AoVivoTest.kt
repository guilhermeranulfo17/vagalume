package app.vagalume

import androidx.activity.ComponentActivity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import app.vagalume.dados.Fonte
import app.vagalume.dados.Video
import app.vagalume.ui.AppVagalume
import app.vagalume.ui.Tela
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import android.os.Looper

/** O pai cadastra pelo celular com a TV aberta: a TV tem que mostrar na hora. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-land-xhdpi")
class AoVivoTest {
    @get:Rule val regra = createAndroidComposeRule<ComponentActivity>()

    private fun video(id: String, titulo: String, mais: Long) = Video(
        id = id, titulo = titulo, fonte = Fonte.YOUTUBE, endereco = "abcdefghij" + id.last(),
        capa = "", fundo = "", duracaoMin = 0, categorias = emptyList(), adicionadoEm = System.currentTimeMillis() + mais,
    )

    /** Como o painel faz: muda o catálogo em outra linha de execução. */
    private fun painelColoca(vararg v: Video) {
        val app = ApplicationProvider.getApplicationContext<VagalumeApp>()
        Thread { app.repositorio.loja.mudar { c -> c.copy(videos = c.videos + v) } }.apply { start(); join() }
        shadowOf(Looper.getMainLooper()).idle()
        regra.mainClock.advanceTimeBy(1500); regra.waitForIdle()
    }

    @Test fun videoNovoApareceNaTvAberta() {
        val app = ApplicationProvider.getApplicationContext<VagalumeApp>()
        regra.setContent { TelaDeTV { AppVagalume(app.repositorio, aoSair = {}, telaInicial = Tela.Inicio) } }
        regra.mainClock.advanceTimeBy(1000); regra.waitForIdle()
        // A criança está olhando a fileira de Novidades (com as capas de antes na tela).
        regra.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        regra.mainClock.advanceTimeBy(800); regra.waitForIdle()

        // O pai coloca dois vídeos pelo celular; ninguém mexe no controle.
        painelColoca(video("novo1", "Primeiro do painel", 1_000), video("novo2", "Segundo do painel", 2_000))
        regra.onRoot().captureRoboImage("build/telas/12-ao-vivo.png")
        // O mais novo fica à vista, como capa escolhida (e grande no topo).
        assertTrue(regra.onAllNodesWithText("Segundo do painel").fetchSemanticsNodes().size >= 2)
        regra.onAllNodesWithText("Segundo do painel")[1].assertIsDisplayed()
        regra.onNodeWithText("Primeiro do painel").assertIsDisplayed()
    }

    @Test fun telaDoQrFechaQuandoChegaVideo() {
        val app = ApplicationProvider.getApplicationContext<VagalumeApp>()
        regra.setContent { TelaDeTV { AppVagalume(app.repositorio, aoSair = {}, telaInicial = Tela.Inicio) } }
        regra.mainClock.advanceTimeBy(1000); regra.waitForIdle()
        regra.onRoot().performKeyInput { pressKey(Key.Menu) }
        regra.mainClock.advanceTimeBy(500); regra.waitForIdle()
        assertTrue(regra.onAllNodesWithText("Painel dos pais").fetchSemanticsNodes().isNotEmpty())

        Thread {
            app.repositorio.loja.mudar { c ->
                c.copy(videos = c.videos + Video(
                    id = "novo2", titulo = "Outro video", fonte = Fonte.YOUTUBE, endereco = "abcdefghijl",
                    capa = "", fundo = "", duracaoMin = 0, categorias = emptyList(), adicionadoEm = System.currentTimeMillis(),
                ))
            }
        }.apply { start(); join() }
        shadowOf(Looper.getMainLooper()).idle()
        regra.mainClock.advanceTimeBy(500); regra.waitForIdle()
        assertFalse(regra.onAllNodesWithText("Painel dos pais").fetchSemanticsNodes().isNotEmpty())
    }
}
