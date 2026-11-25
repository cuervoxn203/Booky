package io.booky.parser.pdf

import androidx.compose.ui.graphics.ImageBitmap
import io.booky.model.ParsedPDF
import java.io.File

interface PdfDocument {
    val pageCount: Int
    val aspectRatios: List<Float>
    suspend fun renderPage(index: Int): ImageBitmap?
    fun close()
}

interface PdfEngine {
    fun open(path: String): PdfDocument
    fun extractData(file: File, id: String): ParsedPDF
}