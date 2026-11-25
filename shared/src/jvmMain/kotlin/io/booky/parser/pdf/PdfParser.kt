package io.booky.parser.pdf

import io.booky.data.AppSettings
import io.booky.model.ParsedPDF
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.rendering.PDFRenderer
import java.io.File
import javax.imageio.ImageIO

object PdfParser {
    fun extractData(file: File, bookId: String): ParsedPDF =
        Loader.loadPDF(file).use { doc ->
            val info = doc.documentInformation
            ParsedPDF(
                title = info.title,
                pageCount = doc.numberOfPages,
                author = info.author,
                creator = info.creator,
                // If the cover fails, we still keep the book, just without a cover
                coverPath = runCatching { saveCover(doc, bookId) }.getOrNull(),
            )
        }

    private fun saveCover(doc: PDDocument, bookId: String): String? {
        if (doc.numberOfPages == 0) return null

        val coversFolder = File(AppSettings.libraryFolder, "covers")
        if (!coversFolder.exists()) coversFolder.mkdirs()

        val coverFile = File(coversFolder, "$bookId.png")
        if (!coverFile.exists()) {
            // Temp file first, so a crash mid-write can't leave a broken cover
            val temp = File(coversFolder, "$bookId.tmp")
            val image = PDFRenderer(doc).renderImageWithDPI(0, 100f)
            ImageIO.write(image, "png", temp)
            temp.renameTo(coverFile)
        }
        return coverFile.path
    }
}