package io.booky

import io.booky.epub.EpubParser
import io.booky.model.Book
import io.booky.model.ReaderParagraph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

// Functions for file input and output operations

object IO {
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
                        parsed.author,
                    )
                }
            }.getOrNull()
        }
    }

    fun getParagraphs(book: Book): List<ReaderParagraph> {
        ZipFile(book.filePath).use { zip->
            val info = EpubParser.parseEpub(book.filePath, zip)
            return EpubParser.parseEpubChapters(info, zip)
        }
    }

    private fun File.contentHash(): String {
        val digest = MessageDigest.getInstance("SHA-256")
        inputStream().use { input ->
            val buffer = ByteArray(8192)
            var read = input.read(buffer)
            while (read != -1) {
                digest.update(buffer, 0, read)
                read = input.read(buffer)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun findCover(
        zip: ZipFile, bookId: String, zipPath: String?
    ): String? {
        if (zipPath == null) return null // We didn't find anything during parsing

        val coversFolder = File(AppSettings.libraryFolder,"covers")
        if (!coversFolder.exists()) coversFolder.mkdirs()

        // EPUB 3 first, then EPUB 2. Both give a path inside the zip.
        val entry = zip.getEntry(zipPath) ?: return null
        val extension = zipPath.substringAfterLast('.', "jpg")
        val coverFile = File(coversFolder, "$bookId.$extension")

        if (!coverFile.exists()) {
            // Write to a temp file first, so a crash mid-copy can't leave a broken cover
            val temp = File(coversFolder, "$bookId.tmp")
            zip.getInputStream(entry).use { input ->
                temp.outputStream().use { input.copyTo(it) }
            }
            temp.renameTo(coverFile)
        }
        return coverFile.path
    }
}
