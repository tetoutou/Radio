package com.tetoutou.ondes.ui.podcast

import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.tetoutou.ondes.AppContainer
import com.tetoutou.ondes.data.Episode
import com.tetoutou.ondes.data.EpisodeProgress
import com.tetoutou.ondes.data.Loadable
import com.tetoutou.ondes.data.Podcast
import com.tetoutou.ondes.playback.PlayerController
import com.tetoutou.ondes.ui.components.Artwork
import com.tetoutou.ondes.ui.components.ErrorState
import com.tetoutou.ondes.ui.components.SkeletonRow
import com.tetoutou.ondes.ui.components.formatDuration
import java.text.DateFormat
import java.util.Date

@Composable
fun PodcastDetailScreen(container: AppContainer, podcastId: Long, onBack: () -> Unit) {
    val vm = viewModel(key = "podcast-$podcastId") {
        PodcastDetailViewModel(
            podcastId,
            container.podcastApi,
            container.library.subscriptions.value.firstOrNull { it.id == podcastId },
        )
    }
    val feed by vm.feed.collectAsStateWithLifecycle()
    val player by container.player.state.collectAsStateWithLifecycle()
    val subscriptions by container.library.subscriptions.collectAsStateWithLifecycle()
    val progress by container.library.progress.collectAsStateWithLifecycle()

    val loaded = (feed as? Loadable.Success)?.data
    val podcast = loaded?.podcast ?: vm.preview
    val subscribed = subscriptions.any { it.id == podcastId }

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Header(
                podcast = podcast,
                description = loaded?.description.orEmpty(),
                subscribed = subscribed,
                onBack = onBack,
                onToggleSubscribe = { podcast?.let { container.library.toggleSubscription(it) } },
                onPlayLatest = loaded?.episodes?.firstOrNull()?.let { latest -> { container.player.playEpisode(latest) } },
            )
        }
        when (val f = feed) {
            is Loadable.Loading -> items(6) { SkeletonRow() }
            is Loadable.Error -> item { ErrorState(f.message, vm::retry) }
            is Loadable.Success -> {
                item {
                    Text(
                        "${f.data.episodes.size} épisodes",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
                    )
                }
                items(f.data.episodes, key = { it.id }) { episode ->
                    val isCurrent = player.item?.id == PlayerController.EPISODE_PREFIX + episode.id
                    EpisodeRow(
                        episode = episode,
                        progress = progress[episode.id],
                        isCurrent = isCurrent,
                        isPlaying = isCurrent && player.isPlaying,
                        onPlay = {
                            if (isCurrent) container.player.togglePlay() else container.player.playEpisode(episode)
                        },
                    )
                    HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun Header(
    podcast: Podcast?,
    description: String,
    subscribed: Boolean,
    onBack: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onPlayLatest: (() -> Unit)?,
) {
    Box(Modifier.fillMaxWidth()) {
        // Fond flouté à partir de la pochette (Android 12+), sinon simple dégradé.
        if (!podcast?.artworkUrl.isNullOrBlank() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AsyncImage(
                model = podcast?.artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().blur(60.dp),
            )
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.background,
                    )
                )
            )
        )
        Column(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(8.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                }
            }
            Artwork(
                podcast?.artworkUrl,
                podcast?.title ?: "Podcast",
                Modifier.size(200.dp),
                RoundedCornerShape(28.dp),
            )
            Spacer(Modifier.height(20.dp))
            Text(
                podcast?.title.orEmpty(),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            if (!podcast?.author.isNullOrBlank()) {
                Text(
                    podcast?.author.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (onPlayLatest != null) {
                    Button(onClick = onPlayLatest) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Dernier épisode")
                    }
                }
                if (subscribed) {
                    FilledTonalButton(onClick = onToggleSubscribe) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Abonné")
                    }
                } else {
                    FilledTonalButton(onClick = onToggleSubscribe, enabled = podcast != null) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("S'abonner")
                    }
                }
            }
            if (description.isNotBlank()) {
                var expanded by remember { mutableStateOf(false) }
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { expanded = !expanded }
                        .animateContentSize(),
                )
            }
        }
    }
}

@Composable
private fun EpisodeRow(
    episode: Episode,
    progress: EpisodeProgress?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            val meta = listOfNotNull(
                episode.pubDate?.let { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it)) },
                episode.durationSec?.let { formatDuration(it) },
            ).joinToString("  ·  ")
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (progress?.finished == true) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Écouté",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                episode.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            if (episode.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    episode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (progress != null && !progress.finished && progress.fraction > 0.01f) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier.width(120.dp).height(4.dp).clip(CircleShape),
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Box(contentAlignment = Alignment.Center) {
            FilledIconButton(
                onClick = onPlay,
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                if (isPlaying) Icon(Icons.Rounded.Pause, contentDescription = "Pause")
                else Icon(Icons.Rounded.PlayArrow, contentDescription = "Lire")
            }
        }
    }
}

