package pro.volkov.prostotv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pro.volkov.prostotv.data.ChannelCatalog
import pro.volkov.prostotv.data.EpgRepository
import pro.volkov.prostotv.data.M3uParser
import pro.volkov.prostotv.data.PlaylistRepository
import pro.volkov.prostotv.model.ChannelCategory

class CoreDataTest {

    @Test
    fun m3uParserExtractsHeadersAndMetadata() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 tvg-id="STS.ru@SD" tvg-logo="https://example.com/sts.png" group-title="Entertainment",СТС HD
            #EXTVLCOPT:http-referrer=https://televizor24tochka.ru/
            #EXTVLCOPT:http-user-agent=CustomUA/1.0
            https://streaming.televizor-24-tochka.ru/live/296.m3u8
        """.trimIndent()

        val entries = M3uParser.parse(sample)
        assertEquals(1, entries.size)
        val e = entries[0]
        assertEquals("СТС HD", e.name)
        assertEquals("STS.ru@SD", e.tvgId)
        assertEquals("https://example.com/sts.png", e.logoUrl)
        assertEquals("https://televizor24tochka.ru/", e.source.referer)
        assertEquals("CustomUA/1.0", e.source.userAgent)
        assertEquals("https://streaming.televizor-24-tochka.ru/live/296.m3u8", e.source.url)
    }

    @Test
    fun catalogHasAllRequiredChannelsAndUniqueIds() {
        val channels = ChannelCatalog.builtInChannels
        assertEquals(channels.size, channels.map { it.id }.toSet().size)
        assertEquals(channels.size, channels.map { it.number }.toSet().size)

        val requiredIds = listOf("pervy", "sts", "tnt", "2x2", "muztv", "tnt_music", "ru_tv", "bridge_tv", "spongebob_en", "nickelodeon_en", "cartoon_network_en")
        for (req in requiredIds) {
            val ch = channels.firstOrNull { it.id == req }
            assertNotNull("Missing required channel $req", ch)
            assertTrue("Channel $req must have at least one source", ch!!.sources.isNotEmpty())
        }

        val kidsEn = channels.filter { ChannelCategory.KIDS_EN in it.categories }
        assertTrue("Expected at least 10 English kids channels", kidsEn.size >= 10)

        val music = channels.filter { ChannelCategory.MUSIC in it.categories }
        assertTrue("Expected at least 10 music channels", music.size >= 10)
    }

    @Test
    fun playlistMergeAddsBackupUrlsWithoutDuplicates() {
        val m3u = M3uParser.parse(
            """
            #EXTM3U
            #EXTINF:-1 tvg-id="2x2.ru@SD",2x2 Fresh
            https://example.com/fresh-2x2.m3u8
            """.trimIndent()
        )
        val merged = PlaylistRepository.mergeChannels(ChannelCatalog.builtInChannels, m3u, emptyList())
        val ch2x2 = merged.first { it.id == "2x2" }
        assertTrue(ch2x2.sources.any { it.url == "https://example.com/fresh-2x2.m3u8" })
    }

    @Test
    fun xmlTvTimeParsesWithTimezone() {
        val ts = EpgRepository.parseXmlTvTime("20261231120000 +0300")
        assertTrue(ts > 0L)
    }

    @Test
    fun versionComparisonDetectsNewerReleases() {
        assertTrue(pro.volkov.prostotv.data.AppUpdater.isNewerVersion("1.3.1", "1.3.0"))
        assertTrue(pro.volkov.prostotv.data.AppUpdater.isNewerVersion("2.0.0", "1.9.9"))
        assertTrue(!pro.volkov.prostotv.data.AppUpdater.isNewerVersion("1.3.0", "1.3.0"))
        assertTrue(!pro.volkov.prostotv.data.AppUpdater.isNewerVersion("1.2.9", "1.3.0"))
    }
}
