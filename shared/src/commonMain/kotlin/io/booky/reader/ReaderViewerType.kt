package io.booky.reader

import io.booky.ui.reader.BookViewer
import io.booky.ui.reader.PageViewer
import io.booky.ui.reader.ScrollViewer

enum class ReaderViewerType(val label: String, val viewer: BookViewer) {
    Scroll("Scroll", ScrollViewer),
    Page("Pages", PageViewer)
}