# Changelog

All user-visible changes. Versions follow `vX.Y.Z` tags.

## Unreleased

## v0.1.81

- **One button on Cinema's banner.** Only Play is left. Press Left or Right on it to move through the featured titles, as in Classic. Hold OK for More info and Library.
- **Trailers start sooner in Cinema.** They load behind the artwork as soon as you stop on a title, and one YouTube player stays ready between them.
- **Trailer files from add-ons play everywhere.** When an add-on supplies its own trailer video, rows, the Trailer button and Extras now play it directly, as the featured banner already did. YouTube is the fallback.
- **Fixed: the Trailer button did nothing for titles opened from the Library, Search or Discover.** The trailer now plays over the page you are on, and closes when you move.
- **Fixed: a rare crash while titles were loading,** seen when picking another catalog in Discover.

## v0.1.80

- **Episodes are a Cinema row.** On a series' page in Cinema, press Left or Right to slide a season's episodes past the fixed white frame. The episode in the frame widens into its picture, with its air date, length and synopsis underneath. The row opens on your next episode. Hold OK or press Menu for watched actions. Classic keeps its list.
- **Moving artwork on the title page.** The picture behind a title's details moves slowly, like the featured banner on Home: Cinema pans and zooms, Classic zooms in. In Cinema it pauses while you are further down the page. Turn on Reduce motion to keep it still.

## v0.1.79

- **One scrolling Cinema info page on Android TV.** Press Down from Play to reach seasons and episodes below the title details. Play shows which episode will start. Press Back to return to Play.
- **Animated featured artwork.** The banner gently pans and zooms until the trailer starts. Turn on Reduce motion to keep the artwork still.
- Featured trailers start with sound at half volume, fill the banner with a slightly tighter crop and hide YouTube playback controls. The speaker button is gone. You can turn off featured trailers in Settings under Previews.
- The episode grid fits multiple cards across the TV and shows season progress. Hold OK or press Menu for watched actions.
- Up and Down move between Cinema rows faster. The selected card and synopsis now expand and close together. Classic keeps its original layout.

## v0.1.78

- **New Cinema rows on Android TV.** Press Left or Right to slide posters past a fixed white frame. The selected title expands into a wide card with its details and synopsis underneath. Press Up or Down to switch rows. Each row remembers where you were.
- The new rows work across browse tabs, Continue Watching, Top 10, Upcoming Episodes, search results and related titles. Cinema keeps its featured banner, poster sizes and Reduce motion support. Classic keeps its original layout and Expanding cards setting.
- **Quicker startup and smoother browsing.** VYRK starts network setup in the background. Cinema loads nearby artwork at card size and skips extra work when you scroll quickly.

## v0.1.77

- **Cinema theme for Android TV.** Choose Cinema in Settings → Profile & appearance → Theme. Each profile starts with Classic and remembers its own choice.
- Cinema puts Play or Resume, More info and a Library button over a rounded banner. A soft glow follows the artwork and the trailer. Use the two arrow buttons to browse titles.
- When a trailer is available it starts muted across the banner. From the right arrow, press Up or Right to reach the speaker, then OK to toggle sound. Turn off **Autoplay featured trailers** in Settings → Previews to keep the artwork. Reduce motion and Previews Off also stop autoplay.

## v0.1.76

- **Upcoming Episodes on Home.** A new row under Continue Watching shows the next episode of each series in your library or Continue Watching, soonest first. Each card says when it airs (Today, Tomorrow, the weekday, or the date) and which episode it is. It looks up to 90 days ahead, and an episode leaves the row once it has aired.
  - Dates come from the same calendar Stremio uses. Anime isn't shown, as in the rest of Home.
  - The row appears only when something is coming. Hold OK on a card and choose "Hide row" to remove it.
- **Arrange Home rows.** Choose the order of Home's rows and which ones it shows, in Settings › Profile & appearance › Home rows, or by holding OK on any title on Home. Press OK to pick a row up, Up or Down to move it and OK to put it down; Back cancels the move. The switch beside each row shows or hides it, and "Reset order" brings back VYRK's own order.
  - Rows from a new add-on appear where they would have been without your order.
  - **"Hide this row" now works on every Home row.** It did nothing on add-on catalogues and "Because you watched" rows. A row you tried to hide before will now be hidden; its switch brings it back.
  - Hiding a catalogue from Home leaves it on the Movies and Series tabs.
- **Season progress.** Each season on a series' page shows how much of it you've watched: "6 of 10 watched", with a thin line under every season you've started. Episodes that haven't aired are counted separately ("2 to come").
  - In the Library, a series you've started says how many episodes are left, counted from the last one you watched. Its ✓ now appears only when nothing is left; before, one watched episode was enough.
- **More Library filters.** Show only titles that are In progress, Not started or Finished, and choose a genre, a year or decade, or a lowest IMDb score. Filters combine, and each menu lists only what your library has, with how many titles that is.
  - A series is Finished when you've watched its newest aired episode, not after its first one.
  - Genres, years and scores come from your add-ons the first time you open the Library, and are kept on your TV for a month.
- **Mark watched works on a whole series.** It now ticks every episode that has aired, here and in your Stremio account, instead of only flagging the series. A series you're partway through offers "Mark watched" rather than "Mark unwatched".
  - Pressed by mistake? "Mark unwatched" puts your earlier ticks back until VYRK is restarted. After that, it clears every tick of a finished series.
  - When a title leaves the Library page you're looking at, the remote moves to the next one.
- **Titles opened from a link keep their name.** Adding one to your library, for example from your TV's home screen, could save it without a name.
- **A clock in the top bar.** The time is in the corner on Home and every other page with the bar, in your TV's 12 or 24-hour format. It is right as soon as the TV wakes; so is the title page's clock, which could be a few seconds behind. If long tab names leave no room, the clock goes and Search stays.
- **New badges now appear.** A series in your library is marked New when an episode has aired since you last watched it. VYRK misread the answer it gets about new episodes, so the badge never showed.
  - The badge goes as soon as you watch the episode or mark it watched, here or on another device once your library syncs.
  - VYRK looks when it starts, when you come back to it (at most every six hours) and when a series is added. If the check fails, the badges stay and it tries again.

## v0.1.75

- **Home no longer opens with nothing selected.** After "Use without an account", a row that loaded at the wrong moment could leave Home with nothing selected, so OK did nothing. "Watch now" is now selected as it should be, unless you've already moved somewhere else.
- **Going back to a row that has gone.** If the row you were last on is no longer there, or is empty, "Watch now" is selected instead of nothing.

## v0.1.74

- **Subtitle settings work on subtitles inside the file.** Size, colour, background and delay used to change only subtitles from add-ons. They now apply to the ones that come inside the video too, in both of VYRK's players.
  - White, the default, keeps the colours an anime or film file gives its own lines; Yellow or Frost replaces them. Signs placed over the picture keep their look.
  - Picture subtitles (as on Blu-ray remuxes) follow the delay, but their size and colours are part of the file.
  - With the subtitles set later, the lines from just before the spot you skip to aren't shown after a skip.

## v0.1.73

- **Subtitles for anime.** Subtitle add-ons such as OpenSubtitles only look titles up by their IMDb ID, while anime from Anime Kitsu (and other anime add-ons) has IDs of its own, so they were never asked and anime episodes had no add-on subtitles. VYRK now asks them with the episode's IMDb equivalent, which Anime Kitsu gives for each episode (its IMDb season and episode, since a Kitsu entry is often one season of a longer show); anime films use their IMDb ID. When an episode has no such mapping, nothing is guessed. Subtitles found this way may be timed for a different release, so subtitle sync (Audio & subtitles) may need a nudge.
- **Untagged subtitles inside anime files now come on.** Many anime releases don't label their subtitle track's language, so VYRK never picked it even with Japanese audio. Now, when the audio is in a language you haven't listed and nothing matches your subtitle languages, VYRK shows the file's own unlabelled subtitles, the default track first. Signs-and-songs tracks and add-on subtitles without a language are still left off.

## v0.1.72

- **A new title page on TVs.** The cramped panel beside the title is gone. The title page is now one full-width page over the title's artwork, which sits on the right and fades into a near-black, midnight-blue background, with nothing laid over it.
  - **At the top:** the logo (or the name in large type), year · genre · runtime, the certificate, IMDb's score and, for films, the picture and sound of the source Play would use, a synopsis of up to four lines, then Play, Trailer, Library and Watched.
  - **Tabs below:** Episodes for a series (or Sources for a film), Details, Cast & crew, Related and Extras. A tab opens as soon as you move to it. Press Down from the buttons and the page slides up so the tabs and their content fill the screen; Back returns to Play, and Back again closes the page.
  - **Details** lists only what your add-ons and TMDB actually give: director or creators, writers, genres, release date, country, original language, production companies, certificate and IMDb's score. The whole synopsis appears there only when the top of the page had to cut it short.
  - **Cast & crew** shows the cast as large portraits with each character's name, then the crew. View all opens the whole cast. OK on anyone opens their page, as before.
  - **Related** shows what TMDB recommends, as ordinary poster cards that open through your add-ons. **Extras** lists the title's trailers, teasers, featurettes and behind-the-scenes videos; OK plays one full screen, OK again opens it in YouTube, and Back closes it. Both tabs appear only when there is something in them.
  - The page's details from TMDB now arrive in one request instead of two. The page follows the accent colour you picked in Settings. The phone app's title page is unchanged.

## v0.1.71

- **Media cards show their facts.** Every poster, for films, series and anime, on TVs and phones, now has a compact row at its foot, over a soft shade: the year, IMDb's score out of 10 and, where a source supplies it, Rotten Tomatoes' critics' Tomatometer. Each source is labelled. The age certificate sits in the top-right corner. The card's border, glow, size and shape are unchanged.
  - **Real values only.** IMDb's score comes from the catalogue for IMDb-keyed titles, else from Cinemeta by the title's IMDb ID. Anime add-ons put their own site's score where IMDb's goes (Anime Kitsu sends Kitsu's), so the hero and title pages no longer label that as IMDb either. A zero is shown as a zero; anything missing is simply left out.
  - **Certificates for your region.** They come from TMDB for the device's region (Android Settings › Languages & region; VYRK has no region setting of its own), and are hidden when TMDB has none for it. Nothing is inferred.
  - **Rotten Tomatoes.** The card has a place for it, but none of the services VYRK uses publishes the Tomatometer, so it stays hidden until a ratings source is connected.
  - **Artwork keeps faces in frame.** Crops keep a little more of the top than the bottom. A picture of the other shape (a landscape image on a poster, a poster on a wide card) is shown whole over a blurred copy instead of being cut through. Titles drawn on cards (anime key art, the expanded card) use one fixed logo slot, and the name when there's no logo.

## v0.1.70

- **Expanding cards look right for anime and more.** A widened card fell back to the portrait poster, cropped to a wide shape, whenever the catalogue gave no backdrop, which was every AniList title. It now:
  - shows a wide picture: the title's backdrop, else Cinemeta's by IMDb ID (anime uses VYRK's own anime list), else the one the header above is showing;
  - uses the header's logo, so card and header match and the logo appears at once;
  - when a title has no wide picture at all, shows the whole poster at the right over a soft, blurred copy of itself instead of a crop through faces.

## v0.1.69

- **Anime posters show their title.** AniList's, Kitsu's and MyAnimeList's covers are artwork without the title on them, unlike the posters on the other tabs, so a row of them was hard to tell apart. Those posters now carry the title's logo at the foot, over a soft shade, or its name when there's no logo. On TVs and phones, in every row, Search, Discover and the Library. Posters that already print their title (Cinemeta's, TMDB's) are left as they are.

## v0.1.68

- **AniList's genres are rows now, not a filter.** Under AniList's four lists on the Anime tab there's a row for each genre, Action to Thriller, then Isekai, Shounen, Seinen and Shoujo, each showing what's popular in that genre right now. The genre bar is gone.
  - The first genre rows arrive right after the four lists; the rest load as you scroll to them, four to a request, so opening the tab asks AniList for no more than before.
  - Hold OK on a poster › Hide row hides a genre you don't want (Settings can bring hidden rows back).
- **Logos for more anime.** VYRK finds a title's logo through its IMDb ID, which anime add-ons give for only some titles (Anime Kitsu for about 4 in 10), so many anime showed their name in plain text. VYRK now carries IMDb and TMDB IDs for about 8,400 anime by Kitsu and MyAnimeList ID, and uses them for logos and backdrops (from TMDB, fanart.tv and Cinemeta's images) wherever an add-on gives none: the header, the title page, the hero and Continue Watching. Titles keep their own IDs for everything else. Anime that no database links to IMDb or TMDB still show their name.

## v0.1.67

- **AniList on the Anime tab.** The Anime tab now opens with AniList, with no account needed: a bar of AniList's genres (Action to Thriller, without the adult ones, plus the Isekai, Shounen, Seinen and Shoujo tags), then four rows: Trending on AniList, Popular this season, All-time popular and Top rated. Choose a genre and all four rows show only that genre; All genres goes back. Your add-ons' anime catalogues follow below as before. On TVs and phones.
  - Titles open through your add-ons like the rest of the tab, by their Kitsu ID (the one Anime Kitsu, AIO Metadata and Torrentio read). VYRK carries AniList's titles with their Kitsu IDs; a title newer than that list is looked up through an add-on that reads AniList or MyAnimeList IDs (Anime Kitsu does). The rows show only titles one of your add-ons can open.
  - With no add-on that opens Kitsu titles, the tab offers to add Anime Kitsu (free, third-party) instead, with the usual confirmation.
  - The rows are kept for half an hour per genre. If AniList doesn't answer, the first row says so, with Retry.

## v0.1.66

- **Instant start.** While a title's page is open, VYRK now gets what Play will play ready: after a second and a half on the page it ranks the sources for that video (the film, or the series' resume or first episode), fetches a torrent's debrid link, and downloads the first seconds of the top source (up to 40 MB; just the file's header when resuming) into a small cache on the device. The player reads that start from the cache while it connects for the rest, and doesn't ask the add-ons again. If the top source answers with an error, the next one is readied instead. Leaving the page or pressing Play stops it; plain files only (not HLS/DASH). On by default: Settings › Streams › Instant start.
  - Debrid links are now kept for an hour, so the link fetched on the title page is the one that plays; a link that stops working is fetched again.
  - The diagnostics now say how long the picture took and how much came from the cache.
- **Send a playback report.** Settings › About › Send a playback report shows a QR code. Scanned with a phone, it opens a page on the VYRK site with the TV's model, its decoders and Dolby Vision profiles, what the display takes, the settings that change playback and VYRK's recent log, with buttons to copy it, save it or open a GitHub issue with it filled in. The report travels inside the link after the "#", which browsers never send to a server; it holds no links, accounts or add-on addresses. The phone app shares the same report through the share sheet.

## v0.1.65

- **Real-Debrid and TorBox.** Settings › Streams › Debrid service connects one of them (Real-Debrid with a code entered on real-debrid.com/device, or a QR code; TorBox with its API key, which the TV keypad types or the phone pastes). Torrent sources from your add-ons then play through it as ordinary web links: torrent add-ons such as Torrentio without their own debrid setup now work, and their torrents are no longer listed as needing a streaming server.
  - TorBox says what it has ready, so torrents it doesn't have are set aside before anything plays and ready ones get a "⚡ TB" tag. Real-Debrid no longer says, so VYRK asks for each torrent as it plays it; one that isn't ready is removed from your account again (nothing downloads unasked) and the next source plays. Those don't count against the three tries.
  - VYRK picks the file the add-on meant: its file name, else its file index when that's the right episode, else the episode by name (S01E02, 1x02), else the largest video that isn't a sample. In a season pack without the episode it plays nothing rather than the wrong one.
  - The sign-in stays encrypted on the device; tokens, links and torrent hashes are never logged.
- **A backup player.** When ExoPlayer can't decode or read a file (or the picture never comes), VYRK now tries the same source in mpv before moving on, at the same second; you'll see "Trying the backup player…". Settings › Picture & sound › Backup player: When needed (default), Always, or Off. Android 7 and later.
- **Dolby Vision profile 7** (Blu-ray remuxes) now plays everywhere instead of failing on most TVs: on a TV whose Dolby Vision decoder takes profile 8, each frame's Dolby Vision data is converted to profile 8.1 as it plays (so it's still Dolby Vision); elsewhere VYRK plays the HDR10 picture inside. The conversion follows dovi_tool's and is checked bit for bit against its test files.

## v0.1.64

- The opening now ends by diving into VYRK: the gold V opens into a window onto Home (or the sign-in screen), keeping a thin gold rim, VYRK and the tagline fall away, and the camera flies through the V until the app fills the screen. About 3.7 seconds in all; OK, Enter, Back or a tap still skips it.

## v0.1.63

- A new opening, forged: on dark hammered iron lit by a forge, a line of molten gold runs round the V, fills it and cools into brushed gold with a single pulse of light; the V settles, VYRK and "Forged for Streaming" appear beneath it, and it dissolves into the app. About 3.5 seconds, on every cold start (the short sting on later launches is gone); not when you come back to VYRK or turn the phone.
- It's drawn with OpenGL on its own surface and thread, so it stays smooth while Home or the sign-in screen loads underneath, ready the moment it ends. A device that can't keep up gets a lighter version (no smoke) rather than a stutter.
- OK, Enter or Back (or a tap) skips it straight away; that press does nothing on the screen underneath, and the remote's focus is where the screen put it.
- Android 12 and later show a plain dark splash screen that leads into it, instead of the icon.
- Still skipped with Reduce motion and when Android's animations are off, and now with a screen reader too. To watch it in slow motion, raise Developer options › Animator duration scale.
- New sound to match, off unless you switch on Settings › Opening sound (TV). If you never changed that setting, it stays as it was (on).

## v0.1.62

- Trailers are freed as soon as you move on. Each trailer played used to stay in memory, a whole YouTube web page, until VYRK closed, so a long session with trailers kept getting heavier.
- Phone: a series page opens at the season of the next episode to watch when the episode you last played is no longer in the add-on's list (the TV already did this), instead of at season 1.
- Updates: leaving the screen during a download no longer reports "Download failed", a download that fails says so straight away instead of after another 3 seconds, and the percentage no longer passes 100% when a download resumes from a server that doesn't give its size.

## v0.1.61

- Smoother browsing on the TV:
  - Stepping quickly along a row no longer loads every title's details and full-screen picture on the way past; the title header and its picture catch up as soon as you stop. A single step still shows them straight away.
  - Previews are now Manual by default (press Play on a title to see its trailer), including for profiles set up before. A trailer that starts by itself runs a YouTube web page, which was the heaviest thing VYRK did while browsing. Settings › Previews › Automatic brings it back, now after focus rests for 2 seconds, with one player reused from title to title instead of a new one each time.
  - VYRK now ships a baseline profile for its own code (and its JSON, image and network libraries), so Android compiles it ahead of time instead of interpreting it at first. Android applies it the next time it optimises apps in the background, on a TV usually while it's asleep, so the full benefit arrives after the first night with a new version.
- "Use without an account" no longer stalls when an add-on server is slow: VYRK fetches its two starting add-ons (Cinemeta and OpenSubtitles) at the same time, each with a time limit and one retry, instead of one after the other with no limit.

## v0.1.60

- New opening on the first launch of the day: gold hairlines draw a ring, the Elder Futhark is inscribed round it in its three ættir, the two blades of the V slide in and lock with a deep strike, a glint of light runs round the runes and VYRK is drawn beneath, then the V opens onto Home and the camera dives through. New sound to match: a low drone, a lur horn call, the strike with a ringing metal overtone and a rush of air for the dive. Still drawn on the render thread, so it stays smooth on SHIELD; later launches keep the 1-second sting.
- The opening is skipped when Android's animations are turned off (Accessibility › Remove animations, or Developer options), as well as with VYRK's Reduce motion.

## v0.1.59

- Trakt works with Trakt's new apps, which have a Client ID and no secret: sign-in is still the code you enter at trakt.tv/activate, now secured with PKCE. Sign-in calls go to auth.trakt.tv (Trakt requires it from February 2027). Older apps with a secret keep working.
- If the code is approved with a Trakt account the app doesn't allow (Development apps allow only their owner and the users added to them), VYRK says so instead of a plain "Couldn't connect".

## v0.1.58

- If the TV ever freezes while a source is starting (or in the first seconds of the picture), VYRK notices when you're back: it says which source it was, skips that file from now on (marked "Froze this TV before" in Sources) and puts files of the same kind (for example 4K Dolby Vision remuxes) at the bottom of the list. Settings › Picture & sound › Sources that froze this TV › Forget clears this.
- Play Dolby Vision as HDR10 (Settings › Picture & sound): plays the HDR10 picture inside Dolby Vision files instead. On SHIELD, Dolby Vision profile 7 remuxes are the usual cause of a black screen or lock-up; turn this on if that happens.
- No picture: if a source loads but no picture appears, VYRK now says so, remembers that the file failed on this TV, and moves on to the next one.
- Play with another app: Sources (on TV and phone) lists the video players you have installed — VLC, Just Player, MX Player, mpv, Kodi — plus "Another app…". Settings › Picture & sound › Default player can open everything in one of them, or ask each time. Your place is saved when you come back, so Continue Watching and Trakt stay up to date.
- Player engine updated (Media3 1.11.1): newer decoder and HDR fixes.

## v0.1.57

- The opening is smooth now: it's drawn as an animated vector that Android plays on its render thread, so the app starting up underneath can't make it stutter. The camera now dives through the V straight into Home (already showing its featured title's picture) instead of a copy of the picture; there's no fade at the end.
- Expanding cards: title logos are sharp (they were decoded at the card's size, then lost their transparent margins and got scaled up). Logos on the hero benefit too.

## v0.1.56

- The opening now opens onto your film: as the camera dives into the gold V, the V becomes a window onto the title Home is featuring, the picture opens out to fill the screen, and Home starts on that same title with its picture already behind it. (On the very first run, before Home has featured anything, the V bursts into gold light as before.)
- A sound logo: three rising notes, struck like bronze, the last landing with a deep hit as the camera dives in.
- The full opening (about 2.8 s) plays on the first launch of the day; later launches get a 1-second sting with a short version of the sound logo.

## v0.1.54

- Christmas Movies on Home, from 1 November to 6 January: well-known Christmas films (TMDB's "christmas" keyword, most popular first), right after the Top 10 rows. Hide row hides it.

## v0.1.53

- Smoother on SHIELD and other TV boxes: the opening animation no longer waits on its sound loading and draws far less per frame; the artwork colour glow waits until you settle on a title or tab and draws only where it shows; all loading placeholders share one shimmer that runs only while one is on screen; posters track their place more cheaply.

## v0.1.52

- A cinematic opening: on black, the gold V lights up and a sheen runs across it, then the camera dives into the V and it bursts into ribbons of gold and white light that sweep out and fade into VYRK, with VYRK's own sound (Settings › Picture & sound › Opening sound; silent on phones). About 2.6 seconds, once per launch; Reduce motion skips it.

## v0.1.51

- Colour that follows the artwork: the background glows softly in the colours of the title on screen, on Home and the title page (phones too).
- Loading placeholders: rows, posters and the featured title shimmer in their own shapes while add-ons load.
- Expanding cards (Settings › Profile & appearance, off by default): the focused poster widens into the title's artwork with its logo and where you are ("S2 E5 · 12m left") or year and rating.
- Quality badges: 4K / HD, Dolby Vision / HDR10+ / HDR, Atmos / DTS:X and 5.1 / 7.1 on each source, and on a film's title page for the source VYRK would play.
- The title page grows out of the poster you opened it from (Reduce motion turns it off).
- An opening moment: the gold V draws itself as VYRK starts.
- Navigation sounds (Settings › Picture & sound, off by default): soft clicks for moving, selecting and going back with the remote.

## v0.1.50

- Home has two Top 10 rows: Top 10 Movies and Top 10 TV Shows, this week's most popular on TMDB (no anime), right after Continue Watching. Each shows when an installed add-on can open IMDb titles (Cinemeta does). Streaming-service catalogues (Netflix, Disney+ …) are ordinary rows now, and the card suggesting a Top 10 add-on is gone.

## v0.1.49

- Removed the "New episodes" and "Airing this week" rows from the Anime tab.
- Removed custom rows (Settings › Rows) and any rows made with it.

## v0.1.48

- Anime openings and endings: Skip opening and Skip ending, from AniSkip's community timings (by MyAnimeList id; Kitsu titles are looked up). Skip ending appears only when something follows the ending (an after-credits scene or preview); otherwise Up Next comes up at the ending. With Skip intro set to Automatic they're skipped for you. Timings made for a different cut of the episode are ignored.
- Search keyboard is QWERTY now.
- "Search for … on VYRK" from Google Assistant or the system's search opens VYRK's Search with the words, and the remote's Search key opens Search and starts listening.

## v0.1.47

- Custom rows are now tick boxes: in Settings › Rows, pick a catalogue and tick the genres you want; each ticked genre is a row on the tab, unticking removes it. The genres are a fixed set of 40 (Action, Adventure, … Isekai, … Slice of Life, … Yaoi), in that order, showing only the ones the chosen catalogue has. Custom rows are for anime only now: anime catalogues, shown on the Anime tab.

## v0.1.46

- Your own rows: Settings › Rows makes a row from any add-on catalogue, narrowed to one of the genres it offers, such as "Romance · Kitsu Most Popular" or "Isekai · Top Airing". Anime rows go on the Anime tab; others on Home, Movies or Series. They appear at the top of their tab, in the order you set, with See all like any other row. Hide row on one of them removes it. Phones have the same page.

## v0.1.45

- Trakt: connect your Trakt account in Settings → About (enter the code shown at trakt.tv/activate, or scan the QR code). VYRK then scrobbles as you watch: Trakt shows what's playing, and a film or episode watched past 80% goes into your Trakt history. Disconnect any time. Titles without an IMDb id (some anime catalogues) aren't sent. Phones get the same card in Settings.

## v0.1.44

- Screen saver: VYRK can be the TV's screen saver (Settings › Device preferences › Screen saver, on launchers that list other apps' screen savers). It shows the artwork of what you've been watching, one title at a time, drifting slowly, with its name and the time; with nothing watched yet, the gold V. Text moves between corners so nothing stays in one place.
- Home's background artwork eases in slowly while you stay on a title. Reduce motion turns it off.

## v0.1.43

- Home: "Because you watched …" rows, with TMDB's recommendations for the two titles you watched most recently, after the first two rows. Titles you've watched or saved are left out, and so is anime. They open through your add-ons like any other title.
- On TVs, the same picks fill a "VYRK: For you" row on the launcher's home screen, where the launcher shows app rows (Android TV Home). Google TV shows VYRK's Continue Watching only.

## v0.1.42

- Player: Picture size (Fit, Zoom, Stretch) in the controls, remembered on the TV for every title. Zoom fills the screen for ultrawide films; Stretch fills it for 4:3 shows.
- Player: a subtitles on/off button in the controls, which brings back the subtitles you last had; and the remote's audio button now goes straight to the next audio track, naming it over the video.
- Player: Episodes in the controls of a series: the seasons along the top, the season's episodes below, opened on the one playing; OK plays another.
- Up next is now a card with the next episode's still, its number and title, and a bar that empties with the countdown.

## v0.1.41

- Home never shows anime, on TVs and phones: no anime catalogues, no anime titles in the other rows or the featured titles, and none in Continue Watching. A title counts as anime by its type, an anime ID (Kitsu, MAL, AniList, AniDB) or an "Anime" tag; "Animation" alone doesn't count. Anime stays on the Anime tab, in Movies and Series, Search and the Library.

## v0.1.40

- VYRK now works on Android phones and tablets. The same APK opens a touch interface made for them: a bottom bar (Home, Search, Library, Settings), swipeable featured titles and catalogue rows, a scrolling title page with episodes or sources under Play, search with the phone's keyboard or voice, and Settings as groups. Sign-in opens Stremio's page in the browser instead of showing a QR code. TVs keep the remote interface, unchanged.
- The player on a phone goes full screen in landscape: tap for the controls, double-tap the left or right side to skip 10 seconds (the middle plays or pauses), drag the timeline to seek, and open audio and subtitles, other sources and the sleep timer as sheets. Back leaves the player.

## v0.1.39

- Fix: Resume and Continue Watching showed an anime title's show number as a season ("S11469 E2") when progress was saved under a Kitsu-style episode ID. They now show the episode ("E2").

## v0.1.38

- Fix: titles from a catalogue-only anime add-on (a Kitsu shelf, for example) had no logo and no episode list when the metadata add-on answered under its own ID, as AIO Metadata does for `kitsu:` titles. The answer is now used for the title that was asked for; the library and watched state stay under the catalogue's ID.
- The request log (`VyrkPerf`) records how each metadata request was answered, by ID scheme only.

## v0.1.37

- Fix: "Playback keeps pausing. Try a lower quality?" could appear a few seconds after a film started (or after switching source), because buffering while a stream was still starting counted as stalls. The first 10 seconds of a source no longer count, and the question is only asked when a lower-quality source exists (its button did nothing otherwise).
- The "Playback keeps pausing" prompt no longer appears over an open panel (Audio & subtitles, Sources, Sleep timer) and takes focus from it: it waits until the panel is closed. It also waits while a seek is being chosen on the timeline, so OK there can't land on "Lower quality".
- Fix: a title added or marked while a library sync was merging could be lost.
- Less work during playback: the library file is no longer queued for writing faster than storage can keep up, unchanged session state isn't rewritten every second, and the launcher's Watch Next row is republished only when it changes instead of every couple of seconds.
- Hardening: a failed background save or sync can no longer close the app, and a response that fails while being read no longer leaves its request waiting for good.

## v0.1.36

- Gold is VYRK's accent: Watch now, Play, poster focus, page dots and the player timeline are gold instead of blue. Gold is the new default in Settings › Accent colour, and everyone is moved to it once (other colours can still be chosen afterwards).
- Focus glows are centred on the item everywhere (buttons, posters, chips, episode and source rows, player buttons); they used to fall down and to one side.
- The "More info · Library" key hint beside Watch now is gone (hold OK or press Menu for the title menu).

## v0.1.35

- Menus and Settings use the VYRK gold: top bar labels and icons, the focused tab, Search and the settings button, the Settings list, choice pills, switches, checkboxes, colour swatches, the title options menu and dialogs, the Add-ons page, and the player's Audio & subtitles list. The Accent colour setting still colours content (Watch now, posters, the player timeline).
- The glow behind the focused top-bar item and Settings category is centred (it used to fall down and to the left).

## v0.1.34

- The title header no longer shows the OK / Options / Preview key hints.
- The home banner's left arrow and text sit clear of the gold rune pillar, and rows fade out as they scroll under it.

## v0.1.33

- Series pages open with the episode list shown; films still open with the panel closed (the info button opens it). On a series, Back from the episodes returns to Play, and Back again leaves the page.

## v0.1.32

- Fix: leaving playback crashed the app on Android 11 and older (for example NVIDIA SHIELD). The player closed its secure stream connections on the main thread, which those versions forbid; they now close in the background.

## v0.1.31

- Fix: leaving the player after starting a movie or episode from its page could close the app. The title page now stays open under the player, so Back returns to it, and Back again returns to the poster you came from.
- The app icon and TV banner have transparent backgrounds and use the gold V of the in-app logo.

## v0.1.30

- Movie and series pages: a Watched button beside + (gold when the title is marked watched; press again to mark it unwatched).
- The info button now opens and closes the Episodes / Sources / Details panel, which starts closed so the title shows over its artwork. Back with the panel open closes it.

## v0.1.29

- Movie and series pages now fit on one screen: the title, facts, synopsis, people and buttons on the left, and a panel on the right with Episodes (series) or Sources (films) and a Details tab with the full synopsis, Mark watched, credits and cast. More (or "+N more") opens Details; Back from the panel returns to Play.
- The kicker over the featured title now names the open page (Home, Movies, Series, Anime and so on) instead of the title's type.

## v0.1.28

- Movie and series pages redesigned to match Home: a gold kicker over the title, two genres and the season count in the facts, a glowing Play / Resume button that names the episode it resumes, and a progress line when you are part-way through.
- Page two: the full synopsis in larger type, cast as portrait cards with their character (gold initials when there is no photo), key crew as separate chips, and sources on frosted glass with a quality block (gold from 4K) and the recommended source lit.
- Series: season tabs where the open season and the focused one look different (Up from the episodes returns to the open season), and larger episode cards with the still, progress, a watched mark, air date, runtime and synopsis. The next episode to watch is tagged and scrolled into view.
- Settings redesigned: a carved category column, a large heading per category, each setting on its own tile that lights while you are in it, real on/off switches, and choices where the selection and the remote focus look different.
- Settings › Subtitles shows a live preview drawn exactly as the player draws subtitles. Picture & sound shows what this TV can play as a panel. Add-ons are management cards with the version and position; About has the VYRK crest.
- Fix: switching settings categories no longer opens the next one part-way down.

## v0.1.27

- Home redesign: the featured title has a gold kicker, a larger Watch now / Resume button, and a hint that Menu (or holding OK) opens More info and Library. With a row focused, the hint line is now key caps: OK More info, Menu Options, Play/Pause Preview.
- Continue Watching cards are larger, with the episode and time left easier to read, a slim progress bar and a small play button. The tick that used to appear on them is gone: it meant the title had been finished before, not that you had watched it now.
- Top 10 numbers are smaller and gold, set behind the corner of each poster instead of standing full height beside it.
- The top menu shows focus as a frosted cyan pill and the open tab with a gold mark, so the two are easy to tell apart.
- A carved rune line down the left edge, gold rules after each row heading, and artwork that fades to dark before the rows.

## v0.1.26

- New Norse look: deep obsidian surfaces with a frost-cyan accent (now the default Frost colour) and antique-gold detail for the brand and ornaments.
- The VYRK wordmark is a gold V with the name in spaced serif capitals; titles without a logo, the Info page and Settings page titles use a cinematic serif.
- A faint aurora and a distant mountain ridge behind pages; a small gold rune ahead of each row heading and rune-cut dividers on the Info page and in Settings.
- Top-menu tabs are frosted with a lit edge instead of a solid fill; IMDb ratings sit on a gold tag; the hero no longer tints artwork green.

## v0.1.25

- Anime is back as its own tab in the top menu, and the Anime switch is gone. Home, Movies and Series always show everything, and Discover lists every catalogue. Anime can be hidden or made the default tab in Settings.

## v0.1.24

- Removed the genre bar under the top menu in Anime mode. Anime pages show every anime title; Discover still filters by genre.

## v0.1.23

- Moved Anime mode into a compact top-menu switch and removed the redundant standalone Anime tab. Regular browsing uses the full page height again.
- Added Discover: a poster grid with Movies/Series, installed catalogue and genre selectors, filtered pagination, retry and empty results. Discover follows Anime mode.
- Removed Live from Settings' Hidden tabs controls and added Discover to the default/hidden tab choices.
- Fixed remote arrows and OK in playback recovery and Still watching prompts so they operate the prompt instead of seeking beneath it.
- Add-ons that use plain http on a public server now show a warning on the install screen and in Settings › Add-ons: anyone on the network can read their address, including a sign-in inside it. Add-ons on your home network are not flagged.
- Release builds no longer write a log line for every remote key press and playback event. The test journeys switch these traces on.

## v0.1.22

- Added a per-profile Switch to Anime / Switch to Regular control. Anime mode limits Home, Movies and Series to anime catalogues and separates films from series using each title's type.
- Added all sixteen anime genre filters, including provider spelling aliases and metadata-tag fallback. Mode and genre are remembered per profile; anime Continue Watching and See all follow the filters.
- Filtered pagination advances by the provider's raw page size and offers Load more on empty filtered pages. Added normal-app remote navigation, empty genre and restart coverage.

## v0.1.21

- Fixed anime season logos from AIO Metadata, including Dan Da Dan Season 3's MAL entry. Prequel relations accept AIO's category format and validate canonical parent IDs using explicit MAL/Kitsu mappings.
- Text fallback waits for metadata and artwork lookups, and no longer permanently hides a valid logo arriving later. Deep-linked titles can use their loaded name for relation validation.
- Added the actual AIO response shape and delayed metadata to the normal app journey, alongside provider-alias regression tests.

## v0.1.20

- Anime seasons without a logo or artwork ID can inherit a series logo through an explicit prequel link when the series names match. This fixes Dandadan Season 3 while keeping that season's episodes, playback IDs and other artwork unchanged. Unrelated prequels and cycles are rejected.
- Logo loading waits for the season fallback lookup before settling on text, with a bounded timeout.

## v0.1.19

- Title text no longer flashes before a logo loads. The logo slot stays reserved during loading; when no logo is available, text appears after a short metadata grace period and stays stable for that visit, including if artwork arrives late.
- Added direct Fanart.tv logo fallbacks using verified IMDb/TMDB mappings, with English-first HD selection, Japanese alternatives, caching and retry backoff. TMDB artwork lookup also includes Japanese images. Existing successful artwork stays selected.

## v0.1.18

- High-bitrate on-demand playback uses a larger, memory-bounded sample buffer and a longer refill cushion. Playback has its own network connections, preserves provider-required headers, and gives large remux files longer to produce their first frame. Live TV keeps short startup and refill targets.
- Artwork keeps the catalogue image you selected while full details arrive. Changing titles clears the previous picture, including when the new image fails, and movie/series artwork with the same ID no longer shares state.
- Anime artwork can use IMDb mappings supplied by the metadata provider, including Anime Catalogs' Kitsu metadata, without changing episode or stream IDs. Backup artwork is prepared even when the supplied logo URL is broken. Empty logos try the next source, and slow or failed logos keep a readable title on screen.
- Added tests against the actual Media3 buffering rules, playback networking and artwork selection, plus isolated emulator checks for high-bitrate playback and delayed or missing artwork.

## v0.1.17

- Seeking no longer counts skipped content as watched. Rewinding saves the earlier resume point, and moving between episodes no longer counts viewing time twice.
- Cancelling Up Next stays cancelled for the current episode, including at the end of the file. Short-stream protection and its Switch stream, Retry and manual Next episode choices remain available.
- Switching sources refreshes subtitles and track choices. Late subtitle, intro-timing and refreshed-link responses cannot replace the current episode or stream. Malformed subtitle timestamps are skipped safely.
- Audio & subtitles reliably focuses the selected row, including when it starts below the visible list.
- Offline add-on edits survive sync and restart, retry automatically, and show when account sync is pending. Empty account collections now sync correctly, signing out stays signed out, and rapid settings changes persist in order even when leaving a profile.
- Fixed recovery after choosing a lower quality, runtimes written in hours, stale metadata after changing providers, and live channels being treated as on-demand videos.
- Disabled audio effects preserve the original PCM samples. Original-language audio uses add-on or TMDB language metadata, player dialogs respect the app language, and hiding the selected tab returns to Home.
- Added player/session regression tests and separate emulator scenarios for suspiciously short streams and normal full-episode autoplay.

## v0.1.16

- Episode streams that are much shorter than their runtime metadata no longer trigger Up Next or automatic next-episode playback. Early or unverifiable ends offer Switch stream, Retry from the beginning, Next episode and Exit, while retaining the episode's resume point and avoiding a new watched mark. Suspect sources are labelled and placed below alternatives for the current episode.
- Episode-specific runtimes take priority over a show's average, with tolerance for different releases and genuinely short episodes. Incorrect credits timings far before the stream's end are ignored, and Up Next pauses while playback is paused or a panel is open.

## v0.1.15

- Fixed: a hard edge across Home and the other pages near the bottom of the screen (seen above "TMDB Trending – Movies"). The wallpaper stopped short of the bottom of the screen by the height of the top bar; it now reaches the bottom and blends all the way down.

## v0.1.14

- The wallpaper now blends into the app towards the bottom: the picture is strong at the top and through the featured title, then melts into VYRK's own background, where the rows sit.
- Changing title blends the wallpaper properly: the current picture stays until the next one has loaded, then they cross-fade (it used to start fading straight away, so on a slower connection the old picture faded out and the new one popped in). The pictures for the titles either side of the one you're on are fetched ahead.

## v0.1.13

- The featured title's artwork is now a full-screen wallpaper: it fills the whole screen behind the hero and the rows instead of fading out under the hero. Moving into the rows, the wallpaper changes to the title you're on, and rows you scroll past slide away under the title's details.

## v0.1.12

- VYRK updates itself: when you open it, it checks for a new version, downloads it, says "Updating VYRK to …" and installs it. VYRK closes for a moment while that happens; open it again when it's done. It never interrupts a film. On Android 12 and newer, once VYRK has installed one update itself, the next ones install without asking; on older Android (such as the NVIDIA SHIELD), Android asks you to confirm each update. Turn it off in Settings › About & updates › Update automatically.

## v0.1.11

- Fixed: when Up Next moved on to the next episode, it could start at the end of that episode. The episode that's finishing now stops as soon as the next one is chosen, and its position is no longer saved against the next one. Episodes already saved that way start from the beginning.

## v0.1.10

- Holding OK (or pressing Menu) on the featured hero's Watch now opens the title's menu, like on posters and Continue Watching cards: Remove from Continue Watching (when the title is in it), More info, Preview, library and watched. The menu is on glass, like the other panels.
- While a movie loads, the screen shows only the filling logo: Other sources is gone too. Back still leaves.

## v0.1.9

- Featured hero: Left and Right on Watch now move to the previous or next title straight away, and the arrow on that side lights up. You no longer move onto the arrows to use them.
- While a movie loads, the logo fills in without the bright bar moving across it, and there is no Cancel button (Back still leaves). Other sources still shows when there's a choice.

## v0.1.8

- First run opens straight on the Stremio sign-in QR code; "Use without an account" is a small button beside it.
- Profiles are gone: VYRK opens straight to Home with one profile, with no profile picker or PIN. Settings is a gear at the top right instead of the avatar menu. The add-on sharing switches (only used between profiles) are gone too.
- Featured hero: Watch now is the only button (hold OK or press Menu for the details), with arrows at the left and right edges. The hero is the same height on every page.
- Home features its own titles, taken from all its rows, instead of repeating the Movies (and Series) hero.
- Top 10 rows use the new outlined number artwork.

## v0.1.7

- Home: the featured artwork now reaches down behind the first row, with a soft teal haze and violet light. The title logo is smaller and the same size in the hero and in the header above the rows. The carousel arrows are quieter.
- Continue Watching cards are wider, closer to a cinema frame.
- Settings: every row's controls start in the same column, and options are separate pills that wrap when needed. Poster size and Accent colour sit side by side, like Featured hero and Hero rotation (one under the other at the Large interface size). The group's header stays in place while the rows scroll. Hidden rows and the Top 10 suggestion are proper rows, and language lists use tick boxes.
- Panels have a soft aurora light, and buttons are pills everywhere.
- An empty Library shows an icon with its message.

## v0.1.6

- New look: deep navy with soft teal and violet light, frosted glass panels, thin edges and a brighter frost accent.
- Top bar: tabs have icons, and the open tab is an accent pill. Search is a compact field. Settings moved into the menu under your avatar, with Switch profile.
- Featured hero: Add to library and More info buttons next to Watch now, and arrows beside the position dots. Left and Right on Watch now no longer change the title; use the arrows.
- Continue Watching cards are landscape: the title's backdrop and logo, a play button, a progress bar, the episode and the time left, and a tick on watched titles.
- Settings: a glass sidebar with an icon for each group, a header for the open group, and compact rows with a short description each. Short choices are segmented controls, switches are On/Off pills, hidden tabs are tick boxes and the accent colour is a row of swatches.
- Reduce motion also stops the card zoom and the artwork cross-fades.

## v0.1.5

- Top 10 numbers redrawn: each sits in a box as tall as the poster, cut off where the poster begins, and fades to clear towards it; the numbers get fainter down the ranks.
- Play no longer picks files the TV can't decode: 10-bit, HDR and Dolby Vision HEVC files are skipped on TVs without a 10-bit HEVC decoder, and Dolby Vision-only files on TVs without a Dolby Vision decoder, even with Source choice set to Add-on order.
- When a file fails to decode, VYRK tries a different kind of file next and skips that kind for the rest of the session. A source that shows nothing within 12 seconds is skipped instead of being retried twice.
- Settings › Picture & sound shows whether the TV decodes 10-bit HEVC and Dolby Vision.
- Settings: Down on a group's last setting stays there instead of opening the group below.

## v0.1.4

- Top 10 rows: the rank numbers are as tall as the posters, drawn as a thin outline that fades towards the bottom, with each poster over the number's edge.

## v0.1.3

- Fixed: moving along a row could leave a title showing the logo of the title you had just left (seen in v0.1.2).

## v0.1.2

- The title page is full screen: the title's artwork fills the screen behind its logo, facts, synopsis, cast with photos, and Play, Trailer, library and more buttons. Down or the more button shows episodes or sources with the details and full cast; Back returns.
- While you move along a row, the header no longer jumps as a title's details load, and a title's logo no longer changes to a different one moments after it appears.
- Runtimes read the same everywhere, such as "1h 35m".
- The no-sources message points to Settings › Add-ons.
- Cast photos, person pages and TMDB artwork load again: TMDB refused the key because of an invisible character in front of it.

## v0.1.1

- Add-ons moved from the top bar into Settings › Add-ons, with the profile sharing switches.
- Settings is translucent: its panels sit over the artwork you were last looking at, blurred.
- Settings: pressing Left from a setting goes back to its own group. It used to land on whichever group was level with the setting and open that one instead. Right enters a group at its first setting.

## v0.1.0

First public release: an Android TV client for Stremio add-ons, built with Kotlin and Compose for TV. Installing over a `ci-latest` test build needs an uninstall first, because test builds are signed with a public key. What has and hasn't been verified, and how, is in [docs/FEATURES.md](https://github.com/MYKLHARU/vyrk-tv/blob/main/docs/FEATURES.md).

- Sign in with Stremio by QR code and link, or use VYRK without an account (Cinemeta and OpenSubtitles).
- Home with a featured hero, Continue Watching, Top 10 rows per streaming service and catalogue rows.
- Title header with an optional muted trailer while a poster has focus.
- Top 10 suggestion card that adds the Streaming Catalogs add-on after a confirmation.
- Info page with credits, ranked sources with reasons, and a season guide for series.
- Play starts the best source for this TV; broken links are refreshed or skipped automatically.
- Player with controls, Audio & subtitles panel, subtitle sync for add-on subtitles, Up Next and sleep timers.
- Restyled player: round centred controls with a large Play button, clock, time left and a side panel for audio and subtitles.
- Home: the top bar fades into the artwork, title logos are much larger, the featured row has just Watch now with dots (Left/Right change title) and keeps its place when you come back.
- Category switching answers the remote at once: visited pages are kept instead of rebuilt, the tab highlight never waits for a page, and add-on data is decoded off the UI thread. Measured with ci/perf_tabs.sh (docs/PERFORMANCE.md).
- Cinematic home: the backdrop fills the right of the hero without the blue wash (a dark fade comes in only from the left and bottom), title logos are trimmed and scaled to fill a larger box, and Watch now glows. Continue Watching never shows a blank card: titles missing a name or poster in the library (Game of Thrones) are filled from their metadata, with Cinemeta's poster as a fallback, and progress shows as a slim blue bar. With a TMDB key, titles an add-on gives no logo or backdrop get TMDB's English logo and a textless backdrop.
- A slow add-on can no longer make other rows time out while they wait their turn.
- Fixed a crash while playing from servers that ignore byte ranges: reading a file's chapters could pull the whole video into memory.
- On TV hardware, opening a category no longer stalls for over a second: catalogue names were matched against streaming services by compiling thousands of patterns on the UI thread. On an NVIDIA SHIELD a tab switch went from about 1.2 s to 46 ms (first visit 250 ms). Search ranking and source parsing had the same pattern and were fixed too.
- Faster categories: rows are shared between tabs and fetched ahead, images load ahead at the size they are shown, the featured row appears on the first visit to a tab, and each tab keeps its place when you come back.
- Holding OK on a title opens its menu without starting playback.
- While a title loads, its logo fills like a loading bar instead of showing loading text.
- Remove from Continue Watching from the item menu, synced the way Stremio does it.
- Focus returns to the same poster after the info page, playback or a restart.
- Search with an on-screen keyboard, voice search and recent searches.
- Library with filters, sorts and Sync now.
- Add-ons tab: install from URL or link, reorder, configure by QR, refresh, remove, save to account.
- Up to five profiles with colours, PINs and per-profile settings.
- Settings for profile and appearance, streams, picture and sound, languages, subtitles, previews, add-ons and updates.
- English, Spanish, Brazilian Portuguese, French, German, Hindi and Italian, with an in-app language override.
- Watch Next on the launcher and in-app updates from GitHub Releases.
- Skip intro and Skip recap using IntroDB community timings, with Show button, Automatic and Off in Settings › Streams.
- Up next appears when the credits start, if IntroDB knows when that is.
- The player timeline shows chapters and marks intros and recaps; Left and Right scrub faster the longer you press, Up jumps between chapters, OK goes there.
- Chapters from Matroska files show on the timeline.
- If an audio track stops working mid-film, VYRK switches to the next best track at the same second and tells you.
- Cast and crew with photos on the info page, and a page for each person with their films and shows (needs a TMDB key in the build).
