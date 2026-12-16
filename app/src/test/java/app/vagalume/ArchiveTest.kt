package app.vagalume

import app.vagalume.painel.InternetArchive
import app.vagalume.painel.Link
import app.vagalume.painel.Links
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Links do Internet Archive (archive.org): a TV acha os vídeos .mp4 da página. */
@RunWith(RobolectricTestRunner::class)
class ArchiveTest {
    @Test fun entendeOsLinks() {
        assertEquals(Link.InternetArchive("popeye_taxi-turvey"), Links.entender("https://archive.org/details/popeye_taxi-turvey"))
        assertEquals(Link.InternetArchive("Cartoons1", "ep 2.mp4"), Links.entender("archive.org/details/Cartoons1/ep%202.mp4"))
        assertEquals(Link.InternetArchive("abc"), Links.entender("https://archive.org/embed/abc"))
        // Link direto de download continua sendo arquivo.
        assertEquals(Link.Arquivo("https://archive.org/download/abc/filme.mp4"), Links.entender("https://archive.org/download/abc/filme.mp4"))
    }

    private val meta = JSONObject("""
        {"metadata":{"title":["Desenhos Clássicos"],"licenseurl":"http://creativecommons.org/publicdomain/mark/1.0/"},
         "files":[
          {"name":"ep1.avi","source":"original","format":"AVI"},
          {"name":"ep1.mp4","source":"derivative","format":"h.264","original":"ep1.avi","length":"420.5","title":"O Gato e o Rato"},
          {"name":"ep1_512kb.mp4","source":"derivative","format":"512Kb MPEG4","original":"ep1.avi","length":"420.5"},
          {"name":"ep 2.mp4","source":"original","format":"MPEG4","length":"00:07:30"},
          {"name":"capa.jpg","source":"original","format":"JPEG"}
         ]}""")

    @Test fun escolheUmMp4PorVideo() {
        val p = InternetArchive.ler("Cartoons1", meta)!!
        assertEquals("Desenhos Clássicos", p.titulo)
        assertEquals(2, p.arquivos.size)
        assertEquals("https://archive.org/download/Cartoons1/ep%202.mp4", p.arquivos[0].url)
        assertEquals(450, p.arquivos[0].duracaoSeg)
        assertEquals("ep1.mp4", p.arquivos[1].nome) // h.264 ganha do 512kb
        assertEquals("O Gato e o Rato", p.arquivos[1].titulo)
        assertTrue(InternetArchive.licencaLivre("http://creativecommons.org/publicdomain/mark/1.0/"))
        assertFalse(InternetArchive.licencaLivre(""))
    }
}
