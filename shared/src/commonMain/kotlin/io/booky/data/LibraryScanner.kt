package io.booky.data

import io.booky.parser.epub.EpubParser
import io.booky.model.Book
import io.booky.model.LibraryItem
import io.booky.pdfEngine
import io.booky.util.contentHash
import io.booky.util.toLocalFile
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.extension
import io.github.vinceglb.filekit.isDirectory
import io.github.vinceglb.filekit.list
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.nameWithoutExtension
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.zip.ZipFile

fun readFolder(folder: PlatformFile): List<PlatformFile> =
    folder.list().flatMap { entry ->
        when {
            entry.isDirectory() -> runCatching { readFolder(entry) }
                .onFailure { println("Can't read ${entry.name}: ${it.message}") }
                .getOrDefault(emptyList())
            entry.extension.lowercase() in setOf("epub", "pdf") -> listOf(entry)
            else -> emptyList()
        }
    }

suspend fun loadLibrary(
    folder: PlatformFile,
    saved: List<LibraryItem> = emptyList(),
    onProgress: (done: Int, total: Int) -> Unit = {_, _ -> },
): List<LibraryItem> = withContext(Dispatchers.IO){
    val files = readFolder(folder)
    val total = files.size // For the loading.
    val savedByPath = saved.associateBy { it.filePath }

    //We'll try to convert the files to the book data class. We only need the index for the loading progress.
    files.mapIndexedNotNull { index, file ->
        ensureActive()
        onProgress(index + 1, total)

        // skip if present
        savedByPath[file.path]?.let { return@mapIndexedNotNull it }
        savedByPath[file.absolutePath()]?.let { return@mapIndexedNotNull it }

        val id = file.contentHash()

        when (file.extension.lowercase()) {
            "epub" -> runCatching {
                val local = file.toLocalFile("$id.epub")
                try{
                    ZipFile(local).use { zip ->
                        val parsed = EpubParser.parseEpub(local.absolutePath, zip)
                        Book(
                            id,
                            file.path,
                            parsed.title,
                            "epub",
                            runCatching { findCover(zip, id, parsed.coverInfo) }
                                .onFailure { println("Cover failed for ${file.name}: $it") }
                                .getOrNull(),
                            author = parsed.author,
                        )
                    }
                } finally {
                    if (file.path.startsWith("content:")) local.delete() // So we don't duplicate size on cache
                }

            }.onFailure { println("Skipped ${file.name}: $it") }.getOrNull()

            "pdf" -> runCatching {
                val pdf = pdfEngine.extractData(file, id)
                Book(
                    id,
                    file.absolutePath(),
                    pdf.title?.takeIf { it.isNotBlank() } ?: file.nameWithoutExtension,
                    "pdf",
                    pdf.coverPath,
                    author = pdf.author,
                )
            }.onFailure { println("Skipped ${file.name}: $it") }.getOrNull()

            else -> null
        }
    }
}