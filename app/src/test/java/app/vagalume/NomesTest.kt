package app.vagalume

import app.vagalume.painel.Nomes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Nomes bagunçados do YouTube viram nomes arrumados na TV. */
class NomesTest {
    private fun t(bruto: String, canal: String = "", series: List<String> = emptyList()) = Nomes.organizar(bruto, canal, series)

    @Test fun exemplos() {
        val casos = listOf(
            Triple("O Show da Luna! Episódio Completo 🌙 A Escova de Dentes | Temporada 1 | Desenho Animado Infantil", "O Show da Luna", "A Escova de Dentes"),
            Triple("Bluey - Episódio Completo | Ônibus | Bluey Português Brasil", "Bluey", "Ônibus"),
            Triple("Peppa Pig em Português Brasil | A Casa Nova | Desenhos Animados", "Peppa Pig", "A Casa Nova"),
            Triple("GALINHA PINTADINHA - A BARATA DIZ QUE TEM - Clipe Infantil Oficial", null, "A Barata Diz que Tem"),
            Triple("Mundo Bita - Fazendinha [clipe infantil]", null, "Fazendinha"),
            Triple("Wing It!", null, "Wing It!"),
            Triple("Turma da Mônica | Ep. 12 - O Plano Infalível #kids #desenho", "Turma da Mônica", "O Plano Infalível"),
        )
        val canais = mapOf("Bluey" to "Bluey - Português Brasil", "Peppa Pig" to "Peppa Pig em Português Brasil - Canal Oficial", "Mundo Bita" to "Mundo Bita", "GALINHA" to "Galinha Pintadinha")
        for ((bruto, serie, titulo) in casos) {
            val canal = canais.entries.firstOrNull { bruto.startsWith(it.key) }?.value ?: ""
            val o = t(bruto, canal)
            assertEquals(bruto, titulo, o.titulo)
            if (serie != null) assertEquals(bruto, serie, o.serie)
        }
    }

    @Test fun usaASerieQueJaExiste() {
        val o = t("O SHOW DA LUNA - O Arco-Íris | Episódio 5", series = listOf("O Show da Luna"))
        assertEquals("O Show da Luna", o.serie)
        assertEquals("O Arco-Íris", o.titulo)
        assertEquals(5, o.episodio)
    }

    @Test fun temporadaEEpisodio() {
        val o = t("Bluey T2 E15 - Os Ônibus")
        assertEquals(2, o.temporada); assertEquals(15, o.episodio)
        assertEquals("Os Ônibus", o.titulo)
        assertEquals(3, t("Patrulha Canina S01E03 | Resgate na Neve").episodio)
    }

    @Test fun filmeOuCompilacao() {
        assertTrue(t("Moana | Filme Completo Dublado").filme)
        assertEquals("Moana", t("Moana | Filme Completo Dublado").titulo)
        val longa = t("A Grande Aventura")
        assertTrue(Nomes.ehFilme(longa, 85))
        assertFalse(Nomes.ehFilme(longa, 12))
        val comp = t("Peppa Pig | 1 Hora de Episódios | Compilação")
        assertTrue(comp.compilacao)
        assertFalse(Nomes.ehFilme(comp, 60))
    }

    @Test fun nomeDaPlaylist() {
        assertEquals("O Show da Luna", Nomes.nomeDeSerie("O Show da Luna - Episódios Completos | Desenho Animado"))
        assertEquals("Bluey", Nomes.nomeDeSerie("Bluey | Temporada 2 Completa"))
    }

    @Test fun filmeComSubtituloFicaInteiro() {
        assertEquals("Toy Story: Uma Aventura", t("Toy Story: Uma Aventura").titulo)
        assertEquals("Galinha Pintadinha - A Barata Diz que Tem", t("GALINHA PINTADINHA - A BARATA DIZ QUE TEM - Clipe Infantil Oficial").titulo)
    }

    @Test fun nomeLimpoNaoMuda() {
        for (n in listOf("A Escova de Dentes", "Moana", "Spy Kids", "O Rei Leão", "Wing It!")) assertEquals(n, t(n).titulo)
    }

    @Test fun pedacoQueRepeteASerieSai() {
        val o = t("Bluey - Episódio Completo | Ônibus | Bluey Português Brasil", "Bluey - Português Brasil")
        assertEquals("Ônibus", o.titulo)
    }

    @Test fun creditoDoCanalNoFimSai() {
        assertEquals("Big Buck Bunny", t("Big Buck Bunny 60fps 4K - Official Blender Foundation Short Film", "Blender").titulo)
    }
}
