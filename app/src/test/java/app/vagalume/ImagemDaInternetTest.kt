package app.vagalume

import androidx.test.core.app.ApplicationProvider
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Capas do YouTube vêm da internet: o carregador de imagens do app tem que conseguir abrir. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ImagemDaInternetTest {
    @Test fun capaDoYoutubeAbre() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<VagalumeApp>()
        val carregador = app.newImageLoader(app)
        val r = carregador.execute(ImageRequest.Builder(app).data("https://i.ytimg.com/vi/WhWc3b3KhnY/hqdefault.jpg").build())
        assertTrue("falhou: " + (r as? ErrorResult)?.throwable, r is SuccessResult)
    }
}
