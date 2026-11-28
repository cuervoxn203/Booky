package io.booky.net

import io.booky.model.ReadingPosition
import kotlinx.serialization.Serializable

@Serializable
data class BookProgress(
    val id: String,
    val percentage: Float,
    val position: ReadingPosition?
)
