package com.tetoutou.ondes.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.InputStream
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

val AppJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    isLenient = true
}

class HttpClient {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
        }
        .build()

    suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            response.body?.string() ?: ""
        }
    }

    suspend fun <T> stream(url: String, block: (InputStream) -> T): T = withContext(Dispatchers.IO) {
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body ?: throw IOException("Réponse vide")
            body.byteStream().use(block)
        }
    }

    companion object {
        const val USER_AGENT = "Ondes/1.0 (Android; +https://github.com/tetoutou/Radio)"
    }
}

fun String.urlEncode(): String = URLEncoder.encode(this, "UTF-8")

/** Résultat d'un chargement asynchrone. */
sealed interface Loadable<out T> {
    data object Loading : Loadable<Nothing>
    data class Success<T>(val data: T) : Loadable<T>
    data class Error(val message: String) : Loadable<Nothing>
}

suspend fun <T> loadCatching(block: suspend () -> T): Loadable<T> = try {
    Loadable.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Loadable.Error(e.friendlyMessage())
}

fun Throwable.friendlyMessage(): String = when (this) {
    is UnknownHostException, is ConnectException -> "Pas de connexion internet"
    is SocketTimeoutException -> "Le serveur met trop de temps à répondre"
    is IOException -> message?.takeIf { !it.startsWith("HTTP") } ?: "Le serveur ne répond pas"
    else -> "Une erreur est survenue"
}
