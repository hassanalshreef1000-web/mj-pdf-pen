// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: typed text on the page.
//
// A text box is text the reader typed onto a page. Until it is written into the
// PDF it lives beside the document, in PDF space, so it survives zoom, pan,
// rotation and a reopen, and so any script renders with Android's own text
// layout instead of PDFium's single Latin font.
package com.gitlab.mudlej.MjPdfReader.ui.reader.textbox

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * One typed box on one page, in PDF space: origin bottom left, y up, points.
 *
 * [left]/[top] are the top left corner in the usual Android sense after
 * conversion at the drawing boundary; inside PDF space [top] is the larger y.
 */
data class TextBox(
    val id: String,
    val page: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val text: String,
    val fontSize: Float = DEFAULT_FONT_SIZE,
    val color: Int = DEFAULT_COLOR,
) {
    val width: Float get() = right - left
    val height: Float get() = top - bottom
    val isEmpty: Boolean get() = text.isBlank()

    fun withText(value: String): TextBox = copy(text = value)

    fun withBounds(left: Float, top: Float, right: Float, bottom: Float): TextBox =
        copy(left = left, top = top, right = right, bottom = bottom)

    companion object {
        const val DEFAULT_FONT_SIZE = 12f
        const val MIN_FONT_SIZE = 6f
        const val MAX_FONT_SIZE = 72f
        const val DEFAULT_COLOR = 0xFF000000.toInt()

        /** A new box whose top left corner is where the reader touched. */
        fun at(
            id: String,
            page: Int,
            pdfX: Float,
            pdfY: Float,
            pageWidth: Float,
            pageHeight: Float,
            text: String = "",
            fontSize: Float = DEFAULT_FONT_SIZE,
            color: Int = DEFAULT_COLOR,
        ): TextBox {
            val width = (pageWidth * WIDTH_FRACTION).coerceIn(MIN_WIDTH, pageWidth)
            val height = (fontSize * HEIGHT_LINES).coerceIn(MIN_HEIGHT, pageHeight)
            return TextBox(
                id = id,
                page = page,
                left = pdfX,
                top = pdfY,
                right = pdfX + width,
                bottom = pdfY - height,
                text = text,
                fontSize = fontSize.coerceIn(MIN_FONT_SIZE, MAX_FONT_SIZE),
                color = color,
            ).clampedTo(pageWidth, pageHeight)
        }

        /** Moves a box back inside the page without changing its size. */
        fun clamp(box: TextBox, pageWidth: Float, pageHeight: Float): TextBox {
            val width = box.width.coerceIn(0f, pageWidth)
            val height = box.height.coerceIn(0f, pageHeight)
            val left = box.left.coerceIn(0f, (pageWidth - width).coerceAtLeast(0f))
            val bottom = box.bottom.coerceIn(0f, (pageHeight - height).coerceAtLeast(0f))
            return box.withBounds(left, bottom + height, left + width, bottom)
        }

        /**
         * True when the text cannot be trusted to a PDF FreeText annotation:
         * PDFium draws those with one Latin font, so Arabic, Hebrew, CJK and
         * anything else outside Latin-1 plus Latin Extended-A stays on the app's
         * own layer where Android shapes it correctly.
         */
        fun needsAppLayer(text: String): Boolean = text.any { it.code > LATIN_EXTENDED_A_END }

        private const val WIDTH_FRACTION = 0.45f
        private const val MIN_WIDTH = 24f
        private const val MIN_HEIGHT = 16f
        private const val HEIGHT_LINES = 2.5f
        private const val LATIN_EXTENDED_A_END = 0x017F
    }
}

private fun TextBox.clampedTo(pageWidth: Float, pageHeight: Float): TextBox =
    TextBox.clamp(this, pageWidth, pageHeight)

/** The boxes of one document, as they are stored beside it. */
object TextBoxJson {
    private val gson = Gson()
    private val listType = object : TypeToken<List<TextBox>>() {}.type

    fun encode(boxes: List<TextBox>): String = gson.toJson(boxes)

    fun decode(raw: String?): List<TextBox> {
        if (raw.isNullOrBlank()) {
            return emptyList()
        }
        return runCatching { gson.fromJson<List<TextBox>>(raw, listType) }
            .getOrDefault(emptyList())
            .filterNotNull()
    }
}
