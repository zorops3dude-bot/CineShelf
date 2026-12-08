# CineShelf (MVP)

A Netflix-style browsing and playback app for Android, for content **you own, license, or are authorized to distribute**
(including verified public-domain and openly licensed works). Kotlin, Jetpack Compose, Material 3, Media3 ExoPlayer.

## Run it
1. Open this folder in Android Studio (Ladybug or newer, JDK 17). Let Gradle sync (it uses Gradle 8.9; if Studio doesn't create `gradlew`, run `gradle wrapper` once).
2. Run on a phone or emulator (API 26+). The app is portrait-only.

With no source connected the app runs in **demo mode**: nine fictional sample titles, clearly marked "Sample", with no media
attached. Their Play buttons are disabled and say why. Nothing in demo mode is playable.

## Adding a website (Sources tab)
Enter a site (`media.example.com`) or a direct catalog URL. The app does **not** crawl or scrape sites. It looks for a
catalog file the site's operator has published:

    https://<site>/<path>/cineshelf-catalog.json
    https://<site>/.well-known/cineshelf-catalog.json
    https://<site>/cineshelf-catalog.json

If one is found, its titles are added to the app, cached for offline browsing, and refreshed on launch. You must tick a box
confirming you're authorized to distribute the content. That's an honest prompt, not a verification, so the real rights check
is yours (see "Rights and safety").

## Catalog format (schemaVersion 1)
See `docs/sample-catalog.json` (the `YOUR-CDN` URLs are placeholders to replace with your own hosting).

| Field | Rule |
|---|---|
| `schemaVersion` | must be `1` |
| `rights.statement` | **required**; feed is rejected without it |
| `titles[].license` | **required**: `owned`, `licensed`, `public_domain` or `open_license`; titles without it are skipped |
| `titles[].type` | `movie` or `series` |
| `playback.url`, `posterUrl`, `backdropUrl` | must be `https`; anything else is dropped |
| movie | `playback` on the title, `durationMinutes` |
| series | `seasons[].episodes[]`, each with its own `playback` |

A title or episode with no valid `playback` is shown but marked "Not available to play".

## Structure
    data/   Models, CatalogParser, Feed (discovery, https client, CatalogProvider), DemoCatalog, LocalStore, CatalogViewModel
    ui/     AppRoot (nav), Home, Search, MyList, Detail, Sources, Player, Components, Theme

- **My List, watch progress, sources** are stored locally (SharedPreferences). Catalogs are cached in app files.
- **Series model:** `Title` -> `Season` -> `Episode`. Episode ids are `titleId#episodeId`; the player and Continue Watching use them.
- **Connecting a licensed backend later:** implement `CatalogProvider` (returns `ParsedCatalog`) and return it from `providerFor(...)`
  in `Feed.kt`. The UI only sees `Title` objects, so playback URLs, signed URLs or a distributor API plug in there.

## Rights and safety
- Playback is plain, un-DRM'd streaming via ExoPlayer (progressive, HLS, DASH). No DRM circumvention, no scraping, no third-party site search.
- The app can't verify that a feed's rights claim is true. Only add content you can legally stream, and keep the license
  field accurate. For public-domain or open-license works, confirm the status of the specific work in the specific jurisdiction.
- Cleartext http is disabled; all feeds and streams must be https.

## Known MVP limits
- Not compiled or run in the environment that generated it: expect to fix small things on first sync.
- Player is portrait with Media3's standard controller (play/pause, seek bar, +/-10s). No fullscreen/landscape, subtitles menu styling, casting, downloads or background audio.
- No accounts or backend sync. Signed/expiring URLs or auth headers for playback need a custom `DataSource.Factory`.
- UI strings are inline Kotlin (not yet in `strings.xml`) and the app has no automated tests yet.
