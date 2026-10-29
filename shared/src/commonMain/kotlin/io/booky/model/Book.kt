package io.booky.model

class Book (
    override val id: String,
    override val filePath: String,
    override val title: String?,
    val author: String?,
    var savedIndex: String? = null,
    var savedPercentage: Float? = null
) : FileRead {

}