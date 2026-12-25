// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: where the pen is, on the page.
//
// Samsung hides the system pointer for an external pen, and a pen tablet over
// OTG reports nothing the reader can see, so without a ring there is no way to
// tell where the tip is before it lands. The ring follows a hovering pen and a
// pressing one, and it fades out once the pen has stopped, so it never sits on
// the page as clutter.
//
// The look is the eraser ring from the same owner's Openote build (a faint disc,
// a pale halo and a thin dark edge, radius 12), which his hand already knows.
// Kept out of the view so the timing can be tested on the JVM.
package com.gitlab.mudlej.MjPdfReader.ui.reader.textbox

/** What kind of pointer is over the page, as far as the ring cares. */
enum class PointerKind { FINGER, PEN }

/**
 * MotionEvent's tool types, mirrored here as plain numbers so the rule can be
 * tested without Android: 1 finger, 2 stylus, 3 mouse, 4 eraser.
 */
fun pointerKind(toolType: Int): PointerKind =
    if (toolType == PenRingTracker.TOOL_TYPE_STYLUS ||
        toolType == PenRingTracker.TOOL_TYPE_ERASER ||
        toolType == PenRingTracker.TOOL_TYPE_MOUSE
    ) {
        PointerKind.PEN
    } else {
        PointerKind.FINGER
    }

/** Where the ring is, and whether it is on the page at all. */
data class PenRingPosition(val x: Float, val y: Float)

/**
 * The ring's position and its idle timeout. A pen reports movement many times a
 * second, so nothing here allocates per sample beyond the returned value.
 */
class PenRingTracker(private val idleMillis: Long = DEFAULT_IDLE_MILLIS) {

    private var x = 0f
    private var y = 0f
    private var shown = false
    private var lastMovedAt = 0L

    val isShown: Boolean get() = shown

    /** The ring right now, or null when there is nothing to draw. */
    val position: PenRingPosition?
        get() = if (shown) PenRingPosition(x, y) else null

    /** A pointer moved; true when the ring should be redrawn. */
    fun moved(kind: PointerKind, x: Float, y: Float, at: Long): Boolean {
        if (kind != PointerKind.PEN) {
            return hide()
        }
        val changed = !shown || this.x != x || this.y != y
        this.x = x
        this.y = y
        lastMovedAt = at
        shown = true
        return changed
    }

    /** The pen left the page, or the reader let go; true when the ring was up. */
    fun hide(): Boolean {
        val was = shown
        shown = false
        return was
    }

    /** True when the ring has been still for longer than [idleMillis]. */
    fun tick(at: Long): Boolean {
        if (!shown) {
            return false
        }
        if (at - lastMovedAt >= idleMillis) {
            shown = false
            return true
        }
        return false
    }

    companion object {
        const val DEFAULT_IDLE_MILLIS = 1400L
        const val TOOL_TYPE_FINGER = 1
        const val TOOL_TYPE_STYLUS = 2
        const val TOOL_TYPE_MOUSE = 3
        const val TOOL_TYPE_ERASER = 4
    }
}
