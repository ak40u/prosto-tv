package pro.volkov.prostotv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import pro.volkov.prostotv.model.StreamSource
import java.net.HttpURLConnection
import java.net.URL

object StreamResolver {

    private const val DEFAULT_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/144.0.0.0 Safari/537.36"

    suspend fun resolve(source: StreamSource): StreamSource? = withContext(Dispatchers.IO) {
        when {
            source.url.startsWith("rutube://") -> resolveRutube(source)
            source.url.startsWith("json_hls://") -> resolveJsonHls(source)
            else -> source
        }
    }

    private fun resolveJsonHls(source: StreamSource): StreamSource? {
        val apiUrl = source.url.removePrefix("json_hls://").trim()
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", source.userAgent ?: DEFAULT_UA)
            source.referer?.let { setRequestProperty("Referer", it) }
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val arr = JSONObject(body).optJSONArray("hls") ?: return null
            for (i in 0 until arr.length()) {
                val u = arr.optString(i).trim()
                if (u.startsWith("http") &&
                    !u.contains("update_app") &&
                    !u.contains("internet-not-allowed")
                ) {
                    return source.copy(url = u)
                }
            }
            null
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun resolveRutube(source: StreamSource): StreamSource? {
        val videoId = source.url.removePrefix("rutube://").trim()
        val ref = source.referer ?: "https://rutube.ru"
        val apiUrl = "https://rutube.ru/api/play/options/$videoId/?format=json&no_404=true&referer=$ref"
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", source.userAgent ?: DEFAULT_UA)
            setRequestProperty("Referer", ref)
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)

            // 1. Check live_streams.hls[0].url
            val liveHls = json.optJSONObject("live_streams")
                ?.optJSONArray("hls")
                ?.optJSONObject(0)
                ?.optString("url")
                ?.takeIf { it.isNotBlank() }

            // 2. Fallback to video_balancer.m3u8
            val balancerM3u8 = json.optJSONObject("video_balancer")
                ?.optString("m3u8")
                ?.takeIf { it.isNotBlank() }

            val resolvedUrl = liveHls ?: balancerM3u8 ?: return null
            source.copy(url = resolvedUrl)
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }
}
