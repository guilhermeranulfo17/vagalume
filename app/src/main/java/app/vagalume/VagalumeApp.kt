package app.vagalume

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.request.crossfade
import app.vagalume.dados.Repositorio

class VagalumeApp : Application(), SingletonImageLoader.Factory {

    lateinit var repositorio: Repositorio
        private set

    override fun onCreate() {
        super.onCreate()
        repositorio = Repositorio.criar(this)
    }

    // O Stick tem pouca memória: limita o cache de imagens.
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.15).build() }
            .crossfade(180)
            .build()
}
