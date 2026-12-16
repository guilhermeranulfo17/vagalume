package app.vagalume.dados

import java.io.File
import java.security.SecureRandom
import java.util.concurrent.CopyOnWriteArrayList

/**
 * O catálogo da casa, guardado num arquivo no próprio aparelho.
 * Toda mudança grava o arquivo inteiro de forma segura (grava ao lado e troca),
 * para nunca deixar um arquivo pela metade se a TV desligar no meio.
 */
class Loja(private val arquivo: File, semente: () -> Catalogo) {

    private val trava = Any()
    private val ouvintes = CopyOnWriteArrayList<() -> Unit>()

    @Volatile
    var catalogo: Catalogo = carregar(semente)
        private set

    private fun carregar(semente: () -> Catalogo): Catalogo {
        val reserva = File(arquivo.path + ".anterior")
        for (f in listOf(arquivo, reserva)) {
            if (!f.exists()) continue
            runCatching { return Formato.ler(f.readText()) }
        }
        return semente().also { gravar(it) }
    }

    /** Aplica uma mudança, grava e avisa quem está olhando (a TV). */
    fun mudar(mudanca: (Catalogo) -> Catalogo): Catalogo {
        val novo = synchronized(trava) {
            val n = mudanca(catalogo)
            if (n == catalogo) return n
            gravar(n)
            catalogo = n
            n
        }
        ouvintes.forEach { runCatching { it() } }
        return novo
    }

    fun substituir(novo: Catalogo) = mudar { novo }

    fun aoMudar(ouvinte: () -> Unit) { ouvintes += ouvinte }

    private fun gravar(c: Catalogo) {
        arquivo.parentFile?.mkdirs()
        val tmp = File(arquivo.path + ".novo")
        tmp.writeText(Formato.paraJson(c).toString())
        if (arquivo.exists()) arquivo.copyTo(File(arquivo.path + ".anterior"), overwrite = true)
        if (!tmp.renameTo(arquivo)) { arquivo.delete(); tmp.renameTo(arquivo) }
    }

    companion object {
        private val aleatorio = SecureRandom()
        private const val LETRAS = "abcdefghijkmnpqrstuvwxyz23456789"

        /** Identificador curto e aleatório (ex.: "v7k2m9qa"). */
        fun novoId(prefixo: String): String =
            prefixo + (1..8).map { LETRAS[aleatorio.nextInt(LETRAS.length)] }.joinToString("")
    }
}
