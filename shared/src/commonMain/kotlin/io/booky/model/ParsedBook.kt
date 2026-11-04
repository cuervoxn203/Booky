package io.booky.model

data class ParsedBook(
    val title: String?,
    val author: String?,
    val manifest: Map<String, String>,
    val spine: List<String>,
    val coverInfo: String?
)