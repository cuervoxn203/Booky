package io.booky.parser.epub

import io.booky.model.ParsedEpub
import io.booky.model.ReaderParagraph
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.parser.Parser
import java.util.zip.ZipFile
import io.booky.util.toAnnotated
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.nameWithoutExtension
import java.net.URI

object EpubParser {


    fun parseEpub(filePath: String, zip: ZipFile): ParsedEpub{
        val info = parseInfo(zip, filePath)
        return info
    }


    fun parseEpubChapters(info: ParsedEpub, zip: ZipFile): List<ReaderParagraph> = buildList {
        for (id in info.spine) {
            val path = info.manifest[id] ?: continue

            if (zip.getEntry(path) == null) continue          // skip broken chapters
            parseHtml(zip, path).body()
                .select("p, h1, h2, h3, h4, h5, h6")
                .mapIndexedNotNull { index, elements -> ReaderParagraph(
                    id = "$id:$index", // Chapter - paragraph
                    text = elements.toAnnotated(),
                    level = elements.tagName().removePrefix("h").toIntOrNull() ?: 0,
                )  }
                //.also { println(it) }
                .filterTo(this) { it.text.isNotBlank() }
        }
    }

    fun readParagraphs(filePath: String): List<ReaderParagraph> =
        ZipFile(filePath).use { zip ->
            val info = parseEpub(filePath, zip)
            parseEpubChapters(info, zip)
        }


    private fun parseInfo(zip: ZipFile, filePath: String): ParsedEpub {
        /* Epubs are just zip files and can be handled like it.
        The problem comes from its structure, there's several xml and html files that have different data.
        From the container we need to extract which file has all the info related to the book (chapter order,
        author, etc.).
        This file can also have different structures. E.g. "dc|title" could not exist in this file or is called
        something else.
        So, from this "rootfile", the most important parts are the manifest and the spine. The manifest contains
        what files (usually htmls) are associated with each chapter. The spine is simply the order of the chapters.
         */
        val container = parseXml(zip, "META-INF/container.xml")
        val opfPath = container.selectFirst("rootfile")?.attr("full-path")
            ?: error("Root file does not exist: $container")

        val opf = parseXml(zip, opfPath)

        // manifest: id -> href
        // We need the actual path on the system. Epubs save it relative to the zip itself.
        val baseDir = opfPath.substringBeforeLast('/', "")
        val manifest = opf.select("manifest > item")
            .associate { it.attr("id") to resolvePath(baseDir, it.attr("href")) }


        val title = opf.select("dc|title").map { it.text().trim() }.firstOrNull { it.isNotEmpty() }
            ?: readNcxTitle(zip, opf, manifest)
            ?: PlatformFile(filePath).nameWithoutExtension.replace('_', ' ') // Take the file name if all fails.
        val author = opf.selectFirst("dc|creator")?.text()


        // spine: chapter order, as ids
        val spine = opf.select("spine > itemref").map { it.attr("idref") }

        val coverInfo = findCover(opf, manifest)

        return ParsedEpub(title, author, manifest, spine, coverInfo)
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
        zip: ZipFile, opf: Document, manifest: Map<String, String>
    ): String? = runCatching {
        /*
        Sometimes the titles are wrapped into a different format. We try to find the title under this format.
         */
        val href = opf.selectFirst("spine")?.attr("toc")
            ?.takeIf { it.isNotEmpty() }
            ?.let { manifest[it] }
            ?: return@runCatching null

        parseXml(zip, href).selectFirst("docTitle > text")?.text()?.trim()?.takeIf { it.isNotEmpty() }
    }.getOrNull()


    private fun resolvePath(baseDir: String, href: String): String {
        // Utility function to craft actual paths on the system.
        val rel = runCatching { URI(href).path }.getOrNull() ?: href.substringBefore('#')
        val parts = ArrayDeque<String>()
        val joined = if (baseDir.isEmpty()) rel else "$baseDir/$rel"

        // Sanitize the path
        for (part in joined.split('/')) {
            when (part) {
                "", "." -> {}
                ".." -> parts.removeLastOrNull()
                else -> parts.addLast(part)
            }
        }
        return parts.joinToString("/")
    }


    private fun findCover(opf: Document, manifest: Map<String, String>): String?{
        val zipPath = opf.selectFirst("manifest > item[properties~=cover-image]")
            ?.attr("id")?.let { manifest[it] }
            ?: opf.selectFirst("metadata > meta[name=cover]")
                ?.attr("content")?.let { manifest[it] }
            ?: return null
        return zipPath
    }
}
