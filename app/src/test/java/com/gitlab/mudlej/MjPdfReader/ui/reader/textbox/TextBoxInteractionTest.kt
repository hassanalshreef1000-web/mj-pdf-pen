// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: typed text on the page.
package com.gitlab.mudlej.MjPdfReader.ui.reader.textbox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextBoxInteractionTest {

    private val page = 600f to 800f

    private fun box(
        id: String = "a",
        left: Float = 100f,
        top: Float = 700f,
        right: Float = 300f,
        bottom: Float = 600f,
        text: String = "murmur",
    ) = TextBox(id = id, page = 0, left = left, top = top, right = right, bottom = bottom, text = text)

    @Test
    fun aTouchInsideABoxFindsIt() {
        val rects = listOf(BoxViewRect("a", 10f, 10f, 110f, 60f))
        val hit = hitTestBox(rects, 50f, 30f, handleRadiusPx = 18f)
        assertEquals("a", hit?.id)
        assertEquals(false, hit?.onResizeHandle)
    }

    @Test
    fun aTouchOutsideEveryBoxFindsNothing() {
        val rects = listOf(BoxViewRect("a", 10f, 10f, 110f, 60f))
        assertNull(hitTestBox(rects, 200f, 30f, handleRadiusPx = 18f))
        assertNull(hitTestBox(emptyList(), 50f, 30f, handleRadiusPx = 18f))
    }

    @Test
    fun theCornerHandleWinsOverTheBoxUnderIt() {
        val rects = listOf(BoxViewRect("a", 10f, 10f, 110f, 60f))
        val hit = hitTestBox(rects, 106f, 56f, handleRadiusPx = 18f)
        assertEquals("a", hit?.id)
        assertEquals(true, hit?.onResizeHandle)
    }

    @Test
    fun theBoxOnTopIsTheOneTouched() {
        val rects = listOf(
            BoxViewRect("under", 0f, 0f, 200f, 200f),
            BoxViewRect("over", 50f, 50f, 150f, 150f),
        )
        assertEquals("over", hitTestBox(rects, 100f, 100f, handleRadiusPx = 18f)?.id)
        assertEquals("under", hitTestBox(rects, 20f, 20f, handleRadiusPx = 18f)?.id)
    }

    @Test
    fun draggingRightAndDownOnScreenMovesTheBoxRightAndDownThePage() {
        val original = box()
        val rect = BoxViewRect("a", 0f, 0f, 400f, 200f) // half the box's size, so 0.5 points per pixel
        val pointsPerPx = TextBoxGestures.pointsPerViewPx(rect, original)
        assertEquals(0.5f, pointsPerPx, 0.0001f)

        val moved = TextBoxGestures.dragged(original, 40f, 40f, pointsPerPx, page.first, page.second)

        assertEquals(120f, moved.left, 0.01f)
        assertEquals(320f, moved.right, 0.01f)
        assertEquals(680f, moved.top, 0.01f) // down the screen is down the page, so a smaller y
        assertEquals(580f, moved.bottom, 0.01f)
        assertEquals(original.width, moved.width, 0.01f)
        assertEquals(original.height, moved.height, 0.01f)
    }

    @Test
    fun aBoxCannotBeDraggedOffThePage() {
        val original = box()
        val far = TextBoxGestures.dragged(original, 100000f, -100000f, 1f, page.first, page.second)
        assertEquals(page.first - original.width, far.left, 0.01f)
        assertEquals(page.second, far.top, 0.01f)
        assertEquals(original.width, far.width, 0.01f)

        val back = TextBoxGestures.dragged(original, -100000f, 100000f, 1f, page.first, page.second)
        assertEquals(0f, back.left, 0.01f)
        assertEquals(0f, back.bottom, 0.01f)
    }

    @Test
    fun theCornerFollowsTheDragButTheBoxKeepsItsMinimumSize() {
        val original = box()
        val bigger = TextBoxGestures.resized(original, 100f, 100f, 1f, page.first, page.second)
        assertEquals(original.left, bigger.left, 0.01f)
        assertEquals(original.top, bigger.top, 0.01f)
        assertEquals(400f, bigger.right, 0.01f)
        assertEquals(500f, bigger.bottom, 0.01f)

        // Left and down on the screen: the corner shrinks the box to its minimum.
        val tiny = TextBoxGestures.resized(original, -100000f, 100000f, 1f, page.first, page.second)
        assertEquals(original.left + TextBoxGestures.MIN_WIDTH_PT, tiny.right, 0.01f)
        assertEquals(0f, tiny.bottom, 0.01f)
    }

    @Test
    fun aResizeStopsAtThePageEdge() {
        val original = box()
        val wide = TextBoxGestures.resized(original, 100000f, 0f, 1f, page.first, page.second)
        assertEquals(page.first, wide.right, 0.01f)
        assertEquals(original.bottom, wide.bottom, 0.01f)
    }

    @Test
    fun aBoxGrowsDownwardsOnlyWhenTheTextNeedsTheRoom() {
        val original = box()
        val fits = TextBoxGestures.grownForLines(original, 3, page.second)
        assertEquals(original, fits)

        val grows = TextBoxGestures.grownForLines(original, 20, page.second)
        assertEquals(original.top, grows.top, 0.01f)
        assertEquals(original.right, grows.right, 0.01f)
        assertTrue(grows.bottom < original.bottom)
        assertEquals(original.top - 20 * original.fontSize * 1.2f, grows.bottom, 0.01f)
    }

    @Test
    fun aGrowingBoxStopsAtTheBottomOfThePage() {
        val nearBottom = box(top = 50f, bottom = 30f)
        val grows = TextBoxGestures.grownForLines(nearBottom, 40, page.second)
        assertEquals(0f, grows.bottom, 0.01f)
    }
}
