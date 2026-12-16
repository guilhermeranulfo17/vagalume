package app.vagalume.dados

import kotlin.random.Random

/** Regras da Hora de brincar (decisão 40). Puras: fáceis de testar. */
object HoraDeBrincar {
    /** Vagalumes que cabem no pote cheio (sem números na tela: ela não lê). */
    const val POTE = 12
    /** No teste pelo painel, a pausa dura só isto. */
    const val TESTE_MS = 60_000L

    /** Ficar este tempo sem assistir já conta como descanso (o tempo seguido zera). */
    fun folgaMs(b: Brincar): Long = b.brincarMin * 60_000L

    /** No fim de um desenho: já assistiu o bastante seguido? */
    fun precisa(b: Brincar, seguidoSeg: Int): Boolean = b.ligado && seguidoSeg >= b.assistirMin * 60

    /** Vídeo do começo da pausa: sorteado, sem repetir o último (se houver outro). */
    fun sortear(videos: List<VideoPai>, ultimo: String?, aleatorio: Random = Random): VideoPai? {
        val comeco = videos.filter { !it.fim }
        val opcoes = comeco.filter { it.id != ultimo }.ifEmpty { comeco }
        return opcoes.randomOrNull(aleatorio)
    }

    fun videoDoFim(videos: List<VideoPai>, aleatorio: Random = Random): VideoPai? = videos.filter { it.fim }.randomOrNull(aleatorio)

    /** Quantos vagalumes já chegaram no pote. */
    fun noPote(fracao: Float): Int = (fracao.coerceIn(0f, 1f) * POTE).toInt().coerceIn(0, POTE)
}
