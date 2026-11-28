package io.booky.parser.pdf

import androidx.compose.ui.graphics.ImageBitmap
import io.booky.model.ParsedPDF
import io.github.vinceglb.filekit.PlatformFile

interface PdfDocument {
    val pageCount: Int
    val aspectRatios: List<Float>
    suspend fun renderPage(index: Int, widthPx: Int): ImageBitmap?
    fun close()
}

interface PdfEngine {
    fun open(path: String): PdfDocument
    fun extractData(file: PlatformFile, id: String): ParsedPDF
}