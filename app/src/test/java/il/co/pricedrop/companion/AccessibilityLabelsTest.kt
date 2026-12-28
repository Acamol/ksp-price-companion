package il.co.pricedrop.companion

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilityLabelsTest {
    @Test fun matchesButtonTextOrContentDescription() {
        assertTrue(AccessibilityLabels.matches("שיתוף", null, "שיתוף", "Share"))
        assertTrue(AccessibilityLabels.matches(null, "שיתוף", "שיתוף", "Share"))
        assertTrue(AccessibilityLabels.matches("", "Copy link", "העתק קישור", "Copy link"))
    }

    @Test fun doesNotMatchUnrelatedOrPartialLabels() {
        assertFalse(AccessibilityLabels.matches(null, null, "שיתוף", "Share"))
        assertFalse(AccessibilityLabels.matches("Share product", "Other", "שיתוף", "Share"))
    }
}
