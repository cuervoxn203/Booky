package io.booky.model

data class ParsedEpub(
    val title: String?,
    val author: String?,
    val manifest: Map<String, String>,
    val spine: List<String>,
    val coverInfo: String?
)