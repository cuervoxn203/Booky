package io.booky.data

import java.io.File
import java.util.zip.ZipFile


fun findCover(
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
