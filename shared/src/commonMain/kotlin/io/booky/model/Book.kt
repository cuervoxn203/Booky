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
    var savedPercentage: Float = 0f
) : LibraryItem{
    override fun savedProgress(): String = savedPosition?.paragraphId ?: "" // Maybe we don't need this. Most items can have a percentage instead.
    val displayAuthor get() = customAuthor ?: author ?: "Unknown"
}