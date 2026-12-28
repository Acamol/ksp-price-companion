package il.co.pricedrop.companion

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class AboutActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val padding = (24 * resources.displayMetrics.density).toInt()
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
            setBackgroundColor(Color.WHITE)
        }
        layout.addView(TextView(this).apply {
            setText(R.string.about)
            textSize = 24f
        })
        layout.addView(TextView(this).apply {
            setText(R.string.about_credit)
            textSize = 16f
            setPadding(0, padding, 0, 0)
        })
        layout.addView(TextView(this).apply {
            setText(R.string.about_independent)
            textSize = 16f
            setPadding(0, padding, 0, padding)
        })
        layout.addView(Button(this).apply {
            setText(R.string.visit_pricedrop)
            isAllCaps = false
            setOnClickListener { openLink("https://pricedrop.co.il/") }
        })
        layout.addView(Button(this).apply {
            setText(R.string.support_developer)
            isAllCaps = false
            setOnClickListener { openLink("https://ko-fi.com/acamol") }
        })
        layout.addView(Button(this).apply {
            setText(R.string.close)
            setOnClickListener { finish() }
        })
        setSafeScrollContent(layout)
    }

    private fun openLink(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_link_app, Toast.LENGTH_SHORT).show()
        }
    }
}
