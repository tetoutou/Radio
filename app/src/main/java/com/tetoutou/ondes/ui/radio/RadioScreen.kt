package com.tetoutou.ondes.ui.radio

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tetoutou.ondes.AppContainer
import com.tetoutou.ondes.data.Loadable
import com.tetoutou.ondes.playback.PlayerController
import com.tetoutou.ondes.ui.components.ErrorState
import com.tetoutou.ondes.ui.components.MessageState
import com.tetoutou.ondes.ui.components.ScreenHeader
import com.tetoutou.ondes.ui.components.SearchField
import com.tetoutou.ondes.ui.components.SectionTitle
import com.tetoutou.ondes.ui.components.SkeletonRow
import com.tetoutou.ondes.ui.components.StationRow
import com.tetoutou.ondes.ui.components.flagEmoji

@Composable
fun RadioScreen(container: AppContainer) {
    val vm = viewModel { RadioViewModel(container.radioApi, container.country) }
    val state by vm.state.collectAsStateWithLifecycle()
    val player by container.player.state.collectAsStateWithLifecycle()
    val favorites by container.library.favorites.collectAsStateWithLifecycle()
    val favoriteIds = remember(favorites) { favorites.map { it.stationuuid }.toSet() }
    val currentId = player.item?.id

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            ScreenHeader("Radio", "Des milliers de stations en direct") {
                CountryPicker(state.country, vm.countries, vm::setCountry)
            }
        }
        item {
            SearchField(
                value = state.query,
                onValueChange = vm::setQuery,
                placeholder = "Rechercher une station…",
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(vm.genres, key = { it.tag }) { genre ->
                    GenreCard(genre, selected = state.genre == genre, onClick = { vm.toggleGenre(genre) })
                }
            }
        }
        item { SectionTitle(state.sectionTitle, Modifier.animateContentSize()) }

        when (val stations = state.stations) {
            is Loadable.Loading -> items(8) { SkeletonRow() }
            is Loadable.Error -> item { ErrorState(stations.message, vm::retry) }
            is Loadable.Success -> {
                if (stations.data.isEmpty()) {
                    item {
                        MessageState(
                            Icons.Rounded.SearchOff,
                            "Aucune station trouvée",
                            "Essayez un autre nom, un autre genre ou un autre pays.",
                        )
                    }
                } else {
                    items(stations.data, key = { it.stationuuid }) { station ->
                        StationRow(
                            station = station,
                            isFavorite = station.stationuuid in favoriteIds,
                            isCurrent = currentId == PlayerController.RADIO_PREFIX + station.stationuuid,
                            isPlaying = player.isPlaying,
                            onClick = {
                                if (currentId == PlayerController.RADIO_PREFIX + station.stationuuid) container.player.togglePlay()
                                else container.player.playStation(station)
                            },
                            onToggleFavorite = { container.library.toggleFavorite(station) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreCard(genre: Genre, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(width = 128.dp, height = 76.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(genre.colors))
            .then(if (selected) Modifier.border(BorderStroke(2.dp, Color.White), RoundedCornerShape(20.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Text(
            genre.label,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomStart),
        )
        if (selected) {
            Box(
                Modifier.align(Alignment.TopEnd).size(22.dp).clip(CircleShape).background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun CountryPicker(selected: Country, countries: List<Country>, onSelect: (Country) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { open = true },
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(flagEmoji(selected.code), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(6.dp))
                Text(selected.code ?: "Monde", style = MaterialTheme.typography.labelLarge)
                Icon(Icons.Rounded.ExpandMore, contentDescription = "Choisir le pays", modifier = Modifier.size(20.dp))
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            countries.forEach { country ->
                DropdownMenuItem(
                    text = { Text("${flagEmoji(country.code)}   ${country.name}") },
                    trailingIcon = { if (country == selected) Icon(Icons.Rounded.Check, contentDescription = null) },
                    onClick = {
                        open = false
                        onSelect(country)
                    },
                )
            }
        }
    }
}
