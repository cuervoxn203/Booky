package io.booky.reader

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.ui.graphics.vector.ImageVector
import io.booky.ui.reader.BookViewer
import io.booky.ui.reader.PageViewer
import io.booky.ui.reader.ScrollViewer

enum class ReaderViewerType(val label: String, val icon: ImageVector, val viewer: BookViewer) {
    Scroll("Scroll", Icons.Default.ViewStream, ScrollViewer),
    Page("Pages", Icons.Default.AutoStories, PageViewer)
}