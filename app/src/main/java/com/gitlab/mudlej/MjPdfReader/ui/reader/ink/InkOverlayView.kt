// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: the line under the pen.
package com.gitlab.mudlej.MjPdfReader.ui.reader.ink

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View

/**
 * Draws the stroke that is being written right now, and nothing else.
 *
 * Committed strokes are not kept here: they are already ink annotations in the
 * page, drawn by the page itself, so this view only ever holds the line under
 * the pen tip between touch down and touch up.
 */
class InkOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val path = Path()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private var drawing = false

    fun beginStroke(widthPx: Float, color: Int) {
        path.reset()
        paint.strokeWidth = widthPx
        paint.color = color
        drawing = false
        invalidate()
    }

    fun addPoint(x: Float, y: Float, first: Boolean) {
        if (first) {
            path.moveTo(x, y)
        } else {
            path.lineTo(x, y)
        }
        drawing = true
        invalidate()
    }

    fun endStroke() {
        path.reset()
        drawing = false
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (drawing) {
            canvas.drawPath(path, paint)
        }
    }
}
