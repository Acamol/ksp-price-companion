package il.co.pricedrop.companion

import android.app.Activity
import android.Manifest
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

open class MainActivity : Activity() {
    companion object {
        const val ACTION_PASTE = "il.co.pricedrop.companion.PASTE"
        const val EXTRA_CLIP_AFTER = "clip_after"
    }

    private var pendingId: String? = null
    private var pasteWhenFocused = false
    private var clipboardAfter = 0L
    private var clipboardDeadline = 0L
    private val handler = Handler(Looper.getMainLooper())
    private val pasteRetry = Runnable { pasteLink() }
    private lateinit var status: TextView
    private lateinit var linkInput: EditText
    private lateinit var overlayStatus: TextView
    private lateinit var accessibilityStatus: TextView
    private lateinit var updateStatus: TextView
    private lateinit var restrictedSettingsHelp: View

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        pendingId = state?.getString("pendingId")
        if (state != null) {
            clipboardAfter = state.getLong("clipboardAfter")
            clipboardDeadline = state.getLong("clipboardDeadline")
            pasteWhenFocused = clipboardAfter > 0
        }
        if (this is PasteActivity) setContentView(View(this)) else createUi()
        if (state == null) handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        if (::overlayStatus.isInitialized) updateSetupStatus()
        val id = pendingId
        if (id != null && Settings.canDrawOverlays(this)) {
            OverlayController.get(this).showHistory(id)
            pendingId = null
            finish()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && pasteWhenFocused) {
            pasteWhenFocused = false
            pasteLink()
        }
    }

    override fun onSaveInstanceState(state: Bundle) {
        state.putString("pendingId", pendingId)
        state.putLong("clipboardAfter", clipboardAfter)
        state.putLong("clipboardDeadline", clipboardDeadline)
        super.onSaveInstanceState(state)
    }

    override fun onDestroy() {
        handler.removeCallbacks(pasteRetry)
        if (clipboardAfter > 0 && !isChangingConfigurations) OverlayController.get(this).setLoading(false)
        super.onDestroy()
    }

    private fun handleIntent(intent: Intent) {
        if (javaClass == PasteActivity::class.java && intent.action == ACTION_PASTE) {
            clipboardAfter = intent.getLongExtra(EXTRA_CLIP_AFTER, 0)
            clipboardDeadline = SystemClock.elapsedRealtime() + 2000
            pasteWhenFocused = true
        } else if (intent.action == Intent.ACTION_SEND) {
            openText(intent.getCharSequenceExtra(Intent.EXTRA_TEXT))
        }
    }

    private fun pasteLink() {
        handler.removeCallbacks(pasteRetry)
        if (clipboardAfter > 0 && !hasWindowFocus()) {
            pasteWhenFocused = true
            return
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = clipboard.primaryClip
        if (!ClipboardFreshness.accepts(clipboardAfter, clip?.description?.timestamp)) {
            if (ClipboardFreshness.shouldRetry(
                    clipboardAfter, clip?.description?.timestamp, SystemClock.elapsedRealtime(), clipboardDeadline
                )) {
                handler.postDelayed(pasteRetry, 100)
                return
            }
            clipboardAfter = 0
            OverlayController.get(this).setLoading(false)
            ensureUi()
            status.setText(R.string.automatic_error)
            return
        }
        clipboardAfter = 0
        val text = if (clip == null || clip.itemCount == 0) null else clip.getItemAt(0).text
        if (::linkInput.isInitialized) linkInput.setText(text)
        openText(text)
    }

    private fun openText(text: CharSequence?) {
        val id = ProductId.fromLink(text)
        pendingId = id
        if (id == null) {
            OverlayController.get(this).setLoading(false)
            ensureUi()
            status.setText(R.string.invalid_link)
        } else if (Settings.canDrawOverlays(this)) {
            OverlayController.get(this).showHistory(id)
            pendingId = null
            finish()
        } else {
            OverlayController.get(this).setLoading(false)
            ensureUi()
            status.text = getString(R.string.pending_product, id)
        }
    }

    private fun ensureUi() {
        if (!::status.isInitialized) createUi()
    }

    private fun updateSetupStatus() {
        val overlayAllowed = Settings.canDrawOverlays(this)
        val accessibilityEnabled =
            Settings.Secure.getInt(contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0) == 1 &&
                Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                    .orEmpty()
                    .split(':')
                    .any { ComponentName.unflattenFromString(it) == ComponentName(this, KspAccessibilityService::class.java) }
        overlayStatus.text = getString(
            R.string.overlay_status,
            getString(if (overlayAllowed) R.string.permission_allowed else R.string.permission_needed)
        )
        accessibilityStatus.text = getString(
            R.string.accessibility_status,
            getString(if (accessibilityEnabled) R.string.setting_on else R.string.setting_off)
        )
        restrictedSettingsHelp.visibility = if (accessibilityEnabled) View.GONE else View.VISIBLE
        updateStatus.text = getString(
            R.string.update_status,
            getString(if (UpdateChecker.notificationsEnabled(this)) R.string.setting_on else R.string.setting_off)
        )
    }

    private fun createUi() {
        val padding = (24 * resources.displayMetrics.density).toInt()
        val spacing = (12 * resources.displayMetrics.density).toInt()
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
            gravity = Gravity.TOP
            setBackgroundColor(Color.WHITE)
        }
        layout.addView(TextView(this).apply {
            setText(R.string.app_name)
            textSize = 24f
        })
        layout.addView(TextView(this).apply {
            setText(R.string.setup_intro)
            textSize = 16f
        })
        overlayStatus = TextView(this).apply {
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, spacing, 0, 0)
        }
        layout.addView(overlayStatus)
        layout.addView(TextView(this).apply {
            setText(R.string.overlay_guidance)
            textSize = 16f
        })
        layout.addView(Button(this).apply {
            setText(R.string.allow_overlay)
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        })
        accessibilityStatus = TextView(this).apply {
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, spacing, 0, 0)
        }
        layout.addView(accessibilityStatus)
        layout.addView(TextView(this).apply {
            setText(R.string.accessibility_guidance)
            textSize = 16f
        })
        layout.addView(Button(this).apply {
            setText(R.string.open_accessibility)
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        restrictedSettingsHelp = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply {
                setText(R.string.restricted_settings_help)
                textSize = 16f
            })
            addView(Button(context).apply {
                setText(R.string.open_app_info)
                setOnClickListener {
                    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                }
            })
        }
        layout.addView(restrictedSettingsHelp)
        UpdateChecker.createChannel(this)
        updateStatus = TextView(this).apply {
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, spacing, 0, 0)
        }
        layout.addView(updateStatus)
        layout.addView(TextView(this).apply {
            setText(R.string.update_guidance)
            textSize = 16f
        })
        layout.addView(Button(this).apply {
            setText(R.string.manage_update_notifications)
            setOnClickListener { manageUpdateNotifications() }
        })
        layout.addView(TextView(this).apply {
            setText(R.string.instructions)
            textSize = 16f
            setPadding(0, spacing, 0, 0)
        })
        status = TextView(this).apply {
            textSize = 16f
        }
        layout.addView(status)
        linkInput = EditText(this).apply {
            setSingleLine(false)
            setHint(R.string.link_hint)
        }
        layout.addView(linkInput)
        layout.addView(Button(this).apply {
            setText(R.string.open_link)
            setOnClickListener { openText(linkInput.text) }
        })
        layout.addView(Button(this).apply {
            setText(R.string.use_copied_link)
            setOnClickListener { pasteLink() }
        })
        layout.addView(Button(this).apply {
            setText(R.string.about)
            setOnClickListener { startActivity(Intent(this@MainActivity, AboutActivity::class.java)) }
        })
        setSafeScrollContent(layout)
        updateSetupStatus()
    }

    private fun manageUpdateNotifications() {
        val preferences = getSharedPreferences("update_checks", MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            (!preferences.getBoolean("permission_requested", false) ||
                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) {
            preferences.edit().putBoolean("permission_requested", true).apply()
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        } else {
            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(
                Settings.EXTRA_APP_PACKAGE, packageName
            ))
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (::updateStatus.isInitialized) updateSetupStatus()
    }
}
