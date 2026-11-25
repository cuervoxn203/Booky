package io.booky.parser.pdf

import io.booky.model.ParsedPDF
import io.github.vinceglb.filekit.PlatformFile
import org.apache.pdfbox.Loader
import java.io.File

class DesktopPdfEngine : PdfEngine {
    override fun open(path: String): PdfDocument =
        DesktopPdfDocument(Loader.loadPDF(File(path)))

    override fun extractData(file: PlatformFile, id: String): ParsedPDF =
        PdfParser.extractData(file.file, id)
}