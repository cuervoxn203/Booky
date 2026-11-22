package io.booky.data

import io.booky.epub.EpubParser
import io.booky.model.Book
import io.booky.util.contentHash
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

fun readFolder(folder: File): List<File> = folder.walkTopDown() // We need to visit every directory
    .onFail { file, e -> println("Can't read $file: ${e.message}") }
    .filter { it.isFile && it.extension.equals("epub", ignoreCase = true) } // We only want epubs for now.
    .toList()

suspend fun loadLibrary(
    folder: File,
    onProgress: (done: Int, total: Int) -> Unit = {_, _ -> },
): List<Book> = withContext(Dispatchers.IO){
    val files = readFolder(folder)
    val total = files.size // For the loading.

    //We'll try to convert the files to the book data class. We only need the index for the loading progress.
    files.mapIndexedNotNull { index, file ->
        ensureActive()
        val id = file.contentHash()

        runCatching {
            ZipFile(file.absolutePath).use { zip ->
                onProgress(index + 1, total)
                val parsed = EpubParser.parseEpub(file.absolutePath, zip)
                Book(
                    id,
                    file.absolutePath,
                    parsed.title,
                    "epub",
                    findCover(zip, id, parsed.coverInfo),
                    author = parsed.author,
                )
            }
        }.getOrNull()
    }
}