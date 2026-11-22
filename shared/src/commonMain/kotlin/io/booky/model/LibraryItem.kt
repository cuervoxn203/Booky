package io.booky.model

import kotlinx.serialization.Serializable

@Serializable
sealed interface LibraryItem {
    val id: String
    val filePath: String
    val title: String?
    val format: String
    val coverPath: String?
    var customTitle: String?
    var customCover: String?
    fun savedProgress(): String
    val displayTitle get() = customTitle ?: title ?: "Unknown"
    val displayCover get() = customCover ?: coverPath

}