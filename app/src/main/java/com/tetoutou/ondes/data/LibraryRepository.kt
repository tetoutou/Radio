package com.tetoutou.ondes.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.encodeToString

/** Favoris, abonnements, historique et progression d'écoute, stockés localement. */
class LibraryRepository(context: Context) {

    private val prefs = context.getSharedPreferences("library", Context.MODE_PRIVATE)

    private val _favorites = MutableStateFlow(read<List<Station>>(KEY_FAVORITES).orEmpty())
    val favorites: StateFlow<List<Station>> = _favorites.asStateFlow()

    private val _recents = MutableStateFlow(read<List<Station>>(KEY_RECENTS).orEmpty())
    val recents: StateFlow<List<Station>> = _recents.asStateFlow()

    private val _subscriptions = MutableStateFlow(read<List<Podcast>>(KEY_SUBSCRIPTIONS).orEmpty())
    val subscriptions: StateFlow<List<Podcast>> = _subscriptions.asStateFlow()

    private val _progress = MutableStateFlow(read<Map<String, EpisodeProgress>>(KEY_PROGRESS).orEmpty())
    val progress: StateFlow<Map<String, EpisodeProgress>> = _progress.asStateFlow()

    fun isFavorite(uuid: String) = _favorites.value.any { it.stationuuid == uuid }

    fun toggleFavorite(station: Station) {
        _favorites.update { list ->
            if (list.any { it.stationuuid == station.stationuuid }) list.filterNot { it.stationuuid == station.stationuuid }
            else listOf(station) + list
        }
        write(KEY_FAVORITES, _favorites.value)
    }

    fun addRecent(station: Station) {
        _recents.update { list -> (listOf(station) + list.filterNot { it.stationuuid == station.stationuuid }).take(20) }
        write(KEY_RECENTS, _recents.value)
    }

    fun isSubscribed(id: Long) = _subscriptions.value.any { it.id == id }

    fun toggleSubscription(podcast: Podcast) {
        _subscriptions.update { list ->
            if (list.any { it.id == podcast.id }) list.filterNot { it.id == podcast.id }
            else listOf(podcast) + list
        }
        write(KEY_SUBSCRIPTIONS, _subscriptions.value)
    }

    fun progressOf(episodeId: String): EpisodeProgress? = _progress.value[episodeId]

    fun saveProgress(episodeId: String, positionMs: Long, durationMs: Long) {
        if (durationMs <= 0) return
        val finished = positionMs >= durationMs - 20_000
        val entry = EpisodeProgress(if (finished) 0 else positionMs, durationMs, finished)
        _progress.update { map ->
            // On garde au plus 500 entrées.
            val trimmed = if (map.size > 500) map.entries.drop(map.size - 500).associate { it.key to it.value } else map
            trimmed + (episodeId to entry)
        }
        write(KEY_PROGRESS, _progress.value)
    }

    private inline fun <reified T> read(key: String): T? =
        prefs.getString(key, null)?.let { runCatching { AppJson.decodeFromString<T>(it) }.getOrNull() }

    private inline fun <reified T> write(key: String, value: T) {
        prefs.edit().putString(key, AppJson.encodeToString(value)).apply()
    }

    private companion object {
        const val KEY_FAVORITES = "favorites"
        const val KEY_RECENTS = "recents"
        const val KEY_SUBSCRIPTIONS = "subscriptions"
        const val KEY_PROGRESS = "progress"
    }
}
