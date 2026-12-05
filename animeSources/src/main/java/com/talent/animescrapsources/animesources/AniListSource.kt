package com.talent.animescrapsources.animesources

import com.google.gson.JsonObject
import com.talent.animescrap_common.model.AnimeDetails
import com.talent.animescrap_common.model.SimpleAnime
import com.talent.animescrap_common.model.WatchLink
import com.talent.animescrap_common.source.AnimeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** AniList GraphQL API: https://docs.anilist.co */
class AniListSource : AnimeSource {
    private val apiUrl = "https://graphql.anilist.co"
    private val listFields = "id isAdult title { romaji english } coverImage { large }"

    private fun query(query: String, variables: JsonObject): JsonObject {
        val payload = JsonObject().apply {
            addProperty("query", query)
            add("variables", variables)
        }
        val request = Request.Builder()
            .url(apiUrl)
            .header("Accept", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()
        return fetchJson(request).obj("data") ?: error("AniList returned no data")
    }

    override suspend fun trendingAnime(): ArrayList<SimpleAnime> = withContext(Dispatchers.IO) {
        val data = query(
            "query { Page(perPage: 50) { media(type: ANIME, sort: TRENDING_DESC, isAdult: false) { $listFields } } }",
            JsonObject()
        )
        toList(data.obj("Page")!!.objects("media"))
    }

    /** Anime whose episodes aired most recently. */
    override suspend fun latestAnime(): ArrayList<SimpleAnime> = withContext(Dispatchers.IO) {
        val data = query(
            "query (\$now: Int) { Page(perPage: 50) { airingSchedules(airingAt_lesser: \$now, sort: TIME_DESC) { media { $listFields } } } }",
            JsonObject().apply { addProperty("now", System.currentTimeMillis() / 1000) }
        )
        toList(data.obj("Page")!!.objects("airingSchedules").mapNotNull { it.obj("media") })
    }

    override suspend fun searchAnime(searchedText: String): ArrayList<SimpleAnime> =
        withContext(Dispatchers.IO) {
            val data = query(
                "query (\$search: String) { Page(perPage: 30) { media(search: \$search, type: ANIME, isAdult: false) { $listFields } } }",
                JsonObject().apply { addProperty("search", searchedText) }
            )
            toList(data.obj("Page")!!.objects("media"))
        }

    override suspend fun animeDetails(contentLink: String): AnimeDetails =
        withContext(Dispatchers.IO) {
            val id = contentLink.trimEnd('/').substringAfterLast('/').toInt()
            val media = query(
                "query (\$id: Int) { Media(id: \$id, type: ANIME) { title { romaji english } description(asHtml: false) " +
                        "coverImage { extraLarge large } format status episodes averageScore seasonYear genres siteUrl " +
                        "externalLinks { site url type language isDisabled } } }",
                JsonObject().apply { addProperty("id", id) }
            ).obj("Media")!!

            val info = listOfNotNull(
                media.text("format")?.let { if (it.length <= 3) it else prettify(it) },
                media.text("seasonYear"),
                media.text("status")?.let { prettify(it) },
                media.text("episodes")?.let { "$it episodes" },
                media.text("averageScore")?.let { "Score $it%" },
                media.value("genres")?.asJsonArray?.joinToString { it.asString }?.takeIf { it.isNotEmpty() }
            ).joinToString(" • ")

            AnimeDetails(
                animeName = title(media),
                animeDesc = media.text("description")?.let { htmlToText(it) } ?: "No synopsis available.",
                animeCover = media.obj("coverImage")?.let { it.text("extraLarge") ?: it.text("large") }.orEmpty(),
                animeInfo = info,
                pageLink = WatchLink("View on AniList", media.text("siteUrl") ?: "https://anilist.co/anime/$id"),
                watchLinks = streamingLinks(media)
            )
        }

    /** Official streaming services AniList lists for a MyAnimeList ID. */
    internal fun streamingLinksForMalId(malId: Int): List<WatchLink> {
        val data = query(
            "query (\$idMal: Int) { Media(idMal: \$idMal, type: ANIME) { externalLinks { site url type language isDisabled } } }",
            JsonObject().apply { addProperty("idMal", malId) }
        )
        return data.obj("Media")?.let { streamingLinks(it) } ?: emptyList()
    }

    private fun streamingLinks(media: JsonObject): List<WatchLink> =
        media.objects("externalLinks")
            .filter { it.text("type") == "STREAMING" && it.value("isDisabled")?.asBoolean != true }
            .mapNotNull { link ->
                val url = link.text("url") ?: return@mapNotNull null
                val site = link.text("site") ?: return@mapNotNull null
                val language = link.text("language")?.let { " ($it)" }.orEmpty()
                WatchLink("Watch on $site$language", url)
            }
            .distinctBy { it.url }

    private fun title(media: JsonObject): String {
        val title = media.obj("title")
        return title?.text("english") ?: title?.text("romaji") ?: "Untitled"
    }

    private fun toList(media: List<JsonObject>): ArrayList<SimpleAnime> = ArrayList(
        media.filter { it.value("isAdult")?.asBoolean != true }
            .distinctBy { it.text("id") }
            .map {
                SimpleAnime(
                    title(it),
                    it.obj("coverImage")?.text("large").orEmpty(),
                    "https://anilist.co/anime/${it.text("id")}"
                )
            }
    )
}
