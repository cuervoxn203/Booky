package io.booky.data

import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.filesDir
import io.github.vinceglb.filekit.path
import java.io.File
import java.util.zip.ZipFile


fun findCover(
    zip: ZipFile, bookId: String, zipPath: String?
): String? {
    if (zipPath == null) return null // We didn't find anything during parsing

    val coversFolder = coversFolder()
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


fun coversFolder(): File {
    val library = AppSettings.libraryFolder!!
    // the library is a content:// URI, so keep covers in the app's own storage for Android
    val base = if (library.startsWith("content:")) FileKit.filesDir.path else library
    return File(base, "covers").also { it.mkdirs() }
}
