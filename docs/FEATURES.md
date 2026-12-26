# VYRK feature matrix

## Phones and tablets (v0.1.40)

One APK: VYRK shows the remote interface on TVs (television UI mode, or no touchscreen) and a touch interface on everything else. Evidence `phone` = `ci/phone.sh` on a Pixel 6 emulator (API 34), screenshots in the `ci-phone` pre-release.

| Requirement | Where | Status | Evidence |
|---|---|---|---|
| Device choice: TV interface on TVs, touch interface on phones and tablets; TVs unchanged | `ui/phone/FormFactor.kt`, `AppRoot.kt` | Done | phone; E2E (TV journey unchanged) |
| Phones rotate freely, drawn edge to edge; the player is landscape and immersive | `MainActivity.kt`, `PlayerActivity.kt`, manifest | Done | phone |
| Sign-in opens Stremio's page in the browser, with the code for another device; Use without an account | `ui/phone/PhoneScreens.kt` | Built | phone (screen and guest path); browser sign-in not completed in CI |
| Bottom bar (Home, Search, Library, Settings); page strip (Home, Movies, Series, Anime, Live, Discover) | `ui/phone/PhoneRoot.kt`, `PhoneBrowse.kt` | Done | phone |
| Swipeable featured titles, Continue Watching (tap resumes), catalogue and Top 10 rows, See all | `ui/phone/PhoneBrowse.kt`, `PhoneOverlays.kt` | Done | phone |
| Title page: Play/Resume, library, trailer in YouTube, watched, cast, seasons and episodes, sources | `ui/phone/PhoneInfo.kt` | Done | phone (film with sources); series episodes not driven in CI |
| Title menu, add-on install confirmation, add-on configuration in the browser, person pages, Discover | `ui/phone/PhoneOverlays.kt` | Built | phone (install confirmation) |
| Search with the keyboard and voice; Library grid with filters and sort | `ui/phone/PhoneScreens.kt` | Done | phone |
| Settings groups (add-ons, streams, subtitles, languages, appearance, sound, about and updates); TV-only options left out | `ui/phone/PhoneSettings.kt` | Done | phone (Settings and Add-ons pages) |
| Player: tap for controls, double-tap ±10 s, draggable timeline, audio and subtitles, sources and sleep sheets, prompts, Back leaves | `player/PhonePlayer.kt` | Done | phone (playback, controls, audio and subtitles sheet, Back) |

## Anime browsing (v0.1.22)

- Switch to Anime / Switch to Regular below the tab bar, saved per profile.
- Anime Home, Movies and Series use anime catalogues; actual item types separate films and series, including mixed `anime` catalogues. Continue Watching uses known anime IDs, tags or explicit metadata mappings.
- Sixteen genre chips with All genres. Requests use advertised genre options (including Sci-Fi/Science Fiction and Shojo/Shoujo, Shonen/Shounen aliases); other catalogues filter supplied title tags. Missing tags are not guessed.
- See all retains the filter. Empty filtered pages can load more using raw provider offsets; repeated pages stop pagination. No anime catalogues produces an instruction to add or enable one.
- Verification: core/model/profile tests and `ci/anime_mode_probe.py` drive the ordinary UI with TV remote keys, including all-genre-strip reachability, type separation, empty results, saved preferences and switching back. Physical Shield verification remains pending.

One row per requirement. **Status**: Done (implemented and verified), Built (implemented, not
verified end to end), Partial (some of it is missing), Not done.
**Evidence**: `core` = unit test in `core/src/test`, `E2E` = `ci/e2e.sh` on the Android TV
emulator, `showcase` = `ci/showcase.sh` captures, `probe` = checked against the live service.

Last verified on 2026-11-04: locally on an Android TV emulator API 36 (x86_64, 1920×1080, density
320) with the minified release APK; on an NVIDIA SHIELD TV (Android 11) signed in to a real Stremio
account; and by GitHub Actions, where the unit tests, release build and emulator journey (API 34,
tv_1080p) pass on every push to `main` (last at 645a1ff, run 41886508067). The CI showcase job has
not run yet.

## Identity and build

| Requirement | Where | Status | Evidence |
|---|---|---|---|
| VYRK name, angular-V mark, wordmark, TV banner as original vectors | `res/drawable`, `ui/components/Brand.kt` | Done | showcase |
| Opening on a cold start (about 3.7 s): molten gold runs round the V on dark iron, fills it and cools to brushed gold, one pulse; the V settles, VYRK and "Forged for Streaming" appear; then the V opens into a window onto the app (gold rim) and the camera dives through it into the app. Drawn with OpenGL ES 2 on its own surface, context and thread (shaders fill and trace the V exactly), so the app starts and loads underneath without slowing it or waiting for it; drops smoke and bokeh if a device falls behind. OK, Enter, Back or a tap skips it and never reaches the screen underneath; focus stays with the app. Not on resume or rotation. Off with Reduce motion, Android's animations off or a screen reader; slow motion with Developer options › Animator duration scale. Plain near-black splash (Android 12+) leading into it. Sound off unless Settings › Opening sound (TV). Timing in one place | `ui/intro`, `core/brand/IntroTimeline.kt`, `core/brand/Emblem.kt`, `tools/gen_intro.py`, `tools/preview_intro.py` | Built | core (timing, geometry against the brand mark); E2E in slow motion (plays to its end, OK skips mid-way without pressing Use without an account, focus after, not again on coming back). Not yet measured on a TV box: the emulator draws in software (about 6 frames a second there) |
| Obsidian #0B141D / frost #A9E1F3 palette, Plus Jakarta Sans bundled | `ui/theme/Theme.kt`, `res/font` | Done | showcase |
| Package `com.vyrk.tv`, GPL-3.0, minSdk 23, per-ABI + universal APKs | `app/build.gradle.kts`, `LICENSE` | Done | local release build |
| Two modules: pure-Kotlin `core`, Android `app` | `settings.gradle.kts` | Done | build |
| Kotlin 2.4.21, AGP 9.5.0, compileSdk 37, targetSdk 36, Compose 1.12.1, tv-material 1.1.0, Media3 1.9.0 + Jellyfin FFmpeg 1.9.0+1, OkHttp 5, Coil 3 | `gradle/libs.versions.toml` | Done | build |
| Branding properties `vyrk.*` overridable with `-P` | `gradle.properties` | Built | — |
| Store build without REQUEST_INSTALL_PACKAGES and updater UI | `src/store/AndroidManifest.xml`, `Updater.kt` | Built | — |

## Account, add-ons

| Requirement | Where | Status | Evidence |
|---|---|---|---|
| Stremio pairing: `link.stremio.com/api/v2/create` and `read` (101 = pending), QR + link + code | `core/account`, `PairingScreen` | Done | probe (create, read 101), core; real account signed in on an NVIDIA SHIELD |
| Account API getUser, addonCollectionGet/Set, datastoreMeta/Get/Put, logout | `core/account/StremioAccount.kt` | Built | probe (error envelope, code 1), core (request bodies); real account on the SHIELD downloaded its add-ons and library (Continue Watching); saving add-ons, pushing library changes and logout not checked live |
| Expired session (code 1) keeps data, offers Reconnect | `ProfileSession`, Settings › About | Built | core |
| First run opens straight on the Stremio sign-in QR code, with a small "Use without an account" (Cinemeta + OpenSubtitles); Back leaves the app | `Onboarding.WelcomeScreen`, `PairingScreen(firstRun)`, `ProfileSession.installDefaults` | Done | E2E (guest from the QR screen) |
| One profile: opened at startup with no picker or PIN (profiles, the profile editor and PIN pad were removed; data from an older version with several profiles keeps the last one used) | `AppRoot`, `AppGraph` | Built | E2E (startup, restart restore) |
| Add-on protocol: manifest, catalog/meta/stream/subtitles, IDs percent-encoded as stremio-core does | `core/addon` | Done | core, E2E |
| Install from typed URL, `stremio://`, `vyrk://install?url=` with confirmation for external links | `AppRoot`, `InstallConfirm` | Done | E2E (deep link), core (normalisation) |
| Settings › Add-ons (no Add-ons tab): install from URL, version, description, tags, redacted URL, reorder, configure QR, refresh, remove, save to account | `SettingsScreen`, `AddonActions`, `AddonCard` | Done | emulator check, API 36: no Add-ons tab, opens on Install from URL, URL keyboard opens and Cancel returns focus, add-on cards reachable |
| Streaming-server add-ons skipped with an explanation | `CatalogRules.needsStreamingServer` | Built | — |
| AddonClient concurrency limit 8, per-provider timeouts | `core/addon/AddonClient.kt` | Done | core |

## Browsing

| Requirement | Where | Status | Evidence |
|---|---|---|---|
| Fixed 68dp bar: logo, tabs with icons, compact search field, avatar; Live only with TV catalogues. No notifications bell: VYRK has nothing to notify about | `MainScreen` | Done | E2E |
| Settings gear at the right of the bar (no avatar or profile menu) | `MainScreen.NavGear` | Built | E2E (gear → Settings) |
| Tabs: the open tab is an accent pill with a soft glow, the focused tab is filled with the accent; one permanent FocusRequester per tab | `MainScreen.NavTab` | Done | E2E, API 36 emulator captures |
| Up into the bar lands on the active tab; Back on a tab → Home; Back on Home → tab strip | `MainScreen` | Done | E2E |
| Settings → Profile & appearance → Theme saves Classic (default) or Cinema per TV profile. Both use the same library and Home row order. | `SettingsScreen`, `ProfileSettings` | Built | `BrowseThemeTest` |
| In Cinema, the focused title stays in a white 16:9 frame with facts and a synopsis below. Left and Right scroll the posters in browse, Search and Related rows. Returning from details restores the title. Classic retains its separate Expanding cards setting. | `CinemaRow`, `CinemaCard` | Built | `CinemaRowTest`, Android TV 36 emulator |
| Cinema gently pans and zooms the featured art while visible. Motion pauses during playback and is disabled by Reduce motion. Cinema fills the rounded banner with artwork and, when available, starts a trailer with sound at half volume. It loads behind the artwork after 0.3 seconds, and a YouTube video is shown 4 seconds after it starts, to hide its pause symbol. Video is center-cropped with an extra 8% zoom. Play or Resume is its only button; as in Classic, Left/Right on it move through the titles and light the arrow at that side, and hold OK or Menu opens the title menu (More info, Preview, library, watched). The glow samples three areas locally on Android 8 and later, with artwork tint as a fallback. | `CinemaHero`, `BannerGlow`, `BannerTrailer` | Built | `BannerPlaybackTest` covers the YouTube volume commands. Physical TVs remain unverified. |
| The banner, rows, Trailer button and Extras play an add-on's trailer file directly; the first three try it before YouTube. Cinema's YouTube trailers share one player (`SharedPlayer`), closed after 90 seconds unused. Playback stops when the page loses focus, a row or overlay opens, or the title changes. The banner returns to artwork at the end or when sources fail. Autoplay featured trailers, Reduce motion and Previews Off control autoplay. | `BannerSource`, `BrowsePage`, `BannerPlayback` | Built | `BannerSourceTest`, `BrowseThemeTest`, `BannerPlaybackTest` |
| Classic hero with backdrop, large logo, facts, IMDb, genres, synopsis, Starring and Director with icons; Watch now/Resume (accent pill) as its only button; hold OK or Menu opens the title menu (Remove from Continue Watching when it's there, More info, Preview, library, watched); Left/Right on Watch now move through the carousel (repeats ignored), lighting the arrow at that side; the arrows at the left and right edges are indicators, not focusable; position dots level with Watch now; coming in from the tabs or rows always lands on Watch now; the same height on every page | `browse/Hero.kt` | Built | E2E (Movies and Series open on Watch now) |
| Full-screen wallpaper behind the Classic hero and rows, shaded under text and blending into the ambient background. The selected catalogue image stays while full details arrive. Changing title clears the previous image immediately; the new title fades in when its own image loads. Failed images try this title's fallbacks, then stay ambient. Metadata, TMDB requests and logo caches use both type and ID | `Hero.Wallpaper`, `BrowsePage`, `core/art/Artwork` | Done | core regression tests and isolated API 36 emulator captures: later metadata, movie/series ID collision, delayed image followed by a missing image |
| Title logos trimmed of empty margins (`TrimTransparent`) and fitted to one box shared by the Classic hero and the title header (360×150), so a logo keeps its size as focus moves; bold title when no logo loads | `Hero.HeroLogo`, `components/TrimTransparent` | Done | API 36 emulator captures |
| Artwork fallbacks: catalogue art, matching full metadata, TMDB, then metahub. Explicit provider IMDb mappings enable anime fallbacks without changing Kitsu playback IDs. Prepare TMDB fallbacks even for a supplied URL that might fail; empty transparent logos try the next source; a readable title remains while loading or after failure | `core/art/Artwork`, `rememberTitleArt`, `HeroLogo`, `TrimTransparent` | Done | core mapping/selection tests; isolated API 36 captures for failed, empty, delayed and later-metadata logos. Anime Catalogs' public Kitsu metadata mapping checked; live TMDB not exercised (local builds have no key) |
| Continue Watching filled from the full meta when the library entry has no name or poster (Game of Thrones showed a blank card); posters fall back to Cinemeta's by IMDb id, then a titled card, never blank; header uses the full meta's logo and backdrop | `BrowsePage`, `Rows.Poster` | Done | SHIELD screenshot (Game of Thrones card, logo and backdrop) |
| Continue Watching cards are wide (184×84 dp, about 2.2 : 1): backdrop (add-on, then Cinemeta, then poster), title logo, play button, 3 dp accent progress bar, episode and time left, tick when watched; zoom on focus | `Rows.ContinueCard` | Done | API 36 emulator captures ("S1 E1 · 1m left"), E2E (focus restored after restart) |
| Top bar fades into the artwork on browse pages and Settings (no solid edge); Library and Search sit in ambient teal/violet light under a lighter fade | `MainScreen`, `components/Design.AmbientBackground` | Done | API 36 emulator captures |
| Hero titles and position stay locked across the info page, playback and tab switches | `BrowseModel.lockHero` | Done | emulator check (Home → Movies → Home keeps the title) |
| The hero rotates every 9 seconds. Cinema allows up to 30 seconds for a trailer. Rotation pauses with focus on the hero, an overlay or preview open, the hero scrolled away, the app in the background or Reduce motion on. | `BrowsePage` | Built | — |
| Hold Select / Menu on Watch now opens info | `Hero` | Built | — |
| Title header (56%), large logo, facts, two-line synopsis, hint line | `browse/Hero.kt` | Done | emulator capture, showcase |
| Header and hero hold still while a title loads: facts, genres, two synopsis lines, Starring and Director keep fixed heights, so the logo's share never changes; the first logo that loads for a title is kept (it used to be replaced by another logo when the full details arrived) and is the one the hero and title page show too | `Hero.HeroLogo`, `MetaFacts(reserve)`, `CreditLines(reserve)`, `produceMeta` | Done | screen recording along a row on an API 36 emulator: no line moved and no logo changed. v0.1.2 could keep the previous title's logo (details and TMDB artwork from the title just left were offered for one frame); both are now tagged with the title they belong to: fast back-and-forth over cached titles on an API 36 emulator, every header matched its poster |
| Runtimes shown one way ("1h 35m", "2h", "45m") whatever form the add-on uses ("95 min", "1.6h", "2h 10min") | `core/addon/RuntimeText` | Done | core |
| Byte downloads (Matroska chapter reads) keep at most the bytes asked for, 4 MB without a range; a server that ignores Range no longer streams the whole video into memory (CI OutOfMemoryError while playing) | `core/net/ByteRange`, `OkHttpTransport.getBytes` | Done | core; local journey peak heap measured before/after |
| Add-on request timeout starts when the request has a slot (waiting behind slow add-ons no longer times rows out); add-on failures logged as `VyrkPerf` lines with the redacted reason | `AddonClient`, `AppGraph` | Done | core; SHIELD log showed the real cause of empty rows (an add-on answering HTTP 500) |
| A held OK that opens a menu or info page never clicks inside it (no accidental Resume/Play) | `OverlayWindow` | Done | emulator check (long press on a poster opens the menu, player not started) |
| Automatic muted trailer, artwork until it plays. Classic waits 2 seconds; Cinema loads it after 0.5 seconds | `preview/Trailers.kt` | Done | showcase (trailer playing on the emulator) |
| Rows: "<catalogue> - <type>", lazy load, placeholders, paging, retry, empty state, See all, hide row | `browse/Rows.kt`, `BrowseModel` | Built | E2E (load), showcase |
| Rows shared across tabs (one row per catalogue for the session), so a catalogue loaded on Home appears at once on Movies or Series | `RowStore`, `BrowseModel` | Done | emulator capture (Movies complete 0.25 s after the first switch) |
| Every catalogue tab is built when add-ons are known; the open tab fetches its first 6 rows at once, other tabs their first 3 | `MainScreen`, `BrowseModel.prefetch` | Done | emulator capture |
| Hero keeps its slot while its titles load and focus waits for it, so it shows on the first visit to a tab | `BrowsePage` | Done | E2E (Movies and Series open on the featured row) |
| Each tab keeps its scroll, row scroll and selected title; Down from the tab strip returns to that title | `BrowseModel`, `BrowsePage` | Done | E2E (Home → Movies → Home keeps the poster) |
| Visited catalogue pages stay composed while hidden; revisits switch in the same frame as the tab highlight, first visits one frame after it; add-on JSON decoded off the main thread | `MainScreen.keepAlive`, `BrowsePage(active)`, `AddonClient` | Done | `ci/perf_tabs.sh` on the emulator: revisit 30 ms median, UI-thread work 4 ms (was 37 ms, 9 ms); see docs/PERFORMANCE.md |
| No UI-thread regex compiling while rows are built (catalogue → streaming service matching), search ranking or source parsing; rows not rebuilt when unchanged | `CatalogRules`, `BrowseModel.rebuild`, `SearchRanking`, `StreamInfo` | Done | `ci/perf_tabs.sh` on an NVIDIA SHIELD TV (real account): tab switch 1228 → 46 ms median, first visit page 1366 → 250 ms; no UI-thread stall over 156 ms (`Perf.watchStalls`); see docs/PERFORMANCE.md |
| Images requested ahead at drawn size: hero backdrops and logos, first 8 posters of the first 8 rows; posters use AsyncImage; up to 16 requests per host | `BrowsePage.prefetchImage`, `Rows.kt`, `OkHttpTransport` | Done | emulator capture |
| Focused row sits below the header; vertical moves land on the first title | `browse/Scrolling.kt`, `Rows.kt` | Done | E2E |
| Comfort-zone BringIntoViewSpec (12%/10%) and page spec with atomic flags | `browse/Scrolling.kt` | Done | E2E |
| Poster progress, watched tick, "New" badge with text | `Rows.kt` | Partial | E2E (progress); New badge not exercised with real data |
| Restore exact poster after info page, playback and restart; neighbour or hero fallback | `BrowsePage` | Done | E2E |
| Media cards (TV `Poster` and its expanded face, phone `PhonePoster`; films, series, anime): facts row at the foot over a soft shade (year; IMDb out of 10 with an "IMDb" label; Rotten Tomatoes' critics' Tomatometer as a percentage with an "RT" label), wrapping on narrow cards; age certificate badge top-right beside the watched tick; artwork crops biased upward, other-orientation pictures shown whole over a blurred copy; titles in one fixed logo slot, else the name. IMDb: the catalogue's `imdbRating` only for IMDb-keyed titles (Anime Kitsu sends Kitsu's), else Cinemeta's by IMDb ID (bundled anime IDs, or TMDB's external ID); hero and title pages follow the same rule. Certificate: TMDB `release_dates` (theatrical first) or `content_ratings` for the device's region, one request after `/find`, kept for the session. Zero scores shown; missing values hidden. Rotten Tomatoes: optional field, no source yet (needs a ratings provider such as MDBList or OMDb, with a user-entered key). Per-title focal points: supported by `CardArtwork(focus)`, no source yet | `core/catalog/CardFacts`, `TmdbClient.facts`, `CardFactsSource`, `browse/MediaCard.kt` | Built | core (parsing, zero scores, trust rule, region certificates, one request after find, caching) |
| Anime key art (AniList, Kitsu and MyAnimeList cover hosts) gets the title at the poster's foot: the logo (add-on's, else metahub by IMDb ID, from the bundled anime IDs when needed), else the name; shaded; above the progress bar; TV and phone posters everywhere; other posters unchanged | `Artwork.isKeyArt`, `KeyArtTitle`, `Poster`, `PhonePoster` | Built | core (host rules) |
| Anime artwork IDs: Kitsu / MyAnimeList → IMDb (else TMDB, same kind only) for about 8,400 titles, bundled (Fribb/anime-lists, ODbL), used for logos and backdrops (TMDB, fanart.tv, metahub) when the title's own metadata has no IMDb ID; read off the main thread at start; never replaces the title's ID | `core/anime/AnimeArtIds`, `Artwork.logos/backdrops(lookup)`, `rememberTitleArt`, `cardLogos` | Built | core (lookup rules, bundled list, metahub URLs) |
| Anime only from reliable signals | `core/catalog` | Done | core |
| Top 10 rows per service, ranked numbers, first 10, before other rows | `CatalogRules`, `Rows.kt` | Done | showcase, core |
| Top 10 numbers from the supplied artwork (numbers 1–10, 85 : 148): outlined digits as tall as the posters, white on the left and fading to clear towards the poster, fainter down the ranks (50 % for 1 to 30 % from 5; 31 % for 10, whose 0 overlaps the 1) | `Rows.RankNumber` | Built | — |
| Top 10 suggestion card, install via confirmation, Not now hides it | `Top10Card` | Done | E2E, showcase |
| AniList on the Anime tab, no account: four lists (Trending, Popular this season, All-time popular, Top rated) in one GraphQL request (`graphql.anilist.co`, `isAdult: false`), then a row per genre (AniList's 17 non-adult genres, then the Isekai/Shounen/Seinen/Shoujo tags; trending, then popularity), the first four right after the lists and the rest as they come on screen, four to a request; only variables a request uses are declared; each row cached 30 min; titles open as `kitsu:ID` through your add-ons (bundled AniList→Kitsu list from Fribb/anime-lists, ODbL; newer titles looked up as `anilist:`/`mal:` through an add-on that reads them); only titles an add-on opens are shown; without a Kitsu add-on, a card offers Anime Kitsu; a failed request leaves Retry (on the first list, or on each genre row); TV and phone | `core/anime/AniList`, `AniListKitsu`, `browse/AniListRows.kt`, `tools/gen_anime_ids.py` | Built | core (queries, parsing, ID list, per-row cache, failures); E2E (adds Anime Kitsu from the card, focus moves to the first row, the lists load, a title opens, genre rows load ahead and as they come on screen) |
| Previews Off / Manual / Automatic; preview card never takes focus | `PreviewCard` | Partial | E2E; card shows hints, not focusable actions; no Open in YouTube button |

## Info page and sources

| Requirement | Where | Status | Evidence |
|---|---|---|---|
| Classic TV title page, one full-width page in two stops on a near-black midnight stage (`stage` #070D17, `stageSurface` #101B2C; accent from Settings): the title's backdrop right-aligned and blended into the stage (left and bottom fades, a midnight-blue pool low left), no panels over it; hero with logo or the name in large bold type, year · genre · seasons · runtime, certificate (region's, else the add-on's) · IMDb · the quality badges of the source Play would use (films), synopsis up to four lines, Play/Resume, Trailer, Library and Watched; clock top right | `overlays/InfoPage.kt` | Built | CI captures (info-page) |
| Classic tab bar under the hero: Episodes (series) or Sources (films, when shown on the title page), Details, Cast & crew, Related, Extras (each of the last three only when there is something to show). A tab opens as focus reaches it (the hero isn't rebuilt); the open tab is a soft accent pill, the focused one lit. Down from the actions reaches the open tab and the page slides up so the tabs sit at the top (200 ms; snaps with Reduce motion); Up returns to the last action focused; Back from the tabs returns to Play, Back again closes the page | `InfoPage.InfoTabBar` | Built | E2E (film: tabs, cast row, Back; series: Episodes tab, seasons, Back) |
| Details tab: only what a source gives: director (films) or creators (series), writers, genres, release or first-air date, country, original language, production companies, certificate, IMDb score; the whole synopsis beside them only when the hero cut it short; TMDB and IMDb credited when used | `TitleTabs.DetailsPanel` | Built | CI capture (info-tabs) |
| Cast & crew tab: cast as large 3:4 portraits (name, character), scale and accent edge with focus, lazy row of 15 then View all (the whole cast as a grid; Back returns to the row); crew (creators, directors, writers, composer, producers, cinematographer; roles merged per person) as compact cards; OK opens the person page (names without a TMDB id search) | `TitleTabs.CastPanel` | Built | E2E (cast row takes focus), CI capture (info-cast) |
| Related tab: TMDB's recommendations as the app's own poster cards (facts row, certificate); OK opens the title through your add-ons by its IMDb ID (search when there is none) | `TitleTabs.RelatedPanel` | Built | — |
| Extras tab: TMDB's YouTube videos (trailers, teasers, clips, featurettes, behind the scenes, bloopers) and the add-on's trailers, one per video, shown when there's more than the Trailer button plays; OK plays one full screen with sound, OK again opens it in YouTube, Back closes it and returns to its card | `TitleTabs.ExtrasPanel`, `ExtraPlayer` | Built | — |
| TMDB details for the title page in one request: credits, creators, certificate, IMDb ID, original language, release date, production companies and countries, videos and recommendations (`append_to_response`), kept for the session; the certificate also answers the cards' facts | `TmdbClient.details` | Built | core (movie and show answers, missing fields, one request, caching) |
| Back returns to the poster from the title actions. Cinema also has a Back button above the title. | `Overlays` | Done | E2E |
| Below 760dp wide: info and sources as tabs | `InfoPage` | Not done | — |
| Play always starts the best-ranked source | `Playback` | Done | E2E |
| Sources pane: counts, Refresh, resolution and language filters, cards, Recommended, details with ranking reasons, explained exclusions, per-case empty messages | `InfoPage.SourcesPane` | Done | E2E, showcase |
| Settings: show sources on info page, load sources when opening details | Settings › Streams | Built | — |
| Series season guide: season picker, Mark season watched, episodes with still/air date/synopsis/progress/watched, episode menu, unaired local date/time, blur unwatched | `InfoPage.SeasonGuide` | Built | showcase |
| Cinema on TV shows title information, credits, seasons and episodes on one scrolling page. Down reaches more sections and Back returns to Play. The episode on the button follows playback progress and watched history. Its artwork moves like the theme's Home banner, pauses below the first section and is still with Reduce motion. | `CinemaInfo`, `InfoPage` | Built | `CinemaInfoTest` |
| Cinema shows a season as one row sliding past the same fixed frame as Home's titles (`CinemaRail`), opening on the next episode, with its air date, length and synopsis below. Both ends hold and Up returns to the season. Hold OK or press Menu for watched actions. Classic retains its list. | `CinemaEpisodeRow`, `CinemaRail` | Built | `CinemaEpisodesTest`, E2E |

## Ranking and playback

| Requirement | Where | Status | Evidence |
|---|---|---|---|
| Stream parsing (resolution, release, codec, HDR/DV, audio, channels, languages, size, 3D, cached, binge group) | `core/stream/StreamInfo.kt` | Done | core |
| Hard limits, presets, display-aware HDR, format/HDR prefs, language order, CAM, determinism | `core/stream/StreamRanker.kt` | Done | core |
| Device fit: decoder max height per codec, physical display HDR/DV, bandwidth from Media3 samples ≥512 KB, ±90/±35 points | `DeviceCapabilities`, `core/playback` | Built | core (rules); emulator values only |
| Undecodable files skipped in every preset (Add-on order too): 10-bit/HDR/Dolby Vision HEVC without an HEVC Main 10 decoder, Dolby Vision-only without a Dolby Vision decoder, and any kind of file (codec, 8/10-bit, 4K) that failed to decode on this TV this session; shown with reasons in the sources list; This TV lists HEVC 10-bit and the Dolby Vision decoder | `StreamRanker.exclusion`, `formatGroup`, `DeviceCapabilities.hevcMain10` | Done | core; the owner's emulator reports HEVC 10-bit ✗ and no Dolby Vision decoder, where Add-on order had picked 70–85 GB 4K Dolby Vision remuxes and the decoder failed on each |
| Memory +1000, same release group +500 | `StreamRanker`, `TitleMemory` | Done | core |
| PlayerActivity on Media3 with FFmpeg audio fallback, HLS/DASH, OkHttp | `player/` | Done | E2E (playback) |
| Debrid: Real-Debrid (device code + QR) or TorBox (API key) in Settings › Streams; torrent sources play as direct links; TorBox cache checked before ranking (uncached set aside, ready ones tagged ⚡); Real-Debrid asked at play time, not-ready torrents deleted again and skipped without counting as a try; file chosen by name, index, episode, then largest non-sample video; p2p add-ons allowed while connected | `core/debrid`, `DebridAccount`, `PlayerModel.playCandidate`, `AppGraph.rankStreams` | Built | core (file choice, both services' flows against recorded API replies, ranking); not checked against live accounts |
| Backup player: mpv (libmpv) behind Media3's Player interface; a decoder or container failure, or no picture once the file loaded, retries the same source in mpv once before the next source; When needed / Always / Off; Android 7+ | `MpvPlayer`, `PlayerEngine`, `RecoveryPolicy` | Built | core (policy); CI builds it; real-TV playback not checked |
| Dolby Vision profile 7: converted to 8.1 on decoders that take profile 8 (enhancement layer dropped; with a full enhancement layer the mapping becomes the identity), else played as its HDR10 base; per-frame RPU rewrite in an extractor wrapper | `core/dovi`, `DolbyVision7.kt` | Built | core (bit-exact against dovi_tool's test RPUs); not checked on a Dolby Vision TV |
| Instant start: on the title page (after 1.5 s), ranks the sources for what Play plays, fetches a torrent's debrid link and caches the first seconds of the top playable source (next one if it errors) in a 192 MB LRU cache the player reads (never writes); the ranked list is handed to the player; cancelled on leaving or Play | `InstantStart`, `PlayerEngine` (CacheDataSource), `Playback.start` | Built | E2E (ready on the title page, then the first frame read from the cache) |
| Playback report: device, decoders, Dolby Vision profiles, display, playback settings and the recent (redacted) log, packed (raw DEFLATE, base64url) into the report page's # link; QR on TV, share sheet on phone; the page unpacks it in the browser and offers copy, save and a prefilled GitHub issue | `core/diag/ReportCodec`, `PlaybackReport`, `site/report.html` | Built | core (round trip, fits the QR budget); E2E opens the QR; the page checked against Kotlin's output in Node |
| Connecting screen: the title's logo (or name) fills left to right as a loading bar (metadata → sources → buffer), with no bright edge and no buttons (Back leaves); focus on an invisible holder, requested until the player window has focus; status text kept for TalkBack only | `PlayerScreen.LogoLoader`, `PlayerModel.loadProgress` | Done | E2E, emulator capture |
| Up to three candidates, 12 s first-frame timeout (no retry: the next source straight away), retries for network and server errors, error classes, link refresh, resume position; after a decoder failure, sources of another kind are tried first | `core/playback/Recovery.kt`, `PlayerModel` | Done | E2E (broken 4K → refresh → 720p), core |
| Hand-picked source failure asks (Retry / Other sources / Exit); Link expired | `PlayerModel` | Built | core (policy) |
| Stall prompt after three stalls in 60 s, not counting the first 10 s of a source or 5 s after a seek; only asked when a lower-quality source exists | `StallDetector`, `PlayerModel` | Built | core, logic-tests |
| Controls: logo and clock on top, title with year · time left · Ends at, progress with buffer, elapsed/−remaining, centred round buttons around a large Play (labels on focus), key hints, dimmed when paused, 5 s auto-hide; key map. Layout follows Alder-style round controls rather than the brief's button row | `PlayerScreen.Controls` | Done | E2E, emulator capture |
| Audio & subtitles side panel (Audio / Subtitles / Sync & Style), languages as names with flags, unlabelled tracks numbered, codec and channels shown | `PlayerPanels.AudioSubsPanel` | Done | E2E, showcase |
| Audio prefs, original language, avoid commentary, remember choice, passthrough, TV-speaker, Clear Dialogue | `core/playback/Tracks.kt`, `AudioEffects.kt` | Built | core (selection) |
| Subtitle modes, forced-only, memory per title, delay ±10 s, size/colour/background, safe markup stripping | `core/subtitles`, `PlayerModel` | Partial | core; embedded tracks take the delay and style too (`EmbeddedSubtitles`; app unit tests, E2E screenshots). Picture subtitles (PGS, VobSub) take only the delay, and signs placed over the picture keep the file's look. After a seek with a positive delay, lines from just before the new position aren't shown |
| Anime subtitles: add-ons that know only IMDb IDs (OpenSubtitles) are asked with an anime episode's IMDb equivalent from its meta (Anime Kitsu's imdb_id, imdbSeason, imdbEpisode) or, for a film, VYRK's bundled IDs; nothing guessed without a mapping. Untagged embedded subtitles come on under foreign audio when nothing matches your languages | `core/subtitles/SubtitleIds`, `AddonClient.allSubtitles`, `TrackSelector` | Built | core (mapping, requests per add-on, untagged selection), E2E (a Kitsu-ID fixture's subtitles asked as tt…:2:5) |
| Up Next with autoplay, binge continuity, Still Watching after three, sleep timers | `PlayerModel` | Built | — |
| Incomplete episode protection across Media3 ended, Up Next, progress updates and player close; recovery choices, suspect source labels/order for this episode | `EpisodePlaybackGuard`, `PlayerModel`, `LibraryRules` | Built | core regression tests; Android TV remote interaction still needs device verification |
| The next episode starts at its beginning: choosing it stops the current one and saves nothing until the next shows its first frame; progress is saved against the video the player actually has; a saved point past the credits is never resumed (repairs entries saved wrongly by 0.1.10 and older) | `PlayerModel.playNext`, `LibraryRules.resumeMs` | Done | core (resume rules), E2E (GoT S1E1 → S1E2 starts at 0 ms) |
| Frame-rate matching restoring the original mode | `PlayerActivity` | Built | — |
| Skip intro / recap from IntroDB community timings (Show button / Automatic / Off); Up Next at the credits start when known | `core/playback/Segments.kt`, `PlayerModel` | Done | core, E2E (GoT S1E1 via live IntroDB), live probe |
| Timeline chapter markers: IntroDB segments (intro/recap tinted) merged with Matroska chapters | `core/playback/Chapters.kt`, `PlayerScreen.Timeline` | Done | core, E2E |
| Matroska chapters read with HTTP range requests (EBML SeekHead → Chapters) | `core/playback/MkvChapters.kt` | Built | core (synthetic MKV); no MKV with chapters played on a device yet |
| Smart scrubbing: focusable timeline, accelerating Left/Right with chapter snap, Up for chapter mode, OK to seek | `Scrubber`, `PlayerScreen.Timeline` | Done | core, E2E |
| Mid-film audio failure switches track at the same second (same language, simpler codec first) | `TrackSelector.fallbackAudio`, `PlayerModel` | Built | core; no broken audio track was available to trigger it on a device |
| Cast and crew pages from TMDB: photos on the info page, person page with biography and filmography that opens titles through your add-ons | `core/tmdb`, `overlays/Person.kt` | Done | core (fixtures, key clean-up); CI journey and showcase at 568a753: Game of Thrones and Dune: Part Two show TMDB photos, "Cast & crew" on page two, no TMDB failures logged. Before that every request got HTTP 401: the configured key had a byte-order mark in front (now stripped); failures are logged as `tmdb <path> failed: <reason>` |
| MediaSession, audio focus, wake mode, live recovery without VOD progress | `PlayerActivity`, `LibraryRules` | Built | core (live rule) |

## Library

| Requirement | Where | Status | Evidence |
|---|---|---|---|
| Library item and watched bitfield ported from stremio-core | `core/library` | Done | core (stremio-core vectors) |
| Continue Watching rules, 70% watched, 90% credits, advance to next episode | `LibraryRules` | Done | core |
| Save locally on every update; push every 3 min, on pause and exit; pending vs confirmed | `ProfileSession`, `PendingChanges` | Built | core (pending rule) |
| Library tab: filters, sorts, Sync now, "Saved on this device only", Hidden (N) | `LibraryScreen` | Built | showcase |
| Continue Watching first row, newest first, Resume focused on open | `BrowsePage` | Done | E2E |
| Remove from Continue Watching (RewindLibraryItem) everywhere, toast 3.5 s, focus to neighbour or hero | `ItemMenu`, `LibraryRules.rewind` | Done | E2E |
| Item menu entries | `ItemMenu` | Done | E2E |
| New episodes: eligibility, lastVideosIds at most every 6 h (at start, on coming back, or at once when a series is added), released after last watched and not in the future; the badge goes once watched, a failed check keeps it | `core/library/NewEpisodes.kt`, `ProfileSession.refreshNewEpisodes` | Built | core, logic tests, E2E journey |
| Season progress: watched of aired and episodes to come per season, a line under started seasons; "N left" on started series in the Library, from the last episode watched, with ✓ only when none are left | `EpisodeGuide.progress/left`, `InfoPage`, `data/LibraryFacts.kt`, `browse/EpisodesLeft.kt` | Built | core, E2E journey |
| Clock in the top bar, shared with the title page: device's 12/24-hour format, read on the minute and on resume; left out when Search would have under 112 dp | `components/Clock.kt`, `MainScreen.ifRoomBeside` | Built | E2E journey |
| Library filters: in progress / not started / finished, genre, year or decade, lowest IMDb score, combined, with counts; facts from add-ons (series a hundred per request, films one each, four at a time) kept a month in the profile's `facts.json` | `LibraryFilters`, `data/LibraryFacts.kt`, `LibraryScreen`, `overlays/ChoiceMenu.kt` | Built | core, logic, E2E journey |
| Mark watched on a series ticks its aired episodes (synced); Mark unwatched restores the ticks it replaced in this session, else clears a finished series, and leaves one watched in part alone | `ProfileSession.markWatched`, `EpisodeGuide.aired` | Built | logic, E2E journey |
| Upcoming Episodes on Home: the next episode of each show in the library or Continue Watching, within 90 days, soonest first; one `calendarVideosIds` request per add-on, kept 6 h; no anime; Hide row | `core/library/UpcomingEpisodes.kt`, `browse/Upcoming.kt`, `ProfileSession.calendar` | Built | core, logic tests, E2E journey |
| Arrange Home rows: pick a row up with OK, move it, put it down; a switch per row; Reset order; new rows appear after their usual neighbour; hiding from Home keeps the row on other tabs | `core/catalog/RowOrder.kt`, `browse/HomeRows.kt`, `overlays/HomeRowsPanel.kt` | Built | core, unit tests, E2E journey |

## Search, settings, design, remote

| Requirement | Where | Status | Evidence |
|---|---|---|---|
| Search: search catalogues, debounce, cancellation, merged ranking per type | `SearchScreen`, `core/search` | Done | E2E ("matrix"), showcase, core |
| Alphabetical keyboard takes focus; hardware keyboard types; voice; recent searches | `SearchScreen` | Built | E2E (keyboard) |
| Settings: eight groups, profile vs device settings, read-only device report | `SettingsScreen` | Done | E2E (all groups) |
| Settings focus: Right enters a group at its first setting; each row is a focus group, so Left moves between a row's options and Left from its first option returns to that group (with controls on the right, Left used to land on an option in a row above); Down on the last setting stays there | `SettingsScreen.leftToSidebar` | Done | emulator check, API 36 (Picture & sound, Previews, Add-ons; Down at the end of Picture & sound); E2E steps added |
| Settings on glass: frosted sidebar and page over ambient light and the last featured artwork (decoded tiny, 32 % opacity), blurred 36 dp on Android 12+ | `SettingsBackdrop`, `components/Design.glassPanel` | Built | emulator capture on API 36 (blurred); the unblurred look on Android 11 and older (e.g. the SHIELD) not seen yet |
| Settings layout: sidebar with an icon per group, violet glow; page header (icon, name, description) stays put while rows scroll; rows show name and description in a fixed column with controls aligned after it (pills that wrap, On/Off, tick-box chips, swatches); Featured hero / Hero rotation and Poster size / Accent colour side by side, stacked at the Large interface size; aurora light on the page panel | `SettingsScreen`, `components/Design` | Done | E2E (all groups, Right/Left focus), API 36 emulator captures |
| Design tokens: colours, radii, spacing, motion durations in `ui/theme/Theme.kt`; shared parts (glass panel, ambient light, section heading, segmented control, On/Off, check chip, swatch, setting row) in `ui/components/Design.kt` | `Theme`, `Design` | Done | build |
| Reduce motion also snaps tab, dot and artwork cross-fade animations and stops the card zoom | `motionSpec`, `focusZoom` | Built | — |
| Fitted 960×540 canvas, interface size 0.72/0.84/1.0, dialogs re-provide density | `ui/theme/FittedDensity.kt` | Done | 1080p emulator |
| Glow + zoom focus, no white borders; overlays as separate windows | `ui/components` | Done | E2E, showcase |
| Focus never lost, per-key focus trace | `KeyBus`, `ci/e2e.sh` | Done | E2E (104 keys) |

## Security, updates, languages

| Requirement | Where | Status | Evidence |
|---|---|---|---|
| authKey and add-on URLs in a Keystore AES-GCM vault (`addons.enc`, `auth.enc`) | `data/Storage.kt` | Built | — |
| URL redaction for display, logs and diagnostics | `core/addon/AddonUrls.kt` (`Redact`) | Done | core, E2E (logcat scan) |
| Watch Next for the active unlocked profile only; republished only when the row changes (to the minute), not on every saved second of playback | `data/WatchNext.kt`, `LibraryRules.watchNextDigest` | Built | core (digest) |
| Deep links respect PINs | `AppRoot` (links wait for an opened profile) | Built | — |
| GitHub Releases updater: latest, no pre-releases, resumable download, package/version/certificate checks | `data/Updater.kt`, `core/update` | Done | core (rules); v0.1.0 → v0.1.1 through Settings › About & updates on an API 36 emulator (found the release, picked the x86_64 APK, Android's installer updated it, sign-in kept) |
| Automatic updates on opening (Settings › About & updates › Update automatically, on by default): checks GitHub at most every 10 min; downloads (three tries, resuming, broken files deleted), validates package, version and certificate, says so, waits 3 s and installs through a PackageInstaller session, only while VYRK's own screen is in front. Android 12+ with UPDATE_PACKAGES_WITHOUT_USER_ACTION: no confirmation when VYRK installed the current version or nothing is recorded as its installer (at most one silent self-update per 30 s); otherwise Android's confirmation. VYRK closes while it is replaced and has to be opened again (Android blocks reopening from the background). CI, pre-release and side-by-side dev builds don't check | `AppRoot`, `data/Updater.kt`, `UpdateStatusReceiver`, `core/update` | Built | core (rules); API 36 emulator with a local test server: 0.1.11 → 0.1.12 with one confirmation (installed by adb), then 0.1.12 → 0.1.13, 0.1.14 → 0.1.15 and 0.1.15 → 0.1.16 with none. Not yet seen from a GitHub release (the first is the next version after this change), on Android 11 (the SHIELD), or with a film playing while the download finishes |
| Release signing from environment; committed debug key for CI only | `app/build.gradle.kts`, `ci/debug-signing` | Built | local build |
| English + es, pt-BR, fr, de, hi, it generated by a checking script; in-app language override | `i18n/`, `tools/gen_strings.py` | Built | script check (290 keys × 7) |
| Content descriptions on posters and icon buttons | `Rows.kt`, `Controls.kt` | Built | E2E (uiautomator dump) |
| CI: build, e2e, showcase jobs | `.github/workflows/ci.yml` | Built | build and e2e pass on every push to `main` (run 41886508067); showcase not run on CI yet |
| Versioned release: a `vX.Y.Z` tag publishes signed APKs with that version's CHANGELOG section as notes; refuses without signing secrets or notes | `ci.yml`, `ci/release_notes.sh` | Built | notes script run locally; no tag pushed yet |

## v0.1.21 AIO Metadata compatibility

Accept explicit prequel categories as well as Kitsu's Franchise/Prequel labels, with MAL
and Kitsu child/link IDs. A canonical parent ID is accepted only when its explicit provider
mapping matches the requested relation ID and its series name/type match. Selected IDs are
never rewritten. Metadata/provider loading flags prevent premature text fallback, and a valid
late logo is allowed to recover. The normal emulator journey tests an AIO-shaped MAL child,
six-second metadata delay and IMDb parent with a matching Kitsu stamp through the real info page.

## v0.1.20 anime season logos

When a Kitsu series season has neither a supplied logo nor a verified artwork mapping,
follow an explicit Franchise / Prequel link through the user's existing metadata providers.
Borrow only logos from a matching series name after removing a season suffix; do not change
the selected season's metadata, IDs, episodes, background or playback. Only Kitsu series links
are accepted, with at most three visited prequels, cycle detection and a 12 s lookup timeout.
The logo slot stays reserved during this lookup. Regression fixtures cover Dandadan S3 to S2,
unrelated prequels, wrong returned IDs/types, external links, cycles and delayed completion.

## v0.1.19 logo transition and Fanart.tv

The title logo slot stays reserved while an image loads. If all candidates are missing or
failed, allow four seconds for metadata to contribute another candidate before showing text.
Once a text fallback appears, keep it for that visit, so late artwork cannot replace it.
The artwork probe checks both an empty loading slot and text remaining stable after late metadata.

Fanart.tv adds up to six HD/legacy logo fallbacks after the supplied, TMDB and metahub art,
using verified IMDb or explicitly sourced TMDB IDs. English, neutral and Japanese logos are
preferred in that order. The client caches successful/empty answers with expiry, bounds the
cache to 256 titles, and backs off on authentication failures or rate limiting. API keys are
passed in headers and no provider errors or bodies are logged. Unmapped anime keeps its title
fallback; no title-name search guesses a different season. TMDB includes Japanese artwork.

## v0.1.18 buffering and artwork

On-demand playback uses 60–120 s time targets with a compressed-sample byte limit of half
the available Java heap, capped at 256 MiB. Initial playback targets 4 s; rebuffering targets
10 s, with the byte limit taking priority so a large remux cannot cause unbounded allocation
or wait forever for a time target that will not fit. Live TV retains 1 s startup / 2 s refill
targets and a 32 MiB cap. The app requests the larger Android heap, caps the artwork memory
cache at 32 MiB, and isolates media connections from image/catalogue requests. Explicit
provider headers survive the app User-Agent interceptor. Remux or 20 GB+ on-demand sources
have 30 s to produce a first frame before recovery, rather than 12 s.

Actual Media3 unit tests verify time and byte thresholds; HTTP tests verify independent
request queues, headers and timeouts. `ci/buffer_probe.py` compares defaults and production
settings using a synthetic 120 Mb/s stream with controlled pauses on an emulator.
`ci/artwork_probe.py` captures delayed metadata, movie/series ID collisions and missing images
after rapid title changes using the production artwork composables. It also checks broken and
fully transparent logos, later logo metadata and readable titles during slow/failed loads.
Anime Catalogs redirects Kitsu metadata requests to Anime Kitsu; its `imdb_id` is now retained
for artwork lookup only. Titles without supplied art or a valid mapping keep a text title;
no title-name guessing is used. A physical Shield with
a real 50 GB+ remux, provider delivery, HDR and audio passthrough still needs device verification.

## v0.1.17 audit fixes

The JVM regression suite (`:logic-tests:test`) compiles the actual player, session, cache and
audio processing sources with synthetic Android/Media3/keystore boundaries; it uses no real
credentials or external services. It covers the 16 reproduced audit bugs plus dismissal at
end of file, restart persistence, delayed cloud saves, metadata expiry, original-language
selection and hidden-tab fallback. Core tests cover malformed subtitles and TMDB language metadata.
The emulator journey uses local episode metadata for both short-file recovery and normal
autoplay. Physical-TV audio output, real-account cloud writes and every translated player
dialog still require device verification.

## Not verified, and why

- **Showcase on CI**: the showcase job runs on tags, manual runs and `[showcase]` commits and hasn't run yet. README images come from local runs of `ci/showcase.sh` and `ci/e2e.sh` against the real release APK (API 36 emulator).
- **Saving to a real account**: signing in and downloading the add-on collection and library were seen with a real account on an NVIDIA SHIELD. Pushing library changes, saving the add-on collection and session expiry were not checked live.
- **Physical TVs and receivers**: only an NVIDIA SHIELD TV (Android 11) was used, for browsing, artwork and tab timing. Decoder limits, HDR and Dolby Vision output, audio passthrough, Clear Dialogue on real audio, frame-rate switching and Fire OS were not checked.
- **In-app updates on a real TV**: the update from v0.1.0 to v0.1.1 was done on an emulator only.
- **TMDB artwork fallback**: local builds have no TMDB key, so TMDB logos and backdrops have not been seen in the app; the picking rules are tested in core against TMDB's documented responses.
- **Watch Next on the Google TV home screen**: not checked on a Google TV launcher.
- **Translations and 720p/4K layouts on screen**: strings were generated and validated, but only English at 1080p was looked at (the SHIELD also draws its interface at 1080p).
- **Live TV catalogues**: none of the installed add-ons provides one.
- **Matroska chapters on a device and mid-film audio fallback**: tested in core only; no test file with chapters or a deliberately broken audio track was played.


## Discover and menu mode switch (v0.1.23)

The small Anime icon alongside Search and Settings toggles per-profile Anime mode on OK.
It replaces the standalone Anime tab. Regular pages have no secondary control bar; anime
Home/Movies/Series retain the sixteen genre chips. Discover provides a poster grid with
Movies/Series, catalogue (with provider name), and genre selectors using installed add-ons.
Selectors apply on OK, cancel on Back, and return focus to the originating button.
Only catalogue inputs the app can satisfy are listed; required genre catalogues select a
valid option, and search-only catalogues are excluded. Hidden rows remain hidden.
Live is no longer listed in Settings' Hidden tabs. Existing Live catalogue support remains.
