package app.vagalume.dados

import android.content.Context
import android.content.SharedPreferences

/** Onde cada perfil parou e os favoritos. Fica gravado no próprio aparelho. */
class Memoria(private val prefs: SharedPreferences) {

    data class Progresso(val posicaoMs: Long, val duracaoMs: Long, val atualizadoEm: Long) {
        val fracao: Float get() = if (duracaoMs <= 0) 0f else (posicaoMs.toFloat() / duracaoMs).coerceIn(0f, 1f)
        val terminou: Boolean get() = fracao >= FIM
    }

    fun progresso(perfil: String, video: String): Progresso? {
        val bruto = prefs.getString("p:$perfil:$video", null) ?: return null
        val partes = bruto.split('|')
        if (partes.size != 3) return null
        return Progresso(partes[0].toLongOrNull() ?: 0, partes[1].toLongOrNull() ?: 0, partes[2].toLongOrNull() ?: 0)
    }

    fun salvarProgresso(perfil: String, video: String, posicaoMs: Long, duracaoMs: Long, agora: Long = System.currentTimeMillis()) {
        if (duracaoMs <= 0) return
        prefs.edit().putString("p:$perfil:$video", "$posicaoMs|$duracaoMs|$agora").apply()
    }

    fun todosProgressos(perfil: String): Map<String, Progresso> =
        prefs.all.keys.filter { it.startsWith("p:$perfil:") }
            .mapNotNull { chave -> val id = chave.removePrefix("p:$perfil:"); progresso(perfil, id)?.let { id to it } }
            .toMap()

    fun favoritos(perfil: String): Set<String> = prefs.getStringSet("f:$perfil", emptySet()) ?: emptySet()

    fun alternarFavorito(perfil: String, chave: String) {
        val atual = favoritos(perfil).toMutableSet()
        if (!atual.add(chave)) atual.remove(chave)
        prefs.edit().putStringSet("f:$perfil", atual).apply()
    }

    companion object {
        /** A partir de 95% o vídeo conta como visto e a próxima vez começa do início. */
        const val FIM = 0.95f
        /** Abaixo de 2% não aparece em "Continuar assistindo". */
        const val INICIO = 0.02f

        fun abrir(context: Context) = Memoria(context.getSharedPreferences("memoria", Context.MODE_PRIVATE))
    }
}
