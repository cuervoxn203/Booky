package io.booky.model

interface FileRead {
    val id: String
    val filePath: String
    val title: String?
    // Pending to add more attributes. I don't know if other formats will save the index the same.

}