package com.tetoutou.ondes.ui.podcast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tetoutou.ondes.data.Loadable
import com.tetoutou.ondes.data.Podcast
import com.tetoutou.ondes.data.PodcastApi
import com.tetoutou.ondes.data.PodcastFeed
import com.tetoutou.ondes.data.loadCatching
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PodcastsUiState(
    val query: String = "",
    val category: String? = null,
    val results: Loadable<List<Podcast>> = Loadable.Loading,
) {
    val sectionTitle: String
        get() = when {
            query.isNotBlank() -> "Résultats pour « $query »"
            category != null -> category
            else -> "Top podcasts"
        }
}

class PodcastsViewModel(private val api: PodcastApi) : ViewModel() {

    val categories = listOf(
        "Actualités", "Histoire", "Science", "Humour", "Société", "Culture",
        "Sport", "Technologie", "Économie", "Santé", "Fiction", "Musique", "Enfants",
    )

    private val _state = MutableStateFlow(PodcastsUiState())
    val state: StateFlow<PodcastsUiState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        load()
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query, category = null) }
        load(debounceMs = 450)
    }

    fun toggleCategory(category: String) {
        _state.update { it.copy(category = if (it.category == category) null else category, query = "") }
        load()
    }

    fun retry() = load()

    private fun load(debounceMs: Long = 0) {
        job?.cancel()
        job = viewModelScope.launch {
            if (debounceMs > 0) delay(debounceMs)
            _state.update { it.copy(results = Loadable.Loading) }
            val s = _state.value
            val result = loadCatching {
                when {
                    s.query.isNotBlank() -> api.search(s.query.trim())
                    s.category != null -> api.search(s.category)
                    else -> try {
                        api.top()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        api.search("podcast")
                    }
                }
            }
            _state.update { it.copy(results = result) }
        }
    }
}

class PodcastDetailViewModel(
    private val id: Long,
    private val api: PodcastApi,
    private val hint: Podcast?,
) : ViewModel() {

    val preview: Podcast? = api.cached(id) ?: hint

    private val _feed = MutableStateFlow<Loadable<PodcastFeed>>(Loadable.Loading)
    val feed: StateFlow<Loadable<PodcastFeed>> = _feed.asStateFlow()

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        viewModelScope.launch {
            _feed.value = Loadable.Loading
            _feed.value = loadCatching { api.feed(id, hint) }
        }
    }
}
