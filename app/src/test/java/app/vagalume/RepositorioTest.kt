package app.vagalume

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.vagalume.dados.Formato
import app.vagalume.dados.Loja
import app.vagalume.dados.Memoria
import app.vagalume.dados.Repositorio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RepositorioTest {
    private lateinit var repo: Repositorio

    @Before fun preparar() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val json = ctx.assets.open("teste/catalogo.json").bufferedReader().readText()
        val prefs = ctx.getSharedPreferences("teste-" + System.nanoTime(), Context.MODE_PRIVATE)
        val arquivo = java.io.File.createTempFile("catalogo", ".json").also { it.delete() }
        repo = Repositorio(Loja(arquivo) { Formato.ler(json) }, Memoria(prefs), app.vagalume.dados.Uso(prefs))
    }

    @Test fun noMaximoCincoFileirasSemVazias() {
        val f = repo.fileiras("p1")
        assertTrue(f.size in 1..Repositorio.MAX_FILEIRAS)
        assertTrue(f.all { it.itens.isNotEmpty() })
        assertEquals("novidades", f.first().id) // sem progresso ainda, não há "continuar"
    }

    @Test fun episodiosDaMesmaSerieViramUmaCapa() {
        val bichos = repo.fileiras("p1").first { it.id == "c:bichos" }
        assertEquals(1, bichos.itens.count { it.chave == "s:caminandes" })
        assertTrue(bichos.itens.none { it.chave == "v:llamigos" || it.chave == "v:gran-dillama" })
    }

    @Test fun continuarAssistindoApareceERetomaPrimeiro() {
        repo.salvarProgresso("p1", "big-buck-bunny", 60_000, 600_000)
        val f = repo.fileiras("p1")
        assertEquals("continuar", f.first().id)
        assertEquals("v:big-buck-bunny", f.first().itens.first().chave)
    }

    @Test fun videoTerminadoSaiDoContinuar() {
        repo.salvarProgresso("p1", "big-buck-bunny", 590_000, 600_000)
        assertTrue(repo.fileiras("p1").none { it.id == "continuar" })
    }

    @Test fun serieComecaNoProximoEpisodio() {
        val eps = repo.catalogo.episodios("caminandes")
        assertEquals(0, repo.proximoEpisodio("p1", eps))
        repo.salvarProgresso("p1", eps[0].id, 149_000, 150_000) // terminou o primeiro
        assertEquals(1, repo.proximoEpisodio("p1", eps))
    }

    @Test fun sugestoesNoMaximoTresESemOProprio() {
        val v = repo.catalogo.video("gran-dillama")!!
        val s = repo.sugestoes("p1", v)
        assertTrue(s.size <= 3)
        assertTrue(s.none { it.id == v.id })
        assertEquals("llamigos", s.first().id) // próximo episódio vem primeiro
    }

    @Test fun progressoPorPerfilSeparado() {
        repo.salvarProgresso("p1", "spring", 100_000, 480_000)
        assertTrue(repo.fileiras("p2").none { it.id == "continuar" })
    }

    @Test fun fileiraDesligadaNaoAparece() {
        repo.loja.mudar { it.copy(fileiras = listOf(app.vagalume.dados.ConfigFileira("novidades", ligada = false))) }
        assertTrue(repo.fileiras("p1").none { it.id == "novidades" })
    }

    @Test fun ordemDoPainelValeNaTv() {
        repo.loja.mudar { it.copy(fileiras = listOf(app.vagalume.dados.ConfigFileira("c:historias"), app.vagalume.dados.ConfigFileira("c:bichos"))) }
        assertEquals(listOf("c:historias", "c:bichos"), repo.fileiras("p1").take(2).map { it.id })
    }

    @Test fun destaqueSoParaQuemPodeVer() {
        repo.loja.mudar { c -> c.copy(destaque = "v:spring", videos = c.videos.map { if (it.id == "spring") it.copy(perfis = setOf("p2")) else it }) }
        assertEquals(null, repo.destaque("p1"))
        assertEquals("v:spring", repo.destaque("p2")?.chave)
    }

    @Test fun videoEscondidoSomeDaTv() {
        repo.loja.mudar { c -> c.copy(videos = c.videos.map { if (it.id == "spring") it.copy(publicado = false) else it }) }
        assertTrue(repo.fileiras("p1").flatMap { it.itens }.none { it.chave == "v:spring" })
    }

    @Test fun duracaoDescobertaFicaGuardada() {
        repo.loja.mudar { c -> c.copy(videos = c.videos.map { if (it.id == "spring") it.copy(duracaoMin = 0) else it }) }
        repo.aprenderDuracao("spring", 7 * 60_000L + 40_000)
        // Grava em segundo plano (fora da linha da tela): espera um pouco.
        val limite = System.currentTimeMillis() + 3_000
        while (repo.catalogo.video("spring")!!.duracaoMin == 0 && System.currentTimeMillis() < limite) Thread.sleep(20)
        assertEquals(8, repo.catalogo.video("spring")!!.duracaoMin)
    }

    // ------------------------------------------------------------ fase 5

    @Test fun recomendaParecidosComOQueAssistiu() {
        assertTrue("sem histórico, sem recomendação", repo.paraVoce("p1").isEmpty())
        repo.somarTempo("p1", "llamigos", 600) // assistiu um episódio de Caminandes (bichos)
        val f = repo.paraVoce("p1").map { it.chave }
        assertTrue(f.toString(), "s:caminandes" in f)
        assertTrue("o mais parecido vem primeiro", f.first() == "s:caminandes")
        val fileiras = repo.fileiras("p1").map { it.id }
        assertTrue(fileiras.toString(), "paravoce" in fileiras)
    }

    @Test fun limiteDoPerfilNaTv() {
        val p = repo.catalogo.perfil("p1")!!
        assertTrue(repo.situacao(p).livre)
        repo.somarTempo("p1", "llamigos", 60 * 60)
        assertEquals(app.vagalume.dados.Bloqueio.TEMPO, repo.situacao(p).bloqueio)
        repo.darMaisTempo("p1", 15)
        assertEquals(15 * 60, repo.situacao(p).restanteSeg)
    }
}
