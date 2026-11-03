package io.booky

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