package pro.volkov.prostotv.data

import pro.volkov.prostotv.model.Channel
import pro.volkov.prostotv.model.ChannelCategory
import pro.volkov.prostotv.model.StreamSource

object ChannelCatalog {

    private const val T24_REF = "https://televizor24tochka.ru/"
    private const val BROWSER_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/144.0.0.0 Safari/537.36"

    private fun t24Mirrors(id: Int): List<StreamSource> = listOf(
        StreamSource(
            url = "https://streaming.televizor-24-tochka.ru/live/$id.m3u8",
            referer = T24_REF,
            userAgent = BROWSER_UA,
            label = "Зеркало 1"
        ),
        StreamSource(
            url = "https://streaming.thestream.cyou/live/$id.m3u8",
            referer = T24_REF,
            userAgent = BROWSER_UA,
            label = "Зеркало 2"
        )
    )

    val builtInChannels: List<Channel> = listOf(
        // === 20 ФЕДЕРАЛЬНЫХ КАНАЛОВ (в порядке мультиплекса, как в ЦТВ) ===
        Channel(
            number = 1,
            id = "pervy",
            name = "Первый канал",
            shortBadge = "1",
            badgeColor = 0xFF1565C0.toInt(),
            logoUrl = "https://i.imgur.com/RUSX0rX.png",
            categories = setOf(ChannelCategory.FEDERAL),
            epgId = "pervy",
            iptvOrgIds = listOf("ChannelOne.ru@SD", "ChannelOne.ru@Europa"),
            sources = listOf(
                StreamSource(
                    url = "json_hls://https://stream.1tv.ru/api/playlist/1tvch_as_array.json",
                    referer = "https://www.1tv.ru/",
                    label = "Официальный 1tv HD"
                ),
                StreamSource(
                    url = "rutube://c58f502c7bb34a8fcdd976b221fca292",
                    referer = "https://rutube.ru",
                    label = "Официальный Rutube HD"
                )
            ) + t24Mirrors(210) + listOf(
                StreamSource("http://31.148.48.15/Pervii_kanal_HD/index.m3u8", label = "HD резерв")
            ),
            isDefaultFavorite = true
        ),
        Channel(
            number = 2,
            id = "rossia1",
            name = "Россия 1",
            shortBadge = "Р1",
            badgeColor = 0xFFD32F2F.toInt(),
            logoUrl = "https://i.imgur.com/7T7g0W4.png",
            categories = setOf(ChannelCategory.FEDERAL),
            epgId = "rossia1",
            iptvOrgIds = listOf("Russia1.ru@SD", "Russia1.ru@HD"),
            sources = listOf(
                StreamSource("https://live.smotrim.ru/vgtrk/0/russia1-hd/index.m3u8", label = "Смотрим HD")
            ) + t24Mirrors(211)
        ),
        Channel(
            number = 3,
            id = "match_tv",
            name = "Матч ТВ",
            shortBadge = "МАТЧ",
            badgeColor = 0xFF212121.toInt(),
            logoUrl = "https://i.imgur.com/udTzwzu.png",
            categories = setOf(ChannelCategory.FEDERAL),
            epgId = "match-tv",
            iptvOrgIds = listOf("MatchTV.ru@SD", "MatchUltra.ru@4K"),
            sources = listOf(
                StreamSource(
                    url = "web://https://video.matchtv.ru/iframe/channel/106",
                    referer = "https://matchtv.ru/",
                    label = "Веб-плеер Матч ТВ"
                )
            ) + t24Mirrors(6) + listOf(
                StreamSource("http://45.132.87.69:8080/match/index.m3u8", label = "Резерв")
            )
        ),
        Channel(
            number = 4,
            id = "ntv",
            name = "НТВ",
            shortBadge = "НТВ",
            badgeColor = 0xFF2E7D32.toInt(),
            logoUrl = "https://i.imgur.com/2o1gG9n.png",
            categories = setOf(ChannelCategory.FEDERAL),
            epgId = "ntv",
            iptvOrgIds = listOf("NTV.ru@SD", "NTV.ru@HD"),
            sources = listOf(
                StreamSource(
                    url = "rutube://c37cd74192c6bc3d6cd6077c0c4fd686",
                    referer = "https://rutube.ru",
                    label = "Официальный Rutube HD"
                )
            ) + t24Mirrors(213)
        ),
        Channel(
            number = 5,
            id = "5kanal",
            name = "Пятый канал",
            shortBadge = "5",
            badgeColor = 0xFFC62828.toInt(),
            logoUrl = "https://i.imgur.com/9x4W9kG.png",
            categories = setOf(ChannelCategory.FEDERAL),
            epgId = "5kanal-ru",
            iptvOrgIds = listOf("Channel5.ru@SD"),
            sources = listOf(
                StreamSource(
                    url = "rutube://ac99df0130b4620480528efc6aa22ad6",
                    referer = "https://rutube.ru",
                    label = "Официальный Rutube HD"
                )
            ) + t24Mirrors(8)
        ),
        Channel(
            number = 6,
            id = "kultura",
            name = "Россия К",
            shortBadge = "К",
            badgeColor = 0xFF8E24AA.toInt(),
            logoUrl = "https://i.imgur.com/K1v6B5p.png",
            categories = setOf(ChannelCategory.FEDERAL),
            epgId = "kultura",
            iptvOrgIds = listOf("RussiaK.ru@HD", "RussiaK.ru@SD"),
            sources = listOf(
                StreamSource("https://live.smotrim.ru/vgtrk/0/kultura-hd/index.m3u8", label = "Смотрим HD")
            ) + t24Mirrors(9)
        ),
        Channel(
            number = 7,
            id = "rossia24",
            name = "Россия 24",
            shortBadge = "24",
            badgeColor = 0xFFB71C1C.toInt(),
            logoUrl = "https://i.imgur.com/3wQ8f1M.png",
            categories = setOf(ChannelCategory.FEDERAL),
            epgId = "rossia-24",
            iptvOrgIds = listOf("Russia24.ru@SD", "Russia24.ru@HD"),
            sources = listOf(
                StreamSource("https://stream.smotrim.ru/hls2/givc11_hd/playlist_4.m3u8", label = "Смотрим HD")
            ) + t24Mirrors(30)
        ),
        Channel(
            number = 8,
            id = "karusel",
            name = "Карусель",
            shortBadge = "КАР",
            badgeColor = 0xFF0288D1.toInt(),
            logoUrl = "https://i.imgur.com/4wmnx1W.png",
            categories = setOf(ChannelCategory.FEDERAL),
            epgId = "karusel",
            iptvOrgIds = listOf("Carousel.ru@SD"),
            sources = listOf(
                StreamSource(
                    url = "web://https://player.mediavitrina.ru/karusel/carusel/ao___karusel____web/67ad9799d21cf/player.html",
                    referer = "https://www.karusel-tv.ru/",
                    label = "Веб-плеер Витрина ТВ"
                )
            ) + t24Mirrors(232) + listOf(
                StreamSource("https://stream.russian-tv.com/stream?channel=karusel", label = "Резерв HD")
            )
        ),
        Channel(
            number = 9,
            id = "otr",
            name = "ОТР",
            shortBadge = "ОТР",
            badgeColor = 0xFF455A64.toInt(),
            logoUrl = "https://i.imgur.com/6Y0wG8p.png",
            categories = setOf(ChannelCategory.FEDERAL),
            epgId = "otr",
            iptvOrgIds = listOf("OTR.ru@SD"),
            sources = listOf(
                StreamSource(
                    url = "rutube://faa934385b83f9e8a92f5484defae5fa",
                    referer = "https://rutube.ru",
                    label = "Официальный Rutube HD"
                ),
                StreamSource(
                    url = "https://live-otronline.cdnvideo.ru/otr-decklink/otr_ru_720p/playlist.m3u8",
                    referer = "https://otr-online.ru/",
                    label = "Официальный CDNvideo"
                )
            ) + t24Mirrors(12)
        ),
        Channel(
            number = 10,
            id = "tvcentr",
            name = "ТВ Центр",
            shortBadge = "ТВЦ",
            badgeColor = 0xFF37474F.toInt(),
            logoUrl = "https://i.imgur.com/Y8f2G7k.png",
            categories = setOf(ChannelCategory.FEDERAL),
            epgId = "tvcentr",
            iptvOrgIds = listOf("TVCentr.ru@SD"),
            sources = listOf(
                StreamSource(
                    url = "rutube://7015ad3690d4ef70d75a6e26d0e58565",
                    referer = "https://rutube.ru",
                    label = "Официальный Rutube HD"
                )
            ) + t24Mirrors(13) + listOf(
                StreamSource("https://fs.uplink.kz/tvc/mono.m3u8?token=onlinetv", label = "Резерв")
            )
        ),
        Channel(
            number = 11,
            id = "rentv",
            name = "РЕН ТВ",
            shortBadge = "РЕН",
            badgeColor = 0xFFEF6C00.toInt(),
            logoUrl = "https://i.imgur.com/0t8W4lX.png",
            categories = setOf(ChannelCategory.FEDERAL, ChannelCategory.ENTERTAINMENT),
            epgId = "rentv",
            iptvOrgIds = listOf("RENTV.ru@SD"),
            sources = listOf(
                StreamSource(
                    url = "rutube://67938d3536450ae8d10f12acee7ffde6",
                    referer = "https://rutube.ru",
                    label = "Официальный Rutube HD"
                )
            ) + t24Mirrors(14)
        ),
        Channel(
            number = 12,
            id = "spas",
            name = "Спас",
            shortBadge = "СПАС",
            badgeColor = 0xFF006064.toInt(),
            logoUrl = "https://i.imgur.com/jV2lN5G.png",
            categories = setOf(ChannelCategory.FEDERAL),
            epgId = "spas",
            iptvOrgIds = listOf("Spas.ru@SD"),
            sources = listOf(
                StreamSource("https://tvspas.mediacdn.ru/cdn/spas/playlist.m3u8", label = "Официальный"),
                StreamSource(
                    url = "rutube://2bbfa9ebf9d79ade480d7281fcef1008",
                    referer = "https://rutube.ru",
                    label = "Официальный Rutube HD"
                )
            ) + t24Mirrors(15)
        ),
        Channel(
            number = 13,
            id = "sts",
            name = "СТС",
            shortBadge = "СТС",
            badgeColor = 0xFFF9A825.toInt(),
            logoUrl = "https://i.imgur.com/fT9P6jM.png",
            categories = setOf(ChannelCategory.FEDERAL, ChannelCategory.ENTERTAINMENT),
            epgId = "sts",
            iptvOrgIds = listOf("STS.ru@SD"),
            sources = listOf(
                StreamSource(
                    url = "web://https://ctc.ru/online/",
                    referer = "https://ctc.ru/",
                    label = "Веб-плеер СТС"
                )
            ) + t24Mirrors(296) + listOf(
                StreamSource("http://176.118.197.101/CTC/index.m3u8", label = "Резерв")
            ),
            isDefaultFavorite = true
        ),
        Channel(
            number = 14,
            id = "domashny",
            name = "Домашний",
            shortBadge = "ДОМ",
            badgeColor = 0xFFC2185B.toInt(),
            logoUrl = "https://i.imgur.com/WaLwOyt.jpeg",
            categories = setOf(ChannelCategory.FEDERAL, ChannelCategory.ENTERTAINMENT),
            epgId = "domashny",
            iptvOrgIds = listOf("Domashniy.ru@SD"),
            sources = listOf(
                StreamSource(
                    url = "web://https://domashniy.ru/online/",
                    referer = "https://domashniy.ru/",
                    label = "Веб-плеер Домашний"
                )
            ) + t24Mirrors(17)
        ),
        Channel(
            number = 15,
            id = "tv3",
            name = "ТВ-3",
            shortBadge = "ТВ3",
            badgeColor = 0xFF311B92.toInt(),
            logoUrl = "https://i.imgur.com/Z0V1w4C.png",
            categories = setOf(ChannelCategory.FEDERAL, ChannelCategory.ENTERTAINMENT),
            epgId = "tv3-ru",
            iptvOrgIds = listOf("TV3.ru@SD"),
            sources = listOf(
                StreamSource(
                    url = "web://https://tv3.ru/live",
                    referer = "https://tv3.ru/",
                    label = "Веб-плеер ТВ-3"
                )
            ) + t24Mirrors(18) + listOf(
                StreamSource("http://176.118.197.101/TB3/index.m3u8", label = "Резерв")
            )
        ),
        Channel(
            number = 16,
            id = "piatnica",
            name = "Пятница!",
            shortBadge = "ПЯТ",
            badgeColor = 0xFFD81B60.toInt(),
            logoUrl = "https://i.imgur.com/UfmlXxe.png",
            categories = setOf(ChannelCategory.FEDERAL, ChannelCategory.ENTERTAINMENT),
            epgId = "piatnica",
            iptvOrgIds = listOf("Friday.ru@SD"),
            sources = listOf(
                StreamSource(
                    url = "rutube://9f87a9a0cecbe773be6fddcbd93585ac",
                    referer = "https://friday.ru",
                    label = "Официальный Rutube HD"
                )
            ) + t24Mirrors(19) + listOf(
                StreamSource("https://vod.tuva.ru/friday/index.m3u8", label = "Резерв")
            ),
            isDefaultFavorite = true
        ),
        Channel(
            number = 17,
            id = "zvezda",
            name = "Звезда",
            shortBadge = "★",
            badgeColor = 0xFFD50000.toInt(),
            logoUrl = "https://i.imgur.com/4r0B5fP.png",
            categories = setOf(ChannelCategory.FEDERAL),
            epgId = "zvezda",
            iptvOrgIds = listOf("Zvezda.ru@HD", "Zvezda.ru@SD"),
            sources = listOf(
                StreamSource("https://tvzvezda.bonus-tv.ru/cdn/tvzvezda/playlist.m3u8", label = "Официальный HD"),
                StreamSource(
                    url = "rutube://5ab908fccfac5bb43ef2b1e4182256b0",
                    referer = "https://rutube.ru",
                    label = "Официальный Rutube HD"
                ),
                StreamSource("https://tvchannelstream1.tvzvezda.ru/cdn/tvzvezda/playlist.m3u8", label = "Официальный 2")
            ) + t24Mirrors(748)
        ),
        Channel(
            number = 18,
            id = "mir",
            name = "МИР",
            shortBadge = "МИР",
            badgeColor = 0xFF00897B.toInt(),
            logoUrl = "https://i.imgur.com/5t7E8pQ.png",
            categories = setOf(ChannelCategory.FEDERAL),
            epgId = "mir",
            iptvOrgIds = listOf("Mir.ru@HD", "Mir.ru@SD"),
            sources = listOf(
                StreamSource("http://hls.mirtv.cdnvideo.ru/mirtv-parampublish/mirtv_2500/playlist.m3u8", label = "Официальный HD")
            ) + t24Mirrors(22)
        ),
        Channel(
            number = 19,
            id = "tnt",
            name = "ТНТ",
            shortBadge = "ТНТ",
            badgeColor = 0xFF00ACC1.toInt(),
            logoUrl = "https://i.imgur.com/1sK4m2P.png",
            categories = setOf(ChannelCategory.FEDERAL, ChannelCategory.ENTERTAINMENT),
            epgId = "tnt",
            iptvOrgIds = listOf("TNT.ru@HD", "TNT.ru@SD"),
            sources = listOf(
                StreamSource(
                    url = "rutube://546602986e6a424d74d594876ddb3f04",
                    referer = "https://tnt-online.ru",
                    label = "Официальный Rutube HD"
                )
            ) + t24Mirrors(38) + listOf(
                StreamSource("http://45.153.24.78/TNT/index.m3u8", label = "HD резерв"),
                StreamSource("http://176.118.197.101/THT/index.m3u8", label = "Резерв 2")
            ),
            isDefaultFavorite = true
        ),
        Channel(
            number = 20,
            id = "muztv",
            name = "МУЗ-ТВ",
            shortBadge = "МУЗ",
            badgeColor = 0xFFAB47BC.toInt(),
            logoUrl = "https://i.imgur.com/BtqrHmz.png",
            categories = setOf(ChannelCategory.FEDERAL, ChannelCategory.MUSIC),
            epgId = "muztv",
            iptvOrgIds = listOf("MuzTV.ru@SD"),
            sources = listOf(
                StreamSource(
                    url = "web://https://player.mediavitrina.ru/muztv_v2/muztv/muztv/6229e17303faf/player.html",
                    referer = "https://muz-tv.ru/",
                    label = "Веб-плеер Витрина ТВ"
                )
            ) + t24Mirrors(618) + listOf(
                StreamSource("http://46.32.176.50/muztv/index.m3u8", label = "Резерв")
            ),
            isDefaultFavorite = true
        ),

        // === РАЗВЛЕКАТЕЛЬНЫЕ (2х2, ТНТ4, Че) ===
        Channel(
            number = 21,
            id = "2x2",
            name = "2х2",
            shortBadge = "2x2",
            badgeColor = 0xFFFFB300.toInt(),
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/6/6c/2x2_TV_Logo.svg/512px-2x2_TV_Logo.svg.png",
            categories = setOf(ChannelCategory.ENTERTAINMENT),
            epgId = "2na2",
            iptvOrgIds = listOf("2x2.ru@SD"),
            sources = listOf(
                StreamSource(
                    url = "rutube://c5395b26d65d3461840b4c2f15c726b6",
                    referer = "https://2x2tv.ru",
                    label = "Официальный (РФ)"
                ),
                StreamSource("http://176.118.197.101/2x2/index.m3u8", label = "Резерв")
            ),
            isDefaultFavorite = true
        ),
        Channel(
            number = 22,
            id = "tnt4",
            name = "ТНТ4",
            shortBadge = "ТНТ4",
            badgeColor = 0xFF00838F.toInt(),
            logoUrl = "https://i.imgur.com/6X9h5W2.png",
            categories = setOf(ChannelCategory.ENTERTAINMENT),
            epgId = "tnt4",
            iptvOrgIds = listOf("TNT4.ru@SD"),
            sources = listOf(
                StreamSource(
                    url = "rutube://c801a7087e29a097192d74c270fbc6c1",
                    referer = "https://tnt4.ru",
                    label = "Официальный Rutube HD"
                ),
                StreamSource("http://176.118.197.101/TNT4/index.m3u8", label = "Резерв")
            )
        ),
        Channel(
            number = 23,
            id = "che",
            name = "Че",
            shortBadge = "ЧЕ",
            badgeColor = 0xFFFF7043.toInt(),
            logoUrl = "https://i.imgur.com/xQ2p8W1.png",
            categories = setOf(ChannelCategory.ENTERTAINMENT),
            epgId = "che",
            iptvOrgIds = listOf("Che.ru@SD"),
            sources = listOf(
                StreamSource(
                    url = "rutube://5bbff90167d1b1d88fda92376ec7a651",
                    referer = "https://rutube.ru",
                    label = "Официальный Rutube HD"
                ),
                StreamSource("https://cdn4.skygo.mn/live/disk1/Che/HLSv3-FTA/Che.m3u8", label = "Резерв")
            )
        ),

        // === МУЗЫКАЛЬНЫЕ КАНАЛЫ ===
        Channel(
            number = 24,
            id = "tnt_music",
            name = "ТНТ Music (FON)",
            shortBadge = "ТНТ♫",
            badgeColor = 0xFF00BFA5.toInt(),
            logoUrl = "https://i.imgur.com/tXABQDE.png",
            categories = setOf(ChannelCategory.MUSIC),
            epgId = "tnt-music",
            iptvOrgIds = listOf("FONMusic.ru@SD", "TNTMusic.ru@SD"),
            sources = listOf(
                StreamSource(
                    url = "rutube://5a294ae1ed12c44c7053301fb5fa9ba0",
                    referer = "https://rutube.ru",
                    label = "Официальный Rutube HD"
                ),
                StreamSource("http://185.121.1.163:8083/THTMusic/index.m3u8", label = "Резерв")
            ),
            isDefaultFavorite = true
        ),
        Channel(
            number = 25,
            id = "ru_tv",
            name = "RU.TV",
            shortBadge = "RU.TV",
            badgeColor = 0xFFE53935.toInt(),
            logoUrl = "https://i.imgur.com/Z7HUU7V.png",
            categories = setOf(ChannelCategory.MUSIC),
            epgId = "ru-tv",
            iptvOrgIds = listOf("RUTV.ru@SD"),
            sources = listOf(
                StreamSource(
                    "https://bl.rutube.ru/livestream/b1eb8e90d7e636677b3eb73b4fcbb717/index.m3u8?e=2069285076&s=d-E-bxKy2v3EEJ94RQX9CA&scheme=https",
                    label = "Rutube HD"
                )
            ),
            isDefaultFavorite = true
        ),
        Channel(
            number = 26,
            id = "bridge_tv",
            name = "Bridge TV",
            shortBadge = "BRG",
            badgeColor = 0xFF3949AB.toInt(),
            logoUrl = "https://i.imgur.com/qYObfrG.png",
            categories = setOf(ChannelCategory.MUSIC),
            epgId = "bridge-tv",
            iptvOrgIds = listOf("BRIDGE.ru@SD"),
            sources = listOf(
                StreamSource("http://58.147.140.106:8000/play/a0hw/index.m3u8", label = "Основной")
            ),
            isDefaultFavorite = true
        ),
        Channel(
            number = 27,
            id = "bridge_rock",
            name = "Bridge Rock",
            shortBadge = "ROCK",
            badgeColor = 0xFF4E342E.toInt(),
            logoUrl = "https://i.imgur.com/MHuwct2.png",
            categories = setOf(ChannelCategory.MUSIC),
            epgId = "bridge-tv-rock",
            iptvOrgIds = listOf("BRIDGERock.ru@SD"),
            sources = listOf(
                StreamSource("http://178.134.1.158:8081/BRIDGEROCK/index.m3u8", label = "Основной")
            ),
            isDefaultFavorite = true
        ),
        Channel(
            number = 28,
            id = "bridge_dance",
            name = "Bridge Dance",
            shortBadge = "DANCE",
            badgeColor = 0xFF7B1FA2.toInt(),
            logoUrl = "https://i.imgur.com/sIW9oR4.png",
            categories = setOf(ChannelCategory.MUSIC),
            epgId = "bridge-tv-dance",
            iptvOrgIds = listOf("BRIDGEDance.ru@SD", "BRIDGEHits.ru@SD"),
            sources = listOf(
                StreamSource("https://bridgemedia-hls.cdnvideo.ru/hls/live/6aff09f290affe00013a80a9/720p.m3u8", label = "Официальный (РФ)"),
                StreamSource("http://31.148.48.15/Bridge_TV_Dance/index.m3u8", label = "Резерв")
            )
        ),
        Channel(
            number = 29,
            id = "bridge_classic",
            name = "Bridge Classic",
            shortBadge = "CLSC",
            badgeColor = 0xFF5D4037.toInt(),
            logoUrl = "https://i.imgur.com/JJTQq81.png",
            categories = setOf(ChannelCategory.MUSIC),
            epgId = "bridge-tv-classic",
            iptvOrgIds = listOf("BRIDGEClassic.ru@SD"),
            sources = listOf(
                StreamSource("http://31.148.48.15/Bridge_TV_Classic/index.m3u8", label = "Основной")
            )
        ),
        Channel(
            number = 30,
            id = "bridge_deluxe",
            name = "Bridge Deluxe",
            shortBadge = "DLX",
            badgeColor = 0xFF1A237E.toInt(),
            logoUrl = "https://i.imgur.com/EazL8w7.png",
            categories = setOf(ChannelCategory.MUSIC),
            epgId = "bridge-hd",
            iptvOrgIds = listOf("BRIDGEDeluxe.ru@SD"),
            sources = listOf(
                StreamSource("http://31.148.48.15/Bridge_TV_HD/index.m3u8", label = "HD")
            )
        ),
        Channel(
            number = 31,
            id = "bridge_rap",
            name = "Bridge Rap",
            shortBadge = "RAP",
            badgeColor = 0xFF263238.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.MUSIC),
            epgId = null,
            iptvOrgIds = listOf("BRIDGERap.ru@SD"),
            sources = listOf(
                StreamSource("https://bridgemedia-hls.cdnvideo.ru/hls/live/6affed9990affe00013a80b1/720p.m3u8", label = "Официальный (РФ)")
            )
        ),
        Channel(
            number = 32,
            id = "europa_plus",
            name = "Europa Plus TV",
            shortBadge = "EU+",
            badgeColor = 0xFF1976D2.toInt(),
            logoUrl = "https://i.imgur.com/GLc4qrc.png",
            categories = setOf(ChannelCategory.MUSIC),
            epgId = "europa-plus-tv",
            iptvOrgIds = listOf("EuropaPlusTV.ru@SD"),
            sources = listOf(
                StreamSource("http://31.148.48.15/Europa_Plus_HD/index.m3u8", label = "HD")
            ),
            isDefaultFavorite = true
        ),
        Channel(
            number = 33,
            id = "strana_fm",
            name = "Страна FM",
            shortBadge = "FM",
            badgeColor = 0xFF00796B.toInt(),
            logoUrl = "https://i.imgur.com/WsPlKJJ.png",
            categories = setOf(ChannelCategory.MUSIC),
            epgId = "radio-strana-fm-tv",
            iptvOrgIds = listOf("StranaFM.ru@SD"),
            sources = listOf(
                StreamSource("https://live-stranafm.cdnvideo.ru/stranafm/smil:stranafm.smil/playlist.m3u8", label = "Официальный HD")
            )
        ),
        Channel(
            number = 34,
            id = "shanson_tv",
            name = "Шансон ТВ",
            shortBadge = "ШНС",
            badgeColor = 0xFF6D4C41.toInt(),
            logoUrl = "https://i.imgur.com/Fk4sd8t.png",
            categories = setOf(ChannelCategory.MUSIC),
            epgId = "shanson-tv",
            iptvOrgIds = listOf("ShansonTV.ru@SD"),
            sources = listOf(
                StreamSource("http://catchup.videoline.ru/shanson/index.m3u8", label = "Основной")
            )
        ),
        Channel(
            number = 35,
            id = "dance_hits_80",
            name = "Dance Hits 80s",
            shortBadge = "80s",
            badgeColor = 0xFFEC407A.toInt(),
            logoUrl = "https://i.imgur.com/uMw3kks.png",
            categories = setOf(ChannelCategory.MUSIC),
            epgId = null,
            iptvOrgIds = listOf("DanceHits80.ru@SD"),
            sources = listOf(
                StreamSource("http://dancehits80.denvs.ru:8080/index.m3u8", label = "Основной")
            )
        ),
        Channel(
            number = 36,
            id = "hit_fm",
            name = "Hit FM TV",
            shortBadge = "HIT",
            badgeColor = 0xFFE65100.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.MUSIC),
            epgId = null,
            iptvOrgIds = listOf("HitFM.md@SD"),
            sources = listOf(
                StreamSource("https://hitfm.nfthost.net/hls/hitfm/live_all/playlist.m3u8", label = "HD")
            )
        ),

        // === АНГЛОЯЗЫЧНЫЕ МУЛЬТИКИ ДЛЯ ДЕТЕЙ (EN) ===
        Channel(
            number = 37,
            id = "spongebob_en",
            name = "SpongeBob 24/7 (EN)",
            shortBadge = "BOB",
            badgeColor = 0xFFFBC02D.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("SpongeBobSquarePants.us@CA"),
            sources = listOf(
                StreamSource("https://jmp2.uk/plu-63f87d057533d80008ab9549.m3u8", label = "Pluto TV EN")
            ),
            isDefaultFavorite = true
        ),
        Channel(
            number = 38,
            id = "nickelodeon_en",
            name = "Nickelodeon (EN)",
            shortBadge = "NICK",
            badgeColor = 0xFFFF6D00.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("Nickelodeon.uk@SD", "Nickelodeon.us@East"),
            sources = listOf(
                StreamSource("http://85.237.89.70:9590/uk-s/Nickelodeon/index.m3u8", label = "UK 1080p"),
                StreamSource("http://23.237.104.27:8080/USA_NICKELODEON/index.m3u8", label = "US 1080p")
            ),
            isDefaultFavorite = true
        ),
        Channel(
            number = 39,
            id = "nicktoons_en",
            name = "Nicktoons (EN)",
            shortBadge = "TOON",
            badgeColor = 0xFF00C853.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("Nicktoons.us@East", "Nicktoons.us@CA"),
            sources = listOf(
                StreamSource("http://41.205.93.154/NICKTOONS/index.m3u8", label = "US 720p"),
                StreamSource("https://jmp2.uk/plu-654ca7f92c1d3300086b608c.m3u8", label = "Pluto CA")
            )
        ),
        Channel(
            number = 40,
            id = "cartoon_network_en",
            name = "Cartoon Network (EN)",
            shortBadge = "CN",
            badgeColor = 0xFF212121.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("CartoonNetwork.uk@SD", "CartoonNetworkAsia.sg@HD"),
            sources = listOf(
                StreamSource("http://85.237.89.70:9590/uk-s/Cartoon-Network/index.m3u8", label = "UK 1080p"),
                StreamSource("https://cdn4.skygo.mn/live/disk1/Cartoon_Network/HLSv3-FTA/Cartoon_Network.m3u8", label = "Asia EN HD")
            ),
            isDefaultFavorite = true
        ),
        Channel(
            number = 41,
            id = "boomerang_en",
            name = "Boomerang (EN)",
            shortBadge = "BOOM",
            badgeColor = 0xFF0288D1.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("Boomerang.uk@SD", "Boomerang.us@SD"),
            sources = listOf(
                StreamSource("http://85.237.89.70:9590/uk-s/Boomerang/index.m3u8", label = "UK 1080p"),
                StreamSource("http://23.237.104.106:8080/USA_BOOMERANG/index.m3u8", label = "US 720p")
            )
        ),
        Channel(
            number = 42,
            id = "disney_xd_en",
            name = "Disney XD (EN)",
            shortBadge = "DXD",
            badgeColor = 0xFF43A047.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("DisneyXD.us@East"),
            sources = listOf(
                StreamSource("http://85.237.89.70:9590/uk-s/Disney-XD/index.m3u8", label = "US 720p")
            )
        ),
        Channel(
            number = 43,
            id = "disney_junior_en",
            name = "Disney Junior (EN)",
            shortBadge = "DJR",
            badgeColor = 0xFFE91E63.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("DisneyJunior.us@East"),
            sources = listOf(
                StreamSource("http://85.237.89.70:9590/uk-s/Disney-Junior-HD/index.m3u8", label = "US HD")
            )
        ),
        Channel(
            number = 44,
            id = "nick_jr_en",
            name = "Nick Jr. (EN)",
            shortBadge = "NJR",
            badgeColor = 0xFF1E88E5.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("NickJrPlutoTV.us@US", "NickJrPlutoTV.us@CA"),
            sources = listOf(
                StreamSource("https://jmp2.uk/plu-5ca6748a37b88b269472dad9.m3u8", label = "Pluto US"),
                StreamSource("https://jmp2.uk/plu-62bdb75c3afd1200079146a6.m3u8", label = "Pluto CA")
            )
        ),
        Channel(
            number = 45,
            id = "lego_en",
            name = "LEGO Channel (EN)",
            shortBadge = "LEGO",
            badgeColor = 0xFFD50000.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("LegoChannel.us@SD", "LEGOKidsTV.us@SD"),
            sources = listOf(
                StreamSource("https://dltiqboxjw21d.cloudfront.net/index.m3u8", label = "HD 1080p"),
                StreamSource("https://jmp2.uk/plu-60fb01a24795a6000762fe83.m3u8", label = "Pluto TV")
            )
        ),
        Channel(
            number = 46,
            id = "pbs_kids_en",
            name = "PBS Kids (EN)",
            shortBadge = "PBS",
            badgeColor = 0xFF7CB342.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("PBSKids.us@SD"),
            sources = listOf(
                StreamSource("https://livestream.pbskids.org/out/v1/14507d931bbe48a69287e4850e53443c/est.m3u8", label = "Official HD")
            )
        ),
        Channel(
            number = 47,
            id = "metv_toons_en",
            name = "MeTV Toons (EN)",
            shortBadge = "MeTV",
            badgeColor = 0xFF5E35B1.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("MeTVToons.us@SD"),
            sources = listOf(
                StreamSource("https://sr-live-weigel1.akamaized.net/out/v1/0d1dbf29e64e47bc991796cc24fbeb97/index_2.m3u8", label = "Official HD")
            )
        ),
        Channel(
            number = 48,
            id = "garfield_en",
            name = "Garfield & Friends (EN)",
            shortBadge = "GARF",
            badgeColor = 0xFFFB8C00.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("GarfieldandFriends.us@US"),
            sources = listOf(
                StreamSource("https://jmp2.uk/plu-677f927554f43dad4b3258aa.m3u8", label = "Pluto TV EN")
            )
        ),
        Channel(
            number = 49,
            id = "peppa_pig_en",
            name = "Peppa Pig (EN)",
            shortBadge = "PEPPA",
            badgeColor = 0xFFF06292.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("PeppaPig.us@SD"),
            sources = listOf(
                StreamSource("https://jmp2.uk/plu-5d14fb6c84dd37df3b4290c5.m3u8", label = "Pluto TV EN")
            )
        ),
        Channel(
            number = 50,
            id = "smurf_tv_en",
            name = "Smurf TV (EN)",
            shortBadge = "SMRF",
            badgeColor = 0xFF039BE5.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("SmurfTV.us@SD"),
            sources = listOf(
                StreamSource("https://ta-sg1.vidinfra.com/ta-sg1/97bf70b4-9756-4e85-9012-11a984082df0/master.m3u8", label = "1080p")
            )
        ),
        Channel(
            number = 51,
            id = "90s_kids_en",
            name = "90's Kids Nick (EN)",
            shortBadge = "90s",
            badgeColor = 0xFF8E24AA.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("90sKids.us@SD"),
            sources = listOf(
                StreamSource("https://jmp2.uk/plu-6452c814939a590008567a3b.m3u8", label = "Pluto TV EN")
            )
        ),
        Channel(
            number = 52,
            id = "moonbug_kids_en",
            name = "Moonbug Kids (EN)",
            shortBadge = "MOON",
            badgeColor = 0xFF00ACC1.toInt(),
            logoUrl = null,
            categories = setOf(ChannelCategory.KIDS_EN),
            epgId = null,
            iptvOrgIds = listOf("MoonbugKids.uk@SD"),
            sources = listOf(
                StreamSource("https://moonbug-rokuus.amagi.tv/playlist.m3u8", label = "1080p")
            )
        )
    )
}
