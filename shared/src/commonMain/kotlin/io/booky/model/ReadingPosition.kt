package io.booky.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ReadingPosition(
    @SerialName("paragraphId") val anchor: String, // old JSON key stays
    val fraction: Float = 0f,
) {
    val page: Int get() = anchor.toIntOrNull() ?: 0 // for PDFs; replaces the toIntOrNull repeats
}
