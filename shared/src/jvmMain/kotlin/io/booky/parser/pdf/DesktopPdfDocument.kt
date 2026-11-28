package io.booky.parser.pdf

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.rendering.PDFRenderer

class DesktopPdfDocument(private val doc: PDDocument) : PdfDocument {

    override val pageCount = doc.numberOfPages

    // Width / height of every page, read once at load time (no rendering needed)
    override val aspectRatios: List<Float> = List(doc.numberOfPages) { i ->
        runCatching {
            val page = doc.getPage(i)
            val box = page.cropBox
            val turned = page.rotation % 180 != 0 // sideways pages swap width and height
            val ratio = if (turned) box.height / box.width else box.width / box.height
            ratio.takeIf { it.isFinite() && it > 0f }
        }.getOrNull() ?: 0.7f // fallback for broken pages
    }

    private val renderer = PDFRenderer(doc)
    private val mutex = Mutex() // PDFRenderer can't be used by two threads at once

    override suspend fun renderPage(index: Int, widthPx: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                val page = doc.getPage(index)
                val box = page.cropBox
                val pageWidth = if (page.rotation % 180 != 0) box.height else box.width // in points
                val scale = widthPx.coerceIn(1, 3000) / pageWidth // the 3000 cap protects memory
                renderer.renderImage(index, scale).toComposeImageBitmap()
            }.getOrNull()
        }
    }

    override fun close() = doc.close()
}