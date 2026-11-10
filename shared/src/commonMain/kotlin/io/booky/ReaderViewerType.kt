package io.booky.ui

import io.booky.ui.view.BookViewer
import io.booky.ui.view.PageViewer
import io.booky.ui.view.ScrollViewer

enum class ReaderViewerType(val label: String, val viewer: BookViewer) {
    Scroll("Scroll", ScrollViewer),
    Page("Pages", PageViewer)
}