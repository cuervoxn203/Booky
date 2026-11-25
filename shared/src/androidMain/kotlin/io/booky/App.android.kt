package io.booky

import io.booky.parser.pdf.AndroidPdf
import io.booky.parser.pdf.PdfEngine

actual val isDesktop: Boolean = false
actual val pdfEngine: PdfEngine
    get() = AndroidPdf()