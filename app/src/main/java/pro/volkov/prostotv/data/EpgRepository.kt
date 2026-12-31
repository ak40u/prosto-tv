package pro.volkov.prostotv.data

import android.content.Context
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import pro.volkov.prostotv.model.EpgProgram
import pro.volkov.prostotv.model.NowNextEpg
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.zip.GZIPInputStream

class EpgRepository(
    private val context: Context,
    private val prefs: Prefs
) {
    private val cacheFile = File(context.cacheDir, "epg_cache_v1.json")

    private val _programsByChannel = MutableStateFlow<Map<String, List<EpgProgram>>>(emptyMap())
    val programsByChannel: StateFlow<Map<String, List<EpgProgram>>> = _programsByChannel.asStateFlow()

    init {
        loadFromCache()
    }

    fun getNowNext(epgId: String?, nowMs: Long = System.currentTimeMillis()): NowNextEpg {
        if (epgId.isNullOrBlank()) return NowNextEpg(null, null)
        val list = _programsByChannel.value[epgId] ?: return NowNextEpg(null, null)
        var current: EpgProgram? = null
        var next: EpgProgram? = null
        for (p in list) {
            if (p.startMs <= nowMs && nowMs < p.endMs) {
                current = p
            } else if (p.startMs >= nowMs) {
                next = p
                break
            }
        }
        return NowNextEpg(current, next)
    }

    private fun loadFromCache() {
        if (!cacheFile.exists()) return
        runCatching {
            val root = JSONObject(cacheFile.readText())
            val map = HashMap<String, List<EpgProgram>>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val cid = keys.next()
                val arr = root.getJSONArray(cid)
                val list = ArrayList<EpgProgram>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        EpgProgram(
                            channelId = cid,
                            title = o.getString("t"),
                            startMs = o.getLong("s"),
                            endMs = o.getLong("e")
                        )
                    )
                }
                map[cid] = list
            }
            _programsByChannel.value = map
        }
    }

    private fun saveToCache(map: Map<String, List<EpgProgram>>) {
        runCatching {
            val root = JSONObject()
            for ((cid, list) in map) {
                val arr = JSONArray()
                for (p in list) {
                    val o = JSONObject()
                    o.put("t", p.title)
                    o.put("s", p.startMs)
                    o.put("e", p.endMs)
                    arr.put(o)
                }
                root.put(cid, arr)
            }
            cacheFile.writeText(root.toString())
        }
    }

    suspend fun refreshIfNeeded(
        wantedEpgIds: Set<String>,
        force: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val sixHoursMs = 6L * 60L * 60L * 1000L
        if (!force && now - prefs.lastEpgFetchMs < sixHoursMs && _programsByChannel.value.isNotEmpty()) {
            return@withContext false
        }
        if (wantedEpgIds.isEmpty()) return@withContext false

        val urlStr = prefs.customEpgUrl
        return@withContext try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12000
                readTimeout = 30000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            try {
                if (conn.responseCode !in 200..299) return@withContext false
                val rawStream = BufferedInputStream(conn.inputStream, 32 * 1024)
                val stream: InputStream = if (urlStr.endsWith(".gz", ignoreCase = true) ||
                    conn.contentEncoding?.contains("gzip", ignoreCase = true) == true
                ) {
                    GZIPInputStream(rawStream, 32 * 1024)
                } else {
                    rawStream
                }
                val parsed = stream.use {
                    parseXmlTv(
                        input = it,
                        wantedIds = wantedEpgIds,
                        minEndMs = now - 2L * 3600L * 1000L,
                        maxStartMs = now + 24L * 3600L * 1000L
                    )
                }
                if (parsed.isNotEmpty()) {
                    _programsByChannel.value = parsed
                    saveToCache(parsed)
                    prefs.lastEpgFetchMs = now
                    true
                } else {
                    false
                }
            } finally {
                conn.disconnect()
            }
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        fun parseXmlTv(
            input: InputStream,
            wantedIds: Set<String>,
            minEndMs: Long,
            maxStartMs: Long
        ): Map<String, List<EpgProgram>> {
            val result = HashMap<String, MutableList<EpgProgram>>()
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(input, "UTF-8")

            var eventType = parser.eventType
            var currentChannel: String? = null
            var currentStart = 0L
            var currentEnd = 0L
            var currentTitle: String? = null
            var inWantedProgramme = false

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name
                        if (tag == "programme") {
                            val cid = parser.getAttributeValue(null, "channel")
                            if (cid != null && cid in wantedIds) {
                                val start = parseXmlTvTime(parser.getAttributeValue(null, "start"))
                                val stop = parseXmlTvTime(parser.getAttributeValue(null, "stop"))
                                if (start > 0L && stop > minEndMs && start < maxStartMs) {
                                    inWantedProgramme = true
                                    currentChannel = cid
                                    currentStart = start
                                    currentEnd = stop
                                    currentTitle = null
                                }
                            }
                        } else if (inWantedProgramme && tag == "title" && currentTitle == null) {
                            currentTitle = parser.nextText().trim()
                        }
                    }

                    XmlPullParser.END_TAG -> {
                        if (parser.name == "programme" && inWantedProgramme) {
                            val cid = currentChannel
                            val title = currentTitle
                            if (cid != null && !title.isNullOrBlank()) {
                                result.getOrPut(cid) { ArrayList() }.add(
                                    EpgProgram(cid, title, currentStart, currentEnd)
                                )
                            }
                            inWantedProgramme = false
                            currentChannel = null
                            currentTitle = null
                        }
                    }
                }
                eventType = parser.next()
            }

            result.values.forEach { list -> list.sortBy { it.startMs } }
            return result
        }

        fun parseXmlTvTime(raw: String?): Long {
            if (raw.isNullOrBlank()) return 0L
            val trimmed = raw.trim()
            val fmt = if (trimmed.contains(" ") || trimmed.contains("+") || trimmed.contains("-")) {
                SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US)
            } else {
                SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
            }
            return try {
                fmt.parse(trimmed)?.time ?: 0L
            } catch (_: Exception) {
                0L
            }
        }
    }
}
