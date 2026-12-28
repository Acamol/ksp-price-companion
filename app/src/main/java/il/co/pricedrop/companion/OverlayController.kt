package il.co.pricedrop.companion

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import kotlin.math.ceil

internal class OverlayController private constructor(private val context: Context) {
    companion object {
        private var instance: OverlayController? = null
        fun get(context: Context): OverlayController =
            instance ?: OverlayController(context.applicationContext).also { instance = it }
    }

    private val windows = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val hintPreferences = context.getSharedPreferences("overlay_hints", Context.MODE_PRIVATE)
    private var bubble: View? = null
    private var bubbleAnimator: ValueAnimator? = null
    private var bubbleLayout: WindowManager.LayoutParams? = null
    private var expandedBubble: View? = null
    private var collapsedBubble: View? = null
    private var expandedBubbleWidth = 0
    private var bubbleProgress = 0f
    private var bubbleHint: View? = null
    private var panel: View? = null
    private var loadingPanel: View? = null
    private var webView: WebView? = null
    private var detectedId: String? = null
    private var kspVisible = false
    private var loading = false
    private var bubbleCollapsed = false

    fun setLoading(value: Boolean) {
        if (loading == value) return
        loading = value
        if (value) showLoading() else removeLoading()
    }

    private fun updateBubble(button: Button, id: String?) {
        if (id != null) button.text = "PriceDrop" else button.setText(R.string.open_price_history)
    }

    private fun dp(value: Int): Int = (value * context.resources.displayMetrics.density + 0.5f).toInt()

    private fun showLoading() {
        if (!Settings.canDrawOverlays(context) || loadingPanel != null) return
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(20).toFloat()
            }
            elevation = dp(12).toFloat()
            addView(ProgressBar(context).apply {
                indeterminateTintList = ColorStateList.valueOf(Color.rgb(53, 89, 230))
            }, LinearLayout.LayoutParams(dp(36), dp(36)))
            addView(TextView(context).apply {
                setText(R.string.opening_price_history)
                setTextColor(Color.rgb(28, 37, 59))
                textSize = 16f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setPadding(0, dp(16), 0, 0)
            })
        }
        val layoutParams = params(dp(270), WindowManager.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        try {
            windows.addView(card, layoutParams)
            loadingPanel = card
        } catch (_: WindowManager.BadTokenException) {
            Toast.makeText(context, R.string.overlay_error, Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(context, R.string.overlay_error, Toast.LENGTH_SHORT).show()
        }
    }

    private fun removeLoading() {
        loadingPanel?.let { windows.removeView(it) }
        loadingPanel = null
    }

    fun setKspVisible(visible: Boolean, id: String?) {
        if (kspVisible == visible && detectedId == id && bubble != null) return
        kspVisible = visible
        detectedId = id
        removeBubble()
        if (!visible || panel != null || !Settings.canDrawOverlays(context)) return
        var downX = 0f
        var downY = 0f
        var rightEdge = true
        val smallButton = ImageButton(context).apply {
            setImageResource(R.drawable.ic_price_history)
            scaleType = ImageView.ScaleType.CENTER
            contentDescription = context.getString(R.string.expand_history_button)
            setOnClickListener { if (!loading && bubbleAnimator == null) setBubbleCollapsed(false) }
            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX
                        downY = event.rawY
                        val location = IntArray(2)
                        view.getLocationOnScreen(location)
                        rightEdge = location[0] + view.width / 2 >= resources.displayMetrics.widthPixels / 2
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!loading && bubbleAnimator == null && BubbleSwipe.awayFromEdge(
                                event.rawX - downX, event.rawY - downY, rightEdge, dp(32).toFloat()
                            )) {
                            view.isPressed = false
                            setBubbleCollapsed(false)
                            return@setOnTouchListener true
                        }
                    }
                }
                false
            }
        }
        val largeButton = FloatingHistoryButton(context, { !loading && bubbleAnimator == null }) {
            setBubbleCollapsed(true)
        }.apply {
            updateBubble(this, id)
            isAllCaps = false
            setSingleLine(true)
            ellipsize = TextUtils.TruncateAt.END
            textSize = 14f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            minHeight = dp(48)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            compoundDrawablePadding = dp(8)
            setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_price_history, 0, 0, 0)
            val label = if (id != null) context.getString(R.string.show_history, id)
                else context.getString(R.string.open_price_history)
            contentDescription = context.getString(R.string.bubble_accessibility, label)
            setOnClickListener {
                if (!loading && bubbleAnimator == null) {
                    if (id != null) showHistory(id)
                    else KspAccessibilityService.instance?.openCurrentProduct()
                }
            }
            setOnLongClickListener {
                if (!loading && bubbleAnimator == null) setBubbleCollapsed(true)
                true
            }
        }
        fun ripple() = RippleDrawable(ColorStateList.valueOf(0x55ffffff), null, ColorDrawable(Color.WHITE))
        largeButton.background = ripple()
        smallButton.background = ripple()
        val size = dp(48)
        val maxWidth = context.resources.displayMetrics.widthPixels - dp(16)
        largeButton.measure(
            View.MeasureSpec.makeMeasureSpec(maxWidth, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
        )
        val contentWidth = ceil(largeButton.paint.measureText(largeButton.text.toString())).toInt() +
            largeButton.paddingLeft + largeButton.paddingRight + dp(20) + largeButton.compoundDrawablePadding
        expandedBubbleWidth = minOf(maxWidth, maxOf(size, largeButton.measuredWidth, contentWidth))
        val frame = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                colors = intArrayOf(Color.rgb(37, 107, 227), Color.rgb(98, 68, 220))
                orientation = GradientDrawable.Orientation.LEFT_RIGHT
                cornerRadius = dp(24).toFloat()
            }
            clipToOutline = true
            elevation = dp(6).toFloat()
            addView(largeButton, FrameLayout.LayoutParams(expandedBubbleWidth, size, Gravity.END))
            addView(smallButton, FrameLayout.LayoutParams(size, size, Gravity.END))
        }
        val params = params(if (bubbleCollapsed) size else expandedBubbleWidth, size).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = if (bubbleCollapsed) 0 else dp(8)
        }
        bubbleProgress = if (bubbleCollapsed) 1f else 0f
        largeButton.alpha = 1f - bubbleProgress
        smallButton.alpha = bubbleProgress
        largeButton.visibility = if (bubbleCollapsed) View.INVISIBLE else View.VISIBLE
        smallButton.visibility = if (bubbleCollapsed) View.VISIBLE else View.INVISIBLE
        try {
            windows.addView(frame, params)
            bubble = frame
            bubbleLayout = params
            expandedBubble = largeButton
            collapsedBubble = smallButton
            if (!bubbleCollapsed) showBubbleHint()
        } catch (_: WindowManager.BadTokenException) {
            Toast.makeText(context, R.string.overlay_error, Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(context, R.string.overlay_error, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setBubbleCollapsed(value: Boolean) {
        if (bubbleCollapsed == value) return
        if (value) dismissBubbleHint()
        bubbleCollapsed = value
        val frame = bubble ?: return
        val layout = bubbleLayout ?: return
        val large = expandedBubble ?: return
        val small = collapsedBubble ?: return
        large.visibility = View.VISIBLE
        small.visibility = View.VISIBLE
        val animation = ValueAnimator.ofFloat(bubbleProgress, if (value) 1f else 0f).apply {
            duration = 220
            addUpdateListener {
                if (bubble !== frame) return@addUpdateListener
                bubbleProgress = it.animatedValue as Float
                large.alpha = 1f - bubbleProgress
                small.alpha = bubbleProgress
                layout.width = (expandedBubbleWidth + (dp(48) - expandedBubbleWidth) * bubbleProgress).toInt()
                layout.x = (dp(8) * (1f - bubbleProgress)).toInt()
                windows.updateViewLayout(frame, layout)
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (bubble !== frame) return
                    bubbleAnimator = null
                    large.visibility = if (bubbleCollapsed) View.INVISIBLE else View.VISIBLE
                    small.visibility = if (bubbleCollapsed) View.VISIBLE else View.INVISIBLE
                }
            })
        }
        bubbleAnimator = animation
        animation.start()
    }

    private fun showBubbleHint() {
        if (bubbleHint != null || hintPreferences.getBoolean("minimize_dismissed", false)) return
        val card = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(8), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(12).toFloat()
            }
            elevation = dp(8).toFloat()
            addView(TextView(context).apply {
                setText(R.string.minimize_hint)
                setTextColor(Color.rgb(28, 37, 59))
                textSize = 14f
            }, LinearLayout.LayoutParams(0, WindowManager.LayoutParams.WRAP_CONTENT, 1f))
            addView(Button(context).apply {
                setText(R.string.got_it)
                isAllCaps = false
                setOnClickListener { dismissBubbleHint() }
            })
        }
        val width = minOf(dp(300), context.resources.displayMetrics.widthPixels - dp(16))
        val layoutParams = params(width, WindowManager.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = dp(8)
            y = -dp(80)
        }
        try {
            windows.addView(card, layoutParams)
            bubbleHint = card
        } catch (_: WindowManager.BadTokenException) {
            Toast.makeText(context, R.string.overlay_error, Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(context, R.string.overlay_error, Toast.LENGTH_SHORT).show()
        }
    }

    private fun dismissBubbleHint() {
        hintPreferences.edit().putBoolean("minimize_dismissed", true).apply()
        removeBubbleHint()
    }

    private fun removeBubbleHint() {
        bubbleHint?.let { windows.removeView(it) }
        bubbleHint = null
    }

    fun showHistory(id: String) {
        setLoading(false)
        if (!Settings.canDrawOverlays(context)) return
        removePanel()
        removeBubble()
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                setStroke(dp(2), Color.rgb(53, 89, 230))
            }
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }
        val header = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        val label = TextView(context).apply {
            text = context.getString(R.string.history_title, id)
            setTextColor(Color.BLACK)
            textSize = 17f
        }
        header.addView(label, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(Button(context).apply {
            setText(R.string.close)
            setOnClickListener {
                removePanel()
                setKspVisible(kspVisible, detectedId)
            }
        })
        container.addView(header)
        val loadingText = TextView(context).apply {
            setText(R.string.loading_pricedrop)
            setTextColor(Color.BLACK)
        }
        container.addView(loadingText)
        val browser = WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                    loadingText.visibility = View.VISIBLE
                }

                override fun onPageFinished(view: WebView, url: String) {
                    loadingText.visibility = View.GONE
                }

                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val uri = request.url
                    if (uri.scheme == "https" && uri.host == "pricedrop.co.il") return false
                    if (request.isForMainFrame && (uri.scheme == "https" || uri.scheme == "http")) {
                        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try {
                            context.startActivity(intent)
                            view.post {
                                if (webView === view) removePanel()
                            }
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, R.string.no_link_app, Toast.LENGTH_SHORT).show()
                        }
                    }
                    return true
                }
            }
        }
        container.addView(browser, LinearLayout.LayoutParams(-1, 0, 1f))
        val metrics = context.resources.displayMetrics
        val params = params((metrics.widthPixels * 0.94).toInt(), (metrics.heightPixels * 0.75).toInt())
        params.gravity = Gravity.CENTER
        try {
            windows.addView(container, params)
            panel = container
            webView = browser
            browser.loadUrl("https://pricedrop.co.il/item/$id")
        } catch (_: WindowManager.BadTokenException) {
            browser.destroy()
            Toast.makeText(context, R.string.overlay_error, Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            browser.destroy()
            Toast.makeText(context, R.string.overlay_error, Toast.LENGTH_SHORT).show()
        }
    }

    private fun params(width: Int, height: Int) = WindowManager.LayoutParams(
        width, height, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    )

    private fun removeBubble() {
        removeBubbleHint()
        val current = bubble
        bubble = null
        bubbleAnimator?.cancel()
        bubbleAnimator = null
        bubbleLayout = null
        expandedBubble = null
        collapsedBubble = null
        current?.let { windows.removeView(it) }
    }

    private fun removePanel() {
        panel?.let { windows.removeView(it) }
        panel = null
        webView?.destroy()
        webView = null
    }
}
