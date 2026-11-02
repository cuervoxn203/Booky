package io.booky.model

interface LibraryStorage<T> {
    fun loadAll(): List<T>
    fun saveAll(items:  List<LibraryItem>)
}