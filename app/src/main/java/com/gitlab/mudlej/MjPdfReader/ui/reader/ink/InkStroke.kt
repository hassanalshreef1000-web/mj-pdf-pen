// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: ink on the page.
//
// A stroke is a list of points in PDF space, so it keeps its place through zoom,
// rotation, a reopen, and another reader on another device. The arithmetic lives
// here, away from the views, so it can be tested on the JVM.
package com.gitlab.mudlej.MjPdfReader.ui.reader.ink

/** One point of a stroke, in PDF points: origin bottom left, y up. */
data class InkPoint(val x: Float, val y: Float)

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
