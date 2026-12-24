// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: typed text on the page.
package com.gitlab.mudlej.MjPdfReader.ui.reader.textbox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextBoxTest {

    @Test
    fun aNewBoxStartsWhereTheReaderTouchedAndStaysInsideThePage() {
        val box = TextBox.at("a", page = 0, pdfX = 100f, pdfY = 700f, pageWidth = 612f, pageHeight = 792f)
        assertEquals(100f, box.left, 0.01f)
        assertEquals(700f, box.top, 0.01f)
        assertTrue(box.width > 0f)
        assertTrue(box.height > 0f)
        assertTrue(box.right <= 612f)
        assertTrue(box.bottom >= 0f)
    }

    @Test
    fun aBoxTouchedInTheCornerIsPulledBackInside() {
        val box = TextBox.at("a", page = 0, pdfX = 610f, pdfY = 20f, pageWidth = 612f, pageHeight = 792f)
        assertTrue(box.right <= 612f)
        assertTrue(box.bottom >= 0f)
    }

    @Test
    fun clampingKeepsTheSizeAndMovesOnlyThePosition() {
        val box = TextBox("a", 0, left = -40f, top = 200f, right = 60f, bottom = 160f, text = "")
        val clamped = TextBox.clamp(box, pageWidth = 612f, pageHeight = 792f)
        assertEquals(box.width, clamped.width, 0.01f)
        assertEquals(box.height, clamped.height, 0.01f)
        assertEquals(0f, clamped.left, 0.01f)
    }

    @Test
    fun latinTextMayGoIntoThePdfButArabicStaysOnTheAppLayer() {
        assertFalse(TextBox.needsAppLayer("Aortic stenosis: systolic murmur"))
        assertFalse(TextBox.needsAppLayer("Café, naïve, Łódź"))
        assertTrue(TextBox.needsAppLayer("تضيق الأبهر"))
        assertTrue(TextBox.needsAppLayer("環境保護"))
    }

    @Test
    fun boxesSurviveAStoreRoundTrip() {
        val boxes = listOf(
            TextBox("a", 0, 10f, 700f, 210f, 680f, "first"),
            TextBox("b", 3, 20f, 500f, 220f, 470f, "ثاني", fontSize = 18f),
        )
        val decoded = TextBoxJson.decode(TextBoxJson.encode(boxes))
        assertEquals(boxes, decoded)
    }

    @Test
    fun anEmptyOrBrokenStoreReadsAsNoBoxes() {
        assertEquals(emptyList<TextBox>(), TextBoxJson.decode(null))
        assertEquals(emptyList<TextBox>(), TextBoxJson.decode(""))
        assertEquals(emptyList<TextBox>(), TextBoxJson.decode("not json"))
    }
}
