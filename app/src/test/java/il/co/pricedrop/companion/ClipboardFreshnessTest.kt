package il.co.pricedrop.companion

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardFreshnessTest {
    @Test fun automaticCopyRequiresFreshClipboard() {
        assertFalse(ClipboardFreshness.accepts(100, null))
        assertFalse(ClipboardFreshness.accepts(100, 99))
        assertTrue(ClipboardFreshness.accepts(100, 100))
        assertTrue(ClipboardFreshness.accepts(100, 101))
    }

    @Test fun manualPasteDoesNotRequireFreshClipboard() {
        assertTrue(ClipboardFreshness.accepts(0, 1))
    }

    @Test fun retriesStaleClipboardOnlyUntilDeadline() {
        assertTrue(ClipboardFreshness.shouldRetry(100, 99, 500, 600))
        assertTrue(ClipboardFreshness.shouldRetry(100, null, 500, 600))
        assertFalse(ClipboardFreshness.shouldRetry(100, 100, 500, 600))
        assertFalse(ClipboardFreshness.shouldRetry(100, 99, 600, 600))
        assertFalse(ClipboardFreshness.shouldRetry(0, null, 500, 600))
    }
}
