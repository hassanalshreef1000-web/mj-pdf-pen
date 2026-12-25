// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: the pen, the highlighter, the eraser.
package com.gitlab.mudlej.MjPdfReader.ui.reader.ink

import android.app.Activity
import android.graphics.RectF
import android.view.MotionEvent
import com.gitlab.mudlej.MjPdfReader.databinding.ActivityMainBinding
import com.gitlab.mudlej.MjPdfReader.ui.reader.annotation.HighlightPalette
import com.gitlab.mudlej.MjPdfReader.ui.reader.pointer.PageGestureHandler
import com.gitlab.mudlej.MjPdfReader.ui.reader.textbox.PointerKind
import com.gitlab.mudlej.MjPdfReader.ui.reader.textbox.pointerKind
import kotlin.math.hypot

/**
 * Writes what the pen draws into the page, and rubs it out again.
 *
 * Three tools, one at a time. The pen lays a stroke into the PDF as an ink
 * annotation; the highlighter lays a wide one as a highlight annotation, so it
 * lands in the app's own highlight list and colours; the eraser removes the
 * stroke it is dragged over.
 *
 * Any pointer draws while a tool is armed, a finger included, because the phone
 * has no pen. With no tool armed every gesture is the page's again, so scrolling
 * and pinching always have a way back.
 */
class InkController(
    private val activity: Activity,
    private val binding: ActivityMainBinding,
    private val canEditDocument: () -> Boolean,
    private val onInkCommitted: () -> Unit,
) : PageGestureHandler {

    private var tool: InkTool = InkTool.NONE
    private var drawing = false
    private var page = -1
    private val points = mutableListOf<InkPoint>()
    private var lastViewX = Float.NaN
    private var lastViewY = Float.NaN
    private var widthPx = 0f
    private var widthPt = 0f
    private var erased = false

    private val overlay get() = binding.inkOverlay
    private val pdfView get() = binding.pdfView
    private val density get() = activity.resources.displayMetrics.density

    val activeTool: InkTool get() = tool

    /** Arms [wanted], or disarms it when it is already armed; returns the state. */
    fun selectTool(wanted: InkTool): InkTool {
        if (tool == wanted) {
            tool = InkTool.NONE
        } else if (wanted == InkTool.NONE || canEditDocument()) {
            tool = wanted
        }
        if (tool == InkTool.NONE) {
            cancelStroke()
        }
        return tool
    }

    override fun onPageTouch(event: MotionEvent): Boolean {
        if (!inkTakesGesture(tool, pointerKind(event.getToolType(0)))) {
            return false
        }
        if (tool == InkTool.ERASER) {
            return erase(event)
        }
        return when (event.actionMasked) {
            // The gesture is the tool's whatever the page mapping says: a stroke
            // that cannot find its page is a stroke not drawn, never a scroll
            // under a tool that says it is on.
            MotionEvent.ACTION_DOWN -> {
                startStroke(event)
                true
            }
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

    private fun erase(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                erased = false
                rubAt(event.x, event.y)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                rubAt(event.x, event.y)
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (erased) {
                    onInkCommitted()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> return true
            else -> return false
        }
    }

    private fun rubAt(viewX: Float, viewY: Float) {
        val atPage = pdfView.pageAtViewPoint(viewX, viewY)
        if (atPage < 0) {
            return
        }
        val point = inkPointAt(atPage, viewX, viewY) ?: return
        val tolerance = ERASER_TOLERANCE_DP * density / pdfView.zoom.coerceAtLeast(0.01f)
        if (pdfView.eraseInkAt(atPage, point.x, point.y, tolerance)) {
            erased = true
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
        widthPx = if (tool == InkTool.HIGHLIGHTER) HIGHLIGHTER_WIDTH_DP * density else PEN_WIDTH_DP * density
        widthPt = InkGeometry.widthInPoints(widthPx, pdfView.zoom)
        lastViewX = event.x
        lastViewY = event.y
        drawing = true
        overlay.beginStroke(widthPx, colorFor(tool))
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
        val written = when (tool) {
            InkTool.HIGHLIGHTER -> writeHighlight(stroke)
            else -> pdfView.addInkAnnotation(
                page,
                InkGeometry.toFloatArray(stroke),
                widthPt,
                PEN_COLOR,
            )
        }
        if (written) {
            onInkCommitted()
        }
    }

    private fun writeHighlight(stroke: List<InkPoint>): Boolean {
        val rects = InkGeometry.highlightRects(stroke, widthPt).map {
            RectF(it.left, it.top, it.right, it.bottom)
        }
        if (rects.isEmpty()) {
            return false
        }
        return pdfView.addHighlightAnnotation(page, rects, HIGHLIGHTER_COLOR, "", "mjpen-highlight")
    }

    private fun cancelStroke() {
        drawing = false
        points.clear()
        overlay.endStroke()
    }

    private fun colorFor(tool: InkTool): Int = when (tool) {
        InkTool.HIGHLIGHTER -> HIGHLIGHTER_COLOR
        else -> PEN_COLOR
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
        const val HIGHLIGHTER_WIDTH_DP = 16f
        const val ERASER_TOLERANCE_DP = 12f
        const val PEN_COLOR = 0xFF111111.toInt()
        val HIGHLIGHTER_COLOR = HighlightPalette.YELLOW.colorValue
    }
}
