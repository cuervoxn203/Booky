package io.booky.model

interface LibraryStorage<T> {
    fun loadAll(): List<T> // Just books for now but this would need to load every file type
    fun saveAll(items:  List<LibraryItem>)
}