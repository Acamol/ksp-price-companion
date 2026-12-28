package il.co.pricedrop.companion

internal class ProductScanScheduler {
    private var dirty = false
    private var scheduled = false
    private var running = false

    fun request(): Boolean {
        dirty = true
        return scheduleIfReady()
    }

    fun start(): Boolean {
        if (!scheduled) return false
        scheduled = false
        if (!dirty || running) return false
        dirty = false
        running = true
        return true
    }

    fun finish(): Boolean {
        running = false
        return dirty && scheduleIfReady()
    }

    fun cancel() {
        dirty = false
        scheduled = false
    }

    private fun scheduleIfReady(): Boolean {
        if (scheduled || running) return false
        scheduled = true
        return true
    }
}
