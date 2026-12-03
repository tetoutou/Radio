package com.tetoutou.ondes.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Une station de l'annuaire libre Radio Browser (https://www.radio-browser.info). */
@Serializable
data class Station(
    val stationuuid: String,
    val name: String = "",
    @SerialName("url_resolved") val urlResolved: String = "",
    val url: String = "",
    val favicon: String = "",
    val tags: String = "",
    val country: String = "",
    val countrycode: String = "",
    val language: String = "",
    val codec: String = "",
    val bitrate: Int = 0,
    val votes: Int = 0,
    val clickcount: Int = 0,
    val homepage: String = "",
) {
    val streamUrl: String get() = urlResolved.ifBlank { url }
    val tagList: List<String>
        get() = tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    val displayName: String get() = name.trim().ifBlank { "Station sans nom" }
}

@Serializable
data class Podcast(
    val id: Long,
    val title: String,
    val author: String = "",
    val artworkUrl: String = "",
    val feedUrl: String = "",
    val genre: String = "",
)

@Serializable
data class Episode(
    val id: String,
    val title: String,
    val description: String = "",
    val audioUrl: String,
    val pubDate: Long? = null,
    val durationSec: Long? = null,
    val imageUrl: String? = null,
    val podcastId: Long = 0,
    val podcastTitle: String = "",
)

data class PodcastFeed(
    val podcast: Podcast,
    val description: String,
    val episodes: List<Episode>,
)

@Serializable
data class EpisodeProgress(
    val positionMs: Long,
    val durationMs: Long,
    val finished: Boolean = false,
) {
    val fraction: Float
        get() = if (finished) 1f else if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}
