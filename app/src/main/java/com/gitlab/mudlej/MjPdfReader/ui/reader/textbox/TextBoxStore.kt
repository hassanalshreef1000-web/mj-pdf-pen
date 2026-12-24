// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: typed text on the page.
package com.gitlab.mudlej.MjPdfReader.ui.reader.textbox

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import java.security.MessageDigest

/**
 * The typed boxes of each document, kept beside the document rather than inside
 * it: one small file per source, named after a digest of its URI so a rename or
 * a move inside a document provider does not orphan it.
 */
class TextBoxStore(private val context: Context) {

    fun load(uri: Uri): List<TextBox> = runCatching {
        val file = fileFor(uri)
        if (!file.isFile) emptyList() else TextBoxJson.decode(file.readText(Charsets.UTF_8))
    }.getOrElse { error ->
        Log.e(TAG, "load: could not read typed text", error)
        emptyList()
    }

    fun save(uri: Uri, boxes: List<TextBox>) = runCatching {
        val file = fileFor(uri)
        if (boxes.isEmpty()) {
            file.delete()
        } else {
            file.parentFile?.mkdirs()
            file.writeText(TextBoxJson.encode(boxes), Charsets.UTF_8)
        }
    }.onFailure { error ->
        Log.e(TAG, "save: could not write typed text", error)
    }.isSuccess

    fun deleteAll() {
        directory().listFiles()?.forEach { it.delete() }
    }

    private fun fileFor(uri: Uri): File = File(directory(), digest(uri.toString()) + ".json")

    private fun directory(): File = File(context.filesDir, DIRECTORY).apply { mkdirs() }

    private fun digest(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.take(32)
    }

    private companion object {
        const val TAG = "TextBoxStore"
        const val DIRECTORY = "typed-text"
    }
}
