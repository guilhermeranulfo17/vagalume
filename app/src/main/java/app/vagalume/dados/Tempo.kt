package app.vagalume.dados

/** Por que a TV não deixa assistir agora. */
enum class Bloqueio { NENHUM, TEMPO, CEDO, TARDE }

/** O que vale agora para um perfil: se pode assistir e quantos segundos ainda tem (nulo = sem limite). */
data class Situacao(val bloqueio: Bloqueio, val restanteSeg: Int?) {
    val livre: Boolean get() = bloqueio == Bloqueio.NENHUM
}

/** As regras do tempo de tela. Sem relógio nem arquivo aqui dentro: fácil de testar. */
object Tempo {
    const val AVISO_SEG = 5 * 60

    /**
     * @param usadoSeg quanto já assistiu hoje.
     * @param extraMin minutos a mais que o pai deu hoje.
     * @param minutoDoDia agora (0..1439), ou nulo se o relógio da TV não for confiável.
     * @param liberadoSeg quanto ainda falta da liberação fora do horário (0 = nenhuma).
     */
    fun situacao(p: Perfil, usadoSeg: Int, extraMin: Int, minutoDoDia: Int?, liberadoSeg: Int): Situacao {
        var restante: Int? = null
        p.limiteMin?.let { limite ->
            val r = (limite + extraMin) * 60 - usadoSeg
            if (r <= 0) return Situacao(Bloqueio.TEMPO, 0)
            restante = r
        }
        if (p.temHorario && minutoDoDia != null) {
            val inicio = p.inicioMin!!
            val fim = p.fimMin!!
            val ateFim = if (minutoDoDia in inicio until fim) (fim - minutoDoDia) * 60 else 0
            val r = maxOf(ateFim, liberadoSeg)
            if (r <= 0) return Situacao(if (minutoDoDia < inicio) Bloqueio.CEDO else Bloqueio.TARDE, 0)
            restante = restante?.let { minOf(it, r) } ?: r
        }
        return Situacao(Bloqueio.NENHUM, restante)
    }

    /** Acabou o tempo no meio do vídeo: deixa terminar se falta pouco (a tolerância do perfil). */
    fun deixaTerminar(p: Perfil, faltaDoVideoMs: Long): Boolean =
        faltaDoVideoMs in 0..p.toleranciaMin * 60_000L
}
