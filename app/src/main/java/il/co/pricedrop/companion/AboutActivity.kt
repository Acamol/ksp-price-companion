package il.co.pricedrop.companion

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.IOException

class AboutActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)

        @Suppress("DEPRECATION")
        val packageInfo = packageManager.getPackageInfo(packageName, 0)
        val versionName = packageInfo.versionName.orEmpty()
        val versionCode = packageInfo.longVersionCode
        val changelog = try {
            assets.open("changelogs/$versionCode.txt").bufferedReader().use { it.readText().trim() }
        } catch (_: IOException) {
            ""
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(Color.WHITE)
        }
        layout.addView(TextView(this).apply {
            setText(R.string.about)
            textSize = 24f
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        layout.addView(ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher)
            contentDescription = null
        }, LinearLayout.LayoutParams(dp(112), dp(112)).apply {
            topMargin = dp(24)
        })
        layout.addView(TextView(this).apply {
            setText(R.string.app_name)
            textSize = 24f
            setTextColor(Color.BLACK)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
        })
        layout.addView(secondaryText(getString(R.string.about_version, versionName, versionCode)))
        layout.addView(secondaryText(getString(R.string.about_developer)).apply {
            setPadding(0, dp(24), 0, 0)
        })
        layout.addView(secondaryText(getString(R.string.about_credit)).apply {
            setPadding(0, dp(8), 0, 0)
        })
        layout.addView(secondaryText(getString(R.string.about_independent)).apply {
            setPadding(0, dp(8), 0, 0)
        })
        layout.addView(secondaryText(getString(R.string.about_license)).apply {
            setPadding(0, dp(8), 0, dp(16))
        })

        if (changelog.isNotEmpty()) {
            layout.addView(link(R.string.whats_new) {
                AlertDialog.Builder(this)
                    .setTitle(getString(R.string.whats_new_version, versionName))
                    .setMessage(changelog)
                    .setPositiveButton(R.string.close, null)
                    .show()
            })
        }
        layout.addView(link(R.string.source_code) {
            openLink("https://github.com/Acamol/ksp-price-companion")
        })
        layout.addView(link(R.string.report_issue) {
            openLink("https://github.com/Acamol/ksp-price-companion/issues/new")
        })
        layout.addView(link(R.string.support_developer) { openLink("https://ko-fi.com/acamol") })
        layout.addView(link(R.string.visit_pricedrop) { openLink("https://pricedrop.co.il/") })
        layout.addView(Button(this).apply {
            setText(R.string.close)
            setOnClickListener { finish() }
        })
        setSafeScrollContent(layout)
    }

    private fun secondaryText(value: String) = TextView(this).apply {
        text = value
        textSize = 14f
        setTextColor(Color.DKGRAY)
        gravity = Gravity.CENTER
    }

    private fun link(label: Int, onClick: () -> Unit) = TextView(this).apply {
        setText(label)
        textSize = 16f
        setTextColor(Color.rgb(21, 101, 192))
        setTypeface(null, Typeface.BOLD)
        gravity = Gravity.CENTER
        minHeight = dp(48)
        setPadding(dp(12), 0, dp(12), 0)
        isFocusable = true
        setOnClickListener { onClick() }
    }

    private fun openLink(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_link_app, Toast.LENGTH_SHORT).show()
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
