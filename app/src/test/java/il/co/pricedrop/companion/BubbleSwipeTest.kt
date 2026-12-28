package il.co.pricedrop.companion

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BubbleSwipeTest {
    @Test fun minimizesOnlyForHorizontalSwipesTowardTheEdge() {
        assertTrue(BubbleSwipe.towardEdge(50f, 5f, rightEdge = true, threshold = 32f))
        assertTrue(BubbleSwipe.towardEdge(-50f, 5f, rightEdge = false, threshold = 32f))
        assertFalse(BubbleSwipe.towardEdge(-50f, 5f, rightEdge = true, threshold = 32f))
        assertFalse(BubbleSwipe.towardEdge(20f, 5f, rightEdge = true, threshold = 32f))
        assertFalse(BubbleSwipe.towardEdge(50f, 60f, rightEdge = true, threshold = 32f))
    }

    @Test fun expandsOnlyForHorizontalSwipesAwayFromTheEdge() {
        assertTrue(BubbleSwipe.awayFromEdge(-50f, 5f, rightEdge = true, threshold = 32f))
        assertTrue(BubbleSwipe.awayFromEdge(50f, 5f, rightEdge = false, threshold = 32f))
        assertFalse(BubbleSwipe.awayFromEdge(50f, 5f, rightEdge = true, threshold = 32f))
        assertFalse(BubbleSwipe.awayFromEdge(-20f, 5f, rightEdge = true, threshold = 32f))
        assertFalse(BubbleSwipe.awayFromEdge(-50f, 60f, rightEdge = true, threshold = 32f))
    }
}
