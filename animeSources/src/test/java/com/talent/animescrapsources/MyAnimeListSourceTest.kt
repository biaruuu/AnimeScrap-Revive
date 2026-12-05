package com.talent.animescrapsources

import com.google.gson.JsonParser
import com.talent.animescrapsources.animesources.AniListSource
import com.talent.animescrapsources.animesources.MyAnimeListSource
import org.junit.Assert.assertEquals
import org.junit.Test

class MyAnimeListSourceTest {
    private val source = MyAnimeListSource({ "" }, AniListSource())
    private fun json(text: String) = JsonParser.parseString(text).asJsonObject

    @Test
    fun parsesList() {
        val list = source.parseList(
            json("""{"data":[{"node":{"id":1,"title":"A","main_picture":{"medium":"m","large":"l"}}},{"node":{"id":2,"title":"B"}}]}""")
        )
        assertEquals(listOf("A", "B"), list.map { it.animeName })
        assertEquals("l", list[0].animeImageURL)
        assertEquals("https://myanimelist.net/anime/2", list[1].animeLink)
    }

    @Test
    fun parsesDetailsWithMissingFields() {
        val details = source.parseDetails(5, json("""{"id":5,"title":"C","num_episodes":0,"media_type":"tv"}"""), emptyList())
        assertEquals("C", details.animeName)
        assertEquals("TV", details.animeInfo)
        assertEquals("https://myanimelist.net/anime/5", details.pageLink.url)
    }
}
