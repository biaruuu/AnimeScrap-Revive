package com.talent.animescrap.ui.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.talent.animescrap_common.model.SimpleAnime
import com.talent.animescrap.repo.AnimeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val animeRepository: AnimeRepository
) : ViewModel() {
    private val _searchedAnimeList = MutableLiveData<ArrayList<SimpleAnime>>()
    val searchedAnimeList: LiveData<ArrayList<SimpleAnime>> = _searchedAnimeList

    private var searchJob: Job? = null

    fun searchAnime(searchUrl: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            // Wait for typing to pause so the API rate limit is not hit.
            delay(600)
            withContext(Dispatchers.IO) {
                animeRepository.searchAnimeFromSite(searchUrl).apply {
                    _searchedAnimeList.postValue(this@apply)
                }
            }
        }
    }
}