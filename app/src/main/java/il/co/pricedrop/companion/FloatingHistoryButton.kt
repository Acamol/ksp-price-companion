package il.co.pricedrop.companion

import android.content.Context
import android.view.MotionEvent
import android.widget.Button

internal class FloatingHistoryButton(
    context: Context,
    private val canCollapse: () -> Boolean,
    private val collapse: () -> Unit,
) : Button(context) {
    private var downX = 0f
    private var downY = 0f
    private var rightEdge = true

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                val location = IntArray(2)
                getLocationOnScreen(location)
                rightEdge = location[0] + width / 2 >= resources.displayMetrics.widthPixels / 2
            }
            MotionEvent.ACTION_UP -> {
                val threshold = 32 * resources.displayMetrics.density
                if (canCollapse() && BubbleSwipe.towardEdge(
                        event.rawX - downX, event.rawY - downY, rightEdge, threshold
                    )) {
                    isPressed = false
                    collapse()
                    return true
                }
            }
        }
        return super.onTouchEvent(event)
    }
}
