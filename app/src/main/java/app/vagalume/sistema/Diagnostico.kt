package app.vagalume.sistema

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.os.StatFs
import org.json.JSONObject
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Se o app quebrar: anota o erro num arquivo na TV e abre o app de novo sozinho
 * (a criança não fica presa numa tela de erro). O pai vê o erro no painel para mandar a quem conserta.
 * Nada sai da TV sozinho.
 */
object Diagnostico {
    private const val ARQUIVO = "ultimo-erro.txt"
    private const val INTERVALO_MIN_MS = 20_000L

    fun instalar(context: Context, versao: String) {
        val app = context.applicationContext
        val anterior = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { linha, erro ->
            runCatching { anotar(app, versao, linha.name, erro) }
            runCatching { reabrir(app) }
            anterior?.uncaughtException(linha, erro)
        }
    }

    fun anotar(context: Context, versao: String, linha: String, erro: Throwable) {
        val texto = StringWriter().also { erro.printStackTrace(PrintWriter(it)) }.toString().take(8_000)
        val agora = System.currentTimeMillis()
        File(context.filesDir, ARQUIVO).writeText("quando=$agora\nversao=$versao\nlinha=$linha\n\n$texto")
    }

    private fun reabrir(context: Context) {
        val prefs = context.getSharedPreferences("diagnostico", Context.MODE_PRIVATE)
        val agora = System.currentTimeMillis()
        // Quebrou de novo logo depois de reabrir: não insiste (evita ficar abrindo e fechando).
        if (agora - prefs.getLong("ultimaReabertura", 0) < INTERVALO_MIN_MS) return
        prefs.edit().putLong("ultimaReabertura", agora).commit()
        val abrir = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        val pi = PendingIntent.getActivity(context, 7, abrir, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_CANCEL_CURRENT)
        context.getSystemService(AlarmManager::class.java)?.set(AlarmManager.RTC, agora + 800, pi)
    }

    /** Para o painel: aparelho, memória, espaço e o último erro (se houver). */
    fun resumo(context: Context, versao: String): JSONObject {
        val am = context.getSystemService(ActivityManager::class.java)
        val mem = ActivityManager.MemoryInfo().also { am?.getMemoryInfo(it) }
        val disco = runCatching { StatFs(context.filesDir.path).availableBytes }.getOrDefault(0L)
        val erro = File(context.filesDir, ARQUIVO).takeIf { it.exists() }?.readText()
        return JSONObject()
            .put("versao", versao)
            .put("aparelho", "${Build.MANUFACTURER} ${Build.MODEL}")
            .put("android", Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")")
            .put("memoriaLivreMb", mem.availMem / 1_048_576)
            .put("memoriaTotalMb", mem.totalMem / 1_048_576)
            .put("espacoLivreMb", disco / 1_048_576)
            .put("internet", Conexao.online)
            .put("ultimoErro", erro ?: JSONObject.NULL)
    }

    fun apagarErro(context: Context) { File(context.filesDir, ARQUIVO).delete() }
}
