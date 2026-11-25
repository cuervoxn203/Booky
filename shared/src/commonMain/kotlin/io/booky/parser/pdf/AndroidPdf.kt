package io.booky.parser.pdf

import androidx.compose.ui.graphics.ImageBitmap
import io.booky.model.ParsedPDF
import io.github.vinceglb.filekit.PlatformFile
import java.io.File

class AndroidPdf : PdfEngine {
    override fun open(path: String): PdfDocument = object : PdfDocument {
        override val pageCount = 0
        override val aspectRatios = emptyList<Float>()
        override suspend fun renderPage(index: Int): ImageBitmap? = null
        override fun close() {}
    }
    override fun extractData(file: PlatformFile, id: String): ParsedPDF =
        ParsedPDF(title = null, pageCount = 0, author = null, creator = null, coverPath = null)
}