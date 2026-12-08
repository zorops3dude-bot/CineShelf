package app.cineshelf.data

enum class TitleType { MOVIE, SERIES }

/** A stream the operator is authorized to distribute. Always https. */
data class Playback(val url: String, val mimeType: String? = null)

data class Episode(
    val id: String,
    val seasonNumber: Int,
    val number: Int,
    val title: String,
    val synopsis: String,
    val durationMinutes: Int?,
    val playback: Playback?,
)

data class Season(val number: Int, val episodes: List<Episode>)

data class Title(
    val id: String,
    val type: TitleType,
    val title: String,
    val synopsis: String,
    val sourceName: String,
    val year: Int? = null,
    val genres: List<String> = emptyList(),
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val durationMinutes: Int? = null,
    val maturityRating: String? = null,
    val license: String? = null,
    val playback: Playback? = null,
    val seasons: List<Season> = emptyList(),
    val isDemo: Boolean = false,
) {
    val orderedEpisodes: List<Episode>
        get() = seasons.sortedBy { it.number }.flatMap { s -> s.episodes.sortedBy { it.number } }

    /** Only true when an authorized playable asset is actually attached. Demo entries never are. */
    val isPlayable: Boolean
        get() = !isDemo && when (type) {
            TitleType.MOVIE -> playback != null
            TitleType.SERIES -> orderedEpisodes.any { it.playback != null }
        }
}

data class CatalogSource(val id: String, val name: String, val url: String, val addedAt: Long)

data class Progress(val positionMs: Long, val durationMs: Long, val updatedAt: Long)

data class SourceStatus(val titleCount: Int = 0, val skipped: Int = 0, val error: String? = null)

fun licenseLabel(license: String?): String? = when (license) {
    "owned" -> "Owned by the operator"
    "licensed" -> "Licensed"
    "public_domain" -> "Public domain"
    "open_license" -> "Open license"
    else -> null
}
