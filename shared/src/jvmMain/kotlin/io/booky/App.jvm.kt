package io.booky

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import io.booky.parser.pdf.DesktopPdfEngine
import io.booky.parser.pdf.PdfEngine
import java.awt.datatransfer.StringSelection

actual val isDesktop: Boolean = true
actual val pdfEngine: PdfEngine
    get() = DesktopPdfEngine()
@OptIn(ExperimentalComposeUiApi::class)
actual fun plainTextClipEntry(text: String) =
    ClipEntry(StringSelection(text))