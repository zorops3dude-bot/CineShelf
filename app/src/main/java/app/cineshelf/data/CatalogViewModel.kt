package app.cineshelf.data

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CatalogViewModel(app: Application) : AndroidViewModel(app) {
    private val store = LocalStore(app)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _add = MutableStateFlow<AddState>(AddState.Idle)
    val addState: StateFlow<AddState> = _add.asStateFlow()

    private val loaded = mutableMapOf<String, ParsedCatalog>()
    private val statuses = mutableMapOf<String, SourceStatus>()

    init {
        viewModelScope.launch {
            val sources = store.loadSources()
            val cached = withContext(Dispatchers.IO) {
                sources.mapNotNull { s ->
                    store.readCache(s.id)?.let { raw ->
                        runCatching { s.id to CatalogParser.parse(raw, s.id, s.name) }.getOrNull()
                    }
                }
            }
            cached.forEach { (id, parsed) ->
                loaded[id] = parsed
                statuses[id] = SourceStatus(parsed.titles.size, parsed.skipped)
            }
            _state.update {
                it.copy(sources = sources, myList = store.loadMyList(), progress = store.loadProgress())
            }
            publish(loading = sources.isNotEmpty())
            if (sources.isNotEmpty()) refresh()
        }
    }

    /** Rebuilds the visible catalog: the demo catalog when no source is connected, otherwise the union of sources. */
    private fun publish(loading: Boolean) {
        _state.update {
            it.copy(
                titles = if (it.sources.isEmpty()) DemoCatalog.titles
                else it.sources.flatMap { s -> loaded[s.id]?.titles.orEmpty() },
                demoMode = it.sources.isEmpty(),
                loading = loading,
                error = null,
                sourceStatus = statuses.toMap(),
            )
        }
    }

    fun refresh() {
        val sources = _state.value.sources
        if (sources.isEmpty()) return
        viewModelScope.launch {
            publish(loading = true)
            val results = sources.map { s -> async { s.id to runCatching { providerFor(s).load() } } }.awaitAll()
            for ((id, result) in results) {
                val l = result.getOrNull()
                if (l != null) {
                    loaded[id] = l.parsed
                    statuses[id] = SourceStatus(l.parsed.titles.size, l.parsed.skipped)
                    withContext(Dispatchers.IO) { store.writeCache(id, l.rawJson) }
                } else {
                    val e = result.exceptionOrNull()
                    if (e is CancellationException) throw e
                    statuses[id] = (statuses[id] ?: SourceStatus()).copy(error = friendly(e))
                }
            }
            publish(loading = false)
            if (_state.value.titles.isEmpty() && statuses.values.any { it.error != null }) {
                _state.update { it.copy(error = "Couldn't load your catalog sources. Check your connection and try again.") }
            }
        }
    }

    fun addSource(input: String, attested: Boolean) {
        if (_add.value is AddState.Working) return
        if (!attested) {
            _add.value = AddState.Error("Confirm that you own or are authorized to distribute this content before adding it.")
            return
        }
        viewModelScope.launch {
            _add.value = AddState.Working
            try {
                val candidates = FeedDiscovery.candidates(input)
                val existing = _state.value.sources
                if (candidates.any { c -> existing.any { it.url.equals(c, ignoreCase = true) } }) {
                    throw FeedException("That source has already been added.")
                }
                val id = UUID.randomUUID().toString().take(8)
                var lastFailure: String? = null
                for (c in candidates) {
                    try {
                        val l = JsonFeedProvider(id, c, Uri.parse(c).host ?: "Catalog").load()
                        val source = CatalogSource(id, l.parsed.name, c, System.currentTimeMillis())
                        val updated = existing + source
                        withContext(Dispatchers.IO) { store.writeCache(id, l.rawJson) }
                        store.saveSources(updated)
                        loaded[id] = l.parsed
                        statuses[id] = SourceStatus(l.parsed.titles.size, l.parsed.skipped)
                        _state.update { it.copy(sources = updated) }
                        publish(loading = false)
                        _add.value = AddState.Added(l.parsed.name, l.parsed.titles.size, l.parsed.skipped)
                        return@launch
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: CatalogException) {
                        throw e // found a catalog but it's invalid: say so instead of trying other paths
                    } catch (e: Exception) {
                        lastFailure = friendly(e)
                    }
                }
                throw FeedException(
                    "No CineShelf catalog found there. The site needs to publish one at /.well-known/cineshelf-catalog.json. " +
                        lastFailure.orEmpty()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _add.value = AddState.Error(friendly(e))
            }
        }
    }

    fun resetAddState() { _add.value = AddState.Idle }

    fun removeSource(id: String) {
        val updated = _state.value.sources.filterNot { it.id == id }
        store.saveSources(updated)
        loaded.remove(id)
        statuses.remove(id)
        viewModelScope.launch(Dispatchers.IO) { store.deleteCache(id) }
        _state.update { it.copy(sources = updated) }
        publish(loading = false)
    }

    fun toggleMyList(titleId: String) {
        val current = _state.value.myList
        val updated = if (titleId in current) current - titleId else listOf(titleId) + current
        store.saveMyList(updated)
        _state.update { it.copy(myList = updated) }
    }

    fun saveProgress(itemId: String, positionMs: Long, durationMs: Long) {
        if (durationMs <= 0 || positionMs < 3_000) return
        val map = _state.value.progress.toMutableMap()
        if (positionMs.toFloat() / durationMs > 0.95f) map.remove(itemId)
        else map[itemId] = Progress(positionMs, durationMs, System.currentTimeMillis())
        store.saveProgress(map)
        _state.update { it.copy(progress = map) }
    }

    private fun friendly(e: Throwable?): String = when (e) {
        is FeedException, is CatalogException -> e?.message ?: "Something went wrong."
        is IOException -> "Couldn't connect. Check your connection and try again."
        else -> "Something went wrong while reading the catalog."
    }
}
