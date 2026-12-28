package il.co.pricedrop.companion

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductVisibilityTest {
    @Test fun briefMissingResultDoesNotHideAProduct() {
        val visibility = ProductVisibility(800)
        visibility.found()
        assertTrue(visibility.missing(100))
        assertTrue(visibility.missing(899))
        visibility.found()
        assertTrue(visibility.missing(1500))
        assertFalse(visibility.missing(2300))
    }

    @Test fun missingResultsNeverShowAButtonAndResetHidesImmediately() {
        val visibility = ProductVisibility(800)
        assertFalse(visibility.missing(100))
        visibility.found()
        visibility.reset()
        assertFalse(visibility.visible)
        assertFalse(visibility.missing(200))
    }
}
