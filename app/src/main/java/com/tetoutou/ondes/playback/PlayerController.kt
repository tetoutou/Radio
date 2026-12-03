package com.tetoutou.ondes.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.tetoutou.ondes.data.Episode
import com.tetoutou.ondes.data.LibraryRepository
import com.tetoutou.ondes.data.RadioBrowserApi
import com.tetoutou.ondes.data.Station
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class NowPlaying(
    val id: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: String?,
    val isLive: Boolean,
    val station: Station? = null,
    val episode: Episode? = null,
)

data class PlayerState(
    val item: NowPlaying? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val streamTitle: String? = null,
    val speed: Float = 1f,
    val sleepTimerEndsAt: Long? = null,
    val error: String? = null,
)

/** Pont entre l'interface et le [PlaybackService], via un MediaController Media3. */
class PlayerController(
    private val context: Context,
    private val library: LibraryRepository,
    private val radioApi: RadioBrowserApi,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var sleepJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            sync(player)
            if (events.contains(Player.EVENT_IS_PLAYING_CHANGED) && !player.isPlaying) saveProgress(player)
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update { it.copy(error = "Lecture impossible (${error.errorCodeName})", isBuffering = false) }
        }
    }

    private val controllerAsync: Deferred<MediaController> = scope.async { connect() }

    init {
        // Rafraîchit la position et sauvegarde la progression des épisodes.
        scope.launch {
            var tick = 0
            while (isActive) {
                delay(500)
                val c = controller ?: continue
                if (c.isPlaying) {
                    sync(c)
                    if (++tick % 10 == 0) saveProgress(c)
                }
            }
        }
    }

    private suspend fun connect(): MediaController {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val c = MediaController.Builder(context, token).buildAsync().await()
        c.addListener(listener)
        controller = c
        sync(c)
        return c
    }

    private fun sync(p: Player) {
        _state.update { s ->
            val current = p.currentMediaItem
            val item = when {
                current == null -> s.item
                s.item?.id == current.mediaId -> s.item
                else -> NowPlaying(
                    id = current.mediaId,
                    title = current.mediaMetadata.title?.toString().orEmpty(),
                    subtitle = current.mediaMetadata.artist?.toString().orEmpty(),
                    artworkUrl = current.mediaMetadata.artworkUri?.toString(),
                    isLive = current.mediaId.startsWith(RADIO_PREFIX),
                )
            }
            val icy = if (item?.isLive == true) {
                p.mediaMetadata.title?.toString()?.trim()?.takeIf { it.isNotEmpty() && it != item.title }
            } else null
            val duration = p.duration
            s.copy(
                item = item,
                isPlaying = p.isPlaying,
                isBuffering = p.playbackState == Player.STATE_BUFFERING,
                positionMs = p.currentPosition.coerceAtLeast(0),
                durationMs = if (duration == C.TIME_UNSET) 0 else duration.coerceAtLeast(0),
                streamTitle = icy ?: s.streamTitle.takeIf { item?.isLive == true },
                speed = p.playbackParameters.speed,
                error = if (p.isPlaying) null else s.error,
            )
        }
    }

    private fun saveProgress(p: Player) {
        val id = p.currentMediaItem?.mediaId ?: return
        if (!id.startsWith(EPISODE_PREFIX)) return
        val duration = p.duration
        if (duration == C.TIME_UNSET || duration <= 0) return
        library.saveProgress(id.removePrefix(EPISODE_PREFIX), p.currentPosition, duration)
    }

    fun playStation(station: Station) {
        val subtitle = listOfNotNull(
            station.country.takeIf { it.isNotBlank() },
            station.tagList.take(2).joinToString(", ").takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        val artwork = station.favicon.takeIf { it.isNotBlank() }
        val np = NowPlaying(RADIO_PREFIX + station.stationuuid, station.displayName, subtitle, artwork, true, station = station)
        val item = MediaItem.Builder()
            .setMediaId(np.id)
            .setUri(station.streamUrl)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(np.title)
                    .setArtist(subtitle)
                    .setArtworkUri(artwork?.let(Uri::parse))
                    .setIsPlayable(true)
                    .setIsBrowsable(false)
                    .build()
            )
            .build()
        library.addRecent(station)
        scope.launch(Dispatchers.IO) { radioApi.registerClick(station.stationuuid) }
        start(np, item, 0)
    }

    fun playEpisode(episode: Episode) {
        val np = NowPlaying(
            EPISODE_PREFIX + episode.id, episode.title, episode.podcastTitle,
            episode.imageUrl, false, episode = episode,
        )
        val item = MediaItem.Builder()
            .setMediaId(np.id)
            .setUri(episode.audioUrl)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(episode.title)
                    .setArtist(episode.podcastTitle)
                    .setAlbumTitle(episode.podcastTitle)
                    .setArtworkUri(episode.imageUrl?.let(Uri::parse))
                    .setIsPlayable(true)
                    .setIsBrowsable(false)
                    .build()
            )
            .build()
        val progress = library.progressOf(episode.id)
        val start = if (progress != null && !progress.finished) progress.positionMs else 0L
        start(np, item, start)
    }

    private fun start(np: NowPlaying, item: MediaItem, startMs: Long) {
        _state.update {
            it.copy(
                item = np, streamTitle = null, error = null, isBuffering = true,
                positionMs = startMs, durationMs = np.episode?.durationSec?.times(1000) ?: 0,
            )
        }
        scope.launch {
            controller?.let { saveProgress(it) }
            val c = controllerAsync.await()
            c.setMediaItem(item, startMs)
            c.setPlaybackSpeed(if (np.isLive) 1f else _state.value.speed)
            c.prepare()
            c.play()
        }
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
            return
        }
        if (_state.value.item?.isLive == true) {
            // Pour un direct, on reprend au "maintenant" plutôt que dans le tampon.
            c.seekToDefaultPosition()
        }
        if (c.playbackState == Player.STATE_IDLE || c.playbackState == Player.STATE_ENDED) c.prepare()
        c.play()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0)) }
    }

    fun seekBy(deltaMs: Long) {
        val c = controller ?: return
        seekTo((c.currentPosition + deltaMs).coerceAtMost(c.duration.takeIf { it > 0 } ?: Long.MAX_VALUE))
    }

    fun cycleSpeed() {
        val speeds = listOf(1f, 1.25f, 1.5f, 1.75f, 2f, 0.75f)
        val current = _state.value.speed
        val next = speeds[(speeds.indexOfFirst { it == current } + 1).mod(speeds.size)]
        controller?.setPlaybackSpeed(next)
        _state.update { it.copy(speed = next) }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        if (minutes == null) {
            _state.update { it.copy(sleepTimerEndsAt = null) }
            return
        }
        val endsAt = System.currentTimeMillis() + minutes * 60_000L
        _state.update { it.copy(sleepTimerEndsAt = endsAt) }
        sleepJob = scope.launch {
            delay(minutes * 60_000L)
            controller?.pause()
            _state.update { it.copy(sleepTimerEndsAt = null) }
        }
    }

    fun stop() {
        controller?.let {
            saveProgress(it)
            it.stop()
            it.clearMediaItems()
        }
        setSleepTimer(null)
        _state.update { PlayerState(speed = it.speed) }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    companion object {
        const val RADIO_PREFIX = "radio:"
        const val EPISODE_PREFIX = "episode:"
    }
}
