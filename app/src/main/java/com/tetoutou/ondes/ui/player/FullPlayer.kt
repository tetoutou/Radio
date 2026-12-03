package com.tetoutou.ondes.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tetoutou.ondes.playback.PlayerState
import com.tetoutou.ondes.ui.components.Artwork
import com.tetoutou.ondes.ui.components.EqualizerBars
import com.tetoutou.ondes.ui.components.LiveBadge
import com.tetoutou.ondes.ui.components.formatTime
import kotlinx.coroutines.delay

class PlayerActions(
    val togglePlay: () -> Unit,
    val seekTo: (Long) -> Unit,
    val seekBy: (Long) -> Unit,
    val cycleSpeed: () -> Unit,
    val setSleepTimer: (Int?) -> Unit,
    val stop: () -> Unit,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullPlayer(
    state: PlayerState,
    isFavorite: Boolean,
    onToggleFavorite: (() -> Unit)?,
    actions: PlayerActions,
    onCollapse: () -> Unit,
) {
    val item = state.item ?: return
    val accent = rememberArtworkColor(item.artworkUrl, MaterialTheme.colorScheme.secondary)
    val background = MaterialTheme.colorScheme.background

    Box(
        Modifier
            .fillMaxSize()
            .background(background)
            .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.75f), accent.copy(alpha = 0.25f), background)))
            // Absorbe les clics pour ne pas atteindre l'écran en dessous.
            .clickable(enabled = true, onClick = {}, indication = null, interactionSource = null),
    ) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Barre supérieure
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCollapse) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Réduire", modifier = Modifier.size(32.dp))
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (item.isLive) LiveBadge()
                    else Text(
                        "PODCAST",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                    )
                }
                SleepTimerButton(state.sleepTimerEndsAt, actions.setSleepTimer)
            }

            Spacer(Modifier.weight(0.6f))

            // Pochette
            val artScale by animateFloatAsState(
                if (state.isPlaying) 1f else 0.86f,
                spring(dampingRatio = 0.6f, stiffness = 300f),
                label = "artScale",
            )
            Artwork(
                item.artworkUrl,
                item.title,
                Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .scale(artScale)
                    .shadow(32.dp, RoundedCornerShape(32.dp), ambientColor = accent, spotColor = accent),
                RoundedCornerShape(32.dp),
            )

            Spacer(Modifier.weight(0.6f))

            // Titres
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(),
                    )
                    Text(
                        item.subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (onToggleFavorite != null) {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favori",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            if (item.isLive) {
                NowPlayingCard(state)
            } else {
                SeekBar(state, actions.seekTo)
            }

            if (state.error != null) {
                Text(
                    state.error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            Spacer(Modifier.weight(0.4f))

            // Commandes
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (item.isLive) {
                    IconButton(onClick = actions.stop, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Arrêter", modifier = Modifier.size(30.dp))
                    }
                } else {
                    Surface(
                        onClick = actions.cycleSpeed,
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.12f),
                    ) {
                        Text(
                            "×" + formatSpeed(state.speed),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                    IconButton(onClick = { actions.seekBy(-10_000) }, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "Reculer de 10 secondes", modifier = Modifier.size(34.dp))
                    }
                }

                PlayButton(state, actions.togglePlay)

                if (item.isLive) {
                    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                        EqualizerBars(state.isPlaying, color = Color.White, barWidth = 4.dp)
                    }
                } else {
                    IconButton(onClick = { actions.seekBy(30_000) }, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Rounded.Forward30, contentDescription = "Avancer de 30 secondes", modifier = Modifier.size(34.dp))
                    }
                    IconButton(onClick = actions.stop, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Arrêter")
                    }
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun PlayButton(state: PlayerState, onClick: () -> Unit) {
    Box(
        Modifier
            .size(80.dp)
            .shadow(16.dp, CircleShape)
            .clip(CircleShape)
            .background(Color.White)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (state.isBuffering && !state.isPlaying && state.error == null) {
            CircularProgressIndicator(Modifier.size(36.dp), color = Color.Black, strokeWidth = 3.dp)
        } else {
            Icon(
                if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (state.isPlaying) "Pause" else "Lecture",
                tint = Color.Black,
                modifier = Modifier.size(44.dp),
            )
        }
    }
}

@Composable
private fun NowPlayingCard(state: PlayerState) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.padding(start = 12.dp)) {
            Text("En ce moment", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                state.streamTitle ?: if (state.isBuffering) "Connexion au flux…" else "Diffusion en direct",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SeekBar(state: PlayerState, onSeek: (Long) -> Unit) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val duration = state.durationMs.coerceAtLeast(1)
    val fraction = dragging ?: (state.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    Column(Modifier.fillMaxWidth()) {
        Slider(
            value = fraction,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let { onSeek((it * duration).toLong()) }
                dragging = null
            },
            enabled = state.durationMs > 0,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.2f),
            ),
        )
        Row(Modifier.fillMaxWidth()) {
            val shown = if (dragging != null) (fraction * duration).toLong() else state.positionMs
            Text(formatTime(shown), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text(
                if (state.durationMs > 0) "-" + formatTime(state.durationMs - shown) else "--:--",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SleepTimerButton(endsAt: Long?, onSet: (Int?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(endsAt) {
        while (endsAt != null) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    Box {
        if (endsAt != null) {
            val minutesLeft = ((endsAt - now) / 60_000 + 1).coerceAtLeast(1)
            Surface(onClick = { open = true }, shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" $minutesLeft min", style = MaterialTheme.typography.labelMedium)
                }
            }
        } else {
            IconButton(onClick = { open = true }) {
                Icon(Icons.Rounded.Timer, contentDescription = "Minuteur de mise en veille")
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Text(
                "Arrêter la lecture dans…",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            listOf(5, 15, 30, 45, 60, 90).forEach { minutes ->
                DropdownMenuItem(text = { Text("$minutes minutes") }, onClick = { open = false; onSet(minutes) })
            }
            if (endsAt != null) {
                DropdownMenuItem(text = { Text("Désactiver le minuteur") }, onClick = { open = false; onSet(null) })
            }
        }
    }
}

private fun formatSpeed(speed: Float): String =
    if (speed % 1f == 0f) speed.toInt().toString() else speed.toString().trimEnd('0').replace('.', ',')
