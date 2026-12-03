package com.tetoutou.ondes.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tetoutou.ondes.AppContainer
import com.tetoutou.ondes.data.Podcast
import com.tetoutou.ondes.data.Station
import com.tetoutou.ondes.playback.PlayerController
import com.tetoutou.ondes.ui.components.Artwork
import com.tetoutou.ondes.ui.components.MessageState
import com.tetoutou.ondes.ui.components.ScreenHeader
import com.tetoutou.ondes.ui.components.SectionTitle
import com.tetoutou.ondes.ui.components.StationRow
import com.tetoutou.ondes.ui.podcast.PodcastCard

@Composable
fun LibraryScreen(container: AppContainer, onOpenPodcast: (Podcast) -> Unit) {
    val favorites by container.library.favorites.collectAsStateWithLifecycle()
    val recents by container.library.recents.collectAsStateWithLifecycle()
    val subscriptions by container.library.subscriptions.collectAsStateWithLifecycle()
    val player by container.player.state.collectAsStateWithLifecycle()

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item { ScreenHeader("Bibliothèque", "Vos favoris, abonnements et écoutes récentes") }

        if (favorites.isEmpty() && recents.isEmpty() && subscriptions.isEmpty()) {
            item {
                MessageState(
                    Icons.Rounded.LibraryMusic,
                    "Votre bibliothèque est vide",
                    "Ajoutez des radios en favoris avec ♥ et abonnez-vous à vos podcasts préférés : ils apparaîtront ici.",
                )
            }
            return@LazyColumn
        }

        if (subscriptions.isNotEmpty()) {
            item { SectionTitle("Mes podcasts") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(subscriptions, key = { it.id }) { podcast ->
                        PodcastCard(podcast, onClick = { onOpenPodcast(podcast) }, modifier = Modifier.width(140.dp))
                    }
                }
            }
        }

        if (recents.isNotEmpty()) {
            item { SectionTitle("Écoutées récemment") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(recents, key = { it.stationuuid }) { station ->
                        RecentStationTile(station, onClick = { container.player.playStation(station) })
                    }
                }
            }
        }

        if (favorites.isNotEmpty()) {
            item { SectionTitle("Radios favorites") }
            items(favorites, key = { "fav-" + it.stationuuid }) { station ->
                val isCurrent = player.item?.id == PlayerController.RADIO_PREFIX + station.stationuuid
                StationRow(
                    station = station,
                    isFavorite = true,
                    isCurrent = isCurrent,
                    isPlaying = player.isPlaying,
                    onClick = { if (isCurrent) container.player.togglePlay() else container.player.playStation(station) },
                    onToggleFavorite = { container.library.toggleFavorite(station) },
                )
            }
        }
    }
}

@Composable
private fun RecentStationTile(station: Station, onClick: () -> Unit) {
    Column(Modifier.width(96.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)) {
        Artwork(station.favicon, station.displayName, Modifier.size(96.dp), RoundedCornerShape(24.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            station.displayName,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
