package com.example.data.remote

data class DemoPlaylistPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val badge: String,
    val url: String
)

object DemoPlaylists {
    val presets: List<DemoPlaylistPreset> = listOf(
        DemoPlaylistPreset(
            id = "iptv_org_global",
            name = "IPTV-Org Global TV",
            subtitle = "Thousands of free worldwide public channels",
            badge = "GLOBAL",
            url = "https://iptv-org.github.io/iptv/index.m3u"
        ),
        DemoPlaylistPreset(
            id = "world_iptv_romaxa",
            name = "World IPTV Collection",
            subtitle = "Curated international live TV streams",
            badge = "WORLD",
            url = "https://romaxa55.github.io/world_ip_tv/output/index.m3u"
        ),
        DemoPlaylistPreset(
            id = "iptv_org_english",
            name = "English Free TV",
            subtitle = "Fast-loading English public live streams",
            badge = "FAST",
            url = "https://iptv-org.github.io/iptv/languages/eng.m3u"
        ),
        DemoPlaylistPreset(
            id = "iptv_org_news",
            name = "World News Live",
            subtitle = "24/7 international news broadcasts",
            badge = "NEWS",
            url = "https://iptv-org.github.io/iptv/categories/news.m3u"
        ),
        DemoPlaylistPreset(
            id = "iptv_org_movies",
            name = "Free Movies & Cinema",
            subtitle = "Public free movie & entertainment channels",
            badge = "MOVIES",
            url = "https://iptv-org.github.io/iptv/categories/movies.m3u"
        )
    )
}
