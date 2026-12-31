package pro.volkov.prostotv.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import pro.volkov.prostotv.model.Channel
import pro.volkov.prostotv.model.ChannelCategory
import pro.volkov.prostotv.model.StreamSource
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class PlaylistRepository(
    private val context: Context,
    private val prefs: Prefs
) {
    private val _channels = MutableStateFlow<List<Channel>>(ChannelCatalog.builtInChannels)
    val channels: StateFlow<List<Channel>> = _channels.asStateFlow()

    private val iptvOrgCacheFile = File(context.cacheDir, "iptv_org_ru.m3u")
    private val customM3uCacheFile = File(context.cacheDir, "custom_playlist.m3u")

    init {
        if (!prefs.favoritesInitialized) {
            prefs.favoriteIds = ChannelCatalog.builtInChannels
                .filter { it.isDefaultFavorite }
                .map { it.id }
                .toSet()
            prefs.favoritesInitialized = true
        }
        rebuildFromCache()
    }

    fun getChannelsForCategory(category: ChannelCategory): List<Channel> {
        val all = _channels.value
        return when (category) {
            ChannelCategory.ALL -> all
            ChannelCategory.FAVORITES -> {
                val favs = prefs.favoriteIds
                all.filter { favs.contains(it.id) }
            }
            else -> all.filter { category in it.categories }
        }
    }

    fun findById(id: String?): Channel? =
        if (id == null) null else _channels.value.firstOrNull { it.id == id }

    fun findByNumber(number: Int): Channel? =
        _channels.value.firstOrNull { it.number == number }

    private fun rebuildFromCache() {
        val iptvEntries = if (iptvOrgCacheFile.exists()) {
            runCatching { M3uParser.parse(iptvOrgCacheFile.readText()) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val customEntries = if (customM3uCacheFile.exists() && prefs.customM3uUrl.isNotBlank()) {
            runCatching { M3uParser.parse(customM3uCacheFile.readText()) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        _channels.value = mergeChannels(ChannelCatalog.builtInChannels, iptvEntries, customEntries)
    }

    suspend fun refreshIfNeeded(force: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val sixHoursMs = 6L * 60L * 60L * 1000L
        if (!force && now - prefs.lastPlaylistFetchMs < sixHoursMs && iptvOrgCacheFile.exists()) {
            return@withContext false
        }

        var updated = false
        downloadText(Prefs.IPTV_ORG_RU_URL)?.let { text ->
            if (text.contains("#EXTINF")) {
                iptvOrgCacheFile.writeText(text)
                updated = true
            }
        }

        val customUrl = prefs.customM3uUrl
        if (customUrl.isNotBlank()) {
            downloadText(customUrl)?.let { text ->
                if (text.contains("#EXTINF")) {
                    customM3uCacheFile.writeText(text)
                    updated = true
                }
            }
        } else if (customM3uCacheFile.exists()) {
            customM3uCacheFile.delete()
            updated = true
        }

        if (updated) {
            prefs.lastPlaylistFetchMs = now
            rebuildFromCache()
        }
        updated
    }

    private fun downloadText(urlStr: String): String? {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 15000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            try {
                if (conn.responseCode in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else null
            } finally {
                conn.disconnect()
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        fun mergeChannels(
            base: List<Channel>,
            iptvEntries: List<M3uEntry>,
            customEntries: List<M3uEntry>
        ): List<Channel> {
            val byTvgId = iptvEntries
                .filter { !it.tvgId.isNullOrBlank() }
                .groupBy { it.tvgId!!.lowercase() }

            val mergedBase = base.map { ch ->
                val extraSources = mutableListOf<StreamSource>()
                for (orgId in ch.iptvOrgIds) {
                    byTvgId[orgId.lowercase()]?.forEach { entry ->
                        if (ch.sources.none { it.url == entry.source.url } &&
                            extraSources.none { it.url == entry.source.url }
                        ) {
                            extraSources.add(entry.source.copy(label = "Авто-обновление"))
                        }
                    }
                }
                if (extraSources.isEmpty()) ch else ch.copy(sources = ch.sources + extraSources)
            }

            if (customEntries.isEmpty()) return mergedBase

            var nextNum = (mergedBase.maxOfOrNull { it.number } ?: 0) + 1
            val palette = intArrayOf(
                0xFF1E88E5.toInt(), 0xFF43A047.toInt(), 0xFF8E24AA.toInt(),
                0xFFF4511E.toInt(), 0xFF00897B.toInt(), 0xFF3949AB.toInt()
            )
            val customChannels = customEntries.mapIndexed { idx, entry ->
                val badge = entry.name.take(4).uppercase()
                val cats = mutableSetOf<ChannelCategory>()
                val g = (entry.groupTitle ?: "").lowercase()
                if (g.contains("музык") || g.contains("music")) cats.add(ChannelCategory.MUSIC)
                if (g.contains("кино") || g.contains("развлеч") || g.contains("movie") || g.contains("entertain")) {
                    cats.add(ChannelCategory.ENTERTAINMENT)
                }
                Channel(
                    number = nextNum++,
                    id = "custom_$idx",
                    name = entry.name,
                    shortBadge = badge,
                    badgeColor = palette[idx % palette.size],
                    logoUrl = entry.logoUrl,
                    categories = cats,
                    epgId = entry.tvgId,
                    sources = listOf(entry.source.copy(label = "Свой M3U"))
                )
            }
            return mergedBase + customChannels
        }
    }
}
