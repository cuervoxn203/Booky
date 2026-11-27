package io.booky.model

import kotlinx.serialization.Serializable

@Serializable
data class Book (
    override val id: String,
    override val filePath: String,
    override val title: String?,
    override val format: String,
    override val coverPath: String? = null,
    override var customTitle: String? = null,
    override var customCover: String? = null,
    val author: String?,
    var customAuthor: String? = null,
    var savedPosition: ReadingPosition? = null,
    override var savedPercentage: Float = 0f
) : LibraryItem{
    val displayAuthor get() = customAuthor ?: author ?: "Unknown"
}