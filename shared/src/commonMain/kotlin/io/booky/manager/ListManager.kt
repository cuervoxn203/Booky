package io.booky.manager

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

open class ListManager<T>(
    private val onSave: (List<T>) -> Unit
) {
    var items by mutableStateOf(emptyList<T>())
        private set

    fun load(saved: List<T>) { items = saved }

    fun replaceAll(new: List<T>) = change { new }

    protected fun change(transform: (List<T>) -> List<T>) {
        items = transform(items)
        onSave(items)
    }
}