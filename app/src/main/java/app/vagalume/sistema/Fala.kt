package app.vagalume.sistema

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Quem fala o nome das capas. Nos testes entra um falso. */
interface Falador {
    fun falar(texto: String)
    fun parar()
}

/**
 * Voz do próprio aparelho, em português do Brasil. Se o Fire Stick não tiver voz em português,
 * fica em silêncio (nada de nome lido com sotaque errado). Nada sai da TV.
 */
class Fala(context: Context) : Falador {
    @Volatile private var pronto = false
    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            val r = runCatching { tts.setLanguage(Locale("pt", "BR")) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            pronto = r >= TextToSpeech.LANG_AVAILABLE
            if (pronto) runCatching { tts.setSpeechRate(0.95f) }
        }
    }

    override fun falar(texto: String) {
        val limpo = texto.trim()
        if (!pronto || limpo.isEmpty()) return
        runCatching { tts.speak(limpo, TextToSpeech.QUEUE_FLUSH, null, "capa") }
    }

    override fun parar() { runCatching { tts.stop() } }
}
