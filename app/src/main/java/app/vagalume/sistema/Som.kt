package app.vagalume.sistema

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Sons curtinhos feitos na hora (sem arquivo de áudio): nada copiado de ninguém. */
object Som {
    private const val TAXA = 22_050

    /** "Pode voltar!": três notas subindo e um acorde (dó, mi, sol). */
    fun sino() = tocar(listOf(1046.5 to 0.16, 1318.5 to 0.16, 1568.0 to 0.16), listOf(1046.5, 1318.5, 1568.0, 2093.0) to 0.7)

    private fun tocar(notas: List<Pair<Double, Double>>, acorde: Pair<List<Double>, Double>) {
        if (Build.FINGERPRINT == "robolectric") return
        thread(name = "som", isDaemon = true) {
            runCatching {
                val amostras = mutableListOf<Short>()
                for ((f, s) in notas) onda(listOf(f), s, amostras)
                onda(acorde.first, acorde.second, amostras)
                val dados = amostras.toShortArray()
                val trilha = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setSampleRate(TAXA).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(dados.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                trilha.write(dados, 0, dados.size)
                trilha.play()
                Thread.sleep(dados.size * 1000L / TAXA + 200)
                trilha.release()
            }
        }
    }

    /** Senoide com subida rápida e descida suave (som de sininho, sem estalo). */
    private fun onda(freqs: List<Double>, seg: Double, saida: MutableList<Short>) {
        val n = (seg * TAXA).toInt()
        for (i in 0 until n) {
            val t = i.toDouble() / TAXA
            val envelope = minOf(1.0, t / 0.008) * exp(-t * 5.0)
            val v = freqs.sumOf { sin(2 * PI * it * t) } / freqs.size
            saida += (v * envelope * 0.35 * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
