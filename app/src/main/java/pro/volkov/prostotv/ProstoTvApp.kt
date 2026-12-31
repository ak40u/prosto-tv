package pro.volkov.prostotv

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import pro.volkov.prostotv.data.EpgRepository
import pro.volkov.prostotv.data.PlaylistRepository
import pro.volkov.prostotv.data.Prefs

class ProstoTvApp : Application(), ImageLoaderFactory {

    lateinit var prefs: Prefs
        private set
    lateinit var playlistRepository: PlaylistRepository
        private set
    lateinit var epgRepository: EpgRepository
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        playlistRepository = PlaylistRepository(this, prefs)
        epgRepository = EpgRepository(this, prefs)
    }

    override fun newImageLoader(): ImageLoader {
        // Tight memory & disk caches so old 1GB RAM Android 7.1 TVs never OOM or stutter
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.10)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("logo_cache"))
                    .maxSizeBytes(12L * 1024L * 1024L)
                    .build()
            }
            .crossfade(false)
            .build()
    }
}
