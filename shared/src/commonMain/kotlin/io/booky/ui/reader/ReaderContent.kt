package io.booky.ui.reader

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

        override fun percentageOf(pos: ReadingPosition) =
            ((pos.anchor.toIntOrNull() ?: 0) + pos.fraction) / doc.pageCount.coerceAtLeast(1)

        suspend fun renderPage(index: Int) = doc.renderPage(index)
    }
}