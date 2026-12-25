// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: what sits between the pen and the page.
package com.gitlab.mudlej.MjPdfReader.ui.reader.pointer

import android.view.MotionEvent

/**
 * Something drawn over the page that may want a gesture before the page gets it.
 *
 * Handlers are asked in order and each returns true only when the gesture is
 * its own. Anything they decline carries on to the next handler and finally to
 * the PDF view's own drag and pinch, which is what keeps the page scrolling.
 */
interface PageGestureHandler {
    fun onPageTouch(event: MotionEvent): Boolean
}
