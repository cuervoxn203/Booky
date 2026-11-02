package io.booky.model

import kotlinx.serialization.Serializable

@Serializable
data class Book (
    override val id: String,
    override val filePath: String,
    override val title: String?,
    override val format: String,
    val author: String?,
    var savedIndex: String? = null,
    var savedPercentage: Float? = null
) : LibraryItem{
    override fun savedProgress(): String = savedIndex.toString()
}