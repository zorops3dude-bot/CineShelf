package app.cineshelf.data

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FeedException(message: String) : Exception(message)

data class LoadedCatalog(val parsed: ParsedCatalog, val rawJson: String)

/**
 * Extension point: implement this to connect any authorized catalog / playback backend
 * (your own API, a licensed distributor, a CMS) and return titles in the app's model.
 */
interface CatalogProvider {
    suspend fun load(): LoadedCatalog
}

/** Reads a CineShelf JSON catalog over https. */
class JsonFeedProvider(
    private val sourceId: String,
    private val url: String,
    private val fallbackName: String,
) : CatalogProvider {
    override suspend fun load(): LoadedCatalog = withContext(Dispatchers.IO) {
        val raw = FeedClient.fetch(url)
        LoadedCatalog(CatalogParser.parse(raw, sourceId, fallbackName), raw)
    }
}

fun providerFor(source: CatalogSource): CatalogProvider =
    JsonFeedProvider(source.id, source.url, source.name)

/**
 * Turns what the person typed into catalog addresses to try. The app does not crawl or scrape sites:
 * it only looks for a catalog file the site's operator has deliberately published.
 */
object FeedDiscovery {
    fun candidates(input: String): List<String> {
        var s = input.trim()
        if (s.isEmpty()) throw FeedException("Enter a website or catalog address.")
        if (s.startsWith("http://", ignoreCase = true)) throw FeedException("Only secure (https) addresses are supported.")
        if (!s.startsWith("https://", ignoreCase = true)) s = "https://$s"
        val uri = try { URI(s) } catch (e: Exception) { throw FeedException("That doesn't look like a valid address.") }
        val host = uri.host ?: throw FeedException("That doesn't look like a valid address.")
        val origin = "https://$host" + if (uri.port != -1) ":${uri.port}" else ""
        val path = uri.path.orEmpty().trimEnd('/')
        if (path.endsWith(".json", ignoreCase = true)) return listOf(s)
        return listOfNotNull(
            if (path.isNotEmpty()) "$origin$path/cineshelf-catalog.json" else null,
            "$origin/.well-known/cineshelf-catalog.json",
            "$origin/cineshelf-catalog.json",
        ).distinct()
    }
}

object FeedClient {
    private const val MAX_BYTES = 5_000_000
    private const val MAX_REDIRECTS = 3

    /** Blocking. Call from Dispatchers.IO. https only, size-capped, limited redirects. */
    fun fetch(startUrl: String): String {
        var url = startUrl
        for (hop in 0..MAX_REDIRECTS) {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            conn.instanceFollowRedirects = false
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("User-Agent", "CineShelf/0.1")
            try {
                val code = conn.responseCode
                if (code in 301..308 && code != 304) {
                    val loc = conn.getHeaderField("Location") ?: throw FeedException("The server sent an empty redirect.")
                    val next = URL(URL(url), loc).toString()
                    if (!next.startsWith("https://", ignoreCase = true)) {
                        throw FeedException("The server redirected to a non-secure address.")
                    }
                    url = next
                    continue
                }
                if (code !in 200..299) throw FeedException("The server answered with HTTP $code.")
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                conn.inputStream.use { input ->
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > MAX_BYTES) throw FeedException("The catalog is too large (limit 5 MB).")
                        out.write(buf, 0, n)
                    }
                }
                return out.toString(Charsets.UTF_8.name())
            } finally {
                conn.disconnect()
            }
        }
        throw FeedException("Too many redirects.")
    }
}
