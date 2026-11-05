package io.booky.model

import kotlinx.serialization.Serializable

@Serializable
data class ReadingPosition(
    val paragraphId: String,
    val fraction: Float = 0f //0 to 1 inside a paragraph
)
