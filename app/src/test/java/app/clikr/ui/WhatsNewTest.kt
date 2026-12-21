package app.clikr.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsNewTest {
    @Test
    fun `shown once after an update, not after a fresh install`() {
        // Update von 0.3.0 (die noch nichts gespeichert hat) auf 0.4.0
        assertTrue(WhatsNew.pending("0.4.0", lastSeen = null, existingUser = true))
        assertTrue(WhatsNew.pending("0.4.0", lastSeen = "0.3.0", existingUser = true))
        // schon gesehen, auch als Vorabversion
        assertFalse(WhatsNew.pending("0.4.0", lastSeen = "0.4.0", existingUser = true))
        assertTrue(WhatsNew.pending("0.5.0", lastSeen = "0.4.0", existingUser = true))
        assertFalse(WhatsNew.pending("0.4.0", lastSeen = "0.4.0-rc1", existingUser = true))
        // Neuinstallation
        assertFalse(WhatsNew.pending("0.4.0", lastSeen = null, existingUser = false))
        // Version ohne Hinweise
        assertFalse(WhatsNew.pending("0.3.9", lastSeen = "0.3.0", existingUser = true))
    }

    @Test
    fun `pre-releases use the notes of their version`() {
        assertEquals("0.4.0", WhatsNew.baseVersion("0.4.0-rc2"))
        assertTrue(WhatsNew.pending("0.4.0-rc1", lastSeen = "0.3.0", existingUser = true))
    }
}
