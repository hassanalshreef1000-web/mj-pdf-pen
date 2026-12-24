// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: typed text on the page.
package com.gitlab.mudlej.MjPdfReader.ui.reader.textbox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextBoxLayoutTest {

    private val measure: (String) -> Float = { it.length * 10f }

    @Test
    fun aShortLineIsOneLineAtTheTopOfTheBox() {
        val lines = layoutTextBox("murmur", widthPx = 200f, heightPx = 100f, textSizePx = 20f, measure = measure)
        assertEquals(1, lines.size)
        assertEquals("murmur", lines[0].text)
        assertEquals(20f, lines[0].baseline, 0.01f)
    }

    @Test
    fun aLongLineWrapsAtAWordAndKeepsGoing() {
        val lines = layoutTextBox(
            "aortic stenosis systolic murmur radiating to the carotids",
            widthPx = 200f, heightPx = 500f, textSizePx = 20f, measure = measure,
        )
        assertTrue(lines.size > 3)
        assertTrue(lines.all { measure(it.text) <= 200f })
        assertTrue(lines[1].baseline > lines[0].baseline)
    }

    @Test
    fun textStopsAtTheBottomOfTheBoxRatherThanOverflowingIt() {
        val lines = layoutTextBox(
            "one two three four five six seven eight nine ten eleven twelve",
            widthPx = 200f, heightPx = 50f, textSizePx = 20f, measure = measure,
        )
        assertTrue(lines.isNotEmpty())
        assertTrue(lines.all { it.baseline <= 50f })
    }

    @Test
    fun anEmptyBoxDrawsNothing() {
        assertEquals(0, layoutTextBox("", 200f, 100f, 20f, measure = measure).size)
        assertEquals(0, layoutTextBox("   ", 200f, 100f, 20f, measure = measure).size)
    }

    @Test
    fun blankLinesKeepTheirVerticalSpace() {
        val lines = layoutTextBox("a\n\nb", widthPx = 200f, heightPx = 200f, textSizePx = 20f, measure = measure)
        assertEquals(3, lines.size)
        assertEquals("", lines[1].text)
    }

    @Test
    fun textSizeFollowsTheZoomOfThePage() {
        assertEquals(24f, textSizePx(12f, viewHeightPx = 48f, boxHeightPt = 24f), 0.01f)
        assertEquals(0f, textSizePx(12f, 0f, 0f), 0.01f)
    }
}
