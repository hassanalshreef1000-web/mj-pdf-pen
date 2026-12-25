// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: typed text on the page.
package com.gitlab.mudlej.MjPdfReader.ui.reader.textbox

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.github.barteksc.pdfviewer.PDFView
import com.gitlab.mudlej.MjPdfReader.ui.reader.pointer.PageGestureHandler

/** What the overlay does with a touch that lands while text mode is on. */
interface BoxTouchTarget {
    /** True when the touch belongs to a box and the overlay keeps the gesture. */
    fun onBoxDown(viewX: Float, viewY: Float): Boolean

    /** A tap the page has recognised; true when it was the typed text's. */
    fun onPageTap(viewX: Float, viewY: Float): Boolean

    fun onBoxMove(viewX: Float, viewY: Float)

    fun onBoxUp(viewX: Float, viewY: Float)

    fun onBoxCancel()
}

/**
 * Draws the typed boxes over the pages, and hands the touches that belong to
 * them to [BoxTouchTarget].
 *
 * Outside text mode it never takes a touch: every gesture belongs to the PDF
 * view underneath, so paging, zooming and selection keep working exactly as
 * they do upstream. Inside text mode it takes only the gestures that start on a
 * box or are needed to place one.
 *
 * The boxes are drawn here rather than into the page because a page bitmap is
 * re-rendered for reasons of its own, and because Android's text layout renders
 * every script correctly, which a PDF FreeText annotation does not.
 */
class TextBoxOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs), PageGestureHandler {

    private var pdfView: PDFView? = null
    private var boxes: List<TextBox> = emptyList()
    private var editingId: String? = null
    private var selectedId: String? = null
    private var textMode = false
    private var touchTarget: BoxTouchTarget? = null
    private var holdingGesture = false
    private val penRing = PenRingTracker()

    private val density get() = resources.displayMetrics.density

    private val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = BACKGROUND_COLOR
    }
    private val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
        color = BORDER_COLOR
    }
    private val handle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = BORDER_COLOR
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
    }

    // The pen ring: a faint disc, a pale halo and a thin dark edge, so it reads
    // on white paper and on a dark page alike.
    private val ringFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = RING_FILL_COLOR
    }
    private val ringHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
        color = RING_HALO_COLOR
    }
    private val ringEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
        color = RING_EDGE_COLOR
    }
    private val hideRingWhenIdle = Runnable {
        if (penRing.tick(SystemClock.uptimeMillis())) {
            invalidate()
        }
    }
    private val rect = RectF()

    fun attach(pdfView: PDFView, target: BoxTouchTarget? = null) {
        this.pdfView = pdfView
        this.touchTarget = target
        // Never pdfView.setOnTouchListener: that listener is the page's own drag,
        // pinch, fling and tap, and replacing it is what stopped the page
        // scrolling. The gesture observer is installed once by the reader, which
        // asks the pen first and this overlay second; the tap observer hears a
        // tap the page has already recognised as one.
        pdfView.setTapObserver { event -> touchTarget?.onPageTap(event.x, event.y) ?: false }
    }

    fun setBoxes(value: List<TextBox>) {
        boxes = value
        invalidate()
    }

    fun setEditing(id: String?) {
        editingId = id
        invalidate()
    }

    fun setSelected(id: String?) {
        selectedId = id
        invalidate()
    }

    fun setTextMode(on: Boolean) {
        textMode = on
        if (!on) {
            holdingGesture = false
        }
        invalidate()
    }

    /** How many lines [box]'s text needs at the size it is drawn right now. */
    fun lineCount(box: TextBox): Int {
        val view = pdfView ?: return 0
        val viewRect = view.pdfRectToViewRect(box.page, RectF(box.left, box.top, box.right, box.bottom))
            ?: return 0
        val size = textSizePx(box.fontSize, viewRect.height(), box.height)
        if (size <= 0f) {
            return 0
        }
        textPaint.textSize = size
        val width = viewRect.width() - 2 * PADDING_DP * density
        return layoutTextBox(
            text = box.text,
            widthPx = width,
            heightPx = MEASURE_HEIGHT_PX,
            textSizePx = size,
            measure = { textPaint.measureText(it) },
        ).size
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val view = pdfView ?: return
        for (box in boxes) {
            if (box.isEmpty || box.id == editingId) {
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
            if (box.id == selectedId) {
                canvas.drawRect(viewRect, border)
                val size = HANDLE_DP * density
                canvas.drawRect(viewRect.right - size, viewRect.bottom - size, viewRect.right, viewRect.bottom, handle)
            }
            textPaint.color = box.color
            textPaint.textSize = textSizePx(box.fontSize, viewRect.height(), box.height)
            rect.set(viewRect)
            rect.inset(PADDING_DP * density, 0f)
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
        penRing.position?.let { at ->
            val radius = RING_RADIUS_DP * density
            canvas.drawCircle(at.x, at.y, radius, ringFill)
            canvas.drawCircle(at.x, at.y, radius, ringHalo)
            canvas.drawCircle(at.x, at.y, radius, ringEdge)
        }
    }

    /**
     * The pen announces itself while it hovers, which is the whole reason the
     * ring exists: Samsung hides the system pointer for an external pen, so a
     * hovering pen would otherwise be invisible. Hover is taken without taking
     * the touch, so nothing about reading changes.
     */
    override fun onHoverEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_HOVER_ENTER, MotionEvent.ACTION_HOVER_MOVE -> {
                noteRing(event)
                return pointerKind(event.getToolType(0)) == PointerKind.PEN
            }
            MotionEvent.ACTION_HOVER_EXIT -> {
                if (penRing.hide()) {
                    invalidate()
                }
                removeCallbacks(hideRingWhenIdle)
            }
        }
        return super.onHoverEvent(event)
    }

    private fun noteRing(event: MotionEvent) {
        val kind = pointerKind(event.getToolType(0))
        if (penRing.moved(kind, event.x, event.y, SystemClock.uptimeMillis())) {
            invalidate()
        }
        removeCallbacks(hideRingWhenIdle)
        if (penRing.isShown) {
            postDelayed(hideRingWhenIdle, PenRingTracker.DEFAULT_IDLE_MILLIS + 100L)
        }
    }

    override fun onPageTouch(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN || event.actionMasked == MotionEvent.ACTION_MOVE) {
            noteRing(event)
        }
        invalidate()
        val target = touchTarget
        if (target == null || !textMode) {
            holdingGesture = false
            return false
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (target.onBoxDown(event.x, event.y)) {
                    holdingGesture = true
                    return true
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (holdingGesture) {
                    target.onBoxMove(event.x, event.y)
                    return true
                }
            }
            MotionEvent.ACTION_UP -> {
                if (holdingGesture) {
                    holdingGesture = false
                    target.onBoxUp(event.x, event.y)
                    return true
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                if (holdingGesture) {
                    holdingGesture = false
                    target.onBoxCancel()
                    return true
                }
            }
        }
        return false
    }

    private companion object {
        const val PADDING_DP = 3f
        const val HANDLE_DP = 12f
        const val BACKGROUND_COLOR = 0xE6FFFFFF.toInt()
        const val BORDER_COLOR = 0x66000000
        const val MEASURE_HEIGHT_PX = 100000f
        const val RING_RADIUS_DP = 12f
        const val RING_FILL_COLOR = 0x12000000
        const val RING_HALO_COLOR = 0xCCFFFFFF.toInt()
        const val RING_EDGE_COLOR = 0xBF000000.toInt()
    }
}
