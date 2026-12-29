package com.rockzz.music.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rockzz.music.data.MusicRepository
import com.rockzz.music.data.local.SearchPreferences
import com.rockzz.music.domain.model.SearchFilter
import com.rockzz.music.domain.model.SearchResults
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val filter: SearchFilter = SearchFilter.ALL,
    val isLoading: Boolean = false,
    val results: SearchResults = SearchResults(),
    val error: String? = null,
    val hasSearched: Boolean = false
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val searchPreferences: SearchPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    val recentSearches: StateFlow<List<String>> = searchPreferences.recentSearches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var searchJob: Job? = null

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(query = newQuery, error = null) }
        searchJob?.cancel()

        val trimmed = newQuery.trim()
        if (trimmed.isBlank()) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    results = SearchResults(),
                    hasSearched = false,
                    error = null
                )
            }
            return
        }

        val filter = _uiState.value.filter
        searchJob = viewModelScope.launch {
            delay(LIVE_SEARCH_DEBOUNCE_MS)
            executeSearch(trimmed, filter, saveToHistory = false)
        }
    }

    fun selectFilter(filter: SearchFilter) {
        _uiState.update { it.copy(filter = filter) }
        val trimmed = _uiState.value.query.trim()
        if (trimmed.isNotBlank()) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch {
                executeSearch(trimmed, filter, saveToHistory = false)
            }
        }
    }

    fun performSearch() {
        val query = _uiState.value.query.trim()
        if (query.isBlank()) return
        val filter = _uiState.value.filter

        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executeSearch(query, filter, saveToHistory = true)
        }
    }

    fun searchImmediately(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        _uiState.update { it.copy(query = trimmed, error = null) }
        val filter = _uiState.value.filter

        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executeSearch(trimmed, filter, saveToHistory = true)
        }
    }

    fun saveCurrentQueryToHistory() {
        val trimmed = _uiState.value.query.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            searchPreferences.addSearch(trimmed)
        }
    }

    fun removeRecentSearch(query: String) {
        viewModelScope.launch {
            searchPreferences.removeSearch(query)
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            searchPreferences.clearAll()
        }
    }

    private suspend fun executeSearch(
        query: String,
        filter: SearchFilter,
        saveToHistory: Boolean
    ) {
        _uiState.update { it.copy(isLoading = true, error = null, hasSearched = true) }
        if (saveToHistory) {
            searchPreferences.addSearch(query)
        }
        musicRepository.search(query, filter)
            .onSuccess { results ->
                _uiState.update { it.copy(isLoading = false, results = results) }
            }
            .onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = err.message ?: "Search failed"
                    )
                }
            }
    }

    companion object {
        private const val LIVE_SEARCH_DEBOUNCE_MS = 350L
    }
}
