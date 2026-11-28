package io.booky.net

import io.booky.manager.LibraryManager
import io.booky.model.Book

fun mergeProgress(manager: LibraryManager, remote: List<BookProgress>) {
    val updated = manager.items.map { item ->
        val r = remote.find { it.id == item.id }
        if (r != null && r.position != null && r.percentage > item.savedPercentage) {
            when (item) {
                is Book -> item.copy(
                    savedPercentage = r.percentage,
                    savedPosition = r.position
                )
            }
        } else item
    }
    manager.replaceAll(updated)
}