package app.cineshelf.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class CatalogException(message: String) : Exception(message)

data class ParsedCatalog(val name: String, val titles: List<Title>, val skipped: Int)

/**
 * Parses the CineShelf catalog format (schemaVersion 1). See README "Catalog format".
 *
 * Safety rules enforced here:
 *  - the feed must carry a rights statement from the operator;
 *  - every title must declare a license (owned / licensed / public_domain / open_license), else it is skipped;
 *  - playback and artwork URLs must be https, anything else is dropped.
 */
object CatalogParser {
    val allowedLicenses = setOf("owned", "licensed", "public_domain", "open_license")

    fun parse(json: String, sourceId: String, fallbackName: String): ParsedCatalog {
        val root = try {
            JSONObject(json)
        } catch (e: JSONException) {
            throw CatalogException("That address didn't return a valid catalog (it isn't JSON).")
        }
        if (root.optInt("schemaVersion") != 1) {
            throw CatalogException("Unsupported catalog version. Expected schemaVersion 1.")
        }
        val statement = root.optJSONObject("rights")?.str("statement")
        if (statement == null) {
            throw CatalogException(
                "The catalog must include rights.statement, confirming the operator is authorized to distribute these titles."
            )
        }
        val name = root.str("name") ?: fallbackName
        val array = root.optJSONArray("titles") ?: throw CatalogException("The catalog has no \"titles\" list.")

        var skipped = 0
        val titles = array.objects().mapNotNull { o ->
            parseTitle(o, sourceId, name).also { if (it == null) skipped++ }
        }
        return ParsedCatalog(name, titles, skipped)
    }

    private fun parseTitle(o: JSONObject, sourceId: String, sourceName: String): Title? {
        val rawId = o.str("id")?.replace('#', '_') ?: return null
        val type = when (o.str("type")?.lowercase()) {
            "movie" -> TitleType.MOVIE
            "series" -> TitleType.SERIES
            else -> return null
        }
        val name = o.str("title") ?: return null
        val license = o.str("license")?.lowercase() ?: return null
        if (license !in allowedLicenses) return null

        val id = "$sourceId:$rawId"
        val seasons = if (type == TitleType.SERIES) {
            (o.optJSONArray("seasons")?.objects() ?: emptyList()).mapNotNull { s ->
                val sn = s.intOrNull("number") ?: return@mapNotNull null
                val eps = (s.optJSONArray("episodes")?.objects() ?: emptyList()).mapNotNull { e ->
                    val en = e.intOrNull("number") ?: return@mapNotNull null
                    val eid = (e.str("id") ?: "s${sn}e$en").replace('#', '_')
                    Episode(
                        id = "$id#$eid",
                        seasonNumber = sn,
                        number = en,
                        title = e.str("title") ?: "Episode $en",
                        synopsis = e.str("synopsis") ?: "",
                        durationMinutes = e.intOrNull("durationMinutes"),
                        playback = playback(e),
                    )
                }
                if (eps.isEmpty()) null else Season(sn, eps)
            }
        } else emptyList()

        return Title(
            id = id,
            type = type,
            title = name,
            synopsis = o.str("synopsis") ?: "",
            sourceName = sourceName,
            year = o.intOrNull("year"),
            genres = o.optJSONArray("genres")?.strings() ?: emptyList(),
            posterUrl = https(o.str("posterUrl")),
            backdropUrl = https(o.str("backdropUrl")),
            durationMinutes = o.intOrNull("durationMinutes"),
            maturityRating = o.str("rating"),
            license = license,
            playback = if (type == TitleType.MOVIE) playback(o) else null,
            seasons = seasons,
        )
    }

    private fun playback(o: JSONObject): Playback? {
        val p = o.optJSONObject("playback") ?: return null
        val url = https(p.str("url")) ?: return null
        return Playback(url, p.str("mimeType"))
    }

    private fun https(u: String?): String? = u?.takeIf { it.startsWith("https://", ignoreCase = true) }

    private fun JSONObject.str(key: String): String? =
        if (has(key) && !isNull(key)) optString(key).trim().ifEmpty { null } else null

    private fun JSONObject.intOrNull(key: String): Int? =
        if (has(key) && !isNull(key)) optInt(key, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE } else null

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).mapNotNull { optJSONObject(it) }

    private fun JSONArray.strings(): List<String> =
        (0 until length()).mapNotNull { i -> if (isNull(i)) null else optString(i).trim().ifEmpty { null } }
}
