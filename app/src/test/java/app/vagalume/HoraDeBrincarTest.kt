package app.vagalume

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.vagalume.dados.Brincar
import app.vagalume.dados.Formato
import app.vagalume.dados.HoraDeBrincar
import app.vagalume.dados.Loja
import app.vagalume.dados.Memoria
import app.vagalume.dados.Repositorio
import app.vagalume.dados.Uso
import app.vagalume.dados.VideoPai
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
class HoraDeBrincarTest {
    private var agora = 1_800_000_000_000L
    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private fun prefs() = ctx.getSharedPreferences("b-" + System.nanoTime(), Context.MODE_PRIVATE)

    private val v1 = VideoPai("p1", "Busque", "pai1.mp4", 30)
    private val v2 = VideoPai("p2", "Pule", "pai2.mp4", 30)
    private val vf = VideoPai("p3", "Pode voltar", "pai3.mp4", 10, fim = true)

    @Test fun regras() {
        val b = Brincar(ligado = true, assistirMin = 30, brincarMin = 15)
        assertFalse(HoraDeBrincar.precisa(b, 29 * 60))
        assertTrue(HoraDeBrincar.precisa(b, 30 * 60))
        assertFalse(HoraDeBrincar.precisa(b.copy(ligado = false), 99 * 60))
        assertEquals(0, HoraDeBrincar.noPote(0f))
        assertEquals(6, HoraDeBrincar.noPote(.5f))
        assertEquals(HoraDeBrincar.POTE, HoraDeBrincar.noPote(2f))
    }

    @Test fun sorteioNaoRepeteEFimFicaSeparado() {
        val vs = listOf(v1, v2, vf)
        repeat(30) { i -> assertEquals("p2", HoraDeBrincar.sortear(vs, "p1", Random(i))!!.id) }
        assertEquals("p1", HoraDeBrincar.sortear(listOf(v1, vf), "p1")!!.id) // só um: repete
        assertNull(HoraDeBrincar.sortear(listOf(vf), null))
        assertEquals("p3", HoraDeBrincar.videoDoFim(vs)!!.id)
        assertNull(HoraDeBrincar.videoDoFim(listOf(v1)))
    }

    @Test fun tempoSeguidoZeraDepoisDeDescansar() {
        val uso = Uso(prefs()) { agora }
        val folga = 15 * 60_000L
        uso.somarSeguido("p", 600, folga)
        agora += 10 * 60_000L
        uso.somarSeguido("p", 600, folga)
        assertEquals(1200, uso.seguidoSeg("p", folga))
        agora += 16 * 60_000L // ficou 16 min sem TV: já brincou
        assertEquals(0, uso.seguidoSeg("p", folga))
        uso.somarSeguido("p", 5, folga)
        assertEquals(5, uso.seguidoSeg("p", folga))
    }

    @Test fun pausaECollecaoDeVagalumes() {
        val uso = Uso(prefs()) { agora }
        uso.somarSeguido("p", 1800, 60_000)
        uso.comecarPausa("p", agora + 1000)
        assertEquals(agora + 1000, uso.pausaAte("p"))
        uso.terminarPausa("p", ganhou = true)
        assertEquals(0L, uso.pausaAte("p"))
        assertEquals(0, uso.seguidoSeg("p", 60_000))
        assertEquals(1, uso.vagalumes("p"))
        uso.terminarPausa("p", ganhou = false) // pai liberou com PIN: sem vagalume
        assertEquals(1, uso.vagalumes("p"))
    }

    @Test fun formatoGuardaEFiltraArquivoEstranho() {
        val b = Brincar(true, 20, 10, listOf(v1, vf, VideoPai("x", "ruim", "../../etc/passwd", 1)))
        val c = Formato.ler(Formato.paraJson(Repositorio.marcarTeste(Formato.ler(File("src/main/assets/teste/catalogo.json").readText())).copy(brincar = b)))
        assertEquals(listOf("p1", "p3"), c.brincar.videos.map { it.id })
        assertEquals(20, c.brincar.assistirMin)
        assertTrue(c.brincar.ligado)
        assertTrue(c.brincar.videos[1].fim)
        // arquivo antigo, sem o campo: desligado
        assertFalse(Formato.ler(File("src/main/assets/teste/catalogo.json").readText()).brincar.ligado)
    }

    @Test fun noRepositorio() {
        val pasta = Files.createTempDirectory("pai").toFile()
        val p = prefs()
        val semente = File("src/main/assets/teste/catalogo.json").readText()
        val loja = Loja(File(pasta, "c.json")) { Repositorio.marcarTeste(Formato.ler(semente)) }
        loja.mudar { it.copy(brincar = Brincar(true, 30, 15, listOf(v1, v2, vf))) }
        val repo = Repositorio(loja, Memoria(p), Uso(p) { agora })
        repo.pastaPai = File(pasta, "pai").apply { mkdirs() }
        File(repo.pastaPai, "pai1.mp4").writeText("x")
        File(repo.pastaPai, "pai3.mp4").writeText("x")
        val perfil = loja.catalogo.perfis.first()

        assertEquals(listOf("p1", "p3"), repo.videosPai().map { it.id }) // p2 veio do backup, sem arquivo
        assertFalse(repo.precisaBrincar(perfil))
        repo.somarTempo(perfil.id, loja.catalogo.videos.first().id, 31 * 60)
        assertTrue(repo.precisaBrincar(perfil))

        assertEquals("p1", repo.sortearVideoPai(perfil)!!.id)
        assertEquals("p3", repo.videoPaiDoFim()!!.id)

        assertNull(repo.pausaRestanteMs(perfil, agora))
        repo.comecarPausa(perfil, agora)
        assertEquals(15 * 60_000L, repo.pausaRestanteMs(perfil, agora))
        // relógio voltou um dia: não prende a criança
        assertEquals(15 * 60_000L, repo.pausaRestanteMs(perfil, agora - 86_400_000L))
        assertTrue(repo.pausaRestanteMs(perfil, agora + 16 * 60_000L)!! <= 0)
        repo.terminarPausa(perfil, true)
        assertNull(repo.pausaRestanteMs(perfil, agora))
        assertFalse(repo.precisaBrincar(perfil))
        assertEquals(1, repo.vagalumes(perfil.id))
        pasta.deleteRecursively()
    }
}
