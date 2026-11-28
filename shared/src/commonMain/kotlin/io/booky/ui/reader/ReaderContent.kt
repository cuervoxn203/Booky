package io.booky.ui.reader

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import io.booky.model.ReaderParagraph
import io.booky.model.ReadingPosition
import io.booky.parser.pdf.PdfDocument
import io.booky.reader.ProgressCalculator

sealed interface ReaderContent {
    fun percentageOf(pos: ReadingPosition): Float

    class Text(val paragraphs: List<ReaderParagraph>) : ReaderContent {
        private val calculator = ProgressCalculator(paragraphs)
        override fun percentageOf(pos: ReadingPosition) = calculator.percentageOf(pos)
    }

    class Pdf(val doc: PdfDocument) : ReaderContent {
        val aspectRatios get() = doc.aspectRatios
        var zoom by mutableFloatStateOf(1f)
            private set
        fun zoomBy(factor: Float) { zoom = (zoom * factor).coerceIn(1f, 3f) }
        fun zoomIn() { zoom = (zoom + 0.5f).coerceAtMost(3f) }
        fun zoomOut() { zoom = (zoom - 0.5f).coerceAtLeast(1f) }

        override fun percentageOf(pos: ReadingPosition) =
            ((pos.anchor.toIntOrNull() ?: 0) + pos.fraction) / doc.pageCount.coerceAtLeast(1)

        suspend fun renderPage(index: Int, widthPx: Int) = doc.renderPage(index, widthPx)
    }
}