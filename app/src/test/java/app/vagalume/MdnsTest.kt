package app.vagalume

import app.vagalume.sistema.Mdns
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream

/** O celular pergunta "quem é vagalume.local?" e a TV responde com o número dela. */
class MdnsTest {
    private val ip = byteArrayOf(192.toByte(), 168.toByte(), 24, 6)

    private fun pergunta(nome: String, tipo: Int = 1, id: Int = 0, qu: Boolean = false): ByteArray {
        val o = ByteArrayOutputStream()
        fun u16(v: Int) { o.write(v shr 8 and 0xFF); o.write(v and 0xFF) }
        u16(id); u16(0); u16(1); u16(0); u16(0); u16(0)
        nome.split('.').forEach { val b = it.toByteArray(); o.write(b.size); o.write(b) }; o.write(0)
        u16(tipo); u16(if (qu) 0x8001 else 1)
        return o.toByteArray()
    }

    @Test fun respondeONome() {
        val q = pergunta("Vagalume.local", qu = true)
        val r = Mdns.responder(q, q.size, Mdns.NOME, ip, legado = false)
        assertNotNull(r)
        assertArrayEquals(ip, r!!.copyOfRange(r.size - 4, r.size))
        assertEquals(0x84, r[2].toInt() and 0xFF) // é resposta
    }

    @Test fun naoRespondeOutroNome() {
        val q = pergunta("impressora.local")
        assertNull(Mdns.responder(q, q.size, Mdns.NOME, ip, legado = false))
        val aaaa = pergunta("vagalume.local", tipo = 28)
        assertNull(Mdns.responder(aaaa, aaaa.size, Mdns.NOME, ip, legado = false))
        assertNull(Mdns.responder(byteArrayOf(1, 2, 3), 3, Mdns.NOME, ip, legado = false))
    }

    @Test fun perguntaComumRecebeOMesmoNumeroDePedido() {
        val q = pergunta("vagalume.local", id = 0x1234)
        val r = Mdns.responder(q, q.size, Mdns.NOME, ip, legado = true)!!
        assertEquals(0x12, r[0].toInt() and 0xFF); assertEquals(0x34, r[1].toInt() and 0xFF)
        assertArrayEquals(ip, r.copyOfRange(r.size - 4, r.size))
    }
}
