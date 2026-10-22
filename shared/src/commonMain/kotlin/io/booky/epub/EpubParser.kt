package io.booky.epub

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import io.booky.model.BookInfo
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.parser.Parser
import java.io.File
import java.util.zip.ZipFile

object EpubParser {
    fun parseEpub(filePath: String, zip: ZipFile): BookInfo{
        val info = parseInfo(zip, filePath)
        return info
    }

    fun parseEpubChapters(info: BookInfo, zip: ZipFile): List<AnnotatedString> = buildList {
        for (id in info.spine) {
            val path = info.manifest[id] ?: continue

            if (zip.getEntry(path) == null) continue          // skip broken chapters
            parseHtml(zip, path).body()
                .select("p, h1, h2, h3, h4, h5, h6")
                //.also { println(it::class.simpleName) }
                .map { it.toAnnotated() }
                .filterTo(this) { it.isNotBlank() }
        }
    }

    private fun parseInfo(zip: ZipFile, filePath: String): BookInfo {
        val container = parseXml(zip, "META-INF/container.xml")
        val opfPath = container.selectFirst("rootfile")?.attr("full-path")
            ?: error("Root file does not exist: $container")

        val opf = parseXml(zip, opfPath)


        // manifest: id -> href
        val baseDir = opfPath.substringBeforeLast('/', "")
        val manifest = opf.select("manifest > item")
            .associate { it.attr("id") to resolvePath(baseDir, it.attr("href")) }


        val title = opf.select("dc|title").map { it.text().trim() }.firstOrNull { it.isNotEmpty() }
            ?: readNcxTitle(zip, opf, opfPath, manifest)
            ?: File(filePath).nameWithoutExtension.replace('_', ' ')
        val author = opf.selectFirst("dc|creator")?.text()


        // spine: chapter order, as ids
        val spine = opf.select("spine > itemref").map { it.attr("idref") }

        return BookInfo(title, author, manifest, spine)
    }

    private fun parseXml(zip: ZipFile, path: String): Document {
        val entry = zip.getEntry(path) ?: error("Missing entry: $path")
        val text = zip.getInputStream(entry).use { it.bufferedReader().readText() }
        return Jsoup.parse(text, "", Parser.xmlParser())
    }

    private fun parseHtml(zip: ZipFile, path: String): Document {
        val entry = zip.getEntry(path) ?: error("Missing entry: $path")
        val text = zip.getInputStream(entry).use { it.bufferedReader().readText() }
        return Jsoup.parse(text)
    }

    private fun readNcxTitle(
        zip: ZipFile, opf: Document, opfPath: String, manifest: Map<String, String>
    ): String? = runCatching {
        val href = opf.selectFirst("spine")?.attr("toc")
            ?.takeIf { it.isNotEmpty() }
            ?.let { manifest[it] }
            ?: return@runCatching null

        parseXml(zip, href).selectFirst("docTitle > text")?.text()?.trim()?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    private fun resolvePath(baseDir: String, href: String): String {
        val rel = runCatching { java.net.URI(href).path }.getOrNull() ?: href.substringBefore('#')
        val parts = ArrayDeque<String>()
        val joined = if (baseDir.isEmpty()) rel else "$baseDir/$rel"
        for (part in joined.split('/')) {
            when (part) {
                "", "." -> {}
                ".." -> parts.removeLastOrNull()
                else -> parts.addLast(part)
            }
        }
        return parts.joinToString("/")
    }
}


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