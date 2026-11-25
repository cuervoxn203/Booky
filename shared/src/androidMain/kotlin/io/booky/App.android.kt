package io.booky

import android.content.Context
import io.booky.parser.pdf.AndroidPdf
import io.booky.parser.pdf.PdfEngine


private lateinit var appContext: Context

fun initAppContext(context: Context) {
    appContext = context.applicationContext
}


actual val isDesktop: Boolean = false
actual val pdfEngine: PdfEngine
    get() = AndroidPdf(appContext)