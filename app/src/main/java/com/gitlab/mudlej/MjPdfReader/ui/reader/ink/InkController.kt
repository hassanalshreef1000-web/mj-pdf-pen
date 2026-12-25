// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: the pen tool.
package com.gitlab.mudlej.MjPdfReader.ui.reader.ink

import android.app.Activity
import android.view.MotionEvent
import com.gitlab.mudlej.MjPdfReader.databinding.ActivityMainBinding
import com.gitlab.mudlej.MjPdfReader.ui.reader.pointer.PageGestureHandler
import com.gitlab.mudlej.MjPdfReader.ui.reader.textbox.PointerKind
import com.gitlab.mudlej.MjPdfReader.ui.reader.textbox.pointerKind
import kotlin.math.hypot

/**
 * Writes what the pen draws into the page.
 *
 * With the pen tool on, a stroke from the pen is captured here, drawn under the
 * tip while it is being made, and on lift becomes an ink annotation in the PDF.
 * A finger is never the pen: it keeps scrolling and pinching the page, and with
 * the pen tool off every gesture is the page's again.
 */
class InkController(
    private val activity: Activity,
    private val binding: ActivityMainBinding,
    private val canEditDocument: () -> Boolean,
    private val onInkCommitted: () -> Unit,
) : PageGestureHandler {

    private var penActive = false
    private var drawing = false
    private var page = -1
    private val points = mutableListOf<InkPoint>()
    private var lastViewX = Float.NaN
    private var lastViewY = Float.NaN
    private var widthPx = 0f
    private var widthPt = 0f

    private val overlay get() = binding.inkOverlay
    private val pdfView get() = binding.pdfView
    private val density get() = activity.resources.displayMetrics.density

    /** True while the pen tool is armed, for a caller that wants to show it. */
    val isPenActive: Boolean get() = penActive

    /** Turns the pen on or off; returns the state it ended in. */
    fun togglePen(): Boolean {
        if (!penActive && !canEditDocument()) {
            return penActive
        }
        penActive = !penActive
        if (!penActive) {
            cancelStroke()
        }
        return penActive
    }

    override fun onPageTouch(event: MotionEvent): Boolean {
        if (!penActive) {
            return false
        }
        // A finger belongs to the page even with the pen up, so scrolling and
        // pinching keep working with the pen tool on.
        if (pointerKind(event.getToolType(0)) != PointerKind.PEN) {
            return false
        }
        return when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> startStroke(event)
            MotionEvent.ACTION_MOVE -> {
                if (drawing) {
                    extendStroke(event)
                }
                drawing
            }
            MotionEvent.ACTION_UP -> {
                if (drawing) {
                    finishStroke(event)
                    true
                } else {
                    false
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                if (drawing) {
                    cancelStroke()
                    true
                } else {
                    false
                }
            }
            else -> false
        }
    }

    private fun startStroke(event: MotionEvent): Boolean {
        val atPage = pdfView.pageAtViewPoint(event.x, event.y)
        if (atPage < 0) {
            return false
        }
        val point = inkPointAt(atPage, event.x, event.y) ?: return false
        page = atPage
        points.clear()
        points.add(point)
        widthPx = PEN_WIDTH_DP * density
        widthPt = InkGeometry.widthInPoints(widthPx, pdfView.zoom)
        lastViewX = event.x
        lastViewY = event.y
        drawing = true
        overlay.beginStroke(widthPx, PEN_COLOR)
        overlay.addPoint(event.x, event.y, first = true)
        return true
    }

    private fun extendStroke(event: MotionEvent) {
        if (hypot(event.x - lastViewX, event.y - lastViewY) < InkGeometry.MIN_POINT_DISTANCE_DP * density) {
            return
        }
        val point = inkPointAt(page, event.x, event.y) ?: return
        points.add(point)
        lastViewX = event.x
        lastViewY = event.y
        overlay.addPoint(event.x, event.y, first = false)
    }

    private fun finishStroke(event: MotionEvent) {
        extendStroke(event)
        drawing = false
        overlay.endStroke()
        val stroke = points.toList()
        points.clear()
        if (stroke.size < 2) {
            return
        }
        val written = pdfView.addInkAnnotation(
            page,
            InkGeometry.toFloatArray(stroke),
            widthPt,
            PEN_COLOR,
        )
        if (written) {
            onInkCommitted()
        }
    }

    private fun cancelStroke() {
        drawing = false
        points.clear()
        overlay.endStroke()
    }

    /** The touch in PDF points on [page], kept inside the page. */
    private fun inkPointAt(page: Int, viewX: Float, viewY: Float): InkPoint? {
        val point = pdfView.pdfPointAtViewPoint(page, viewX, viewY) ?: return null
        return InkGeometry.clamp(InkPoint(point.x, point.y), pageWidth(page), pageHeight(page))
    }

    private fun pageWidth(page: Int): Float = pdfView.getPageSize(page)?.width ?: 0f

    private fun pageHeight(page: Int): Float = pdfView.getPageSize(page)?.height ?: 0f

    private companion object {
        const val PEN_WIDTH_DP = 1.8f
        const val PEN_COLOR = 0xFF111111.toInt()
    }
}
