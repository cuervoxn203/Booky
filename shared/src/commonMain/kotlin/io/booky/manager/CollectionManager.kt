package io.booky.manager

import io.booky.model.ItemCollection

class CollectionManager(onSave: (List<ItemCollection>) -> Unit)
    : ListManager<ItemCollection>(onSave) {

    fun add(collection: ItemCollection) = change { it + collection }

    fun update(updated: ItemCollection) =
        change { list -> list.map { if (it.id == updated.id) updated else it } }

    fun delete(removed: ItemCollection) =
        change { list -> list.filter { it.id != removed.id } }
}