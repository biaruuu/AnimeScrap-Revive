package com.talent.animescrapsources

import android.content.Context
import androidx.preference.PreferenceManager
import com.talent.animescrap_common.source.AnimeSource
import com.talent.animescrapsources.animesources.AniListSource
import com.talent.animescrapsources.animesources.MyAnimeListSource

class SourceSelector(context: Context) {
    private val preferences = PreferenceManager.getDefaultSharedPreferences(context)
    private val aniList = AniListSource()

    val sourceMap: Map<String, AnimeSource> = mapOf(
        ANILIST to aniList,
        MYANIMELIST to MyAnimeListSource(
            clientId = { preferences.getString(MAL_CLIENT_ID_KEY, "").orEmpty().trim() },
            aniList = aniList
        )
    )

    fun getSelectedSource(selectedSource: String): AnimeSource =
        sourceMap[selectedSource] ?: aniList

    companion object {
        const val ANILIST = "anilist"
        const val MYANIMELIST = "myanimelist"
        const val SOURCE_KEY = "source"
        const val MAL_CLIENT_ID_KEY = "mal_client_id"

        val displayNames = mapOf(ANILIST to "AniList", MYANIMELIST to "MyAnimeList")

        /** Replaces a missing or no longer supported saved source with AniList. */
        fun ensureValidSource(context: Context) {
            val preferences = PreferenceManager.getDefaultSharedPreferences(context)
            if (preferences.getString(SOURCE_KEY, null) !in displayNames.keys) {
                preferences.edit().putString(SOURCE_KEY, ANILIST).apply()
            }
        }
    }
}
