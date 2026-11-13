package io.booky.reader

import io.booky.model.ReaderParagraph
import io.booky.model.ReadingPosition

class ProgressCalculator(content: List<ReaderParagraph>) {
    private val lengths = content.map { it.text.length }
    private val cumulative = lengths.runningFold(0L) { sum, n -> sum + n }
    private val indexById = content.withIndex().associate { it.value.id to it.index }
    private val total = cumulative.last()

    fun percentageOf(pos: ReadingPosition): Float {
        val i = indexById[pos.paragraphId] ?: return 0f
        if (total == 0L) return 0f
        return (cumulative[i] + pos.fraction * lengths[i]) / total
    }
}