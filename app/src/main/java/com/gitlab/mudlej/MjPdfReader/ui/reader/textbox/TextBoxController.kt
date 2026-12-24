// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: typed text on the page.
package com.gitlab.mudlej.MjPdfReader.ui.reader.textbox

import android.app.Activity
import android.net.Uri
import com.gitlab.mudlej.MjPdfReader.R
import com.gitlab.mudlej.MjPdfReader.databinding.ActivityMainBinding
import com.gitlab.mudlej.MjPdfReader.ui.reader.annotation.NoteDialogRequest
import com.gitlab.mudlej.MjPdfReader.ui.reader.annotation.showNoteDialog
import java.util.UUID

/**
 * Places typed text on the page and keeps it for the document it was typed on.
 *
 * This first slice types in a dialog and draws the box on the page as soon as it
 * is saved, which is the whole point: the words are there without reopening
 * anything. Editing in place, moving a box and writing the text into the PDF
 * itself come next; the model, the store and the overlay already support them.
 */
class TextBoxController(
    private val activity: Activity,
    private val binding: ActivityMainBinding,
    private val store: TextBoxStore,
    private val uri: () -> Uri?,
    private val canEditDocument: () -> Boolean,
) {
    private var boxes: MutableList<TextBox> = mutableListOf()
    private var loadedFor: String? = null

    private val overlay get() = binding.textBoxOverlay
    private val pdfView get() = binding.pdfView

    fun attach() {
        overlay.attach(pdfView)
        refresh()
    }

    /** Reloads the boxes when the reader has moved to another document. */
    fun refresh() {
        val current = uri()?.toString() ?: return
        if (current == loadedFor) {
            return
        }
        loadedFor = current
        boxes = store.load(uri()!!).toMutableList()
        overlay.setBoxes(boxes)
    }

    fun startAddTextBox() {
        if (!canEditDocument()) {
            return
        }
        refresh()
        val page = pdfView.pageAtViewPoint(pdfView.width / 2f, pdfView.height / 2f)
        if (page < 0) {
            return
        }
        val point = pdfView.pdfPointAtViewPoint(page, pdfView.width / 2f, pdfView.height / 2f) ?: return
        val size = pdfView.getPageSize(page) ?: return
        showNoteDialog(
            activity,
            NoteDialogRequest(R.string.add_text_box, "", onSave = { text ->
                if (text.isNotBlank()) {
                    place(page, point.x, point.y, size.width, size.height, text)
                }
            }),
        )
    }

    private fun place(page: Int, pdfX: Float, pdfY: Float, pageWidth: Float, pageHeight: Float, text: String) {
        boxes.add(TextBox.at(UUID.randomUUID().toString(), page, pdfX, pdfY, pageWidth, pageHeight, text))
        persist()
    }

    private fun persist() {
        val current = uri() ?: return
        store.save(current, boxes)
        overlay.setBoxes(boxes)
    }
}
