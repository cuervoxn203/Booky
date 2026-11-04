package io.booky.model

import kotlinx.serialization.Serializable

@Serializable
data class Book (
    override val id: String,
    override val filePath: String,
    override val title: String?,
    override val format: String,
    override val coverPath: String? = null,
    val author: String?,
    var savedIndex: String? = null,
    var savedFraction: Float = 0f,
    var savedPercentage: Float? = null
) : LibraryItem{
    override fun savedProgress(): String = savedIndex.toString()
}