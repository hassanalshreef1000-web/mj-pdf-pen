// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: typed text on the page.
//
// The drawing arithmetic of a typed box, kept out of the View so it can be
// tested without an Android device: how big the text is, and where each line
// sits inside the box once the page is zoomed.
package com.gitlab.mudlej.MjPdfReader.ui.reader.textbox

/** Where one line of a box's text is drawn, in the box's own view space. */
data class TextLine(val text: String, val baseline: Float)

/**
 * Breaks [text] into lines that fit [widthPx] and places them from the top of
 * the box down, never past [heightPx]. [textSizePx] is the size the text is
 * drawn at on screen; [lineSpacing] is a multiple of it.
 *
 * Pure on purpose: the reader's own tests run on the JVM, and so do these.
 */
fun layoutTextBox(
    text: String,
    widthPx: Float,
    heightPx: Float,
    textSizePx: Float,
    lineSpacing: Float = 1.2f,
    measure: (String) -> Float,
): List<TextLine> {
    if (text.isBlank() || widthPx <= 0f || heightPx <= 0f || textSizePx <= 0f) {
        return emptyList()
    }
    val lines = mutableListOf<TextLine>()
    val step = textSizePx * lineSpacing
    var baseline = textSizePx
    for (paragraph in text.split('\n')) {
        var rest = paragraph
        if (rest.isEmpty()) {
            if (baseline <= heightPx) {
                lines += TextLine("", baseline)
                baseline += step
            }
            continue
        }
        while (rest.isNotEmpty()) {
            val fit = longestFittingPrefix(rest, widthPx, measure)
            if (baseline > heightPx) {
                return lines
            }
            lines += TextLine(fit, baseline)
            baseline += step
            rest = rest.substring(fit.length).trimStart()
        }
    }
    return lines
}

/**
 * The screen size of the text in a box: the box's font size, scaled by how much
 * the page is zoomed. [viewHeightPx] is the box's height on screen and
 * [boxHeightPt] the same height in PDF points, so their ratio is the zoom.
 */
fun textSizePx(fontSizePt: Float, viewHeightPx: Float, boxHeightPt: Float): Float {
    if (boxHeightPt <= 0f) {
        return 0f
    }
    return (fontSizePt * (viewHeightPx / boxHeightPt)).coerceAtLeast(1f)
}

private fun longestFittingPrefix(text: String, widthPx: Float, measure: (String) -> Float): String {
    if (measure(text) <= widthPx) {
        return text
    }
    var low = 1
    var high = text.length
    var best = 1
    while (low <= high) {
        val middle = (low + high) / 2
        if (measure(text.substring(0, middle)) <= widthPx) {
            best = middle
            low = middle + 1
        } else {
            high = middle - 1
        }
    }
    val cut = text.substring(0, best)
    val space = cut.lastIndexOf(' ')
    return if (space > 0) cut.substring(0, space) else cut
}
