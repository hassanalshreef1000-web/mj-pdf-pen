// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: typed text on the page.
//
// The defect this pins: a page that does not scroll. The overlay had taken every
// gesture in text mode, so a drag that started anywhere on the page was swallowed
// before the PDF view saw it, and the one gesture a reader makes most, the drag
// that scrolls, stopped working.
//
// The rule: a gesture belongs to the typed text only when it starts on a box.
// Everything else is the page's, whatever mode is on.
package com.gitlab.mudlej.MjPdfReader.ui.reader.textbox

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextBoxGestureOwnershipTest {

    @Test
    fun aDragThatDoesNotStartOnABoxBelongsToThePage() {
        assertFalse(takesGesture(textMode = true, onBox = false))
    }

    @Test
    fun aDragThatStartsOnABoxMovesIt() {
        assertTrue(takesGesture(textMode = true, onBox = true))
    }

    @Test
    fun withTextModeOffEveryGestureIsThePages() {
        assertFalse(takesGesture(textMode = false, onBox = true))
        assertFalse(takesGesture(textMode = false, onBox = false))
    }
}
