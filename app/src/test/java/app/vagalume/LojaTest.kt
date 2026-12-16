package app.vagalume

import app.vagalume.dados.Catalogo
import app.vagalume.dados.Formato
import app.vagalume.dados.Loja
import app.vagalume.dados.Repositorio
import app.vagalume.sistema.Atualizador
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
class LojaTest {
    private val semente by lazy { Repositorio.marcarTeste(Formato.ler(File("src/main/assets/teste/catalogo.json").readText())) }

    @Test fun mudancaFicaGravadaDepoisDeReiniciar() {
        val pasta = Files.createTempDirectory("loja").toFile()
        val arquivo = File(pasta, "catalogo.json")
        Loja(arquivo) { semente }.mudar { it.copy(destaque = "v:spring") }
        val outra = Loja(arquivo) { Catalogo(emptyList(), emptyList(), emptyList(), emptyList()) }
        assertEquals("v:spring", outra.catalogo.destaque)
        assertEquals(5, outra.catalogo.videos.size)
    }

    @Test fun arquivoEstragadoUsaACopiaAnterior() {
        val pasta = Files.createTempDirectory("loja").toFile()
        val arquivo = File(pasta, "catalogo.json")
        val loja = Loja(arquivo) { semente }
        loja.mudar { it.copy(destaque = "v:spring") }
        loja.mudar { it.copy(destaque = "v:wing-it") }
        arquivo.writeText("{ quebrado")
        val outra = Loja(arquivo) { Catalogo(emptyList(), emptyList(), emptyList(), emptyList()) }
        assertEquals("v:spring", outra.catalogo.destaque)
    }

    @Test fun avisaQuandoMuda() {
        val loja = Loja(File(Files.createTempDirectory("loja").toFile(), "c.json")) { semente }
        var avisos = 0
        loja.aoMudar { avisos++ }
        loja.mudar { it.copy(destaque = null) }
        loja.mudar { it } // nada mudou: não avisa
        assertEquals(1, avisos)
    }

    @Test fun primeiraVezVemComExemplosMarcados() {
        assertTrue(semente.videos.all { it.teste })
        assertFalse(semente.perfis[1].ativo) // a criança menor começa desligada
    }

    @Test fun comparaVersoes() {
        assertTrue(Atualizador.maisNova("0.4.0", "0.3.0"))
        assertTrue(Atualizador.maisNova("0.10.0", "0.9.9"))
        assertTrue(Atualizador.maisNova("1.0", "0.99.99"))
        assertEquals("0.6.0", Atualizador.versaoDoEndereco("https://github.com/guilhermeranulfo17/vagalume/releases/tag/v0.6.0"))
        assertEquals(null, Atualizador.versaoDoEndereco("https://github.com/guilhermeranulfo17/vagalume/releases/tag/videos-teste"))
        assertEquals(null, Atualizador.versaoDoEndereco(null))
        assertFalse(Atualizador.maisNova("0.4.0", "0.4.0"))
        assertFalse(Atualizador.maisNova("0.3.9", "0.4.0"))
    }
}
