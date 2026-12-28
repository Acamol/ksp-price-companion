package il.co.pricedrop.companion

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePolicyTest {
    @Test fun checksAtMostEveryThreeDaysAndHandlesClockChanges() {
        val interval = UpdatePolicy.CHECK_INTERVAL_MS
        assertTrue(UpdatePolicy.shouldCheck(1, 0))
        assertFalse(UpdatePolicy.shouldCheck(interval, 1))
        assertTrue(UpdatePolicy.shouldCheck(interval + 1, 1))
        assertTrue(UpdatePolicy.shouldCheck(10, 20))
    }

    @Test fun detectsNewerStableVersionsNumerically() {
        assertTrue(UpdatePolicy.isNewRelease("v1.10.0", "1.9.9", null))
        assertTrue(UpdatePolicy.isNewRelease("v2.0.0", "1.99.99", null))
        assertTrue(UpdatePolicy.isNewRelease("v99999999999999999999.0.0", "1.0.0", null))
        assertFalse(UpdatePolicy.isNewRelease("v1.2.3", "1.2.3", null))
        assertFalse(UpdatePolicy.isNewRelease("v1.2.3", "2.0.0", null))
        assertFalse(UpdatePolicy.isNewRelease("v1.2.3", "1.0.0", "v1.2.3"))
    }

    @Test fun ignoresNonReleaseOrUnrecognizedVersions() {
        assertFalse(UpdatePolicy.isNewRelease("v2.0.0-beta", "1.0.0", null))
        assertFalse(UpdatePolicy.isNewRelease("v02.0.0", "1.0.0", null))
        assertFalse(UpdatePolicy.isNewRelease("v2.0.0", "debug", null))
        assertFalse(UpdatePolicy.isNewRelease("", "1.0.0", null))
    }
}
