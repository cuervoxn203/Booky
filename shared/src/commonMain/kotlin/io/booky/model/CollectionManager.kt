package io.booky.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class CollectionManager(
    private val onSave: (List<ItemCollection>) -> Unit
) {
    var collections by mutableStateOf(emptyList<ItemCollection>())
        private set

    fun load(saved: List<ItemCollection>) { collections = saved }

    fun add(collection: ItemCollection) = change { it + collection }

    fun update(updated: ItemCollection) =
        change { list -> list.map { if (it.id == updated.id) updated else it } }

    fun delete(removed: ItemCollection) =
        change { list -> list.filter { it.id != removed.id } }

    private fun change(transform: (List<ItemCollection>) -> List<ItemCollection>) {
        collections = transform(collections)
        onSave(collections)
    }
}