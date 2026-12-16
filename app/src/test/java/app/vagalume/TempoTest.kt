package app.vagalume

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.vagalume.dados.Bloqueio
import app.vagalume.dados.Formato
import app.vagalume.dados.Perfil
import app.vagalume.dados.Situacao
import app.vagalume.dados.Tempo
import app.vagalume.dados.Uso
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDateTime

/** Regras do tempo de tela: limite do dia, horário, mais tempo do pai, relógio errado. */
@RunWith(RobolectricTestRunner::class)
class TempoTest {

    private val perfil = Perfil("p1", "Perfil 1", "", true)
    private fun ms(texto: String) = LocalDateTime.parse(texto).atZone(Uso.FUSO).toInstant().toEpochMilli()

    // ------------------------------------------------------------ regra pura

    @Test fun limiteDoDia() {
        assertEquals(Situacao(Bloqueio.NENHUM, 3600), Tempo.situacao(perfil, 0, 0, null, 0))
        assertEquals(Situacao(Bloqueio.NENHUM, 60), Tempo.situacao(perfil, 59 * 60, 0, null, 0))
        assertEquals(Bloqueio.TEMPO, Tempo.situacao(perfil, 60 * 60, 0, null, 0).bloqueio)
        // O pai deu +15: volta a poder.
        assertEquals(Situacao(Bloqueio.NENHUM, 15 * 60), Tempo.situacao(perfil, 60 * 60, 15, null, 0))
        // Sem limite.
        assertEquals(Situacao(Bloqueio.NENHUM, null), Tempo.situacao(perfil.copy(limiteMin = null), 99_999, 0, null, 0))
    }

    @Test fun horarioPermitido() {
        val p = perfil.copy(limiteMin = null, inicioMin = 8 * 60, fimMin = 19 * 60)
        assertEquals(Bloqueio.CEDO, Tempo.situacao(p, 0, 0, 7 * 60 + 59, 0).bloqueio)
        assertEquals(Situacao(Bloqueio.NENHUM, 30 * 60), Tempo.situacao(p, 0, 0, 18 * 60 + 30, 0))
        assertEquals(Bloqueio.TARDE, Tempo.situacao(p, 0, 0, 19 * 60, 0).bloqueio)
        // Fora do horário, mas o pai liberou 15 min agora.
        assertEquals(Situacao(Bloqueio.NENHUM, 900), Tempo.situacao(p, 0, 0, 20 * 60, 900))
        // Relógio da TV errado: não cobra horário.
        assertTrue(Tempo.situacao(p, 0, 0, null, 0).livre)
        // Vale o que acabar primeiro: limite ou horário.
        val ambos = p.copy(limiteMin = 60)
        assertEquals(600, Tempo.situacao(ambos, 0, 0, 18 * 60 + 50, 0).restanteSeg)
        assertEquals(1200, Tempo.situacao(ambos, 40 * 60, 0, 10 * 60, 0).restanteSeg)
    }

    @Test fun toleranciaNoFimDoVideo() {
        assertTrue(Tempo.deixaTerminar(perfil, 9 * 60_000L))
        assertTrue(Tempo.deixaTerminar(perfil, 10 * 60_000L))
        assertFalse(Tempo.deixaTerminar(perfil, 10 * 60_000L + 1))
        assertFalse(Tempo.deixaTerminar(perfil.copy(toleranciaMin = 0), 60_000L))
    }

    @Test fun formatoGuardaOsLimites() {
        val antigo = Formato.lerPerfil(JSONObject("""{"id":"p1","nome":"A","foto":"","ativo":true}"""))
        assertEquals(Perfil.LIMITE_PADRAO, antigo.limiteMin) // arquivo de antes da fase 5: limite padrão
        val p = perfil.copy(limiteMin = null, inicioMin = 480, fimMin = 1140, toleranciaMin = 5)
        assertEquals(p, Formato.lerPerfil(Formato.perfilJson(p)))
    }

    // ------------------------------------------------------------ uso gravado no aparelho

    private fun uso(relogio: () -> Long): Uso {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        return Uso(ctx.getSharedPreferences("uso-" + System.nanoTime(), Context.MODE_PRIVATE), relogio)
    }

    @Test fun somaPorDiaEViraODiaNoFusoDaCasa() {
        var agora = ms("2026-12-16T23:50:00")
        val u = uso { agora }
        u.somar("p1", "v1", 300)
        u.somar("p1", "v2", 120)
        assertEquals(420, u.usadoSeg("p1"))
        agora = ms("2026-12-17T00:05:00")
        assertEquals("2026-12-17", u.hoje())
        assertEquals(0, u.usadoSeg("p1"))
        val h = u.historico("p1", 2)
        assertEquals(listOf("2026-12-17", "2026-12-16"), h.map { it.dia })
        assertEquals(mapOf("v1" to 300, "v2" to 120), h[1].videos)
    }

    @Test fun relogioQueVoltaNaoZeraODia() {
        var agora = ms("2026-12-16T10:00:00")
        val u = uso { agora }
        u.somar("p1", "v1", 3600)
        agora = ms("2026-12-15T10:00:00") // relógio atrasou
        assertEquals("2026-12-16", u.hoje())
        assertEquals(3600, u.usadoSeg("p1"))
        agora = 0L // relógio zerado logo depois de ligar
        assertEquals("2026-12-16", u.hoje())
        assertNull(u.minutoDoDia())
    }

    @Test fun maisTempoDoPai() {
        var agora = ms("2026-12-16T20:00:00")
        val u = uso { agora }
        u.darMais("p1", 15)
        u.darMais("p1", 15)
        assertEquals(30, u.extraMin("p1"))
        assertEquals(agora + 30 * 60_000L, u.liberadoAte("p1"))
        agora = ms("2026-12-17T08:00:00")
        assertEquals(0, u.extraMin("p1")) // vale só para o dia
    }

    @Test fun guardaSoUmMesDeHistorico() {
        var agora = ms("2026-10-01T10:00:00")
        val u = uso { agora }
        u.somar("p1", "v1", 60)
        agora = ms("2026-12-16T10:00:00")
        u.somar("p1", "v1", 60)
        assertEquals(0, u.usadoSeg("p1", "2026-10-01"))
        assertEquals(60, u.usadoSeg("p1"))
    }
}
