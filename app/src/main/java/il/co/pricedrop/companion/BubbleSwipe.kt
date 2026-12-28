package il.co.pricedrop.companion

import kotlin.math.abs

internal object BubbleSwipe {
    fun towardEdge(dx: Float, dy: Float, rightEdge: Boolean, threshold: Float): Boolean =
        (if (rightEdge) dx else -dx) >= threshold && abs(dx) > abs(dy)

    fun awayFromEdge(dx: Float, dy: Float, rightEdge: Boolean, threshold: Float): Boolean =
        towardEdge(-dx, dy, rightEdge, threshold)
}
