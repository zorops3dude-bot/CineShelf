package app.cineshelf.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import app.cineshelf.data.*

@Composable
fun SearchScreen(state: UiState, onOpen: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    val genres = remember(state.titles) { state.titles.flatMap { it.genres }.distinct().sorted() }
    val results = remember(state.titles, query, filter) {
        state.titles.filter { t ->
            val matchesFilter = when (filter) {
                "All" -> true
                "Movies" -> t.type == TitleType.MOVIE
                "Series" -> t.type == TitleType.SERIES
                else -> filter in t.genres
            }
            val q = query.trim()
            matchesFilter && (q.isEmpty() || t.title.contains(q, true) || t.synopsis.contains(q, true) || t.genres.any { it.contains(q, true) })
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenTitle("Search")
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            singleLine = true,
            placeholder = { Text("Titles, genres, descriptions") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, contentDescription = "Clear search") }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("All", "Movies", "Series") + genres) { label ->
                FilterChip(selected = filter == label, onClick = { filter = label }, label = { Text(label) })
            }
        }
        when {
            state.loading && state.titles.isEmpty() -> LoadingState()
            results.isEmpty() -> MessageState(
                Icons.Filled.Search,
                if (query.isBlank()) "Nothing in this category" else "No matches for \"${query.trim()}\"",
                "Try a different word, or switch the filter back to All.",
            )
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(104.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(results, key = { it.id }) { t -> PosterCard(t, onClick = { onOpen(t.id) }, modifier = Modifier.fillMaxWidth()) }
            }
        }
    }
}

@Composable
fun MyListScreen(state: UiState, onOpen: (String) -> Unit) {
    val titles = state.myList.mapNotNull { state.titleById(it) }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenTitle("My List")
        if (titles.isEmpty()) {
            MessageState(Icons.Filled.Bookmarks, "Your list is empty", "Tap My List on any title to save it here. It stays on this device.")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(104.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(titles, key = { it.id }) { t -> PosterCard(t, onClick = { onOpen(t.id) }, modifier = Modifier.fillMaxWidth()) }
            }
        }
    }
}
