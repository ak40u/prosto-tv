package pro.volkov.prostotv.model

enum class ChannelCategory(val id: String, val title: String) {
    FAVORITES("favorites", "Избранное"),
    ALL("all", "Все"),
    FEDERAL("federal", "Основные"),
    ENTERTAINMENT("entertainment", "Кино и шоу"),
    MUSIC("music", "Музыка"),
    KIDS_EN("kids_en", "Мультики EN"),
}

data class StreamSource(
    val url: String,
    val referer: String? = null,
    val userAgent: String? = null,
    val label: String = "Основной"
)

data class Channel(
    val number: Int,
    val id: String,
    val name: String,
    val shortBadge: String,
    val badgeColor: Int,
    val logoUrl: String?,
    val categories: Set<ChannelCategory>,
    val epgId: String?,
    val iptvOrgIds: List<String> = emptyList(),
    val sources: List<StreamSource>,
    val isDefaultFavorite: Boolean = false
)

data class EpgProgram(
    val channelId: String,
    val title: String,
    val startMs: Long,
    val endMs: Long
) {
    fun progressFraction(nowMs: Long): Float {
        val duration = endMs - startMs
        if (duration <= 0L) return 0f
        return ((nowMs - startMs).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }
}

data class NowNextEpg(
    val current: EpgProgram?,
    val next: EpgProgram?
)
