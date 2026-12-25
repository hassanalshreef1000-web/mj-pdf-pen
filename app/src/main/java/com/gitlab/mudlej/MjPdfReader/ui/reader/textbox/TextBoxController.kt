// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: typed text on the page.
package com.gitlab.mudlej.MjPdfReader.ui.reader.textbox

import android.app.Activity
import android.graphics.RectF
import android.net.Uri
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.Toast
import com.gitlab.mudlej.MjPdfReader.R
import com.gitlab.mudlej.MjPdfReader.databinding.ActivityMainBinding
import java.util.UUID
import kotlin.math.hypot

/**
 * Places typed text on the page, keeps it for the document it was typed on, and
 * edits it where it sits.
 *
 * Text mode is armed by the reader's "Add text" action. While it is on, a tap on
 * an empty part of a page starts a box there, a tap on a box edits it in place,
 * a drag moves it and a drag on its corner resizes it. Outside text mode no
 * gesture is taken from the PDF view, so reading and paging are untouched.
 */
class TextBoxController(
    private val activity: Activity,
    private val binding: ActivityMainBinding,
    private val store: TextBoxStore,
    private val uri: () -> Uri?,
    private val canEditDocument: () -> Boolean,
) : BoxTouchTarget {

    private var boxes: MutableList<TextBox> = mutableListOf()
    private var loadedFor: String? = null
    private var textMode = false
    private var drag: DragState? = null
    private val editor = TextBoxEditor(activity)

    private val overlay get() = binding.textBoxOverlay
    private val pdfView get() = binding.pdfView
    private val touchSlopPx: Float get() = ViewConfiguration.get(activity).scaledTouchSlop.toFloat()
    private val handleRadiusPx: Float get() = HANDLE_RADIUS_DP * activity.resources.displayMetrics.density

    fun attach() {
        overlay.attach(pdfView, this)
        refresh()
    }

    /** The page's gestures reach the boxes through here, after the pen's turn. */
    fun onPageTouch(event: android.view.MotionEvent): Boolean = overlay.onPageTouch(event)

    /** Reloads the boxes when the reader has moved to another document. */
    fun refresh() {
        val current = uri()?.toString() ?: return
        if (current == loadedFor) {
            return
        }
        // Finish the box being edited before the document underneath changes,
        // so its words are saved to the document they were typed on.
        commitEditor()
        loadedFor = current
        boxes = store.load(uri()!!).toMutableList()
        select(null)
        overlay.setBoxes(boxes)
    }

    /** Arms or disarms text mode; the reader then taps the page to place text. */
    fun startAddTextBox() {
        if (!canEditDocument()) {
            return
        }
        refresh()
        textMode = !textMode
        if (!textMode) {
            commitEditor()
            select(null)
        }
        overlay.setTextMode(textMode)
        toast(if (textMode) R.string.text_mode_on else R.string.text_mode_off)
    }

    override fun onBoxDown(viewX: Float, viewY: Float): Boolean {
        if (editor.isOpen) {
            // The gesture is the page's; the tap that ends it is handled below.
            return false
        }
        val hit = hitTestBox(viewRects(), viewX, viewY, handleRadiusPx)
        if (!takesGesture(textMode, hit != null)) {
            return false
        }
        val found = hit ?: return false
        val box = boxById(found.id) ?: return false
        val rect = viewRectOf(box) ?: return false
        select(box.id)
        drag = DragState(
            origin = box,
            resizing = found.onResizeHandle,
            startX = viewX,
            startY = viewY,
            pointsPerPx = TextBoxGestures.pointsPerViewPx(BoxViewRect(box.id, rect.left, rect.top, rect.right, rect.bottom), box),
            pageWidth = pageWidth(box.page),
            pageHeight = pageHeight(box.page),
        )
        return true
    }

    override fun onBoxMove(viewX: Float, viewY: Float) {
        val state = drag ?: return
        val dx = viewX - state.startX
        val dy = viewY - state.startY
        if (!state.moved && hypot(dx, dy) > touchSlopPx) {
            state.moved = true
        }
        if (!state.moved) {
            return
        }
        val updated = if (state.resizing) {
            TextBoxGestures.resized(state.origin, dx, dy, state.pointsPerPx, state.pageWidth, state.pageHeight)
        } else {
            TextBoxGestures.dragged(state.origin, dx, dy, state.pointsPerPx, state.pageWidth, state.pageHeight)
        }
        replace(updated)
        overlay.setBoxes(boxes)
    }

    override fun onBoxUp(viewX: Float, viewY: Float) {
        val state = drag
        drag = null
        if (state == null) {
            return
        }
        if (state.moved) {
            persist()
        } else if (!state.resizing) {
            openEditor(state.origin.id)
        }
    }

    override fun onBoxCancel() {
        drag = null
    }

    /**
     * A tap the page has already recognised as a tap, so it can never be a
     * scroll: place a box here, or edit the one that was tapped. Outside text
     * mode the tap is the page's and this returns false.
     */
    override fun onPageTap(viewX: Float, viewY: Float): Boolean {
        if (!textMode) {
            return false
        }
        if (editor.isOpen) {
            editor.close(true)
            return true
        }
        val hit = hitTestBox(viewRects(), viewX, viewY, handleRadiusPx)
        if (hit != null) {
            select(hit.id)
            openEditor(hit.id)
            return true
        }
        placeAt(viewX, viewY)
        return true
    }

    private fun placeAt(viewX: Float, viewY: Float) {
        val page = pdfView.pageAtViewPoint(viewX, viewY)
        if (page < 0) {
            return
        }
        val point = pdfView.pdfPointAtViewPoint(page, viewX, viewY) ?: return
        val size = pdfView.getPageSize(page) ?: return
        val box = TextBox.at(
            id = UUID.randomUUID().toString(),
            page = page,
            pdfX = point.x,
            pdfY = point.y,
            pageWidth = size.width,
            pageHeight = size.height,
        )
        boxes.add(box)
        persist()
        select(box.id)
        openEditor(box.id)
    }

    private fun openEditor(id: String) {
        val box = boxById(id) ?: return
        val viewRect = viewRectOf(box) ?: return
        val container = overlay.parent as? ViewGroup ?: return
        val textSize = textSizePx(box.fontSize, viewRect.height(), box.height)
        overlay.setEditing(id)
        editor.open(
            container = container,
            left = (overlay.left + viewRect.left).toInt(),
            top = (overlay.top + viewRect.top).toInt(),
            width = viewRect.width().toInt(),
            height = viewRect.height().toInt(),
            text = box.text,
            textSizePx = textSize,
            color = box.color,
            onTextChanged = { text -> replace(box.copy(text = text)) },
            onCommit = { text -> commitText(id, text) },
        )
    }

    private fun commitText(id: String, text: String) {
        overlay.setEditing(null)
        val box = boxById(id) ?: return
        if (text.isBlank()) {
            boxes.removeAll { it.id == id }
            select(null)
            persist()
            return
        }
        val typed = box.withText(text)
        val grown = TextBoxGestures.grownForLines(typed, overlay.lineCount(typed), pageHeight(box.page))
        replace(grown)
        persist()
    }

    private fun commitEditor() {
        if (editor.isOpen) {
            editor.close(true)
        }
    }

    private fun boxById(id: String): TextBox? = boxes.firstOrNull { it.id == id }

    private fun replace(box: TextBox) {
        val index = boxes.indexOfFirst { it.id == box.id }
        if (index >= 0) {
            boxes[index] = box
        }
    }

    private fun select(id: String?) {
        overlay.setSelected(id)
    }

    private fun viewRectOf(box: TextBox): RectF? =
        pdfView.pdfRectToViewRect(box.page, RectF(box.left, box.top, box.right, box.bottom))

    private fun viewRects(): List<BoxViewRect> = boxes.mapNotNull { box ->
        if (box.isEmpty) {
            return@mapNotNull null
        }
        val rect = viewRectOf(box) ?: return@mapNotNull null
        BoxViewRect(box.id, rect.left, rect.top, rect.right, rect.bottom)
    }

    private fun pageWidth(page: Int): Float = pdfView.getPageSize(page)?.width ?: 0f

    private fun pageHeight(page: Int): Float = pdfView.getPageSize(page)?.height ?: 0f

    private fun persist() {
        val current = loadedFor?.let { Uri.parse(it) } ?: uri() ?: return
        store.save(current, boxes)
        overlay.setBoxes(boxes)
    }

    private fun toast(message: Int) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
    }

    private class DragState(
        val origin: TextBox,
        val resizing: Boolean,
        val startX: Float,
        val startY: Float,
        val pointsPerPx: Float,
        val pageWidth: Float,
        val pageHeight: Float,
        var moved: Boolean = false,
    )

    private companion object {
        const val HANDLE_RADIUS_DP = 18f
    }
}
