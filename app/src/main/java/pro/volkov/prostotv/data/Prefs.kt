package pro.volkov.prostotv.data

import android.content.Context
import android.content.SharedPreferences

class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("prosto_tv_prefs", Context.MODE_PRIVATE)

    var favoritesInitialized: Boolean
        get() = sp.getBoolean("favorites_init", false)
        set(value) = sp.edit().putBoolean("favorites_init", value).apply()

    var favoriteIds: Set<String>
        get() = sp.getStringSet("favorite_ids", emptySet()) ?: emptySet()
        set(value) = sp.edit().putStringSet("favorite_ids", value).apply()

    var lastChannelId: String?
        get() = sp.getString("last_channel_id", null)
        set(value) = sp.edit().putString("last_channel_id", value).apply()

    var autoPlayLastChannel: Boolean
        get() = sp.getBoolean("auto_play_last", false)
        set(value) = sp.edit().putBoolean("auto_play_last", value).apply()

    var useExternalVlc: Boolean
        get() = sp.getBoolean("use_external_vlc", false)
        set(value) = sp.edit().putBoolean("use_external_vlc", value).apply()

    var customM3uUrl: String
        get() = sp.getString("custom_m3u_url", "") ?: ""
        set(value) = sp.edit().putString("custom_m3u_url", value.trim()).apply()

    var customEpgUrl: String
        get() = sp.getString("custom_epg_url", DEFAULT_EPG_URL) ?: DEFAULT_EPG_URL
        set(value) = sp.edit().putString("custom_epg_url", value.trim().ifEmpty { DEFAULT_EPG_URL }).apply()

    var lastEpgFetchMs: Long
        get() = sp.getLong("last_epg_fetch_ms", 0L)
        set(value) = sp.edit().putLong("last_epg_fetch_ms", value).apply()

    var lastPlaylistFetchMs: Long
        get() = sp.getLong("last_playlist_fetch_ms", 0L)
        set(value) = sp.edit().putLong("last_playlist_fetch_ms", value).apply()

    fun getPreferredSourceIndex(channelId: String): Int =
        sp.getInt("src_idx_$channelId", 0)

    fun setPreferredSourceIndex(channelId: String, index: Int) {
        sp.edit().putInt("src_idx_$channelId", index).apply()
    }

    fun toggleFavorite(channelId: String): Boolean {
        val current = favoriteIds.toMutableSet()
        val added = if (current.contains(channelId)) {
            current.remove(channelId)
            false
        } else {
            current.add(channelId)
            true
        }
        favoriteIds = current
        return added
    }

    companion object {
        const val DEFAULT_EPG_URL = "https://iptvx.one/epg/epg.xml.gz"
        const val IPTV_ORG_RU_URL = "https://iptv-org.github.io/iptv/countries/ru.m3u"
    }
}
