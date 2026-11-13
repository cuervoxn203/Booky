package io.booky.data

import io.booky.model.LibraryItem

interface LibraryStorage<T> {
    fun loadAll(): List<T>
    fun saveAll(items:  List<LibraryItem>)
}