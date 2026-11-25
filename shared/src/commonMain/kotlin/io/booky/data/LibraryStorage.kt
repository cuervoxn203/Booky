package io.booky.data

import io.booky.model.LibraryItem

interface LibraryStorage<T> {
    suspend fun loadAll(): List<T>
    suspend fun saveAll(items:  List<LibraryItem>)
}