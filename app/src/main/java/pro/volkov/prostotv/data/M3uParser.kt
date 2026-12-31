package pro.volkov.prostotv.data

import pro.volkov.prostotv.model.StreamSource

data class M3uEntry(
    val name: String,
    val tvgId: String?,
    val logoUrl: String?,
    val groupTitle: String?,
    val source: StreamSource
)

object M3uParser {

    private val ATTR_REGEX = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")

    fun parse(text: String): List<M3uEntry> {
        val entries = mutableListOf<M3uEntry>()
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()

        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                val attrs = mutableMapOf<String, String>()
                ATTR_REGEX.findAll(line).forEach { m ->
                    attrs[m.groupValues[1].lowercase()] = m.groupValues[2]
                }
                val commaIdx = line.lastIndexOf(',')
                val name = if (commaIdx >= 0 && commaIdx + 1 < line.length) {
                    line.substring(commaIdx + 1).trim()
                } else {
                    "Канал"
                }

                var referer = attrs["http-referrer"]?.takeIf { it.isNotBlank() }
                var userAgent = attrs["http-user-agent"]?.takeIf { it.isNotBlank() }

                var j = i + 1
                while (j < lines.size && lines[j].startsWith("#")) {
                    val opt = lines[j]
                    if (opt.startsWith("#EXTVLCOPT:http-referrer=", ignoreCase = true)) {
                        referer = opt.substringAfter("=", "").trim().takeIf { it.isNotBlank() }
                    } else if (opt.startsWith("#EXTVLCOPT:http-user-agent=", ignoreCase = true)) {
                        userAgent = opt.substringAfter("=", "").trim().takeIf { it.isNotBlank() }
                    }
                    j++
                }

                if (j < lines.size) {
                    val url = lines[j]
                    if (url.startsWith("http://", ignoreCase = true) ||
                        url.startsWith("https://", ignoreCase = true)
                    ) {
                        entries.add(
                            M3uEntry(
                                name = name,
                                tvgId = attrs["tvg-id"]?.takeIf { it.isNotBlank() },
                                logoUrl = attrs["tvg-logo"]?.takeIf { it.isNotBlank() },
                                groupTitle = attrs["group-title"]?.takeIf { it.isNotBlank() },
                                source = StreamSource(
                                    url = url,
                                    referer = referer,
                                    userAgent = userAgent,
                                    label = "Плейлист"
                                )
                            )
                        )
                    }
                    i = j + 1
                } else {
                    break
                }
            } else {
                i++
            }
        }
        return entries
    }
}
