// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: typed text on the page.
package com.gitlab.mudlej.MjPdfReader.ui.reader.textbox

import android.app.Activity
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.coordinatorlayout.widget.CoordinatorLayout

/**
 * The in-place editor: a text field placed exactly where the box is drawn, so
 * the words appear where the reader is looking instead of in a dialog.
 *
 * It commits on Done, on losing focus and when the reader taps somewhere else,
 * which is also the only way out of it, so there is no state to get stuck in.
 */
class TextBoxEditor(private val activity: Activity) {

    private var field: EditText? = null
    private var container: ViewGroup? = null
    private var onCommit: ((String) -> Unit)? = null
    private var closing = false

    val isOpen: Boolean get() = field != null

    fun open(
        container: ViewGroup,
        left: Int,
        top: Int,
        width: Int,
        height: Int,
        text: String,
        textSizePx: Float,
        color: Int,
        onTextChanged: (String) -> Unit,
        onCommit: (String) -> Unit,
    ) {
        close(false)
        val density = activity.resources.displayMetrics.density
        val view = EditText(activity)
        view.setText(text)
        view.setSelection(view.text.length)
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSizePx.coerceAtLeast(1f))
        view.setTextColor(color)
        view.setPadding((PADDING_DP * density).toInt(), 0, (PADDING_DP * density).toInt(), 0)
        view.gravity = Gravity.TOP or Gravity.START
        view.inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_FLAG_MULTI_LINE or
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        view.imeOptions = EditorInfo.IME_ACTION_DONE
        view.background = GradientDrawable().apply {
            setColor(BACKGROUND_COLOR)
            setStroke((1f * density).toInt().coerceAtLeast(1), BORDER_COLOR)
        }
        view.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                onTextChanged(s?.toString().orEmpty())
            }
        })
        view.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                close(true)
                true
            } else {
                false
            }
        }
        view.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                close(true)
            }
        }
        val params = CoordinatorLayout.LayoutParams(width.coerceAtLeast(1), height.coerceAtLeast(1))
        params.setMargins(left, top, 0, 0)
        container.addView(view, params)
        field = view
        this.container = container
        this.onCommit = onCommit
        view.requestFocus()
        keyboard()?.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
    }

    /** Removes the field, telling the box what was typed when [commit] is true. */
    fun close(commit: Boolean) {
        val view = field ?: return
        if (closing) {
            return
        }
        closing = true
        val text = view.text?.toString().orEmpty()
        val callback = onCommit
        field = null
        onCommit = null
        keyboard()?.hideSoftInputFromWindow(view.windowToken, 0)
        container?.removeView(view)
        container = null
        closing = false
        if (commit) {
            callback?.invoke(text)
        }
    }

    private fun keyboard(): InputMethodManager? =
        activity.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager

    private companion object {
        const val PADDING_DP = 3f
        const val BACKGROUND_COLOR = 0xFFFFFFFF.toInt()
        const val BORDER_COLOR = 0x99000000.toInt()
    }
}
