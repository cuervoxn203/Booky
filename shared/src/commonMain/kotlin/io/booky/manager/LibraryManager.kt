package io.booky.manager

import io.booky.model.LibraryItem

class LibraryManager(onSave: (List<LibraryItem>) -> Unit)
    : ListManager<LibraryItem>(onSave) {

    fun update(updated: LibraryItem) =
        change { list -> list.map { if (it.id == updated.id) updated else it } }


}