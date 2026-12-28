package il.co.pricedrop.companion

internal object UpdatePolicy {
    const val CHECK_INTERVAL_MS = 3L * 24 * 60 * 60 * 1000
    private val versionPattern = Regex("^v?(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)$")

    fun shouldCheck(now: Long, lastAttempt: Long): Boolean =
        lastAttempt <= 0 || now < lastAttempt || now - lastAttempt >= CHECK_INTERVAL_MS

    fun isNewRelease(tag: String, installed: String, lastNotified: String?): Boolean {
        if (tag == lastNotified) return false
        val latest = parseVersion(tag) ?: return false
        val current = parseVersion(installed) ?: return false
        for (index in latest.indices) {
            if (latest[index].length != current[index].length) {
                return latest[index].length > current[index].length
            }
            if (latest[index] != current[index]) return latest[index] > current[index]
        }
        return false
    }

    private fun parseVersion(value: String): List<String>? {
        val match = versionPattern.matchEntire(value) ?: return null
        return match.groupValues.drop(1)
    }
}
