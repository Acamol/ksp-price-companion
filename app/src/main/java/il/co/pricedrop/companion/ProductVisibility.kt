package il.co.pricedrop.companion

internal class ProductVisibility(private val hideDelayMillis: Long) {
    var visible = false
        private set
    private var missingSince: Long? = null

    fun found() {
        visible = true
        missingSince = null
    }

    fun missing(now: Long): Boolean {
        if (!visible) return false
        val since = missingSince
        if (since == null) missingSince = now
        else if (now - since >= hideDelayMillis) reset()
        return visible
    }

    fun reset() {
        visible = false
        missingSince = null
    }
}
