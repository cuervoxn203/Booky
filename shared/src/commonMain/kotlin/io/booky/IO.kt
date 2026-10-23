package io.booky

import androidx.compose.ui.text.AnnotatedString
import io.booky.epub.EpubParser
import io.booky.model.Book
import io.booky.model.ReaderParagraph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

// Functions for file input and output operations

object IO {
    fun readFolder(folder: File): List<File> = folder.walkTopDown()
        .onFail { file, e -> println("Can't read $file: ${e.message}") }
        .filter { it.isFile && it.extension.equals("epub", ignoreCase = true) }
        .toList()

    suspend fun loadLibrary(
        folder: File,
        onProgress: (done: Int, total: Int) -> Unit = {_, _ -> },
    ): List<Book> = withContext(Dispatchers.IO){
        val total = countFolder(folder)

        readFolder(folder).mapIndexedNotNull { index, file ->
            ensureActive()
            runCatching { ZipFile(file.absolutePath).use{ zip ->
                onProgress( index + 1, total)
                EpubParser.parseEpub(file.absolutePath, zip) } }
                .map { Book(file.absolutePath, it.title, it.author) }
                .getOrNull()
        }
    }

    fun getTextChapters(book: Book): List<ReaderParagraph> {
        ZipFile(book.filePath).use { zip->
            val info = EpubParser.parseEpub(book.filePath, zip)
            return EpubParser.parseEpubChapters(info, zip)
        }
    }

    private fun countFolder(folder: File): Int =
        folder.walkTopDown().count { it.isFile && it.extension.equals("epub", ignoreCase = true) }
}
