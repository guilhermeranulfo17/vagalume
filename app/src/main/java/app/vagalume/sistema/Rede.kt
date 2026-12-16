package app.vagalume.sistema

import android.content.Context
import android.net.ConnectivityManager
import java.net.Inet4Address
import java.net.NetworkInterface

object Rede {
    /** O número da TV na rede de casa (ex.: 192.168.0.12), ou null se não estiver no Wi-Fi. */
    fun enderecoLocal(context: Context): String? {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val doAndroid = runCatching {
            cm?.getLinkProperties(cm.activeNetwork)?.linkAddresses
                ?.map { it.address }
                ?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress && it.isSiteLocalAddress }
                ?.hostAddress
        }.getOrNull()
        if (doAndroid != null) return doAndroid
        return runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }
                ?.hostAddress
        }.getOrNull()
    }
}
