package app.vagalume.dados

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Quanto cada perfil assistiu em cada dia, e o que assistiu. Fica gravado no próprio aparelho:
 * fechar o app ou desligar a TV não zera o dia.
 *
 * O relógio da TV pode estar errado logo depois de ligar. Por isso:
 * - o dia nunca volta para trás (se o relógio atrasar, continua contando no último dia visto);
 * - com o relógio claramente errado (ano antigo), o horário permitido não é cobrado.
 */
class Uso(private val prefs: SharedPreferences, private val relogio: () -> Long = System::currentTimeMillis) {

    data class Dia(val dia: String, val segundos: Int, val videos: Map<String, Int>)

    private val trava = Any()

    /** O relógio parece certo (ano de agora em diante). */
    fun relogioConfiavel(agora: Long = relogio()): Boolean = agora >= RELOGIO_MINIMO

    /** O dia de hoje no fuso da casa, sem nunca voltar para trás. */
    fun hoje(agora: Long = relogio()): String {
        val ultimo = prefs.getString("ultimoDia", null)
        if (!relogioConfiavel(agora)) return ultimo ?: diaDe(agora)
        val dia = diaDe(agora)
        return if (ultimo != null && ultimo > dia) ultimo else dia
    }

    /** Minuto do dia agora (0..1439), ou nulo se o relógio não for confiável. */
    fun minutoDoDia(agora: Long = relogio()): Int? {
        if (!relogioConfiavel(agora)) return null
        val t = Instant.ofEpochMilli(agora).atZone(FUSO)
        return t.hour * 60 + t.minute
    }

    fun usadoSeg(perfil: String, dia: String = hoje()): Int = prefs.getInt("s:$perfil:$dia", 0)

    fun extraMin(perfil: String, dia: String = hoje()): Int = prefs.getInt("b:$perfil:$dia", 0)

    /** Até quando o pai liberou fora do horário (0 = não liberou). */
    fun liberadoAte(perfil: String): Long = prefs.getLong("l:$perfil", 0)

    /** Soma o tempo assistido (chamado pelo player a cada poucos segundos). */
    fun somar(perfil: String, videoId: String, seg: Int) {
        if (seg <= 0) return
        synchronized(trava) {
            val dia = hoje()
            val videos = lerVideos(perfil, dia)
            videos.put(videoId, videos.optInt(videoId) + seg)
            val e = prefs.edit()
                .putString("ultimoDia", dia)
                .putInt("s:$perfil:$dia", usadoSeg(perfil, dia) + seg)
                .putString("v:$perfil:$dia", videos.toString())
            if (prefs.getString("limpo", null) != dia) { limparAntigos(e, dia); e.putString("limpo", dia) }
            e.apply()
        }
    }

    /** O pai deu mais tempo: soma no limite de hoje e libera fora do horário pelo mesmo tempo. */
    fun darMais(perfil: String, minutos: Int) {
        synchronized(trava) {
            val dia = hoje()
            val agora = relogio()
            val base = maxOf(agora, liberadoAte(perfil))
            prefs.edit()
                .putInt("b:$perfil:$dia", extraMin(perfil, dia) + minutos)
                .putLong("l:$perfil", base + minutos * 60_000L)
                .apply()
        }
    }

    // ------------------------------------------------------------ Hora de brincar

    /** Segundos de TV seguidos. Se ficou [folgaMs] sem assistir, já descansou: volta a zero. */
    fun seguidoSeg(perfil: String, folgaMs: Long, agora: Long = relogio()): Int {
        val ultimo = prefs.getLong("bu:$perfil", 0)
        return if (ultimo == 0L || agora - ultimo > folgaMs || agora < ultimo - 3_600_000L) 0 else prefs.getInt("bs:$perfil", 0)
    }

    fun somarSeguido(perfil: String, seg: Int, folgaMs: Long) {
        if (seg <= 0) return
        synchronized(trava) {
            val agora = relogio()
            prefs.edit().putInt("bs:$perfil", seguidoSeg(perfil, folgaMs, agora) + seg).putLong("bu:$perfil", agora).apply()
        }
    }

    /** Até quando vai a pausa (0 = sem pausa). */
    fun pausaAte(perfil: String): Long = prefs.getLong("bp:$perfil", 0)

    fun comecarPausa(perfil: String, ate: Long) { prefs.edit().putLong("bp:$perfil", ate).apply() }

    /** Pausa acabou: zera o tempo seguido e, se ela cumpriu a pausa, ganha um vagalume para a coleção. */
    fun terminarPausa(perfil: String, ganhou: Boolean) {
        synchronized(trava) {
            val e = prefs.edit().putLong("bp:$perfil", 0).putInt("bs:$perfil", 0).putLong("bu:$perfil", 0)
            if (ganhou) e.putInt("bv:$perfil", vagalumes(perfil) + 1)
            e.apply()
        }
    }

    fun vagalumes(perfil: String): Int = prefs.getInt("bv:$perfil", 0)

    fun ultimoVideoPai(perfil: String): String? = prefs.getString("bpai:$perfil", null)
    fun marcarVideoPai(perfil: String, id: String) { prefs.edit().putString("bpai:$perfil", id).apply() }

    /** Os últimos [dias] dias, do mais novo para o mais antigo (dias sem uso aparecem zerados). */
    fun historico(perfil: String, dias: Int = 7): List<Dia> {
        val hoje = LocalDate.parse(hoje())
        return (0 until dias).map { i ->
            val d = hoje.minusDays(i.toLong()).toString()
            val v = lerVideos(perfil, d)
            Dia(d, usadoSeg(perfil, d), v.keys().asSequence().associateWith { v.optInt(it) })
        }
    }

    private fun lerVideos(perfil: String, dia: String): JSONObject =
        runCatching { JSONObject(prefs.getString("v:$perfil:$dia", null) ?: "{}") }.getOrDefault(JSONObject())

    /** Guarda só os últimos 35 dias (o Stick tem pouco espaço). */
    private fun limparAntigos(e: SharedPreferences.Editor, hoje: String) {
        val corte = LocalDate.parse(hoje).minusDays(DIAS_GUARDADOS.toLong()).toString()
        for (k in prefs.all.keys) {
            val partes = k.split(':')
            if (partes.size == 3 && partes[0] in setOf("s", "v", "b") && partes[2] < corte) e.remove(k)
        }
    }

    companion object {
        val FUSO: ZoneId = ZoneId.of("America/Sao_Paulo")
        /** 1º de janeiro de 2026: antes disso o relógio da TV com certeza está errado. */
        const val RELOGIO_MINIMO = 1_767_225_600_000L
        const val DIAS_GUARDADOS = 35

        fun diaDe(ms: Long): String = Instant.ofEpochMilli(ms).atZone(FUSO).toLocalDate().toString()

        fun abrir(context: Context) = Uso(context.getSharedPreferences("uso", Context.MODE_PRIVATE))
    }
}
