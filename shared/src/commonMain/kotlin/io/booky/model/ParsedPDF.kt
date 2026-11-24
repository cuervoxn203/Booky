package io.booky.model

data class ParsedPDF(
    val title: String?,
    val pageCount: Int?,
    val author: String?,
    val creator: String?,
    val coverPath: String?,
)
