package app.clikr.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Regel für den Unterstützen-Hinweis in der Song-Liste. */
class SupportHintTest {
    private val day = 24L * 60 * 60 * 1000
    private val first = 1_000_000_000_000L

    @Test fun hiddenDuringFirst30Days() {
        val s = SupportHint.State(first, 0, false)
        assertFalse(SupportHint.shouldShow(s, first + 29 * day))
        assertTrue(SupportHint.shouldShow(s, first + 30 * day))
    }

    @Test fun snoozeHidesFor90Days() {
        val now = first + 40 * day
        val s = SupportHint.State(first, now + SupportHint.SNOOZE_MS, false)
        assertFalse(SupportHint.shouldShow(s, now + 89 * day))
        assertTrue(SupportHint.shouldShow(s, now + 90 * day))
    }

    @Test fun dismissedNeverShows() {
        assertFalse(SupportHint.shouldShow(SupportHint.State(first, 0, true), first + 1000 * day))
    }
}
