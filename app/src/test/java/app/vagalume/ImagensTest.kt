package app.vagalume

import app.vagalume.ui.Imagens
import org.junit.Assert.assertEquals
import org.junit.Test

class ImagensTest {
    @Test fun areaGrandeTentaAltaDoYoutube() {
        val hq = "https://i.ytimg.com/vi/abcdefghijk/hqdefault.jpg"
        assertEquals(
            listOf("https://i.ytimg.com/vi/abcdefghijk/maxresdefault.jpg", "https://i.ytimg.com/vi/abcdefghijk/sddefault.jpg", hq),
            Imagens.opcoes(hq, grande = true),
        )
        // Capa pequena e imagem de outro lugar ficam como estão.
        assertEquals(listOf(hq), Imagens.opcoes(hq, grande = false))
        assertEquals(listOf("imagem:x.jpg"), Imagens.opcoes("imagem:x.jpg", grande = true))
    }

    @Test fun lembraQueAAltaNaoExiste() {
        val hq = "https://i.ytimg.com/vi/zzzzzzzzzzz/hqdefault.jpg"
        Imagens.naoExiste("https://i.ytimg.com/vi/zzzzzzzzzzz/maxresdefault.jpg")
        assertEquals(listOf("https://i.ytimg.com/vi/zzzzzzzzzzz/sddefault.jpg", hq), Imagens.opcoes(hq, grande = true))
    }
}
