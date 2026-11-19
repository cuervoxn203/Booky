package io.booky.data

import java.io.File

fun writeAtomic(file: File, text: String) {
    val tempFile = File(file.parentFile, file.name + ".tmp")
    tempFile.writeText(text)
    tempFile.renameTo(file)
}
