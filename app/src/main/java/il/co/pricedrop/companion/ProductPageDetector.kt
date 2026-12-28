package il.co.pricedrop.companion

internal data class PageLabel(val text: CharSequence?, val description: CharSequence?, val clickable: Boolean)

internal object ProductPageDetector {
    private val catalog = Regex("""מק["״׳']?ט\s*[:：]?\s*([0-9]+)""")

    fun catalogNumber(text: CharSequence?): String? = text?.let { catalog.find(it)?.groupValues?.get(1) }

    fun catalogNumber(labels: List<PageLabel>): String? {
        val shares = labels.count {
            it.clickable && AccessibilityLabels.matches(it.text, it.description, "שיתוף", "Share")
        }
        if (shares < 2) return null
        return labels.firstNotNullOfOrNull { catalogNumber(it.text) }
    }
}
