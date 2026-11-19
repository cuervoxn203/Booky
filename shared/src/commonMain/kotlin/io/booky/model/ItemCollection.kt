package io.booky.model

import kotlinx.serialization.Serializable

@Serializable
data class ItemCollection(
    val id: String,
    val name: String,
    val itemIds: List<String>
)
