package io.booky.model

data class Book (
    val filePath: String,
    val title: String?,
    val author: String?,
    var savedIndex: String? = null,
    var savedPercentage: Float? = null
)