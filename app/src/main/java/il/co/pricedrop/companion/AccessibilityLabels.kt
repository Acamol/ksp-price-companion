package il.co.pricedrop.companion

internal object AccessibilityLabels {
    fun matches(text: CharSequence?, description: CharSequence?, hebrew: String, english: String): Boolean =
        sequenceOf(text, description).any { it?.toString() == hebrew || it?.toString() == english }
}
