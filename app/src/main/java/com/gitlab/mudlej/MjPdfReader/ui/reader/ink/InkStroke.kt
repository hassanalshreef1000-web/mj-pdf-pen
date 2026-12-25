// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: ink on the page.
//
// A stroke is a list of points in PDF space, so it keeps its place through zoom,
// rotation, a reopen, and another reader on another device. The arithmetic lives
// here, away from the views, so it can be tested on the JVM.
package com.gitlab.mudlej.MjPdfReader.ui.reader.ink

import com.gitlab.mudlej.MjPdfReader.ui.reader.textbox.PointerKind

/** One point of a stroke, in PDF points: origin bottom left, y up. */
data class InkPoint(val x: Float, val y: Float)

/** A rectangle in PDF points, top above bottom as PDF space has it. */
data class InkRect(val left: Float, val top: Float, val right: Float, val bottom: Float)

/** The tool the pen is holding. */
enum class InkTool { NONE, PEN, HIGHLIGHTER, ERASER }

/**
 * Whether the ink surface claims a gesture.
 *
 * Any tool other than NONE claims every pointer, because the phone has no pen and
 * a finger is the only thing there is to draw with. The pointer kind is passed in
 * anyway: a rule that later wants "the pen only" or "never a palm" has one place
 * to live and one test to change, and a rule that quietly dropped a finger is
 * exactly what made the page scroll under a tool that said it was on.
 */
fun inkTakesGesture(tool: InkTool, pointer: PointerKind): Boolean = tool != InkTool.NONE

object InkGeometry {

    /** Points closer together than this add nothing a reader could see. */
    const val MIN_POINT_DISTANCE_DP = 1.5f

    /**
     * The line's width in PDF points. A pen has one width on screen, so the width
     * written into the page is the screen width divided by the zoom: zoomed in,
     * the line is the same size under the tip as it was when it was drawn.
     */
    fun widthInPoints(widthPx: Float, zoom: Float): Float =
        if (zoom > 0f && widthPx > 0f) widthPx / zoom else widthPx

    /** x0, y0, x1, y1 ... as the native call takes it. */
    fun toFloatArray(points: List<InkPoint>): FloatArray {
        val values = FloatArray(points.size * 2)
        for ((index, point) in points.withIndex()) {
            values[index * 2] = point.x
            values[index * 2 + 1] = point.y
        }
        return values
    }

    /** Keeps a point on the page it was drawn on. */
    fun clamp(point: InkPoint, pageWidth: Float, pageHeight: Float): InkPoint = InkPoint(
        x = point.x.coerceIn(0f, pageWidth.coerceAtLeast(0f)),
        y = point.y.coerceIn(0f, pageHeight.coerceAtLeast(0f)),
    )

    /** True when [next] is far enough from [last] to be worth keeping. */
    fun worthAdding(last: InkPoint, next: InkPoint, minDistance: Float): Boolean {
        val dx = next.x - last.x
        val dy = next.y - last.y
        return dx * dx + dy * dy >= minDistance * minDistance
    }

    /**
     * A highlighter stroke as the rectangles a highlight annotation is made of:
     * one per segment, each as wide as the nib, so a drag across a line of text
     * covers it the way a marker would.
     */
    fun highlightRects(points: List<InkPoint>, width: Float): List<InkRect> {
        if (points.isEmpty()) {
            return emptyList()
        }
        val half = width.coerceAtLeast(0.1f) / 2f
        if (points.size == 1) {
            val only = points.first()
            return listOf(InkRect(only.x - half, only.y + half, only.x + half, only.y - half))
        }
        val rects = ArrayList<InkRect>(points.size - 1)
        for (index in 1 until points.size) {
            val a = points[index - 1]
            val b = points[index]
            rects.add(
                InkRect(
                    left = minOf(a.x, b.x) - half,
                    top = maxOf(a.y, b.y) + half,
                    right = maxOf(a.x, b.x) + half,
                    bottom = minOf(a.y, b.y) - half,
                ),
            )
        }
        return rects
    }

    /** The same stroke without the samples that would draw the same line. */
    fun simplify(points: List<InkPoint>, minDistance: Float): List<InkPoint> {
        if (points.size <= 2) {
            return points
        }
        val kept = mutableListOf(points.first())
        for (index in 1 until points.size - 1) {
            if (worthAdding(kept.last(), points[index], minDistance)) {
                kept.add(points[index])
            }
        }
        kept.add(points.last())
        return kept
    }
}
