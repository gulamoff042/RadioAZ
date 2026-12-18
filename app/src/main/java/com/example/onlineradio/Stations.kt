package com.example.onlineradio

import android.content.Context
import androidx.annotation.DrawableRes

/**
 * A radio station entry. [logo] is optional: stations without a bundled logo
 * get a generated monogram tile in the UI.
 */
data class Station(
    val id: String,
    val name: String,
    val subtitle: String,
    val url: String,
    @DrawableRes val logo: Int? = null,
    /** ISO-ish country code used by the catalogue filter: AZ, TR, RU. */
    val country: String = "AZ",
)

/** Country buckets used by the station filter pills. */
object StationCountries {
    const val AZ = "AZ"
    const val TR = "TR"
    const val RU = "RU"
}

data class TvPlaylist(
    val id: String,
    val name: String,
    val url: String = "",
    val builtIn: Boolean = false,
    /** Bundled channel list: when present, no network request is needed. */
    val channels: List<TvChannel>? = null,
)

data class TvChannel(
    val name: String,
    val url: String,
)

object StationCatalog {

    val stations: List<Station> = listOf(
        Station("naz", "NAZ Radio", "Bakı", "https://s2.myradiostream.com:5286/listen.mp3", R.drawable.naz),
        Station("europa_plus", "Europa Plus", "Bakı", "https://ep128.hostingradio.ru:8030/ep128?type=.mp3", R.drawable.europa_plus),
        Station("tmb", "TMB 100.5 FM", "100.5 FM", "https://s39.myradiostream.com:5458/listen.mp3", R.drawable.tmb_100_5),
        Station("enerji", "Radio Enerji", "Antenn 101.1 FM", "https://icecast.livetv.az/antennfm", R.drawable.enerji),
        Station("xezer", "Xəzər FM", "103 FM", "https://s40.myradiostream.com:22546/listen.mp3", R.drawable.xezer),
        Station("araz", "Araz FM", "103.3 FM", "http://s14.myradiostream.com:30454/listen.mp3", R.drawable.araz_103_3),
        Station("media_fm", "Media FM", "105.5 FM", "https://icecast.livetv.az/mediafm", R.drawable.media_fm),
        Station("fm_106_3", "Radio 106.3", "106.3 FM", "https://audiostr.atv.az/106.3fm", R.drawable.fm_106_3),
        Station("avto", "Avto FM", "107.7 FM", "https://live.dinle.az/avtofm", R.drawable.avto_107_7),
        Station("ictimai", "İctimai Radio", "90 FM", "https://stream.itv.az/rtmp:/radio/playlist.m3u8", R.drawable.ictimai_90),
        Station("space", "Space FM", "104 FM", "https://stream.zeno.fm/rxzd8t0l1ivvv", R.drawable.space),
        Station("autolife", "AutoLife Radio", "Avto radio", "https://radio.autoliferadio.com:8005/radio", R.drawable.autolife),
        Station("antiradio", "AntiRadio", "Alternativ", "https://stream.antiradio.net/radio/8000/web", R.drawable.antiradio),
        Station("baku_retro", "Baku Retro FM", "Retro", "https://stream.bakuradioalliance.az/retrofm", R.drawable.baku_retro),
        Station("retro_89", "Retro FM", "89 FM", "https://radio.telesmart.az/listen/retro_fm/radio.mp3", R.drawable.retro_89),
        Station("planet", "Planet FM", "88.7 FM", "https://live.dinle.az/planetfm", R.drawable.planet_fm),
        Station("yalniz", "Yalnız FM", "Bakı", "https://listen.radioking.com/radio/103396/stream/142219", null),
        Station("jukebox", "Baku Jukebox", "Retro hitlər", "http://188.227.222.68:8001/bkjbox", null),
        Station("hit_fm", "Hit FM", "97 FM", "https://stream.bakuradioalliance.az/hitfm", R.drawable.hit_fm),
        Station("radio_plus", "Radio Plus", "Bakı", "https://radio.telesmart.az/listen/radio_plus/radio.mp3", R.drawable.radio_plus),
        Station("saglam", "Sağlam Radio", "Sağlamlıq", "https://s24.myradiostream.com:17446/listen.mp3", R.drawable.saglam),
        Station("kepaz", "Kəpəz FM", "Gəncə 93.3 FM", "http://85.132.78.122:3344/now", R.drawable.kepez),
        Station("business", "Business Radio", "Biznes", "https://listen7.myradio24.com/bosscomaz", R.drawable.business),
        Station("asan", "ASAN Radio", "Xəbər", "http://94.20.74.206:4448/stream1", R.drawable.asan),
        Station("vaten", "Radio Vətən", "Vətənpərvərlik", "https://radio.telesmart.az/listen/radioveten/radio.mp3", null),
        Station("ysf", "Radio YSF", "Mədəniyyət", "https://icecast.livetv.az/yusif", R.drawable.radio_ysf),
        Station("yurd", "Yurd FM", "Bakı", "https://restreamer.livetv.az/yurdfm.index.m3u8", R.drawable.yurd_fm),

        // Turkish music stations
        Station("tr_powerpop", "Power POP", "Türkiyə · pop", "https://listen.powerapp.com.tr/powerpop/128/chunks.m3u8", R.drawable.tr_powerpop, StationCountries.TR),
        Station("tr_powerturk", "PowerTürk", "Türkiyə · pop", "https://live.powerapp.com.tr/powerturk/abr/powerturk/128/playlist.m3u8", R.drawable.tr_powerturk, StationCountries.TR),
        Station("tr_kralpop", "Kral Pop", "Türkiyə · pop", "https://ssldyg.radyotvonline.com/smil/smil:kralpop.smil/playlist.m3u8", R.drawable.tr_kralpop, StationCountries.TR),
        Station("tr_alemfm", "Alem FM", "Türkiyə · pop", "https://turkmedya.radyotvonline.net/alemfmaac", R.drawable.tr_alemfm, StationCountries.TR),
        Station("tr_virgin", "Virgin Radio", "Türkiyə · rock", "https://playerservices.streamtheworld.com/api/livestream-redirect/VIRGIN_RADIO_SC", R.drawable.tr_virgin, StationCountries.TR),
        Station("tr_superfm", "Süper FM", "Türkiyə · hit", "https://playerservices.streamtheworld.com/api/livestream-redirect/SUPER_FM_SC", R.drawable.tr_superfm, StationCountries.TR),
        Station("tr_metrofm", "Metro FM", "Türkiyə · pop", "https://playerservices.streamtheworld.com/api/livestream-redirect/METRO_FM_SC", R.drawable.tr_metrofm, StationCountries.TR),
        Station("tr_slowturk", "SlowTürk", "Türkiyə · slow", "https://stream.radyotvonline.net/hls/play/slowturk.m3u8", R.drawable.tr_slowturk, StationCountries.TR),
        Station("tr_palnostalji", "Pal Nostalji", "Türkiyə · nostalji", "https://moondigitalmaster.radyotvonline.net/palnostalji/playlist.m3u8", R.drawable.tr_palnostalji, StationCountries.TR),
        Station("tr_fenomen", "Radyo Fenomen", "Türkiyə · hit", "https://live.radyofenomen.com/fenomen/128/icecast.audio", R.drawable.tr_fenomen, StationCountries.TR),
        Station("tr_joyturk", "JoyTürk Rock", "Türkiyə · rock", "https://playerservices.streamtheworld.com/api/livestream-redirect/JOYTURK_ROCK128AAC.aac", R.drawable.tr_joyturkrock, StationCountries.TR),
        Station("tr_showradyo", "Show Radyo", "Türkiyə · pop", "https://edge1.radyotvonline.net/shoutcast/play/showradyo", R.drawable.tr_showradyo, StationCountries.TR),

        // Russian music stations.
        // The Russian Media Group feeds (Русское Радио, DFM, Хит FM, Максимум, Relax FM)
        // only served advertising blocks / dead streams from this region, so those four
        // slots now use Radio Record's ad-free music channels.
        Station("ru_russian_hits", "Русские Хиты", "Россия · русский поп", "https://radiorecord.hostingradio.ru/russianhits96.aacp", R.drawable.ru_russian_hits, StationCountries.RU),
        Station("ru_record_main", "Record", "Россия · dance", "https://radiorecord.hostingradio.ru/rr_main96.aacp", R.drawable.ru_record_main, StationCountries.RU),
        Station("ru_bighits", "Big Hits", "Россия · танцевальные хиты", "https://radiorecord.hostingradio.ru/bighits96.aacp", R.drawable.ru_bighits, StationCountries.RU),
        Station("ru_record_rock", "Record Rock", "Россия · рок", "https://radiorecord.hostingradio.ru/rock96.aacp", R.drawable.ru_record_rock, StationCountries.RU),
        Station("ru_montecarlo", "Монте-Карло", "Россия · поп", "https://montecarlo.hostingradio.ru/montecarlo96.aacp", R.drawable.ru_montecarlo, StationCountries.RU),
        Station("ru_nashe", "Наше Радио", "Россия · рок", "https://nashe1.hostingradio.ru/nashe-128.mp3", R.drawable.ru_nashe, StationCountries.RU),
        Station("ru_record_rus", "Radio Record Russian", "Россия · русский микс", "https://radiorecord.hostingradio.ru/rus96.aacp", R.drawable.ru_record_rus, StationCountries.RU),
        Station("ru_shanson", "Радио Шансон", "Россия · шансон", "http://chanson.hostingradio.ru:8041/chanson256.mp3", R.drawable.ru_shanson, StationCountries.RU),
        Station("ru_vanya", "Радио Ваня", "Россия · поп", "https://icecast-radiovanya.cdnvideo.ru/radiovanya", R.drawable.ru_vanya, StationCountries.RU),
        Station("ru_retro80", "Ретро FM 80-е", "Россия · ретро", "http://retro80.hostingradio.ru:8025/retro80-128.mp3", R.drawable.ru_retro80, StationCountries.RU),
        Station("ru_chillout", "Chill-Out", "Россия · relax", "https://radiorecord.hostingradio.ru/chil96.aacp", R.drawable.ru_chillout, StationCountries.RU),
        Station("ru_record_naftalin", "Record Нафталин", "Россия · ретро", "https://radiorecord.hostingradio.ru/naft96.aacp", R.drawable.ru_record_naftalin, StationCountries.RU),
        Station("ru_record_remix", "Record Remix", "Россия · remix", "https://radiorecord.hostingradio.ru/rmx96.aacp", R.drawable.ru_record_remix, StationCountries.RU),
    )

    fun byId(id: String?): Station? = stations.firstOrNull { it.id == id }

    fun indexOf(station: Station): Int = stations.indexOfFirst { it.id == station.id }
}

object TvCatalog {

    /** Large public channel lists loaded on demand. */
    private const val RU_LIST = "https://ngrch.github.io/iptv/ru.m3u"
    private const val WORLD_LIST = "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8"


    /** Public broadcaster feeds that are free to watch. */
    val azerbaijan: List<TvChannel> = listOf(
        TvChannel("AzTV", "https://operativmm.az/tvs/az/stream9/index.m3u8"),
        TvChannel("ARB 24", "https://operativmm.az/tvs/arb24/stream/index.m3u8"),
        TvChannel("İctimai TV", "https://live.itv.az/itv.m3u8"),
        TvChannel("Baku TV", "https://rtmp.baku.tv/hls/bakutv.m3u8"),
        TvChannel("Kanal S", "https://lives.atv.az:5443/KANAL-S/streams/kanals.m3u8"),
        TvChannel("CBC Sport", "https://cbcsports-live.lg.mncdn.com/cbcsports_live/cbcsports/playlist.m3u8"),
        TvChannel("AzStar TV", "http://live.azstartv.com/azstar/smil:azstar.smil/playlist.m3u8"),
    )

    val turkey: List<TvChannel> = listOf(
        TvChannel("TRT 1", "https://tv-trt1.medya.trt.com.tr/master.m3u8"),
        TvChannel("TRT 2", "https://tv-trt2.medya.trt.com.tr/master.m3u8"),
        TvChannel("TRT Haber", "https://tv-trthaber.medya.trt.com.tr/master.m3u8"),
        TvChannel("TRT Spor", "https://tv-trtspor1.medya.trt.com.tr/master.m3u8"),
        TvChannel("TRT Çocuk", "https://tv-trtcocuk.medya.trt.com.tr/master.m3u8"),
        TvChannel("TRT Müzik", "https://tv-trtmuzik.medya.trt.com.tr/master.m3u8"),
        TvChannel("TRT Belgesel", "https://tv-trtbelgesel-dai.medya.trt.com.tr/master.m3u8"),
        TvChannel("TRT Avaz", "https://tv-trtavaz.medya.trt.com.tr/master.m3u8"),
        TvChannel("TRT Türk", "https://tv-trtturk.medya.trt.com.tr/master.m3u8"),
        TvChannel("TRT World", "https://tv-trtworld.medya.trt.com.tr/master.m3u8"),
    )

    /** Free ad-supported movie channels (FAST). */
    val movies: List<TvChannel> = listOf(
        TvChannel("MovieSphere", "https://moviesphereuk-samsunguk.amagi.tv/playlist.m3u8"),
        TvChannel("Gravitas Movies", "https://d6dg3ebeih71x.cloudfront.net/Gravitas_Movies.m3u8"),
        TvChannel("DUST", "https://dqi7ayt2o24fn.cloudfront.net/playlist.m3u8"),
        TvChannel("AMC Thrillers", "https://amc-rushbyamc-1-us.vizio.wurl.tv/playlist.m3u8"),
        TvChannel("24 Hour Free Movies", "https://d1j2u714xk898n.cloudfront.net/scheduler/scheduleMaster/145.m3u8"),
        TvChannel("ARTFLIX Classics", "https://amogonetworx-artflix-1-nl.samsung.wurl.tv/playlist.m3u8"),
        TvChannel("MyTime Movie Network", "https://appletree-mytimeau-samsung.amagi.tv/playlist.m3u8"),
        TvChannel(
            "Rakuten Family Movies",
            "https://b0d59c8c98974e708e5ccb9a27cdfdfc.mediatailor.eu-west-1.amazonaws.com/v1/master/0547f18649bd788bec7b67b746e47670f558b6b2/production-LiveChannel-6205/master.m3u8",
        ),
        TvChannel(
            "Cine Romantico",
            "https://d1si3n1st4nkgb.cloudfront.net/10502/88886011/hls/master.m3u8?ads.xumo_channelId=88886011",
        ),
        TvChannel("OuterSphere", "https://d3o593mz1glx8d.cloudfront.net/OuterSphere_US.m3u8"),
        TvChannel("Grjngo Western", "https://amogonetworx-grjngo-3-dk.samsung.wurl.tv/playlist.m3u8"),
        TvChannel(
            "Hallmark Movies",
            "https://dbrb49pjoymg4.cloudfront.net/v1/master/3fec3e5cac39a52b2132f9c66c83dae043dc17d4/prod_default_xumo-ams-aws/master.m3u8?ads.xumo_channelId=99991709",
        ),
    )

    /** Free Russian-language movie channels. */
    val russianMovies: List<TvChannel> = listOf(
        TvChannel("Кино 1", "http://kino-1.catcast.tv/content/38617/index.m3u8"),
        TvChannel("Кино Классика", "https://cityeden.catcast.tv/content/34185/index.m3u8"),
        TvChannel("Кино Арт", "https://cityeden.catcast.tv/content/38398/index.m3u8"),
        TvChannel("Кино Детектив", "https://cityeden.catcast.tv/content/41327/index.m3u8"),
        TvChannel("Кино Комедия", "https://cityeden.catcast.tv/content/41331/index.m3u8"),
        TvChannel("Кино Драма", "https://cityeden.catcast.tv/content/45269/index.m3u8"),
        TvChannel("Мировое кино", "https://fs.uplink.kz/mirovoe_kino/mono.m3u8?token=onlinetv"),
    )

    val builtIn: List<TvPlaylist> = listOf(
        TvPlaylist("az", "Azərbaycan", builtIn = true, channels = azerbaijan),
        TvPlaylist("tr", "Türkiyə", builtIn = true, channels = turkey),
        TvPlaylist("movies", "Kinolar", builtIn = true, channels = movies),
        TvPlaylist("movies_ru", "Кино RU", builtIn = true, channels = russianMovies),
        TvPlaylist("ru_ok", "Русские ✓", url = "asset://ru_working.m3u", builtIn = true),
        TvPlaylist("ru_tv", "Русские (все)", url = RU_LIST, builtIn = true),
        TvPlaylist("world_ok", "Мир ✓", url = "asset://world_working.m3u", builtIn = true),
        TvPlaylist("world", "Мир (все)", url = WORLD_LIST, builtIn = true),
    )
}

fun stationArtwork(context: Context, station: Station): ByteArray? {
    val res = station.logo ?: return null
    return try {
        context.resources.openRawResource(res).use { it.readBytes() }
    } catch (_: Exception) {
        null
    }
}

