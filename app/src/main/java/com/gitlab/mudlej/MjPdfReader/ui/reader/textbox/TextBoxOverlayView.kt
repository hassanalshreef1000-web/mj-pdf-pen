// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: typed text on the page.
package com.gitlab.mudlej.MjPdfReader.ui.reader.textbox

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.github.barteksc.pdfviewer.PDFView

/**
 * Draws the typed boxes over the pages. It never takes a touch: every gesture
 * belongs to the PDF view underneath, so paging, zooming and selection keep
 * working exactly as they do upstream.
 *
 * The boxes are drawn here rather than into the page because a page bitmap is
 * re-rendered for reasons of its own, and because Android's text layout renders
 * every script correctly, which a PDF FreeText annotation does not.
 */
class TextBoxOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private var pdfView: PDFView? = null
    private var boxes: List<TextBox> = emptyList()
    private var editingId: String? = null

    private val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = BACKGROUND_COLOR
    }
    private val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * resources.displayMetrics.density
        color = BORDER_COLOR
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
    }
    private val rect = RectF()

    fun attach(pdfView: PDFView) {
        this.pdfView = pdfView
        // Redraw while a gesture moves the page. The listener returns false so
        // the PDF view still handles the gesture itself.
        pdfView.setOnTouchListener { _, _ ->
            invalidate()
            false
        }
    }

    fun setBoxes(value: List<TextBox>) {
        boxes = value
        invalidate()
    }

    fun setEditing(id: String?) {
        editingId = id
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val view = pdfView ?: return
        for (box in boxes) {
            if (box.isEmpty) {
                continue
            }
            val viewRect = view.pdfRectToViewRect(
                box.page,
                RectF(box.left, box.top, box.right, box.bottom),
            ) ?: continue
            if (viewRect.width() <= 1f || viewRect.height() <= 1f) {
                continue
            }
            if (viewRect.right < 0f || viewRect.left > width || viewRect.bottom < 0f || viewRect.top > height) {
                continue
            }
            canvas.drawRect(viewRect, background)
            if (box.id == editingId) {
                canvas.drawRect(viewRect, border)
            }
            textPaint.color = box.color
            textPaint.textSize = textSizePx(box.fontSize, viewRect.height(), box.height)
            rect.set(viewRect)
            rect.inset(PADDING_DP * resources.displayMetrics.density, 0f)
            val lines = layoutTextBox(
                text = box.text,
                widthPx = rect.width(),
                heightPx = rect.height(),
                textSizePx = textPaint.textSize,
                measure = { textPaint.measureText(it) },
            )
            for (line in lines) {
                canvas.drawText(line.text, rect.left, rect.top + line.baseline, textPaint)
            }
        }
    }

    private companion object {
        const val PADDING_DP = 3f
        const val BACKGROUND_COLOR = 0xE6FFFFFF.toInt()
        const val BORDER_COLOR = 0x66000000
    }
}
