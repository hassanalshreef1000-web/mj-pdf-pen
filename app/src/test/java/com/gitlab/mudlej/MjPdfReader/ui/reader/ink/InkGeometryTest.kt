// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: ink on the page.
package com.gitlab.mudlej.MjPdfReader.ui.reader.ink

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InkGeometryTest {

    @Test
    fun aLineIsTheSameSizeOnThePageWhateverTheZoom() {
        // 3 px under the tip at 300% is a third of that in PDF points, so the ink
        // looks the same on screen at any zoom.
        assertEquals(1f, InkGeometry.widthInPoints(3f, 3f), 0.001f)
        assertEquals(3f, InkGeometry.widthInPoints(3f, 1f), 0.001f)
        assertEquals(6f, InkGeometry.widthInPoints(3f, 0.5f), 0.001f)
        assertEquals(3f, InkGeometry.widthInPoints(3f, 0f), 0.001f)
    }

    @Test
    fun aStrokeBecomesAnArrayOfPairsInOrder() {
        val values = InkGeometry.toFloatArray(listOf(InkPoint(1f, 2f), InkPoint(3f, 4f)))
        assertEquals(4, values.size)
        assertEquals(1f, values[0], 0f)
        assertEquals(2f, values[1], 0f)
        assertEquals(3f, values[2], 0f)
        assertEquals(4f, values[3], 0f)
    }

    @Test
    fun aPointIsKeptOnItsPage() {
        assertEquals(InkPoint(0f, 0f), InkGeometry.clamp(InkPoint(-5f, -5f), 600f, 800f))
        assertEquals(InkPoint(600f, 800f), InkGeometry.clamp(InkPoint(900f, 900f), 600f, 800f))
        assertEquals(InkPoint(10f, 20f), InkGeometry.clamp(InkPoint(10f, 20f), 600f, 800f))
    }

    @Test
    fun samplesTooCloseTogetherAreNotWorthKeeping() {
        val last = InkPoint(10f, 10f)
        assertFalse(InkGeometry.worthAdding(last, InkPoint(10.5f, 10f), 1.5f))
        assertTrue(InkGeometry.worthAdding(last, InkPoint(12f, 10f), 1.5f))
    }

    @Test
    fun simplifyingKeepsBothEndsAndTheShape() {
        val points = listOf(
            InkPoint(0f, 0f),
            InkPoint(0.1f, 0f),
            InkPoint(0.2f, 0f),
            InkPoint(10f, 0f),
            InkPoint(10.1f, 0f),
        )
        val kept = InkGeometry.simplify(points, 1f)
        assertEquals(InkPoint(0f, 0f), kept.first())
        assertEquals(InkPoint(10.1f, 0f), kept.last())
        assertEquals(3, kept.size)
    }

    @Test
    fun aHighlighterStrokeBecomesRectsAsWideAsTheNib() {
        val rects = InkGeometry.highlightRects(listOf(InkPoint(0f, 100f), InkPoint(50f, 100f)), 10f)
        assertEquals(1, rects.size)
        assertEquals(-5f, rects[0].left, 0.001f)
        assertEquals(55f, rects[0].right, 0.001f)
        assertEquals(105f, rects[0].top, 0.001f)
        assertEquals(95f, rects[0].bottom, 0.001f)
    }

    @Test
    fun aHighlighterStrokeOfOnePointIsASingleMark() {
        val rects = InkGeometry.highlightRects(listOf(InkPoint(10f, 10f)), 4f)
        assertEquals(1, rects.size)
        assertEquals(8f, rects[0].left, 0.001f)
        assertEquals(12f, rects[0].right, 0.001f)
        assertEquals(12f, rects[0].top, 0.001f)
        assertEquals(8f, rects[0].bottom, 0.001f)
    }

    @Test
    fun aHighlighterWithNoPointsHasNoRects() {
        assertTrue(InkGeometry.highlightRects(emptyList(), 10f).isEmpty())
    }

    @Test
    fun aStrokeOfTwoPointsIsLeftAlone() {
        val points = listOf(InkPoint(0f, 0f), InkPoint(0.1f, 0f))
        assertEquals(points, InkGeometry.simplify(points, 1f))
    }
}
