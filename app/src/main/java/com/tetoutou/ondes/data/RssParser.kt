package com.tetoutou.ondes.data

import android.util.Xml
import androidx.core.text.HtmlCompat
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale

/** Analyse minimaliste et tolérante d'un flux RSS de podcast. */
object RssParser {

    private const val MAX_EPISODES = 300

    fun parse(input: InputStream, podcast: Podcast): PodcastFeed {
        val p = Xml.newPullParser()
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        p.setInput(input, null)

        var channelTitle = ""
        var channelDescription = ""
        var channelImage: String? = null
        var inItem = false
        var inImage = false

        var title = ""
        var description = ""
        var audio = ""
        var guid = ""
        var pubDate = ""
        var duration = ""
        var image: String? = null

        val episodes = mutableListOf<RawEpisode>()

        var event = p.eventType
        while (event != XmlPullParser.END_DOCUMENT && episodes.size < MAX_EPISODES) {
            if (event == XmlPullParser.START_TAG) {
                when (p.name) {
                    "item", "entry" -> {
                        inItem = true
                        title = ""; description = ""; audio = ""; guid = ""; pubDate = ""; duration = ""; image = null
                    }
                    "image" -> if (!inItem) inImage = true
                    "url" -> if (inImage && channelImage == null) channelImage = readText(p).ifBlank { null }
                    "enclosure" -> if (inItem && audio.isEmpty()) {
                        audio = p.getAttributeValue(null, "url").orEmpty()
                    }
                    "itunes:image" -> {
                        val href = p.getAttributeValue(null, "href")
                        if (!href.isNullOrBlank()) {
                            if (inItem) image = href else if (channelImage == null) channelImage = href
                        }
                    }
                    "title" -> {
                        val t = readText(p)
                        if (inItem) title = t else if (!inImage && channelTitle.isEmpty()) channelTitle = t
                    }
                    "description", "itunes:summary", "content:encoded" -> {
                        val t = readText(p)
                        if (inItem) {
                            if (description.isEmpty()) description = t
                        } else if (channelDescription.isEmpty()) {
                            channelDescription = t
                        }
                    }
                    "guid" -> if (inItem) guid = readText(p)
                    "pubDate" -> if (inItem) pubDate = readText(p)
                    "itunes:duration" -> if (inItem) duration = readText(p)
                }
            } else if (event == XmlPullParser.END_TAG) {
                when (p.name) {
                    "image" -> inImage = false
                    "item", "entry" -> {
                        if (inItem && audio.isNotBlank()) {
                            episodes += RawEpisode(title, description, audio, guid, pubDate, duration, image)
                        }
                        inItem = false
                    }
                }
            }
            event = p.next()
        }

        val finalPodcast = podcast.copy(
            title = podcast.title.ifBlank { channelTitle },
            artworkUrl = podcast.artworkUrl.ifBlank { channelImage.orEmpty() },
        )
        val list = episodes.map { raw ->
            Episode(
                id = raw.guid.ifBlank { raw.audio },
                title = raw.title.ifBlank { "Épisode" },
                description = cleanHtml(raw.description),
                audioUrl = raw.audio,
                pubDate = parseDate(raw.pubDate),
                durationSec = parseDuration(raw.duration),
                imageUrl = raw.image ?: finalPodcast.artworkUrl.ifBlank { null },
                podcastId = finalPodcast.id,
                podcastTitle = finalPodcast.title,
            )
        }.distinctBy { it.id }.sortedByDescending { it.pubDate ?: 0L }

        return PodcastFeed(finalPodcast, cleanHtml(channelDescription), list)
    }

    private class RawEpisode(
        val title: String,
        val description: String,
        val audio: String,
        val guid: String,
        val pubDate: String,
        val duration: String,
        val image: String?,
    )

    /** Lit tout le texte d'un élément, même s'il contient des balises imbriquées. */
    private fun readText(p: XmlPullParser): String {
        val sb = StringBuilder()
        var depth = 1
        while (depth > 0) {
            when (p.next()) {
                XmlPullParser.TEXT -> sb.append(p.text)
                XmlPullParser.START_TAG -> depth++
                XmlPullParser.END_TAG -> depth--
                XmlPullParser.END_DOCUMENT -> return sb.toString().trim()
            }
        }
        return sb.toString().trim()
    }

    private fun cleanHtml(s: String): String {
        if (s.isBlank()) return ""
        val text = if (s.contains('<') || s.contains('&')) {
            HtmlCompat.fromHtml(s, HtmlCompat.FROM_HTML_MODE_COMPACT).toString()
        } else s
        return text.replace('￼', ' ').replace(Regex("\n{3,}"), "\n\n").trim()
    }

    private val datePatterns = listOf(
        "EEE, dd MMM yyyy HH:mm:ss Z",
        "EEE, dd MMM yyyy HH:mm:ss zzz",
        "EEE, d MMM yyyy HH:mm:ss Z",
        "dd MMM yyyy HH:mm:ss Z",
        "EEE, dd MMM yyyy HH:mm Z",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
    )

    private fun parseDate(s: String): Long? {
        val v = s.trim()
        if (v.isEmpty()) return null
        for (pattern in datePatterns) {
            try {
                return SimpleDateFormat(pattern, Locale.US).parse(v)?.time
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun parseDuration(s: String): Long? {
        val v = s.trim()
        if (v.isEmpty()) return null
        val parts = v.split(':').map { it.trim().toDoubleOrNull() ?: return null }
        var total = 0.0
        for (part in parts) total = total * 60 + part
        return total.toLong().takeIf { it > 0 }
    }
}
