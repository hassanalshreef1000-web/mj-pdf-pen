// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: ink on the page.
//
// The defect this pins: "It doesn't draw it scrolls". With a tool armed the
// stroke surface has to claim the gesture for every pointer, because the phone
// has no pen and a finger is the only thing he can draw with. A rule that let a
// finger through to the page would look exactly like this: the toast says the pen
// is on, and the page scrolls under the finger.
package com.gitlab.mudlej.MjPdfReader.ui.reader.ink

import com.gitlab.mudlej.MjPdfReader.ui.reader.textbox.PointerKind
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InkGestureOwnershipTest {

    @Test
    fun withNoToolThePageKeepsEveryGesture() {
        assertFalse(inkTakesGesture(InkTool.NONE, PointerKind.FINGER))
        assertFalse(inkTakesGesture(InkTool.NONE, PointerKind.PEN))
    }

    @Test
    fun thePenDrawsWithAFingerAndWithAPen() {
        assertTrue(inkTakesGesture(InkTool.PEN, PointerKind.FINGER))
        assertTrue(inkTakesGesture(InkTool.PEN, PointerKind.PEN))
    }

    @Test
    fun theHighlighterDrawsWithAFingerAndWithAPen() {
        assertTrue(inkTakesGesture(InkTool.HIGHLIGHTER, PointerKind.FINGER))
        assertTrue(inkTakesGesture(InkTool.HIGHLIGHTER, PointerKind.PEN))
    }

    @Test
    fun theEraserRubsOutWithAFingerAndWithAPen() {
        assertTrue(inkTakesGesture(InkTool.ERASER, PointerKind.FINGER))
        assertTrue(inkTakesGesture(InkTool.ERASER, PointerKind.PEN))
    }
}
