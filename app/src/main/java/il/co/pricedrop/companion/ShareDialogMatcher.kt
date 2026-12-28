package il.co.pricedrop.companion

internal object ShareDialogMatcher {
    fun isDialog(className: CharSequence?): Boolean =
        className?.toString() == "android.app.Dialog" || className?.toString() == "android.app.AlertDialog"

    fun isClose(text: CharSequence?, description: CharSequence?): Boolean =
        AccessibilityLabels.matches(text, description, "סגור", "Close") ||
            AccessibilityLabels.matches(text, description, "סגירה", "close")
}
