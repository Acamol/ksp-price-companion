package il.co.pricedrop.companion

internal object ProductId {
    private val link = Regex(
        """https?://(?:www\.)?ksp\.co\.il/(?:web|mob)/item/([0-9]{1,10})(?=$|[/?#\s])""",
        RegexOption.IGNORE_CASE
    )

    fun fromLink(text: CharSequence?): String? = text?.let { link.find(it)?.groupValues?.get(1) }

    fun fromScreen(text: CharSequence?): String? {
        if (text == null) return null
        val ids = link.findAll(text).map { it.groupValues[1] }.distinct().take(2).toList()
        return ids.singleOrNull()
    }
}
