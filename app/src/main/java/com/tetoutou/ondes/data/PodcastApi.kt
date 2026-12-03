package com.tetoutou.ondes.data

import kotlinx.serialization.Serializable
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Découverte de podcasts via l'API publique iTunes Search (sans clé) et le classement Apple,
 * puis lecture directe des flux RSS ouverts des podcasts.
 */
class PodcastApi(private val http: HttpClient, country: String) {

    private val country = country.lowercase()
    private val cache = ConcurrentHashMap<Long, Podcast>()

    fun cached(id: Long): Podcast? = cache[id]

    private fun remember(list: List<Podcast>): List<Podcast> {
        list.forEach { p ->
            val old = cache[p.id]
            cache[p.id] = if (old != null && p.feedUrl.isBlank()) p.copy(feedUrl = old.feedUrl) else p
        }
        return list
    }

    suspend fun top(): List<Podcast> {
        val url = "https://rss.applemarketingtools.com/api/v2/$country/podcasts/top/50/podcasts.json"
        val response = AppJson.decodeFromString<AppleTopResponse>(http.get(url))
        val list = response.feed.results.mapNotNull { e ->
            val id = e.id.toLongOrNull() ?: return@mapNotNull null
            Podcast(
                id = id,
                title = e.name,
                author = e.artistName,
                artworkUrl = e.artworkUrl100.replace("100x100", "600x600"),
                genre = e.genres.firstOrNull()?.name.orEmpty(),
            )
        }.distinctBy { it.id }
        if (list.isEmpty()) throw IOException("Classement indisponible")
        return remember(list)
    }

    suspend fun search(term: String): List<Podcast> {
        val url = "https://itunes.apple.com/search?media=podcast&entity=podcast&limit=60" +
            "&country=$country&term=${term.urlEncode()}"
        val response = AppJson.decodeFromString<ItunesResponse>(http.get(url))
        return remember(
            response.results
                .filter { it.collectionId != 0L && it.feedUrl.isNotBlank() }
                .map { it.toPodcast() }
                .distinctBy { it.id }
        )
    }

    private suspend fun lookup(id: Long): Podcast? {
        val response = AppJson.decodeFromString<ItunesResponse>(
            http.get("https://itunes.apple.com/lookup?id=$id&entity=podcast")
        )
        return response.results.firstOrNull { it.collectionId != 0L }?.toPodcast()?.also { cache[id] = it }
    }

    suspend fun feed(id: Long, hint: Podcast? = null): PodcastFeed {
        val known = cache[id] ?: hint
        val p: Podcast = if (known != null && known.feedUrl.isNotBlank()) {
            known
        } else {
            val found = lookup(id) ?: throw IOException("Podcast introuvable")
            known?.copy(feedUrl = found.feedUrl) ?: found
        }
        if (p.feedUrl.isBlank()) throw IOException("Ce podcast n'a pas de flux public")
        return http.stream(p.feedUrl) { RssParser.parse(it, p) }
    }

    @Serializable
    private data class AppleTopResponse(val feed: AppleFeed = AppleFeed())

    @Serializable
    private data class AppleFeed(val results: List<AppleEntry> = emptyList())

    @Serializable
    private data class AppleEntry(
        val id: String = "",
        val name: String = "",
        val artistName: String = "",
        val artworkUrl100: String = "",
        val genres: List<AppleGenre> = emptyList(),
    )

    @Serializable
    private data class AppleGenre(val name: String = "")

    @Serializable
    private data class ItunesResponse(val results: List<ItunesResult> = emptyList())

    @Serializable
    private data class ItunesResult(
        val collectionId: Long = 0,
        val collectionName: String = "",
        val artistName: String = "",
        val artworkUrl600: String = "",
        val artworkUrl100: String = "",
        val feedUrl: String = "",
        val primaryGenreName: String = "",
    ) {
        fun toPodcast() = Podcast(
            id = collectionId,
            title = collectionName,
            author = artistName,
            artworkUrl = artworkUrl600.ifBlank { artworkUrl100 },
            feedUrl = feedUrl,
            genre = primaryGenreName,
        )
    }
}
