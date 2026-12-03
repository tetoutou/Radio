package com.tetoutou.ondes.data

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import java.io.IOException

/**
 * Client de l'API libre et gratuite Radio Browser (https://api.radio-browser.info).
 * La liste des serveurs miroirs est récupérée dynamiquement, comme le recommande la documentation.
 */
class RadioBrowserApi(private val http: HttpClient) {

    @Serializable
    private data class Server(val name: String = "")

    @Volatile
    private var base: String? = null

    private suspend fun baseUrl(): String {
        base?.let { return it }
        val servers = try {
            AppJson.decodeFromString<List<Server>>(http.get("https://all.api.radio-browser.info/json/servers"))
                .map { it.name }
                .filter { it.isNotBlank() }
                .distinct()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
        val chosen = "https://" + servers.ifEmpty { FALLBACK_SERVERS }.random()
        base = chosen
        return chosen
    }

    private suspend fun fetchStations(path: String): List<Station> {
        val body = try {
            http.get(baseUrl() + path)
        } catch (e: IOException) {
            // On bascule sur un autre miroir.
            val other = "https://" + FALLBACK_SERVERS.random()
            base = other
            http.get(other + path)
        }
        return AppJson.decodeFromString<List<Station>>(body)
            .filter { it.streamUrl.isNotBlank() && it.name.isNotBlank() }
            .distinctBy { it.stationuuid }
            .distinctBy { it.name.trim().lowercase() to it.countrycode }
    }

    private fun params(country: String?): String = buildString {
        append("hidebroken=true&order=clickcount&reverse=true&limit=80")
        if (country != null) append("&countrycode=").append(country)
    }

    suspend fun top(country: String?): List<Station> =
        fetchStations("/json/stations/search?" + params(country))

    suspend fun search(query: String, country: String?): List<Station> =
        fetchStations("/json/stations/search?name=${query.urlEncode()}&" + params(country))

    suspend fun byTag(tag: String, country: String?): List<Station> =
        fetchStations("/json/stations/search?tag=${tag.urlEncode()}&" + params(country))

    /** Signale une écoute à Radio Browser (contribue au classement communautaire). */
    suspend fun registerClick(stationUuid: String) {
        try {
            http.get(baseUrl() + "/json/url/$stationUuid")
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    companion object {
        private val FALLBACK_SERVERS = listOf(
            "de1.api.radio-browser.info",
            "de2.api.radio-browser.info",
            "fi1.api.radio-browser.info",
            "nl1.api.radio-browser.info",
        )
    }
}
