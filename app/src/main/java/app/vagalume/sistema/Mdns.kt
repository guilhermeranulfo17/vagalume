package app.vagalume.sistema

import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import kotlin.concurrent.thread

/**
 * Responde "vagalume.local" na rede de casa (mDNS, o mesmo jeito que impressoras se anunciam).
 * Assim o celular abre http://vagalume.local:8765 mesmo se o roteador trocar o número da TV.
 * Só responde perguntas por esse nome; não anuncia mais nada.
 */
class Mdns(private val nome: String = NOME, private val ip: () -> String?) {

    @Volatile private var ligado = false
    private var socket: MulticastSocket? = null

    fun ligar() {
        if (ligado) return
        ligado = true
        thread(name = "vagalume-mdns", isDaemon = true) {
            while (ligado) {
                runCatching { ouvir() }
                if (ligado) Thread.sleep(10_000) // Wi-Fi caiu ou mudou: tenta de novo
            }
        }
    }

    fun desligar() { ligado = false; runCatching { socket?.close() } }

    private fun ouvir() {
        val grupo = InetAddress.getByName(GRUPO)
        val s = MulticastSocket(null).apply {
            reuseAddress = true
            bind(InetSocketAddress(PORTA))
            timeToLive = 255
            @Suppress("DEPRECATION") joinGroup(grupo)
        }
        socket = s
        s.use {
            anunciar(s, grupo)
            val buf = ByteArray(1500)
            while (ligado) {
                val p = DatagramPacket(buf, buf.size)
                s.receive(p)
                val meuIp = ip()?.let { InetAddress.getByName(it).address } ?: continue
                val legado = p.port != PORTA // pergunta "comum" (não mDNS): responde direto para quem perguntou
                val resposta = responder(p.data, p.length, nome, meuIp, legado) ?: continue
                val destino = if (legado) p.socketAddress else InetSocketAddress(grupo, PORTA)
                s.send(DatagramPacket(resposta, resposta.size, destino))
            }
        }
    }

    private fun anunciar(s: MulticastSocket, grupo: InetAddress) {
        val meuIp = ip()?.let { InetAddress.getByName(it).address } ?: return
        val r = resposta(0, nome, meuIp, null)
        repeat(2) { s.send(DatagramPacket(r, r.size, InetSocketAddress(grupo, PORTA))); Thread.sleep(1_000) }
    }

    companion object {
        const val NOME = "vagalume.local"
        const val GRUPO = "224.0.0.251"
        const val PORTA = 5353
        private const val TIPO_A = 1
        private const val TIPO_QUALQUER = 255

        /** Resposta para uma pergunta mDNS, ou null se não perguntaram pelo nosso nome. */
        fun responder(dados: ByteArray, tamanho: Int, nome: String, ip: ByteArray, legado: Boolean): ByteArray? {
            if (tamanho < 12) return null
            val flags = u16(dados, 2)
            if (flags and 0x8000 != 0) return null // é resposta, não pergunta
            val perguntas = u16(dados, 4)
            var i = 12
            repeat(perguntas) {
                val (lido, prox) = lerNome(dados, tamanho, i) ?: return null
                if (prox + 4 > tamanho) return null
                val tipo = u16(dados, prox)
                i = prox + 4
                if (lido.equals(nome, ignoreCase = true) && (tipo == TIPO_A || tipo == TIPO_QUALQUER)) {
                    return resposta(if (legado) u16(dados, 0) else 0, nome, ip, if (legado) nome else null)
                }
            }
            return null
        }

        private fun resposta(id: Int, nome: String, ip: ByteArray, pergunta: String?): ByteArray {
            val o = ByteArrayOutputStream()
            fun u16(v: Int) { o.write(v shr 8 and 0xFF); o.write(v and 0xFF) }
            fun nomeDns(n: String) { n.split('.').forEach { l -> val b = l.toByteArray(); o.write(b.size); o.write(b) }; o.write(0) }
            u16(id); u16(0x8400); u16(if (pergunta != null) 1 else 0); u16(1); u16(0); u16(0)
            if (pergunta != null) { nomeDns(pergunta); u16(TIPO_A); u16(1) }
            nomeDns(nome); u16(TIPO_A)
            u16(if (pergunta != null) 1 else 0x8001) // IN (+ "troque o que guardou" no mDNS)
            u16(0); u16(120) // vale 2 minutos
            u16(4); o.write(ip, 0, 4)
            return o.toByteArray()
        }

        private fun u16(b: ByteArray, i: Int) = (b[i].toInt() and 0xFF shl 8) or (b[i + 1].toInt() and 0xFF)

        /** Lê um nome DNS (com atalhos de compressão). Devolve o nome e onde a leitura continua. */
        private fun lerNome(b: ByteArray, tamanho: Int, inicio: Int): Pair<String, Int>? {
            val partes = mutableListOf<String>()
            var i = inicio
            var continua = -1
            var saltos = 0
            while (true) {
                if (i >= tamanho) return null
                val len = b[i].toInt() and 0xFF
                when {
                    len == 0 -> { i++; break }
                    len and 0xC0 == 0xC0 -> {
                        if (i + 1 >= tamanho || ++saltos > 10) return null
                        if (continua < 0) continua = i + 2
                        i = (len and 0x3F shl 8) or (b[i + 1].toInt() and 0xFF)
                    }
                    else -> {
                        if (i + 1 + len > tamanho) return null
                        partes += String(b, i + 1, len, Charsets.UTF_8)
                        i += 1 + len
                    }
                }
            }
            return partes.joinToString(".") to (if (continua >= 0) continua else i)
        }
    }
}
