package com.tetoutou.ondes.ui.radio

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tetoutou.ondes.data.Loadable
import com.tetoutou.ondes.data.RadioBrowserApi
import com.tetoutou.ondes.data.Station
import com.tetoutou.ondes.data.loadCatching
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Country(val code: String?, val name: String)

data class Genre(val tag: String, val label: String, val colors: List<Color>)

data class RadioUiState(
    val query: String = "",
    val country: Country,
    val genre: Genre? = null,
    val stations: Loadable<List<Station>> = Loadable.Loading,
) {
    val sectionTitle: String
        get() = when {
            query.isNotBlank() -> "Résultats pour « $query »"
            genre != null -> "${genre.label} · ${country.name}"
            else -> "Les plus écoutées · ${country.name}"
        }
}

class RadioViewModel(private val api: RadioBrowserApi, defaultCountry: String) : ViewModel() {

    val countries = listOf(
        Country("FR", "France"),
        Country("BE", "Belgique"),
        Country("CH", "Suisse"),
        Country("CA", "Canada"),
        Country("LU", "Luxembourg"),
        Country("GB", "Royaume-Uni"),
        Country("US", "États-Unis"),
        Country("DE", "Allemagne"),
        Country("ES", "Espagne"),
        Country("IT", "Italie"),
        Country("PT", "Portugal"),
        Country("NL", "Pays-Bas"),
        Country("BR", "Brésil"),
        Country("JP", "Japon"),
        Country(null, "Monde entier"),
    )

    val genres = listOf(
        Genre("pop", "Pop", listOf(Color(0xFFFF5E7E), Color(0xFFFF9A5E))),
        Genre("rock", "Rock", listOf(Color(0xFFEF4444), Color(0xFF7C2D12))),
        Genre("news", "Info", listOf(Color(0xFF3B82F6), Color(0xFF1E3A8A))),
        Genre("jazz", "Jazz", listOf(Color(0xFFF59E0B), Color(0xFF92400E))),
        Genre("electronic", "Électro", listOf(Color(0xFF8B5CF6), Color(0xFF06B6D4))),
        Genre("classical", "Classique", listOf(Color(0xFFA78BFA), Color(0xFF4C1D95))),
        Genre("hip hop", "Hip-hop", listOf(Color(0xFF10B981), Color(0xFF064E3B))),
        Genre("talk", "Débats", listOf(Color(0xFF0EA5E9), Color(0xFF6366F1))),
        Genre("chillout", "Chill", listOf(Color(0xFF2DD4BF), Color(0xFF0F766E))),
        Genre("80s", "Années 80", listOf(Color(0xFFEC4899), Color(0xFF7C3AED))),
        Genre("soul", "Soul & Funk", listOf(Color(0xFFF97316), Color(0xFFBE185D))),
        Genre("reggae", "Reggae", listOf(Color(0xFF22C55E), Color(0xFFEAB308))),
        Genre("metal", "Metal", listOf(Color(0xFF52525B), Color(0xFF18181B))),
        Genre("sport", "Sport", listOf(Color(0xFF84CC16), Color(0xFF15803D))),
        Genre("world", "Musiques du monde", listOf(Color(0xFFFB923C), Color(0xFF0891B2))),
    )

    private val _state = MutableStateFlow(
        RadioUiState(country = countries.firstOrNull { it.code == defaultCountry } ?: countries.first())
    )
    val state: StateFlow<RadioUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
        load(debounceMs = 450)
    }

    fun setCountry(country: Country) {
        _state.update { it.copy(country = country) }
        load()
    }

    fun toggleGenre(genre: Genre) {
        _state.update { it.copy(genre = if (it.genre == genre) null else genre, query = "") }
        load()
    }

    fun retry() = load()

    private fun load(debounceMs: Long = 0) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (debounceMs > 0) delay(debounceMs)
            _state.update { it.copy(stations = Loadable.Loading) }
            val s = _state.value
            val result = loadCatching {
                when {
                    s.query.isNotBlank() -> api.search(s.query.trim(), s.country.code)
                    s.genre != null -> api.byTag(s.genre.tag, s.country.code)
                    else -> api.top(s.country.code)
                }
            }
            _state.update { it.copy(stations = result) }
        }
    }
}
