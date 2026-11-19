package io.booky.model

import kotlinx.serialization.Serializable

@Serializable
data class ItemCollection(
    val name: String,
    val items: List<LibraryItem>,
)
