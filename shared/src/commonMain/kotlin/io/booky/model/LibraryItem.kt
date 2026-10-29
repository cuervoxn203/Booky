package io.booky.model

import kotlinx.serialization.Serializable

@Serializable
sealed interface LibraryItem {
    val id: String
    val filePath: String
    val title: String?
    val format: String
    // Pending to add more attributes. I don't know if other formats will save the index the same.

}