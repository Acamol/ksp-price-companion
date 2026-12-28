package il.co.pricedrop.companion

import android.app.Activity
import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.widget.ScrollView

internal fun Activity.setSafeScrollContent(content: View) {
    val scroll = ScrollView(this).apply {
        addView(content)
        setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val safeArea = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime()
                )
                view.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom)
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(
                    insets.systemWindowInsetLeft,
                    insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight,
                    insets.systemWindowInsetBottom
                )
            }
            insets
        }
    }
    setContentView(scroll)
}
