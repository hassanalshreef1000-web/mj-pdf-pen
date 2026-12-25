// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: typed text on the page.
//
// Where a pen or a finger lands on the boxes, and what a drag does to one. Kept
// out of the views, and out of Android, so the arithmetic is tested on the JVM:
// a box that jumps, cannot be grabbed or slides off the page is the kind of bug
// that is expensive to find with a device in hand.
package com.gitlab.mudlej.MjPdfReader.ui.reader.textbox

import kotlin.math.abs

/** A box as it sits on screen right now, in the PDF view's own coordinates. */
data class BoxViewRect(
    val id: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top

    fun contains(x: Float, y: Float): Boolean = x >= left && x <= right && y >= top && y <= bottom

    /** True inside the square resize handle drawn on the bottom right corner. */
    fun onResizeHandle(x: Float, y: Float, radiusPx: Float): Boolean =
        abs(x - right) <= radiusPx && abs(y - bottom) <= radiusPx
}

/**
 * Whether a gesture that starts at a point belongs to the typed text.
 *
 * Only a gesture that starts on a box does. Anything else belongs to the page,
 * whatever mode is on: a drag that starts on the paper is how a reader scrolls,
 * and a takeover of every gesture is exactly what stopped the page scrolling.
 */
fun takesGesture(textMode: Boolean, onBox: Boolean): Boolean = textMode && onBox

/** What the touch at a point hit: a box, and whether it landed on its handle. */
data class BoxHit(val id: String, val onResizeHandle: Boolean)

/**
 * The box a touch belongs to. The resize handle wins over the box body, and the
 * last box drawn (the one on top) wins over the ones under it.
 */
fun hitTestBox(rects: List<BoxViewRect>, x: Float, y: Float, handleRadiusPx: Float): BoxHit? {
    for (rect in rects.asReversed()) {
        if (rect.onResizeHandle(x, y, handleRadiusPx)) {
            return BoxHit(rect.id, true)
        }
    }
    for (rect in rects.asReversed()) {
        if (rect.contains(x, y)) {
            return BoxHit(rect.id, false)
        }
    }
    return null
}

/**
 * Moving and resizing a box from a drag measured on screen.
 *
 * A drag arrives in view pixels, where y grows downwards; a box lives in PDF
 * points, where y grows upwards, so every vertical delta changes sign exactly
 * once, here. Both operations keep the box on its page.
 */
object TextBoxGestures {

    /** PDF points per screen pixel at the box's current zoom. */
    fun pointsPerViewPx(rect: BoxViewRect, box: TextBox): Float =
        if (rect.width > 0f && box.width > 0f) box.width / rect.width else 1f

    /** The box dragged by [dxView]/[dyView] screen pixels, kept on the page. */
    fun dragged(
        box: TextBox,
        dxView: Float,
        dyView: Float,
        pointsPerPx: Float,
        pageWidth: Float,
        pageHeight: Float,
    ): TextBox {
        val dx = dxView * pointsPerPx
        val dy = -dyView * pointsPerPx
        return TextBox.clamp(
            box.withBounds(box.left + dx, box.top + dy, box.right + dx, box.bottom + dy),
            pageWidth,
            pageHeight,
        )
    }

    /** The box whose bottom right corner follows the drag, never below its minimum size. */
    fun resized(
        box: TextBox,
        dxView: Float,
        dyView: Float,
        pointsPerPx: Float,
        pageWidth: Float,
        pageHeight: Float,
    ): TextBox {
        val dx = dxView * pointsPerPx
        val dy = -dyView * pointsPerPx
        val smallestRight = (box.left + MIN_WIDTH_PT).coerceAtMost(pageWidth)
        val right = (box.right + dx).coerceIn(smallestRight, pageWidth.coerceAtLeast(smallestRight))
        val lowestBottom = (box.top - MIN_HEIGHT_PT).coerceAtLeast(0f)
        val bottom = (box.bottom + dy).coerceIn(0f, lowestBottom)
        return box.withBounds(box.left, box.top, right, bottom)
    }

    /**
     * The box made tall enough for [lines] of its own text. Text grows downwards
     * from the box's top left corner, and a box never grows past the page.
     */
    fun grownForLines(box: TextBox, lines: Int, pageHeight: Float, lineSpacing: Float = 1.2f): TextBox {
        if (lines <= 0) {
            return box
        }
        val needed = lines * box.fontSize * lineSpacing
        if (needed <= box.height) {
            return box
        }
        val bottom = (box.top - needed).coerceAtLeast(0f)
        return box.withBounds(box.left, box.top, box.right, bottom)
    }

    const val MIN_WIDTH_PT = 24f
    const val MIN_HEIGHT_PT = 12f
}
