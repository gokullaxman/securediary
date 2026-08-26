package com.example.securediary.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.securediary.data.local.entity.EntryEntity
import com.example.securediary.data.repository.EntryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

data class SearchResultItem(
    val id: Long,
    val date: LocalDate,
    val title: String,
    val excerpt: String,
    val matchedTerm: String,
    val mood: com.example.securediary.data.local.entity.Mood?
)

data class SearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val results: List<SearchResultItem> = emptyList(),
    val hasSearched: Boolean = false
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val entryRepository: EntryRepository
) : ViewModel() {

    private val _queryFlow = MutableStateFlow("")
    val queryFlow: StateFlow<String> = _queryFlow.asStateFlow()

    private val _isSearching = MutableStateFlow(false)

    val uiState: StateFlow<SearchUiState> = _queryFlow
        .debounce(250)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            val trimmed = query.trim()
            if (trimmed.isBlank()) {
                _isSearching.value = false
                flowOf(SearchUiState(query = query, results = emptyList(), hasSearched = false, isSearching = false))
            } else {
                _isSearching.value = true
                entryRepository.searchEntries(trimmed).map { entries ->
                    _isSearching.value = false
                    val items = entries.map { entry ->
                        createSearchResultItem(entry, trimmed)
                    }
                    SearchUiState(
                        query = query,
                        results = items,
                        hasSearched = true,
                        isSearching = false
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = SearchUiState()
        )

    fun onQueryChanged(newQuery: String) {
        _queryFlow.value = newQuery
    }

    fun onClearQuery() {
        _queryFlow.value = ""
    }

    private fun createSearchResultItem(entry: EntryEntity, query: String): SearchResultItem {
        val lowerContent = entry.content.lowercase()
        val lowerQuery = query.lowercase()
        val matchIndex = lowerContent.indexOf(lowerQuery)

        val excerpt = if (matchIndex >= 0) {
            val start = max(0, matchIndex - 35)
            val end = min(entry.content.length, matchIndex + query.length + 45)
            val prefix = if (start > 0) "…" else ""
            val suffix = if (end < entry.content.length) "…" else ""
            "$prefix${entry.content.substring(start, end).trim()}$suffix"
        } else if (entry.content.isNotBlank()) {
            val end = min(entry.content.length, 80)
            "${entry.content.substring(0, end).trim()}${if (entry.content.length > 80) "…" else ""}"
        } else {
            "No content"
        }

        return SearchResultItem(
            id = entry.id,
            date = entry.date,
            title = entry.title,
            excerpt = excerpt,
            matchedTerm = query,
            mood = entry.mood
        )
    }
}
