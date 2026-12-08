package app.cineshelf.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cineshelf.data.*
import coil.compose.AsyncImage

@Composable
fun DetailScreen(
    state: UiState,
    titleId: String,
    onBack: () -> Unit,
    onPlay: (String) -> Unit,
    onToggleList: (String) -> Unit,
) {
    val t = state.titleById(titleId)
    if (t == null) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            MessageState(Icons.Filled.Info, "Title not found", "It may have been removed from its catalog.", actionLabel = "Go back", onAction = onBack)
        }
        return
    }

    val target = state.primaryPlayTarget(t)
    val inList = t.id in state.myList
    val seasons = remember(t.id) { t.seasons.sortedBy { it.number } }
    var selectedSeason by rememberSaveable(t.id) { mutableIntStateOf(seasons.firstOrNull()?.number ?: 0) }
    val episodes = seasons.firstOrNull { it.number == selectedSeason }?.episodes?.sortedBy { it.number }.orEmpty()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(300.dp).background(artBrush(t.id))) {
                (t.backdropUrl ?: t.posterUrl)?.let {
                    AsyncImage(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x88000000), 0.5f to Color.Transparent, 1f to MaterialTheme.colorScheme.background)))
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.statusBarsPadding().padding(8.dp).clip(CircleShape).background(Color(0x99000000)),
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Paper) }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(t.title, style = MaterialTheme.typography.headlineLarge)
                Text(t.metaLine(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (t.genres.isNotEmpty()) {
                    Text(t.genres.joinToString(", "), style = MaterialTheme.typography.labelMedium, color = Teal)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (target != null) {
                        Button(onClick = { onPlay(target) }, modifier = Modifier.weight(1f).height(52.dp)) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.progress.containsKey(target)) "Resume" else "Play")
                        }
                    } else {
                        Button(onClick = {}, enabled = false, modifier = Modifier.weight(1f).height(52.dp)) { Text("Not available to play") }
                    }
                    OutlinedButton(onClick = { onToggleList(t.id) }, modifier = Modifier.height(52.dp)) {
                        Icon(if (inList) Icons.Filled.Check else Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (inList) "In My List" else "My List")
                    }
                }
                if (target == null) {
                    Text(
                        if (t.isDemo) "This is a sample entry shown in demo mode. It has no media attached, so it can't be played."
                        else "No authorized playable asset is attached to this title in its catalog.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(t.synopsis.ifBlank { "No description provided." }, style = MaterialTheme.typography.bodyLarge)
                Text(
                    listOfNotNull("Source: ${t.sourceName}", licenseLabel(t.license)?.let { "Rights: $it" }).joinToString("  ·  "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (t.type == TitleType.SERIES) {
            item {
              Column {
                SectionHeader("Episodes")
                if (seasons.isEmpty()) {
                    Text("No episodes listed yet.", Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(seasons, key = { it.number }) { s ->
                            FilterChip(selected = s.number == selectedSeason, onClick = { selectedSeason = s.number }, label = { Text("Season ${s.number}") })
                        }
                    }
                }
              }
            }
            items(episodes, key = { it.id }) { ep -> EpisodeRow(ep, state.progress[ep.id], onPlay) }
        }
    }
}

@Composable
private fun EpisodeRow(ep: Episode, progress: Progress?, onPlay: (String) -> Unit) {
    val playable = ep.playback != null
    Row(
        Modifier.fillMaxWidth()
            .clickable(enabled = playable, onClickLabel = "Play episode ${ep.number}", role = Role.Button) { onPlay(ep.id) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            if (playable) Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Amber)
            else Text("${ep.number}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "${ep.number}. ${ep.title}" + (ep.durationMinutes?.let { "  ·  ${formatMinutes(it)}" } ?: ""),
                style = MaterialTheme.typography.titleMedium,
            )
            if (ep.synopsis.isNotBlank()) {
                Text(ep.synopsis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (!playable) Text("Not available to play", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { (progress.positionMs.toFloat() / progress.durationMs).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(3.dp),
                    color = Teal,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
}
