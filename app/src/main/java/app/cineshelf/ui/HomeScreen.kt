package app.cineshelf.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cineshelf.data.*
import coil.compose.AsyncImage

@Composable
fun HomeScreen(
    state: UiState,
    onOpen: (String) -> Unit,
    onPlay: (String) -> Unit,
    onToggleList: (String) -> Unit,
    onRetry: () -> Unit,
    onOpenSources: () -> Unit,
) {
    val error = state.error
    when {
        state.loading && state.titles.isEmpty() -> LoadingState()
        error != null && state.titles.isEmpty() -> ErrorState(error, onRetry)
        state.titles.isEmpty() -> MessageState(
            Icons.Filled.Info, "Nothing to show yet",
            "Your connected sources don't list any titles that declare a license. Check the catalog or add another source.",
            actionLabel = "Manage sources", onAction = onOpenSources,
        )
        else -> HomeContent(state, onOpen, onPlay, onToggleList, onOpenSources)
    }
}

@Composable
private fun HomeContent(
    state: UiState,
    onOpen: (String) -> Unit,
    onPlay: (String) -> Unit,
    onToggleList: (String) -> Unit,
    onOpenSources: () -> Unit,
) {
    val featured = state.titles.firstOrNull { it.isPlayable } ?: state.titles.first()
    val continueItems = state.continueWatching()
    val movies = state.titles.filter { it.type == TitleType.MOVIE }
    val series = state.titles.filter { it.type == TitleType.SERIES }
    val myList = state.myList.mapNotNull { state.titleById(it) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Hero(
                title = featured,
                playTarget = state.primaryPlayTarget(featured),
                inList = featured.id in state.myList,
                onOpen = { onOpen(featured.id) },
                onPlay = onPlay,
                onToggleList = { onToggleList(featured.id) },
            )
        }
        if (state.demoMode) {
            item { Banner("Demo mode", "These are sample entries with no media attached, so nothing here can be played. Add an authorized catalog to stream your own titles.", "Add a source", onOpenSources) }
        } else if (state.sourceStatus.values.any { it.error != null }) {
            item { Banner("Some sources couldn't refresh", "You're seeing the last saved catalog for them.", "Review sources", onOpenSources) }
        }
        item {
          Column {
            SectionHeader("Continue watching")
            if (continueItems.isEmpty()) {
                Text(
                    "Titles you start will show up here so you can pick up where you stopped.",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(continueItems, key = { it.itemId }) { c ->
                        PosterCard(c.title, onClick = { onPlay(c.itemId) }, modifier = Modifier.width(120.dp), progress = c.fraction, caption = c.label ?: c.title.title)
                    }
                }
            }
          }
        }
        if (myList.isNotEmpty()) item { Column { SectionHeader("My List"); PosterRow(myList, onOpen) } }
        if (movies.isNotEmpty()) item { Column { SectionHeader("Movies"); PosterRow(movies, onOpen) } }
        if (series.isNotEmpty()) item { Column { SectionHeader("Series"); PosterRow(series, onOpen) } }
    }
}

@Composable
private fun Hero(
    title: Title,
    playTarget: String?,
    inList: Boolean,
    onOpen: () -> Unit,
    onPlay: (String) -> Unit,
    onToggleList: () -> Unit,
) {
    Box(Modifier.fillMaxWidth().height(480.dp).background(artBrush(title.id))) {
        (title.backdropUrl ?: title.posterUrl)?.let {
            AsyncImage(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0f to Color(0x99000000), 0.4f to Color.Transparent, 0.95f to MaterialTheme.colorScheme.background)
            )
        )
        Wordmark(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(16.dp))
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill(if (title.isDemo) "Sample entry" else "Featured", container = if (title.isDemo) Color(0xCC0E1320) else Amber, content = if (title.isDemo) Paper else Color(0xFF1B1200))
            Text(title.title, style = MaterialTheme.typography.headlineLarge, color = Paper)
            Text(title.metaLine(), style = MaterialTheme.typography.labelMedium, color = Muted)
            Text(title.synopsis, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis, color = Paper)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (playTarget != null) {
                    Button(onClick = { onPlay(playTarget) }, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp)); Text("Play")
                    }
                } else {
                    Button(onClick = onOpen, modifier = Modifier.height(48.dp)) { Text("View details") }
                }
                OutlinedButton(onClick = onToggleList, modifier = Modifier.height(48.dp)) {
                    Icon(if (inList) Icons.Filled.Check else Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp)); Text(if (inList) "In My List" else "My List")
                }
                if (playTarget != null) {
                    IconButton(onClick = onOpen) { Icon(Icons.Filled.Info, contentDescription = "Details for ${title.title}") }
                }
            }
        }
    }
}

@Composable
private fun Banner(title: String, body: String, action: String, onAction: () -> Unit) {
    Column(
        Modifier.padding(16.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onAction, contentPadding = PaddingValues(0.dp)) { Text(action, color = Amber, fontWeight = FontWeight.SemiBold) }
    }
}
