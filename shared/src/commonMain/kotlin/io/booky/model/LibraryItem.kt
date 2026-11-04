package io.booky.model

import kotlinx.serialization.Serializable

@Serializable
sealed interface LibraryItem {
    val id: String
    val filePath: String
    val title: String?
    val format: String
    val coverPath: String?
    fun savedProgress(): String

}