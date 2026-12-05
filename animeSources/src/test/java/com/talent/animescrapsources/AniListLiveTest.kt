package com.talent.animescrapsources

import com.talent.animescrapsources.animesources.AniListSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Calls the real AniList API. Runs only when LIVE_API_TEST is set. */
class AniListLiveTest {
    @Test
    fun listsSearchAndDetailsLoad() = runBlocking {
        assumeTrue(System.getenv("LIVE_API_TEST") != null)
        val source = AniListSource()
        val trending = source.trendingAnime()
        assertTrue(trending.isNotEmpty())
        assertTrue(source.latestAnime().isNotEmpty())
        assertTrue(source.searchAnime("frieren").isNotEmpty())
        val details = source.animeDetails("https://anilist.co/anime/154587")
        assertTrue(details.animeName.isNotBlank())
        assertTrue(details.watchLinks.isNotEmpty())
        println("LIVE OK: ${trending.size} trending, ${details.animeName}, ${details.watchLinks.map { it.label }}")
    }
}
