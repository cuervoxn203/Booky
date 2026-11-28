package io.booky.parser.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.booky.data.coversFolder
import io.booky.model.ParsedPDF
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import androidx.core.net.toUri
import androidx.core.graphics.createBitmap

class AndroidPdf(private val context: Context) : PdfEngine {

    override fun open(path: String): PdfDocument =
        AndroidPdfDocument(ParcelFileDescriptor.open(File(path), ParcelFileDescriptor.MODE_READ_ONLY))

    override fun extractData(file: PlatformFile, id: String): ParsedPDF {
        val renderer = PdfRenderer(openDescriptor(file))
        renderer.use { renderer ->
            return ParsedPDF(
                title = null, // PdfRenderer can't read metadata; loadLibrary falls back to the file name
                pageCount = renderer.pageCount,
                author = null,
                creator = null,
                coverPath = runCatching { saveCover(renderer, id) }.getOrNull(),
            )
        }
    }

    // PdfRenderer reads from a file descriptor, so a content:// URI works without copying the book
    private fun openDescriptor(file: PlatformFile): ParcelFileDescriptor =
        if (file.path.startsWith("content:"))
            context.contentResolver.openFileDescriptor(file.path.toUri(), "r")!!
        else
            ParcelFileDescriptor.open(File(file.path), ParcelFileDescriptor.MODE_READ_ONLY)

    private fun saveCover(renderer: PdfRenderer, id: String): String? {
        if (renderer.pageCount == 0) return null
        val folder = coversFolder()
        val coverFile = File(folder, "$id.jpg")
        if (!coverFile.exists()) {
            val temp = File(folder, "$id.tmp")
            temp.outputStream().use { drawPage(renderer, 0, 100f).compress(Bitmap.CompressFormat.JPEG, 85, it) }
            temp.renameTo(coverFile)
        }
        return coverFile.path
    }
}

private class AndroidPdfDocument(fd: ParcelFileDescriptor) : PdfDocument {
    private val renderer = PdfRenderer(fd)
    private val mutex = Mutex() // only one page can be open at a time

    override val pageCount = renderer.pageCount

    override val aspectRatios: List<Float> = List(renderer.pageCount) { i ->
        val page = renderer.openPage(i)
        page.use { page ->
            page.width.toFloat() / page.height
        }
    }

    override suspend fun renderPage(index: Int, widthPx: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                val page = renderer.openPage(index)   // PdfRenderer allows one open page at a time, the mutex covers that
                page.use { page ->
                    val w = widthPx.coerceIn(1, 3000)
                    val h = (w * page.height / page.width.toFloat()).toInt().coerceAtLeast(1)
                    val bitmap = createBitmap(w, h)
                    bitmap.eraseColor(Color.WHITE)   // PdfRenderer draws on transparent
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap.asImageBitmap()
                }
            }.getOrNull()
        }
    }


    override fun close() = renderer.close()
}

private fun drawPage(renderer: PdfRenderer, index: Int, dpi: Float): Bitmap =
    renderer.openPage(index).use { page ->
        val scale = dpi / 72f // PDF pages are measured in 1/72 inch
        val bitmap = createBitmap((page.width * scale).toInt(), (page.height * scale).toInt())
        bitmap.eraseColor(Color.WHITE) // the bitmap starts transparent, so pages would render on black
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        bitmap
    }