package app.cineshelf.data

data class UiState(
    val loading: Boolean = true,
    val error: String? = null,
    val demoMode: Boolean = true,
    val sources: List<CatalogSource> = emptyList(),
    val sourceStatus: Map<String, SourceStatus> = emptyMap(),
    val titles: List<Title> = emptyList(),
    val myList: List<String> = emptyList(),
    val progress: Map<String, Progress> = emptyMap(),
)

sealed interface AddState {
    data object Idle : AddState
    data object Working : AddState
    data class Error(val message: String) : AddState
    data class Added(val name: String, val count: Int, val skipped: Int) : AddState
}

/** What the player needs to play one movie or episode. */
data class PlayItem(
    val itemId: String,
    val titleId: String,
    val title: String,
    val subtitle: String?,
    val url: String,
    val mimeType: String?,
    val nextItemId: String?,
)

data class ContinueItem(val title: Title, val itemId: String, val label: String?, val fraction: Float)

fun UiState.titleById(id: String): Title? = titles.firstOrNull { it.id == id }

/** itemId is a title id (movie) or "titleId#episodeId" (episode). Demo entries never resolve. */
fun UiState.resolvePlayItem(itemId: String): PlayItem? {
    val t = titleById(itemId.substringBefore('#')) ?: return null
    if (t.isDemo) return null
    if ('#' !in itemId) {
        val pb = t.playback ?: return null
        return PlayItem(itemId, t.id, t.title, null, pb.url, pb.mimeType, null)
    }
    val eps = t.orderedEpisodes
    val idx = eps.indexOfFirst { it.id == itemId }
    if (idx < 0) return null
    val ep = eps[idx]
    val pb = ep.playback ?: return null
    val next = eps.drop(idx + 1).firstOrNull { it.playback != null }?.id
    return PlayItem(itemId, t.id, t.title, "S${ep.seasonNumber}:E${ep.number} · ${ep.title}", pb.url, pb.mimeType, next)
}

/** The item the main Play / Resume button should open, or null if nothing is playable. */
fun UiState.primaryPlayTarget(t: Title): String? {
    if (!t.isPlayable) return null
    if (t.type == TitleType.MOVIE) return t.id
    val playable = t.orderedEpisodes.filter { it.playback != null }
    val resume = playable.filter { progress.containsKey(it.id) }.maxByOrNull { progress.getValue(it.id).updatedAt }
    return (resume ?: playable.first()).id
}

fun UiState.continueWatching(): List<ContinueItem> =
    progress.entries.sortedByDescending { it.value.updatedAt }.mapNotNull { (itemId, p) ->
        val item = resolvePlayItem(itemId) ?: return@mapNotNull null
        val t = titleById(item.titleId) ?: return@mapNotNull null
        ContinueItem(t, itemId, item.subtitle, (p.positionMs.toFloat() / p.durationMs).coerceIn(0f, 1f))
    }.distinctBy { it.title.id }
