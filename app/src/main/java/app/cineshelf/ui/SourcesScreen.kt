package app.cineshelf.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cineshelf.data.*

@Composable
fun SourcesScreen(
    state: UiState,
    addState: AddState,
    onAdd: (String, Boolean) -> Unit,
    onRemove: (String) -> Unit,
    onRefresh: () -> Unit,
    onResetAdd: () -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    var attested by rememberSaveable { mutableStateOf(false) }
    var pendingRemoval by remember { mutableStateOf<CatalogSource?>(null) }

    LaunchedEffect(addState) {
        if (addState is AddState.Added) { input = ""; attested = false }
    }

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { ScreenTitle("Catalog sources") }
        item {
            Card(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (state.demoMode) "You're in demo mode" else "${state.sources.size} source${if (state.sources.size > 1) "s" else ""} connected", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "CineShelf only plays titles from a catalog that you operate or are authorized to use. Add your site and the app looks for a catalog file it publishes at /.well-known/cineshelf-catalog.json. It doesn't search or scrape other websites.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Add a website", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it; if (addState is AddState.Error) onResetAdd() },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Website or catalog address") },
                    placeholder = { Text("media.example.com") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                )
                Row(
                    Modifier.fillMaxWidth().toggleable(value = attested, role = Role.Checkbox, onValueChange = { attested = it }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = attested, onCheckedChange = null)
                    Spacer(Modifier.width(10.dp))
                    Text("I own this content or I'm authorized to distribute it.", style = MaterialTheme.typography.bodyMedium)
                }
                Button(
                    onClick = { onAdd(input, attested) },
                    enabled = input.isNotBlank() && addState !is AddState.Working,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    if (addState is AddState.Working) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(10.dp)); Text("Looking for a catalog…")
                    } else Text("Add source")
                }
                Box(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                    when (addState) {
                        is AddState.Error -> Text(addState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        is AddState.Added -> Text(
                            "Added ${addState.name}: ${addState.count} title${if (addState.count == 1) "" else "s"}" +
                                if (addState.skipped > 0) " (${addState.skipped} skipped for missing license info)." else ".",
                            color = Teal, style = MaterialTheme.typography.bodyMedium,
                        )
                        else -> {}
                    }
                }
            }
        }
        if (state.sources.isNotEmpty()) {
            item {
                Row(Modifier.padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Connected", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = onRefresh, enabled = !state.loading) { Icon(Icons.Filled.Refresh, contentDescription = "Refresh all sources") }
                }
            }
            items(state.sources, key = { it.id }) { s ->
                val status = state.sourceStatus[s.id]
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(s.name, style = MaterialTheme.typography.titleMedium)
                        Text(s.url, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        when {
                            status?.error != null -> Text(status.error, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                            status != null -> Text(
                                "${status.titleCount} titles" + if (status.skipped > 0) " · ${status.skipped} skipped" else "",
                                style = MaterialTheme.typography.labelMedium, color = Teal,
                            )
                            else -> Text("Not loaded yet", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { pendingRemoval = s }) { Icon(Icons.Filled.Delete, contentDescription = "Remove ${s.name}") }
                }
            }
        }
    }

    pendingRemoval?.let { s ->
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text("Remove ${s.name}?") },
            text = { Text("Its titles will disappear from the app. Your My List entries for them are kept in case you add the source again.") },
            confirmButton = { TextButton(onClick = { onRemove(s.id); pendingRemoval = null }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { pendingRemoval = null }) { Text("Cancel") } },
        )
    }
}
