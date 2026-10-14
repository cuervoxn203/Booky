package io.booky.model

data class BookInfo(
    val title: String?,
    val author: String?,
    val manifest: Map<String, String>,
    val spine: List<String>
)