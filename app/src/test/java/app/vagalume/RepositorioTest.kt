package app.vagalume

import android.content.Context
import androidx.test.core.app.ApplicationProvider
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
        repo = Repositorio(Repositorio.lerCatalogo(json), Memoria(prefs))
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
}
