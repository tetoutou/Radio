package com.tetoutou.ondes.ui.podcast

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tetoutou.ondes.AppContainer
import com.tetoutou.ondes.data.Loadable
import com.tetoutou.ondes.data.Podcast
import com.tetoutou.ondes.ui.components.Artwork
import com.tetoutou.ondes.ui.components.ErrorState
import com.tetoutou.ondes.ui.components.MessageState
import com.tetoutou.ondes.ui.components.ScreenHeader
import com.tetoutou.ondes.ui.components.SearchField
import com.tetoutou.ondes.ui.components.SectionTitle
import com.tetoutou.ondes.ui.components.SkeletonRow

@Composable
fun PodcastsScreen(container: AppContainer, onOpenPodcast: (Podcast) -> Unit) {
    val vm = viewModel { PodcastsViewModel(container.podcastApi) }
    val state by vm.state.collectAsStateWithLifecycle()

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            ScreenHeader("Podcasts", "Écoutez, abonnez-vous, reprenez où vous en étiez", horizontalPadding = 0.dp)
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                SearchField(state.query, vm::setQuery, "Rechercher un podcast…")
                LazyRow(
                    contentPadding = PaddingValues(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(vm.categories) { category ->
                        FilterChip(
                            selected = state.category == category,
                            onClick = { vm.toggleCategory(category) },
                            label = { Text(category) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        )
                    }
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionTitle(state.sectionTitle, horizontalPadding = 0.dp)
        }
        when (val results = state.results) {
            is Loadable.Loading -> items(6, span = { GridItemSpan(maxLineSpan) }) { SkeletonRow() }
            is Loadable.Error -> item(span = { GridItemSpan(maxLineSpan) }) { ErrorState(results.message, vm::retry) }
            is Loadable.Success -> {
                if (results.data.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        MessageState(Icons.Rounded.SearchOff, "Aucun podcast trouvé", "Essayez avec d'autres mots-clés.")
                    }
                } else {
                    items(results.data, key = { it.id }) { podcast ->
                        PodcastCard(podcast, onClick = { onOpenPodcast(podcast) })
                    }
                }
            }
        }
    }
}

@Composable
fun PodcastCard(podcast: Podcast, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick)) {
        Artwork(
            podcast.artworkUrl,
            podcast.title,
            Modifier.fillMaxWidth().aspectRatio(1f),
            RoundedCornerShape(20.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            podcast.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        if (podcast.author.isNotBlank()) {
            Text(
                podcast.author,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}
