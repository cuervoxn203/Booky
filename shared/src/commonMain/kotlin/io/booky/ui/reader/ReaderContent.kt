package io.booky.ui.reader

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import io.booky.model.ReaderParagraph
import io.booky.model.ReadingPosition
import io.booky.reader.ProgressCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.rendering.PDFRenderer

sealed interface ReaderContent {
    fun percentageOf(pos: ReadingPosition): Float

    class Text(val paragraphs: List<ReaderParagraph>) : ReaderContent {
        private val calculator = ProgressCalculator(paragraphs)
        override fun percentageOf(pos: ReadingPosition) = calculator.percentageOf(pos)
    }

    class Pdf(val doc: PDDocument) : ReaderContent {
        // Width / height of every page, read once at load time (no rendering needed)
        val aspectRatios: List<Float> = List(doc.numberOfPages) { i ->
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

        // For PDFs, paragraphId holds the page index
        override fun percentageOf(pos: ReadingPosition) =
            ((pos.anchor.toIntOrNull() ?: 0) + pos.fraction) / doc.numberOfPages

        suspend fun renderPage(index: Int): ImageBitmap? = withContext(Dispatchers.IO) {
            mutex.withLock {
                runCatching {
                    renderer.renderImageWithDPI(index, 130f).toComposeImageBitmap()
                }.getOrNull()
            }
        }
    }
}