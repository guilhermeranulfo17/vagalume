package app.vagalume

import app.vagalume.dados.Categoria
import app.vagalume.dados.ItemVideo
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
import app.vagalume.sistema.Conexao
import app.vagalume.ui.Tela
import app.vagalume.ui.TelaFim
import app.vagalume.ui.Aviso
import app.vagalume.ui.Icones
import app.vagalume.ui.InfoPainel
import app.vagalume.ui.TelaPainel
import androidx.compose.ui.test.onNodeWithText
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import androidx.compose.foundation.background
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
    @Test fun inicioBarra() { abrir(Tela.Inicio); teclas(Key.DirectionDown.keyCode, Key.DirectionLeft.keyCode); foto("4-inicio-menu") }
    /** Filmes (categoria com claquete ou 40 min ou mais) ganham a seção "Filmes" no menu, com todos juntos. */
    @Test fun secaoFilmes() {
        val app = prepararImagens()
        app.repositorio.loja.mudar { c ->
            c.copy(
                categorias = c.categorias + Categoria("filmes", "Filmes", "claquete"),
                videos = c.videos.map { v -> if (v.serieId == null) v.copy(categorias = v.categorias + "filmes") else v },
            )
        }
        val perfil = app.repositorio.perfisAtivos.first().id
        val filmes = app.repositorio.secao(perfil, Repositorio.SECAO_FILMES)!!
        assertTrue(filmes.itens.isNotEmpty() && filmes.itens.all { it is ItemVideo })
        regra.setContent { TelaDeTV { AppVagalume(app.repositorio, aoSair = {}, telaInicial = Tela.Inicio) } }
        esperar(1_500)
        teclas(Key.DirectionDown.keyCode, Key.DirectionLeft.keyCode)
        foto("4c-menu-com-filmes")
        teclas(Key.DirectionDown.keyCode, Key.DirectionDown.keyCode, Key.Enter.keyCode)
        esperar(800)
        regra.onNodeWithText("FILMES").assertExists()
        teclas(Key.DirectionRight.keyCode)
        foto("4d-secao-filmes")
    }
    /** Menu → Séries abre a grade com todas as séries; ← na primeira coluna volta para o Início. */
    @Test fun menuAbreSecao() {
        abrir(Tela.Inicio)
        teclas(Key.DirectionDown.keyCode, Key.DirectionLeft.keyCode, Key.DirectionDown.keyCode, Key.Enter.keyCode)
        esperar(800)
        regra.onNodeWithText("SÉRIES").assertExists()
        foto("4b-secao-series")
        teclas(Key.DirectionLeft.keyCode)
        esperar(500)
        regra.onNodeWithText("SÉRIES").assertDoesNotExist()
    }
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
    // Da segunda fileira, subir chega no topo (Assistir) e → vai para o coração.
    @Test fun barraSobeAteOCurtir() {
        val app = prepararImagens()
        regra.setContent { TelaDeTV { AppVagalume(app.repositorio, aoSair = {}, telaInicial = Tela.Inicio) } }
        esperar(1_500)
        val perfil = app.repositorio.perfisAtivos.first().id
        teclas(Key.DirectionDown.keyCode, Key.DirectionDown.keyCode,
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

    // ---------------------------------------------------------------- noite 2

    private class FalaFalsa : app.vagalume.sistema.Falador {
        val ditos = mutableListOf<String>()
        override fun falar(texto: String) { ditos += texto }
        override fun parar() {}
    }

    private fun voltarNoControle() { regra.runOnUiThread { regra.activity.onBackPressedDispatcher.onBackPressed() }; esperar(600) }

    /** Criança no meio das fileiras aperta Voltar: sobe para o topo, depois abre o menu; só então sai do app. */
    @Test fun voltarSobeAntesDeSair() {
        val app = prepararImagens()
        var saiu = 0
        regra.setContent { TelaDeTV { AppVagalume(app.repositorio, aoSair = { saiu++ }, telaInicial = Tela.Inicio) } }
        esperar(1_500)
        teclas(Key.DirectionDown.keyCode, Key.DirectionDown.keyCode, Key.DirectionRight.keyCode)
        voltarNoControle()
        assertTrue("não podia ter saído", saiu == 0)
        foto("17-voltar-subiu")
        voltarNoControle()
        assertTrue("no topo, Voltar abre o menu", saiu == 0)
        regra.onNodeWithText("Início").assertExists()
        voltarNoControle()
        assertTrue("com o menu aberto, Voltar sai", saiu == 1)
    }

    /** A TV fala o nome da capa em que a criança parou; desligado no painel, fica calada. */
    @Test fun falaONomeDaCapa() {
        val app = prepararImagens()
        val fala = FalaFalsa()
        regra.setContent { TelaDeTV { AppVagalume(app.repositorio, aoSair = {}, telaInicial = Tela.Inicio, falador = fala) } }
        esperar(1_500)
        val destaque = app.repositorio.destaque(app.repositorio.perfisAtivos.first().id)!!.titulo
        assertTrue(fala.ditos.toString(), fala.ditos.lastOrNull() == destaque)
        teclas(Key.DirectionDown.keyCode, Key.DirectionRight.keyCode)
        val fileira = app.repositorio.fileiras(app.repositorio.perfisAtivos.first().id).first()
        assertTrue(fala.ditos.toString(), fala.ditos.last() == fileira.itens[1].titulo)
        // Andar rápido não vira falatório: só fala onde parou.
        val antes = fala.ditos.size
        regra.onRoot().performKeyInput { repeat(3) { pressKey(Key.DirectionRight) } }
        esperar(1_200)
        assertTrue(fala.ditos.toString(), fala.ditos.size == antes + 1)
        // Pai desligou no painel.
        app.repositorio.loja.mudar { it.copy(falar = false) }
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val calado = fala.ditos.size
        teclas(Key.DirectionLeft.keyCode)
        assertTrue(fala.ditos.toString(), fala.ditos.size == calado)
    }

    /** Internet caiu: aviso calmo no canto; voltou: some sozinho. */
    @Test fun semInternetNoInicio() {
        val app = prepararImagens()
        regra.setContent { TelaDeTV { AppVagalume(app.repositorio, aoSair = {}, telaInicial = Tela.Inicio) } }
        esperar(1_000)
        regra.runOnUiThread { Conexao.mudar(false) }
        esperar(500)
        regra.onNodeWithText("Sem internet").assertExists()
        foto("18-inicio-sem-internet")
        regra.runOnUiThread { Conexao.mudar(true) }
        esperar(500)
        regra.onNodeWithText("Sem internet").assertDoesNotExist()
    }

    // ---------------------------------------------------------------- fase 5

    private class PinFalso : app.vagalume.ui.PinDaTv {
        override val temPin = true
        override fun conferir(pin: String) = app.vagalume.ui.ConferePin(pin == "2468")
    }

    /** Acabou o tempo: tela calma; o adulto aperta ☰, digita o PIN na TV e dá mais 15 minutos. */
    @Test fun acabouOTempoEPinNaTv() {
        val app = prepararImagens()
        val repo = app.repositorio
        val perfil = repo.perfisAtivos.first()
        repo.somarTempo(perfil.id, "wing-it", 60 * 60)
        regra.setContent { TelaDeTV { AppVagalume(repo, aoSair = {}, telaInicial = Tela.Inicio, pinTv = PinFalso()) } }
        esperar(1_000)
        regra.onNodeWithText("Acabou o tempo de hoje").assertExists()
        foto("19-acabou-o-tempo")
        teclas(Key.Menu.keyCode)
        regra.onNodeWithText("PIN do painel").assertExists()
        // 2, 4, 6, 8 e OK no teclado da tela (começa no 1).
        teclas(Key.DirectionRight.keyCode, Key.Enter.keyCode, Key.DirectionLeft.keyCode, Key.DirectionDown.keyCode, Key.Enter.keyCode,
            Key.DirectionRight.keyCode, Key.DirectionRight.keyCode, Key.Enter.keyCode, Key.DirectionDown.keyCode, Key.DirectionLeft.keyCode, Key.Enter.keyCode)
        foto("20-pin-na-tv")
        teclas(Key.DirectionDown.keyCode, Key.DirectionRight.keyCode, Key.Enter.keyCode)
        esperar(1_000)
        regra.onNodeWithText("Quanto tempo a mais?").assertExists()
        foto("21-quanto-tempo")
        teclas(Key.Enter.keyCode)
        assertTrue(repo.uso.extraMin(perfil.id) == 15)
        regra.onNodeWithText("Acabou o tempo de hoje").assertDoesNotExist()
        regra.onNodeWithText("Faltam 15 min").assertExists()
    }

    @Test fun pinErradoNaoLibera() {
        val app = prepararImagens()
        val repo = app.repositorio
        val perfil = repo.perfisAtivos.first()
        repo.somarTempo(perfil.id, "wing-it", 60 * 60)
        regra.setContent { TelaDeTV { AppVagalume(repo, aoSair = {}, telaInicial = Tela.Inicio, pinTv = PinFalso()) } }
        esperar(1_000)
        teclas(Key.Menu.keyCode)
        repeat(4) { teclas(Key.Enter.keyCode) } // 1111
        teclas(Key.DirectionDown.keyCode, Key.DirectionDown.keyCode, Key.DirectionDown.keyCode, Key.DirectionRight.keyCode, Key.DirectionRight.keyCode, Key.Enter.keyCode)
        esperar(1_000)
        regra.onNodeWithText("PIN errado").assertExists()
        voltarNoControle()
        regra.onNodeWithText("Acabou o tempo de hoje").assertExists()
        assertTrue(repo.uso.extraMin(perfil.id) == 0)
    }

    @Test fun poucoTempoNoCanto() {
        val app = prepararImagens()
        app.repositorio.somarTempo(app.repositorio.perfisAtivos.first().id, "wing-it", 52 * 60)
        abrir(Tela.Inicio)
        regra.onNodeWithText("Faltam 8 min").assertExists()
    }

    /** Sem tempo, nem o player começa: mostra a tela calma. */
    @Test fun playerSemTempo() {
        val app = prepararImagens()
        app.repositorio.somarTempo(app.repositorio.perfisAtivos.first().id, "wing-it", 60 * 60)
        abrir(Tela.Player("wing-it"))
        regra.onNodeWithText("Acabou o tempo de hoje").assertExists()
    }

    @Test fun horaDeDescansar() {
        prepararImagens()
        regra.setContent { TelaDeTV { app.vagalume.ui.TelaDescanso(app.vagalume.dados.Bloqueio.TARDE, null, {}, null) } }
        esperar(500)
        foto("22-hora-de-descansar")
    }

    @Test fun fimComProximoAutomatico() {
        val app = prepararImagens()
        val v = app.repositorio.catalogo.video("gran-dillama")!!
        regra.setContent { TelaDeTV { TelaFim(v, app.repositorio.sugestoes("p1", v), 1, 7) } }
        esperar(1_000)
        regra.onNodeWithText("Próximo em 7").assertExists()
        foto("23-fim-proximo-automatico")
    }

    @Test fun enderecoFixoNaTelaDoQr() {
        prepararImagens()
        regra.setContent { TelaDeTV { TelaPainel({ InfoPainel("192.168.0.12:8765", "K7PQ2M", "0.5.2", null) }, aoVoltar = {}) } }
        esperar(500)
        regra.onNodeWithText("vagalume.local:8765").assertExists()
        foto("24-painel-endereco-fixo")
    }

    /** Pausado: legenda e áudio ficam em botões embaixo do ▶ (↑/↓ não trocam mais a legenda sem querer). */
    @Test fun pausaComLegendaEAudio() {
        prepararImagens()
        val estado = app.vagalume.ui.EstadoPlayer().apply { comecou = true; tocando = false; carregando = false; duracaoMs = 600_000; posicaoMs = 200_000 }
        regra.setContent { TelaDeTV { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.background(androidx.compose.ui.graphics.Color(0xFF1B2440))) { app.vagalume.ui.Controles("Wing It!", estado, null, listOf("Próximo episódio", "Legenda: desligada", "Áudio: Português"), 0) } } }
        esperar(500)
        regra.onNodeWithText("Áudio: Português").assertExists()
        foto("25-pausa-legenda-audio")
    }

    /** Hora de brincar: pote enchendo (sem números) e a comemoração com a coleção de vagalumes. */
    @Test fun horaDeBrincarPote() {
        regra.setContent { TelaDeTV { app.vagalume.ui.PoteParaTeste(0.6f) } }
        esperar(500)
        foto("26-brincar-pote")
    }

    @Test fun horaDeBrincarPodeVoltar() {
        regra.setContent { TelaDeTV { app.vagalume.ui.ComemorarParaTeste(4) } }
        esperar(500)
        regra.onNodeWithText("Pode voltar!").assertExists()
        foto("27-brincar-pode-voltar")
    }
}
