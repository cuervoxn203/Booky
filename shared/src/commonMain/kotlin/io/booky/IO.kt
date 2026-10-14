package io.booky

import io.booky.epub.EpubParser
import io.booky.model.Book
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

fun readFolder(folder: File): List<File> = folder.walkTopDown()
    .onFail { file, e -> println("Can't read $file: ${e.message}") }
    .filter { it.isFile && it.extension.equals("epub", ignoreCase = true) }
    .toList()

suspend fun loadLibrary(folder: File): List<Book> = withContext(Dispatchers.IO){
    readFolder(folder).mapNotNull { file ->
        runCatching { ZipFile(file.absolutePath).use{ zip ->
            EpubParser.parseEpub(file.absolutePath, zip) } }
            .map { Book(file.absolutePath, it.title, it.author) }
            .getOrNull()
    }
}

fun getTextChapters(book: Book): String {
    ZipFile(book.filePath).use { zip->
        val info = EpubParser.parseEpub(book.filePath, zip)
        return EpubParser.parseEpubChapters(info, zip)
    }
}
