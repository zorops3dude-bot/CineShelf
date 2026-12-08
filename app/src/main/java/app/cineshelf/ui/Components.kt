package app.cineshelf.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cineshelf.data.Title
import app.cineshelf.data.TitleType
import coil.compose.AsyncImage

/** Generated placeholder art: stable per title, so cards without artwork still look distinct. */
fun artBrush(seed: String): Brush {
    val h = ((seed.hashCode() and 0x7fffffff) % 360).toFloat()
    return Brush.linearGradient(listOf(Color.hsv(h, 0.50f, 0.40f), Color.hsv((h + 50f) % 360f, 0.60f, 0.16f)))
}

fun formatMinutes(min: Int): String = if (min >= 60) "${min / 60}h ${min % 60}m".replace(" 0m", "") else "${min}m"

fun Title.typeLabel(): String = if (type == TitleType.MOVIE) "Movie" else "Series"

fun Title.metaLine(): String = listOfNotNull(
    typeLabel(),
    year?.toString(),
    when (type) {
        TitleType.MOVIE -> durationMinutes?.let(::formatMinutes)
        TitleType.SERIES -> seasons.size.takeIf { it > 0 }?.let { "$it season${if (it > 1) "s" else ""}" }
    },
    maturityRating,
).joinToString(" · ")

@Composable
fun Wordmark(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Cine", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Paper)
        Text("Shelf", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Amber)
    }
}

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, container: Color = Amber, content: Color = Color(0xFF1B1200)) {
    Text(
        text,
        modifier = modifier.clip(RoundedCornerShape(50)).background(container).padding(horizontal = 10.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelMedium,
        color = content,
    )
}

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        style = MaterialTheme.typography.headlineMedium,
    )
}

@Composable
fun SectionHeader(text: String) {
    Text(
        text,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 10.dp),
        style = MaterialTheme.typography.titleLarge,
    )
}

@Composable
fun PosterCard(
    title: Title,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    caption: String? = null,
) {
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(10.dp))
                .background(artBrush(title.id))
                .semantics(mergeDescendants = true) {
                    contentDescription = buildString {
                        append(title.title).append(", ").append(title.typeLabel())
                        if (title.isDemo) append(", sample entry")
                        if (progress != null) append(", ${(progress * 100).toInt()} percent watched")
                    }
                }
                .clickable(onClickLabel = "Open details", role = Role.Button, onClick = onClick)
        ) {
            if (title.posterUrl != null) {
                AsyncImage(title.posterUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Text(
                    title.title,
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Paper,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (title.isDemo) {
                Pill("Sample", Modifier.align(Alignment.TopStart).padding(6.dp), container = Color(0xCC0E1320), content = Paper)
            }
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp),
                    color = Teal,
                    trackColor = Color(0x88000000),
                )
            }
        }
        Text(
            caption ?: title.title,
            modifier = Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A horizontal row of posters with a thin amber "shelf" line underneath. */
@Composable
fun PosterRow(items: List<Title>, onOpen: (String) -> Unit) {
    Column {
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items, key = { it.id }) { t -> PosterCard(t, onClick = { onOpen(t.id) }, modifier = Modifier.width(120.dp)) }
        }
        Box(Modifier.padding(top = 4.dp, start = 16.dp, end = 16.dp).fillMaxWidth().height(2.dp).background(Amber.copy(alpha = 0.28f), CircleShape))
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().semantics { contentDescription = "Loading" }, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Amber)
    }
}

@Composable
fun MessageState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) =
    MessageState(Icons.Filled.Warning, "Couldn't load the catalog", message, modifier, "Try again", onRetry)
