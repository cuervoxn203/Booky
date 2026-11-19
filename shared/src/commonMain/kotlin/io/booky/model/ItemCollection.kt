package io.booky.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class ItemCollection(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val itemIds: List<String>
)
