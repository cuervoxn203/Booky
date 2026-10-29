package io.booky.model

import io.booky.AppSettings
import kotlinx.serialization.json.Json
import java.io.File

object JsonStorage : LibraryStorage<LibraryItem> {
    override fun loadAll(): List<LibraryItem> {
        return listOf()
    }

    override fun saveAll(items:  List<LibraryItem>) {
        val file = File(AppSettings.libraryFolder, "library.json")
        file.writeText(Json.encodeToString<List<LibraryItem>>(items))
    }
}