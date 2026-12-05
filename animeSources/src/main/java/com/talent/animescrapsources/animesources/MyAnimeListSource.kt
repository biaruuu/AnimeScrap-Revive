package com.talent.animescrapsources.animesources

import com.google.gson.JsonObject
import com.talent.animescrap_common.model.AnimeDetails
import com.talent.animescrap_common.model.SimpleAnime
import com.talent.animescrap_common.model.WatchLink
import com.talent.animescrap_common.source.AnimeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import java.util.Calendar

/**
 * Official MyAnimeList API v2: https://myanimelist.net/apiconfig/references/api/v2
 * Needs a Client ID, which the user enters in Settings.
 */
class MyAnimeListSource(
    private val clientId: () -> String,
    private val aniList: AniListSource
) : AnimeSource {
    private val apiUrl = "https://api.myanimelist.net/v2"

    private fun get(path: String, params: Map<String, String>): JsonObject {
        val id = clientId()
        require(id.isNotEmpty()) { "MyAnimeList Client ID is not set" }
        val url = "$apiUrl/$path".toHttpUrl().newBuilder()
        params.forEach { (key, value) -> url.addQueryParameter(key, value) }
        return fetchJson(Request.Builder().url(url.build()).header("X-MAL-CLIENT-ID", id).build())
    }

    override suspend fun trendingAnime(): ArrayList<SimpleAnime> = withContext(Dispatchers.IO) {
        parseList(get("anime/ranking", mapOf("ranking_type" to "airing", "limit" to "50")))
    }

    /** MyAnimeList has no recent episode feed, so this shows the current season. */
    override suspend fun latestAnime(): ArrayList<SimpleAnime> = withContext(Dispatchers.IO) {
        val now = Calendar.getInstance()
        val season = listOf("winter", "spring", "summer", "fall")[now.get(Calendar.MONTH) / 3]
        parseList(
            get(
                "anime/season/${now.get(Calendar.YEAR)}/$season",
                mapOf("sort" to "anime_num_list_users", "limit" to "50")
            )
        )
    }

    override suspend fun searchAnime(searchedText: String): ArrayList<SimpleAnime> =
        withContext(Dispatchers.IO) {
            // The API rejects queries longer than 64 characters.
            parseList(get("anime", mapOf("q" to searchedText.take(64), "limit" to "30")))
        }

    override suspend fun animeDetails(contentLink: String): AnimeDetails =
        withContext(Dispatchers.IO) {
            val id = contentLink.trimEnd('/').substringAfterLast('/').toInt()
            val anime = get(
                "anime/$id",
                mapOf("fields" to "title,main_picture,alternative_titles,synopsis,media_type,status,num_episodes,mean,start_season,genres")
            )
            val links = try {
                aniList.streamingLinksForMalId(id)
            } catch (e: Exception) {
                emptyList()
            }
            parseDetails(id, anime, links)
        }

    internal fun parseList(response: JsonObject): ArrayList<SimpleAnime> = ArrayList(
        response.objects("data").mapNotNull { it.obj("node") }.map {
            SimpleAnime(
                it.text("title") ?: "Untitled",
                picture(it),
                "https://myanimelist.net/anime/${it.text("id")}"
            )
        }
    )

    internal fun parseDetails(id: Int, anime: JsonObject, links: List<WatchLink>): AnimeDetails {
        val info = listOfNotNull(
            anime.text("media_type")?.let { if (it.length <= 3) it.uppercase() else prettify(it) },
            anime.obj("start_season")?.text("year"),
            anime.text("status")?.let { prettify(it) },
            anime.text("num_episodes")?.takeIf { it != "0" }?.let { "$it episodes" },
            anime.text("mean")?.let { "Score $it" },
            anime.objects("genres").mapNotNull { it.text("name") }.joinToString().takeIf { it.isNotEmpty() }
        ).joinToString(" • ")

        return AnimeDetails(
            animeName = anime.obj("alternative_titles")?.text("en") ?: anime.text("title") ?: "Untitled",
            animeDesc = anime.text("synopsis") ?: "No synopsis available.",
            animeCover = picture(anime),
            animeInfo = info,
            pageLink = WatchLink("View on MyAnimeList", "https://myanimelist.net/anime/$id"),
            watchLinks = links
        )
    }

    private fun picture(anime: JsonObject): String =
        anime.obj("main_picture")?.let { it.text("large") ?: it.text("medium") }.orEmpty()
}
