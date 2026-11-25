package io.booky

import io.booky.parser.pdf.DesktopPdfEngine
import io.booky.parser.pdf.PdfEngine

actual val isDesktop: Boolean = true
actual val pdfEngine: PdfEngine
    get() = DesktopPdfEngine()