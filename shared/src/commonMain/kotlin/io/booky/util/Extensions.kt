package io.booky.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import io.booky.model.Book
import io.booky.model.LibraryItem
import io.booky.net.BookProgress
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.cacheDir
import io.github.vinceglb.filekit.copyTo
import io.github.vinceglb.filekit.createDirectories
import io.github.vinceglb.filekit.div
import io.github.vinceglb.filekit.exists
import io.github.vinceglb.filekit.path
import io.github.vinceglb.filekit.size
import io.github.vinceglb.filekit.source
import kotlinx.io.buffered
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import java.io.File
import java.security.MessageDigest

// This file contains function extensions

fun Element.toAnnotated(): AnnotatedString = buildAnnotatedString {
    appendNode(this@toAnnotated)
}


fun AnnotatedString.Builder.appendNode(node: Node){
    when(node){
        is TextNode -> append(node.text())
        is Element -> {
            val style = when (node.tagName()){
                "em", "i", "cite" -> SpanStyle(fontStyle = FontStyle.Italic)
                "strong", "b" -> SpanStyle(fontWeight = FontWeight.Bold)
                "u" -> SpanStyle(textDecoration = TextDecoration.Underline)
                else -> null
            }
            when {
                style != null -> withStyle(style) { node.childNodes().forEach { appendNode(it) }}
                node.tagName() == "br" -> append("\n")
                else -> node.childNodes().forEach { appendNode(it) }
            }
        }
    }
}


fun PlatformFile.contentHash(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    source().buffered().use { input ->
        val buffer = ByteArray(8192)
        var read = input.readAtMostTo(buffer)
        while (read != -1) {
            digest.update(buffer, 0, read)
            read = input.readAtMostTo(buffer)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}


suspend fun PlatformFile.toLocalFile(cacheName: String): File {
    // Desktop (and any normal path): already a real file, no copy needed
    if (!path.startsWith("content:")) return File(path)

    val folder = FileKit.cacheDir / "books"
    folder.createDirectories()
    val local = folder / cacheName
    if (!local.exists() || local.size() != size()) copyTo(local) // copy once, reuse after
    return File(local.path)
}


fun LibraryItem.toProgress() = when (this) {
    is Book -> BookProgress(id, savedPercentage, savedPosition)
}
