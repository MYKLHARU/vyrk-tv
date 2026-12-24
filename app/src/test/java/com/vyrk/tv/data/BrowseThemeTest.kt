package com.vyrk.tv.data

import kotlin.test.*

class BrowseThemeTest {
    private fun load(raw: String) = AppJson.decodeFromString(ProfileSettings.serializer(), raw).upgraded()
    private fun saved(s: ProfileSettings) = load(AppJson.encodeToString(ProfileSettings.serializer(), s))

    @Test fun existingAndNewProfilesKeepClassicUntilTheyOptIn() {
        val old = load("""{"accentColour":"FROST","heroRotation":false,"revision":1}""")
        assertEquals(BrowseTheme.CLASSIC, old.browseTheme)
        assertEquals(BrowseTheme.CLASSIC, ProfileSettings().browseTheme)
        assertFalse(old.autoplayBanner)
        assertFalse(old.heroRotation)
        assertEquals("FROST", old.accent)
    }

    @Test fun classicPersistsWithoutChangingCinemaOptionsOrHomeRows() {
        val cinema = saved(ProfileSettings(browseTheme = BrowseTheme.CINEMA, homeRowOrder = listOf("upcoming", "continue")))
        assertEquals(BrowseTheme.CINEMA, cinema.browseTheme)
        val classic = saved(cinema.copy(browseTheme = BrowseTheme.CLASSIC))
        assertEquals(BrowseTheme.CLASSIC, classic.browseTheme)
        assertFalse(classic.autoplayBanner)
        assertTrue(classic.heroTrailers)
        assertEquals(cinema, saved(classic.copy(browseTheme = BrowseTheme.CINEMA)))
        assertTrue(cinema.autoplayBanner)
    }

    @Test fun disabledOrReducedMotionNeverAutoplays() {
        val s = ProfileSettings(browseTheme = BrowseTheme.CINEMA)
        assertFalse(s.copy(heroEnabled = false).autoplayBanner)
        assertFalse(s.copy(reduceMotion = true).autoplayBanner)
        assertFalse(s.copy(previews = PreviewMode.OFF).autoplayBanner)
        assertFalse(s.copy(heroTrailers = false).autoplayBanner)
    }

    @Test fun unknownThemeKeepsProfileReadable() {
        val s = load("""{"browseTheme":"UNKNOWN","posterSize":136}""")
        assertEquals(BrowseTheme.CLASSIC, s.browseTheme)
        assertEquals(136, s.posterSize)
    }

    @Test fun restoringCinemaRespectsAnEarlierOptOut() {
        val cinema = ProfileSettings(browseTheme = BrowseTheme.CINEMA, heroTrailers = false)
        val classic = saved(cinema.copy(browseTheme = BrowseTheme.CLASSIC))
        val restored = saved(classic.copy(browseTheme = BrowseTheme.CINEMA))
        assertFalse(restored.heroTrailers)
        assertFalse(restored.autoplayBanner)
    }
}
