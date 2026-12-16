package app.vagalume.sistema

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import app.vagalume.R

/**
 * Mantém o painel dos pais respondendo no celular mesmo com o Vagalume fora da tela
 * (criança voltou para o menu da Fire TV, TV no descanso de tela). Liga sozinho quando a TV liga.
 * Também responde pelo nome vagalume.local (o número da TV pode mudar; o nome não).
 */
class ServicoPainel : Service() {

    private var acordado: PowerManager.WakeLock? = null
    private var wifi: WifiManager.WifiLock? = null
    private var multicast: WifiManager.MulticastLock? = null
    private var mdns: Mdns? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CANAL, "Painel dos pais", NotificationManager.IMPORTANCE_MIN))
        val aviso = Notification.Builder(this, CANAL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Vagalume")
            .setContentText("Painel dos pais ligado no Wi-Fi de casa")
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(ID, aviso, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(ID, aviso)

        // Sem isso, a Fire TV adormece o processador e o Wi-Fi no descanso e o celular não acha a TV.
        acordado = runCatching {
            getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "vagalume:painel").apply { setReferenceCounted(false); acquire() }
        }.getOrNull()
        val wm = applicationContext.getSystemService(WifiManager::class.java)
        wifi = runCatching {
            @Suppress("DEPRECATION") wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "vagalume:painel").apply { setReferenceCounted(false); acquire() }
        }.getOrNull()
        multicast = runCatching { wm.createMulticastLock("vagalume:nome").apply { setReferenceCounted(false); acquire() } }.getOrNull()
        mdns = Mdns { Rede.enderecoLocal(this) }.also { it.ligar() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        mdns?.desligar()
        runCatching { multicast?.release() }
        runCatching { wifi?.release() }
        runCatching { acordado?.release() }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CANAL = "painel"
        private const val ID = 8765

        fun ligar(context: Context) {
            runCatching { context.startForegroundService(Intent(context, ServicoPainel::class.java)) }
        }
    }
}

/** A TV ligou: liga o painel sem precisar abrir o app. */
class AoLigarTv : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) ServicoPainel.ligar(context)
    }
}
