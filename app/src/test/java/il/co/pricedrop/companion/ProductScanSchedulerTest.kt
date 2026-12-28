package il.co.pricedrop.companion

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductScanSchedulerTest {
    @Test fun frequentEventsDoNotPostponeOrOverlapScans() {
        val scheduler = ProductScanScheduler()
        assertTrue(scheduler.request())
        repeat(10) { assertFalse(scheduler.request()) }
        assertTrue(scheduler.start())
        repeat(10) { assertFalse(scheduler.request()) }
        assertTrue(scheduler.finish())
        assertTrue(scheduler.start())
        assertFalse(scheduler.finish())
    }

    @Test fun cancellationDiscardsScheduledWorkButKeepsRunningWorkSerialized() {
        val scheduler = ProductScanScheduler()
        assertTrue(scheduler.request())
        scheduler.cancel()
        assertFalse(scheduler.start())
        assertTrue(scheduler.request())
        assertTrue(scheduler.start())
        scheduler.cancel()
        assertFalse(scheduler.request())
        assertTrue(scheduler.finish())
        assertTrue(scheduler.start())
        assertFalse(scheduler.finish())
    }
}
