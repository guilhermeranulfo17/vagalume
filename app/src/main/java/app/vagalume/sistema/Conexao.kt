package app.vagalume.sistema

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Se a TV está com internet. Quando ela volta, [voltou] aumenta: imagens e vídeos que falharam tentam de novo sozinhos.
 * Nunca mostra mensagem técnica: as telas só trocam por imagens amigáveis.
 */
object Conexao {
    var online by mutableStateOf(true)
        private set
    var voltou by mutableIntStateOf(0)
        private set

    private var ligado = false

    fun ligar(context: Context) {
        if (ligado) return
        ligado = true
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
        val principal = Handler(Looper.getMainLooper())
        online = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ?: false
        runCatching {
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) { principal.post { mudar(true) } }
                override fun onLost(network: Network) { principal.post { mudar(false) } }
            })
        }
    }

    /** Também usado nos testes. */
    fun mudar(agora: Boolean) {
        if (agora && !online) voltou++
        online = agora
    }
}
