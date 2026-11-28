package io.booky

import android.content.ClipData
import android.content.Context
import androidx.compose.ui.platform.ClipEntry
import io.booky.parser.pdf.AndroidPdf
import io.booky.parser.pdf.PdfEngine


private lateinit var appContext: Context

fun initAppContext(context: Context) {
    appContext = context.applicationContext
}


actual val isDesktop: Boolean = false
actual val pdfEngine: PdfEngine
    get() = AndroidPdf(appContext)
actual fun plainTextClipEntry(text: String) =
    ClipEntry(ClipData.newPlainText("pair code", text))