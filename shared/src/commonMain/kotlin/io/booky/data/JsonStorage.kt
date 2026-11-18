package io.booky.data

import io.booky.model.LibraryItem
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

object JsonStorage : LibraryStorage<LibraryItem> {

    private val file get() = File(AppSettings.libraryFolder, "library.json")


    override fun loadAll(): List<LibraryItem> {
        if (!file.exists()) return emptyList()
        return try {
            Json.decodeFromString(
            ListSerializer(LibraryItem.serializer()),
            file.readText()
            )
        } catch (e: SerializationException){
            emptyList()
        }
    }


    override fun saveAll(items:  List<LibraryItem>) {
        val text = Json.encodeToString(ListSerializer(
            LibraryItem.serializer()),
            items)

        val tempFile = File(file.parentFile, file.name + ".tmp")
        tempFile.writeText(text)
        tempFile.renameTo(file) // To avoid losing data if write fails for some reason.
    }
}
