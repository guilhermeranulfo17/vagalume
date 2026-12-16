package app.vagalume.sistema

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.vagalume.MainActivity

/**
 * Depois de instalar uma versão nova, o sistema fecha o app (e o painel sai do ar).
 * Aqui o Vagalume abre de novo sozinho, e o painel no celular volta a funcionar.
 */
class AoAtualizar : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        runCatching {
            context.startActivity(Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
