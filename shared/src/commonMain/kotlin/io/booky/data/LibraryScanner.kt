package io.booky.data

import io.booky.parser.epub.EpubParser
import io.booky.model.Book
import io.booky.parser.pdf.PdfEngine
import io.booky.pdfEngine
import io.booky.util.contentHash
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

fun readFolder(folder: File): List<File> = folder.walkTopDown() // We need to visit every directory
    .onFail { file, e -> println("Can't read $file: ${e.message}") }
    .filter {
        it.isFile &&
                ( it.extension.equals("epub", ignoreCase = true)
                        || it.extension.equals("pdf", ignoreCase = true) )
    }
    .toList()

suspend fun loadLibrary(
    folder: File,
    onProgress: (done: Int, total: Int) -> Unit = {_, _ -> }
): List<Book> = withContext(Dispatchers.IO){
    val files = readFolder(folder)
    val total = files.size // For the loading.

    //We'll try to convert the files to the book data class. We only need the index for the loading progress.
    files.mapIndexedNotNull { index, file ->
        ensureActive()
        val id = file.contentHash()
        onProgress(index + 1, total)

        when (file.extension.lowercase()) {
            "epub" -> runCatching {
                ZipFile(file.absolutePath).use { zip ->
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

            "pdf" -> runCatching {
                val pdf = pdfEngine.extractData(file, id)
                Book(
                    id,
                    file.absolutePath,
                    pdf.title?.takeIf { it.isNotBlank() } ?: file.nameWithoutExtension,
                    "pdf",
                    pdf.coverPath,
                    author = pdf.author,
                )
            }.getOrNull()

            else -> null
        }
    }
}