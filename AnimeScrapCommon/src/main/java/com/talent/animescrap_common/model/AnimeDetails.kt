package com.talent.animescrap_common.model

data class AnimeDetails(
    val animeName: String,
    val animeDesc: String,
    val animeCover: String,
    val animeInfo: String,
    val pageLink: WatchLink,
    val watchLinks: List<WatchLink>
)

data class WatchLink(
    val label: String,
    val url: String
)
