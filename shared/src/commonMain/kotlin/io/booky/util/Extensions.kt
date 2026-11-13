package io.booky.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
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


fun File.contentHash(): String {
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
