package com.tetoutou.ondes

import android.app.Application
import com.tetoutou.ondes.data.HttpClient
import com.tetoutou.ondes.data.LibraryRepository
import com.tetoutou.ondes.data.PodcastApi
import com.tetoutou.ondes.data.RadioBrowserApi
import com.tetoutou.ondes.playback.PlayerController
import java.util.Locale

class OndesApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Injection de dépendances manuelle, volontairement simple. */
class AppContainer(app: Application) {
    val country: String = Locale.getDefault().country.takeIf { it.length == 2 } ?: "FR"
    private val http = HttpClient()
    val radioApi = RadioBrowserApi(http)
    val podcastApi = PodcastApi(http, country)
    val library = LibraryRepository(app)
    val player = PlayerController(app, library, radioApi)
}
