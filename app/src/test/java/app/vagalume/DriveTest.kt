package app.vagalume

import app.vagalume.painel.GoogleDrive
import app.vagalume.painel.Link
import app.vagalume.painel.Links
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Vídeos da família guardados no Google Drive: a TV toca direto do Drive, sem YouTube. */
@RunWith(RobolectricTestRunner::class)
class DriveTest {
    private val id = "1AbCdEfGhIjKlMnOpQrStUvWxYz012345"

    @Test fun entendeOsLinksDoDrive() {
        assertEquals(Link.Drive(id), Links.entender("https://drive.google.com/file/d/$id/view?usp=sharing"))
        assertEquals(Link.Drive(id), Links.entender("drive.google.com/file/d/$id/view?usp=drive_link"))
        assertEquals(Link.Drive(id), Links.entender("https://drive.google.com/open?id=$id"))
        assertEquals(Link.Drive(id), Links.entender("https://drive.google.com/uc?export=download&id=$id"))
        assertEquals(Link.Drive(id), Links.entender("Filme da praia https://drive.google.com/file/d/$id/view"))
        assertTrue(Links.entender("https://drive.google.com/drive/folders/$id") is Link.Invalido)
        assertTrue(Links.entender("https://drive.google.com/file/d/curto/view") is Link.Invalido)
    }

    @Test fun enderecoDeDownloadPulaOAviso() {
        assertEquals("https://drive.usercontent.google.com/download?id=$id&export=download&confirm=t", GoogleDrive.endereco(id))
    }

    @Test fun formatoQueTocaNoStick() {
        assertTrue(GoogleDrive.tocaNaTv("Aniversário 2009.MP4", "video/mp4"))
        assertTrue(GoogleDrive.tocaNaTv("praia.mov", "application/octet-stream"))
        assertFalse(GoogleDrive.tocaNaTv("natal 1998.avi", "video/x-msvideo"))
        assertFalse(GoogleDrive.tocaNaTv("fita.wmv", null))
        assertTrue(GoogleDrive.tocaNaTv(null, "video/mp4"))
        assertFalse(GoogleDrive.tocaNaTv(null, "video/mpeg"))
    }

    @Test fun nomeDoArquivoNoCabecalho() {
        assertEquals("Natal 2010.mp4", GoogleDrive.nomeDoArquivo("attachment; filename=\"Natal 2010.mp4\""))
        assertEquals("Férias.mp4", GoogleDrive.nomeDoArquivo("attachment; filename=\"F?rias.mp4\"; filename*=UTF-8''F%C3%A9rias.mp4"))
    }
}
