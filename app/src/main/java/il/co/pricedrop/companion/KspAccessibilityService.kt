package il.co.pricedrop.companion

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import java.util.ArrayDeque
import java.util.concurrent.Executors

class KspAccessibilityService : AccessibilityService() {
    companion object {
        private const val KSP_PACKAGE = "com.kspApp.app"
        private const val HIDE_DELAY_MS = 800L
        var instance: KspAccessibilityService? = null
            private set
    }

    private val handler = Handler(Looper.getMainLooper())
    private val scan = Runnable { scanCurrentWindow() }
    private val recheck = Runnable {
        recheckScheduled = false
        requestScan()
    }
    private val focusCheck = Runnable {
        focusCheckScheduled = false
        if (!isKspFocused()) hideProduct()
    }
    private val scanScheduler = ProductScanScheduler()
    private val productVisibility = ProductVisibility(HIDE_DELAY_MS)
    private val worker = Executors.newSingleThreadExecutor()
    private val updateChecker by lazy { UpdateChecker(this) }
    private var retrieving = false
    private var generation = 0
    private var recheckScheduled = false
    private var focusCheckScheduled = false
    @Volatile private var scanGeneration = 0

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    internal fun openCurrentProduct() {
        if (retrieving) return
        retrieving = true
        val request = ++generation
        OverlayController.get(this).setLoading(true)
        worker.execute {
            val nodes = kspNodes()
            val currentCatalog = productCatalog(nodes)
            val copy = findButton(nodes, "העתק קישור", "Copy link")
            val close = copy?.let { findShareDialogClose(it) }
            val share = findButton(nodes, "שיתוף", "Share")
            handler.post {
                if (!isCurrent(request)) return@post
                when {
                    currentCatalog == null -> failRetrieval()
                    copy != null -> copyAndOpen(copy, close, request)
                    share == null || !tapNode(share, request) {
                        handler.postDelayed({ waitForCopy(currentCatalog, 0, request) }, 100)
                    } -> failRetrieval()
                }
            }
        }
    }

    private fun isCurrent(request: Int) = retrieving && generation == request

    private fun tapNode(node: AccessibilityNodeInfo, request: Int, onCompleted: () -> Unit): Boolean {
        if (!isKspFocused()) return false
        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        if (bounds.isEmpty) return false
        val path = Path().apply { moveTo(bounds.centerX().toFloat(), bounds.centerY().toFloat()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 70))
            .build()
        return dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gesture: GestureDescription) {
                if (isCurrent(request)) onCompleted()
            }
            override fun onCancelled(gesture: GestureDescription) {
                if (isCurrent(request)) failRetrieval()
            }
        }, handler)
    }

    private fun waitForCopy(currentCatalog: String, attempt: Int, request: Int) {
        if (!isCurrent(request)) return
        worker.execute {
            val nodes = kspNodes()
            val catalogNow = productCatalog(nodes)
            val copy = findButton(nodes, "העתק קישור", "Copy link")
            val close = copy?.let { findShareDialogClose(it) }
            handler.post {
                if (!isCurrent(request)) return@post
                when {
                    catalogNow != null && currentCatalog != catalogNow -> failRetrieval()
                    catalogNow == currentCatalog && copy != null -> copyAndOpen(copy, close, request)
                    attempt < 20 -> handler.postDelayed({ waitForCopy(currentCatalog, attempt + 1, request) }, 100)
                    else -> failRetrieval()
                }
            }
        }
    }

    private fun copyAndOpen(copy: AccessibilityNodeInfo, close: AccessibilityNodeInfo?, request: Int) {
        val startedAt = System.currentTimeMillis()
        if (!tapNode(copy, request) {
                if (isCurrent(request)) {
                    if (close != null && isKspFocused() && close.refresh() && close.isVisibleToUser &&
                        close.isEnabled && close.isClickable && isCloseLabel(close) &&
                        tapNode(close, request) { openCopiedLink(startedAt, request) }) {
                        return@tapNode
                    }
                    openCopiedLink(startedAt, request)
                }
            }) {
            failRetrieval()
        }
    }

    private fun openCopiedLink(startedAt: Long, request: Int) {
        if (!isCurrent(request)) return
        retrieving = false
        hideProduct()
        try {
            startActivity(Intent(this, PasteActivity::class.java)
                .setAction(MainActivity.ACTION_PASTE)
                .putExtra(MainActivity.EXTRA_CLIP_AFTER, startedAt)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK))
            handler.postDelayed({
                if (generation == request) OverlayController.get(this).setLoading(false)
            }, 6000)
        } catch (_: RuntimeException) {
            failRetrieval()
        }
    }

    private fun findShareDialogClose(copy: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var ancestor = copy.parent
        repeat(8) {
            val current = ancestor ?: return null
            if (ShareDialogMatcher.isDialog(current.className)) {
                val pending = ArrayDeque<AccessibilityNodeInfo>()
                pending.add(current)
                var visited = 0
                while (pending.isNotEmpty() && visited++ < 100) {
                    val node = pending.removeFirst()
                    node.refresh()
                    if (node.isVisibleToUser && node.isEnabled && node.isClickable && isCloseLabel(node)) return node
                    for (i in 0 until node.childCount) node.getChild(i)?.let { pending.addLast(it) }
                }
                return null
            }
            ancestor = current.parent
        }
        return null
    }

    private fun isCloseLabel(node: AccessibilityNodeInfo) =
        ShareDialogMatcher.isClose(node.text, node.contentDescription)

    private fun failRetrieval() {
        retrieving = false
        OverlayController.get(this).setLoading(false)
        showAutomaticError()
        requestScan()
    }

    private fun showAutomaticError() {
        Toast.makeText(this, R.string.automatic_error, Toast.LENGTH_LONG).show()
    }

    private fun kspNodes(): List<AccessibilityNodeInfo> {
        val root = windows.asSequence().mapNotNull { it.root }
            .firstOrNull { it.packageName?.toString() == KSP_PACKAGE } ?: return emptyList()
        root.refresh()
        val matches = listOf("מק", "שיתוף", "Share", "העתק קישור", "Copy link")
            .flatMap { root.findAccessibilityNodeInfosByText(it) }
            .distinct()
        matches.forEach { it.refresh() }
        if (catalogNumber(matches) != null &&
            (findButton(matches, "שיתוף", "Share") != null ||
                findButton(matches, "העתק קישור", "Copy link") != null)) return matches
        val result = mutableListOf<AccessibilityNodeInfo>()
        val pending = ArrayDeque<AccessibilityNodeInfo>()
        pending.add(root)
        while (pending.isNotEmpty() && result.size < 500) {
            val node = pending.removeFirst()
            node.refresh()
            result.add(node)
            for (i in 0 until node.childCount) {
                if (pending.size >= 500) break
                node.getChild(i)?.let { pending.addLast(it) }
            }
        }
        return result
    }

    private fun catalogNumber(nodes: List<AccessibilityNodeInfo>): String? {
        for (node in nodes) {
            val text = node.text ?: continue
            ProductPageDetector.catalogNumber(text)?.let { return it }
        }
        return null
    }

    private fun productCatalog(nodes: List<AccessibilityNodeInfo>): String? {
        return ProductPageDetector.catalogNumber(nodes.map { PageLabel(it.text, it.contentDescription, it.isClickable) })
    }

    private fun findButton(nodes: List<AccessibilityNodeInfo>, hebrew: String, english: String): AccessibilityNodeInfo? {
        var found: AccessibilityNodeInfo? = null
        var top = Int.MAX_VALUE
        val bounds = Rect()
        for (node in nodes) {
            if (!node.isVisibleToUser || !node.isEnabled || !node.isClickable ||
                !AccessibilityLabels.matches(node.text, node.contentDescription, hebrew, english)) continue
            node.getBoundsInScreen(bounds)
            if (bounds.top < top) {
                found = node
                top = bounds.top
            }
        }
        return found
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val packageName = event.packageName?.toString() ?: return
        if (packageName == getPackageName()) return
        if (packageName != KSP_PACKAGE) {
            if (!isKspFocused()) hideProduct()
            else if (!focusCheckScheduled) {
                focusCheckScheduled = true
                handler.postDelayed(focusCheck, 150)
            }
            return
        }
        updateChecker.onKspEvent { isKspFocused() }
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED) scanGeneration++
        requestScan()
    }

    private fun requestScan() {
        if (scanScheduler.request()) handler.postDelayed(scan, 100)
    }

    private fun scanCurrentWindow() {
        if (!scanScheduler.start()) return
        if (retrieving || !isKspFocused()) {
            if (!retrieving) hideProduct()
            finishScan()
            return
        }
        val request = scanGeneration
        worker.execute {
            val isProduct = request == scanGeneration && isProductPage()
            handler.post {
                if (!retrieving && request == scanGeneration) {
                    if (!isKspFocused()) hideProduct()
                    else if (isProduct) {
                        productVisibility.found()
                        cancelRecheck()
                        OverlayController.get(this).setKspVisible(true, null)
                    } else if (productVisibility.missing(SystemClock.elapsedRealtime())) {
                        if (!recheckScheduled) {
                            recheckScheduled = true
                            handler.postDelayed(recheck, HIDE_DELAY_MS)
                        }
                    } else {
                        cancelRecheck()
                        OverlayController.get(this).setKspVisible(false, null)
                    }
                }
                finishScan()
            }
        }
    }

    private fun finishScan() {
        if (scanScheduler.finish()) handler.postDelayed(scan, 100)
    }

    private fun cancelRecheck() {
        handler.removeCallbacks(recheck)
        recheckScheduled = false
    }

    private fun hideProduct() {
        scanGeneration++
        handler.removeCallbacks(scan)
        scanScheduler.cancel()
        cancelRecheck()
        productVisibility.reset()
        OverlayController.get(this).setKspVisible(false, null)
    }

    private fun isProductPage(): Boolean {
        val root = windows.asSequence().mapNotNull { it.root }
            .firstOrNull { it.packageName?.toString() == KSP_PACKAGE } ?: return false
        root.refresh()
        val pending = ArrayDeque<AccessibilityNodeInfo>()
        val shares = mutableListOf<AccessibilityNodeInfo>()
        var catalogNode: AccessibilityNodeInfo? = null
        var visited = 0
        pending.add(root)
        while (pending.isNotEmpty() && visited++ < 500) {
            val node = pending.removeFirst()
            if (node.className?.toString() == "android.webkit.WebView") node.refresh()
            if (catalogNode == null && ProductPageDetector.catalogNumber(node.text) != null) catalogNode = node
            if (node.isClickable && AccessibilityLabels.matches(node.text, node.contentDescription, "שיתוף", "Share")) {
                shares.add(node)
            }
            if (catalogNode != null && shares.size >= 2) {
                if (!catalogNode.refresh() || ProductPageDetector.catalogNumber(catalogNode.text) == null) {
                    catalogNode = null
                }
                shares.removeAll {
                    !it.refresh() || !it.isClickable ||
                        !AccessibilityLabels.matches(it.text, it.contentDescription, "שיתוף", "Share")
                }
                if (catalogNode != null && shares.size >= 2 &&
                    productCatalog(listOf(catalogNode) + shares) != null) return true
            }
            for (i in 0 until node.childCount) {
                if (pending.size >= 500) break
                node.getChild(i)?.let { pending.addLast(it) }
            }
        }
        return false
    }

    private fun isKspFocused() =
        windows.any { it.isFocused && it.root?.packageName?.toString() == KSP_PACKAGE }

    override fun onInterrupt() {
        retrieving = false
        generation++
        scanGeneration++
        scanScheduler.cancel()
        productVisibility.reset()
        cancelRecheck()
        handler.removeCallbacks(focusCheck)
        focusCheckScheduled = false
        OverlayController.get(this).setLoading(false)
        handler.removeCallbacks(scan)
        OverlayController.get(this).setKspVisible(false, null)
    }

    override fun onDestroy() {
        onInterrupt()
        worker.shutdownNow()
        if (instance === this) instance = null
        super.onDestroy()
    }
}
