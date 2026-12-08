package app.cineshelf.data

/**
 * Sample entries shown when no authorized catalog is connected.
 * They are fictional, have no artwork or media attached, and are never playable.
 */
object DemoCatalog {
    private const val SOURCE = "Demo catalog"
    private const val NOTE = "Sample episode. No media is attached."

    private fun movie(slug: String, name: String, year: Int, minutes: Int, rating: String, genres: List<String>, synopsis: String) =
        Title(
            id = "demo:$slug", type = TitleType.MOVIE, title = name, synopsis = synopsis, sourceName = SOURCE,
            year = year, genres = genres, durationMinutes = minutes, maturityRating = rating, isDemo = true,
        )

    private fun series(slug: String, name: String, year: Int, rating: String, genres: List<String>, synopsis: String, vararg seasons: List<String>): Title {
        val id = "demo:$slug"
        return Title(
            id = id, type = TitleType.SERIES, title = name, synopsis = synopsis, sourceName = SOURCE,
            year = year, genres = genres, maturityRating = rating, isDemo = true,
            seasons = seasons.mapIndexed { si, eps ->
                Season(si + 1, eps.mapIndexed { ei, epName ->
                    Episode("$id#s${si + 1}e${ei + 1}", si + 1, ei + 1, epName, NOTE, 45, null)
                })
            },
        )
    }

    val titles: List<Title> = listOf(
        movie("lantern", "The Lantern Keepers", 2023, 108, "PG", listOf("Drama", "Adventure"),
            "Three siblings inherit a lighthouse and the secret that keeps its lamp burning."),
        series("mars", "Field Notes from Mars", 2024, "PG-13", listOf("Sci-Fi", "Drama"),
            "A botanist on a small research outpost documents what grows, and what doesn't, in the red dust.",
            listOf("Landfall", "Soil", "The Long Dark"), listOf("Thaw", "Signal")),
        movie("saltwater", "Saltwater Hours", 2021, 96, "PG-13", listOf("Drama", "Romance"),
            "Two ferry workers trade stories across a single winter of night crossings."),
        series("paper", "Paper Cities", 2024, "U", listOf("Documentary"),
            "Model-makers around the world rebuild their hometowns out of cardboard and glue.",
            listOf("Lisbon", "Osaka", "Nairobi")),
        movie("harbor", "Midnight at Harbor Nine", 2022, 112, "16", listOf("Thriller", "Mystery"),
            "A night-shift customs officer finds a container that isn't on any manifest."),
        series("clock", "The Clockmaker's Daughter", 2022, "PG", listOf("Fantasy", "Drama"),
            "An apprentice discovers that her father's clocks keep more than time.",
            listOf("Winding", "Escapement", "Chime")),
        movie("pocket", "Pocket Kingdoms", 2024, 88, "U", listOf("Animation", "Family"),
            "A girl shrinks to the size of a button and joins the rulers of the sewing box."),
        series("roof", "Rooftop Rivals", 2023, "12", listOf("Comedy"),
            "Two rival pigeon-racing clubs share one very small roof.",
            listOf("Coop d'état", "Feather Weight", "Photo Finish")),
        movie("engines", "Quiet Engines", 2020, 74, "U", listOf("Documentary"),
            "A year inside the last workshop that repairs steam locomotives by hand."),
    )
}
