package il.co.pricedrop.companion

internal object ClipboardFreshness {
    fun accepts(after: Long, timestamp: Long?): Boolean =
        after <= 0 || (timestamp != null && timestamp >= after)

    fun shouldRetry(after: Long, timestamp: Long?, now: Long, deadline: Long): Boolean =
        !accepts(after, timestamp) && now < deadline
}
