// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: where the pen is, on the page.
package com.gitlab.mudlej.MjPdfReader.ui.reader.textbox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PenRingTest {

    @Test
    fun aHoveringPenPutsTheRingWhereItIs() {
        val ring = PenRingTracker()
        assertNull(ring.position)

        assertTrue(ring.moved(PointerKind.PEN, 120f, 340f, at = 1_000L))

        assertEquals(120f, ring.position?.x)
        assertEquals(340f, ring.position?.y)
        assertTrue(ring.isShown)
    }

    @Test
    fun aFingerDoesNotDrawARing() {
        val ring = PenRingTracker()
        ring.moved(PointerKind.PEN, 120f, 340f, at = 1_000L)

        assertTrue(ring.moved(PointerKind.FINGER, 130f, 350f, at = 1_100L))
        assertNull(ring.position)
    }

    @Test
    fun theRingGoesAwayOnceThePenHasBeenStill() {
        val ring = PenRingTracker(idleMillis = 1_000L)
        ring.moved(PointerKind.PEN, 10f, 10f, at = 0L)

        assertFalse(ring.tick(at = 900L))
        assertTrue(ring.isShown)

        assertTrue(ring.tick(at = 1_000L))
        assertNull(ring.position)
    }

    @Test
    fun everyMovementKeepsTheRingAlive() {
        val ring = PenRingTracker(idleMillis = 1_000L)
        ring.moved(PointerKind.PEN, 10f, 10f, at = 0L)
        ring.moved(PointerKind.PEN, 20f, 20f, at = 900L)

        assertFalse(ring.tick(at = 1_200L))
        assertTrue(ring.isShown)
    }

    @Test
    fun aStillRingIsNotRepaintedAgainAndAgain() {
        val ring = PenRingTracker()
        ring.moved(PointerKind.PEN, 10f, 10f, at = 0L)
        assertFalse(ring.moved(PointerKind.PEN, 10f, 10f, at = 20L))
    }

    @Test
    fun hidingSaysWhetherThereWasAnythingToHide() {
        val ring = PenRingTracker()
        assertFalse(ring.hide())

        ring.moved(PointerKind.PEN, 10f, 10f, at = 0L)
        assertTrue(ring.hide())
        assertFalse(ring.hide())
    }

    @Test
    fun thePensToolTypesAreTheOnesThatDrawTheRing() {
        assertEquals(PointerKind.FINGER, pointerKind(PenRingTracker.TOOL_TYPE_FINGER))
        assertEquals(PointerKind.PEN, pointerKind(PenRingTracker.TOOL_TYPE_STYLUS))
        assertEquals(PointerKind.PEN, pointerKind(PenRingTracker.TOOL_TYPE_MOUSE))
        assertEquals(PointerKind.PEN, pointerKind(PenRingTracker.TOOL_TYPE_ERASER))
    }
}
