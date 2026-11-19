package io.booky.data

import io.booky.model.ItemCollection
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

object CollectionStorage {
    private val file get() = File(AppSettings.libraryFolder, "collections.json")

    fun loadAll(): List<ItemCollection> {
        if (!file.exists()) return emptyList()
        return try {
            Json.decodeFromString(
                ListSerializer(ItemCollection.serializer()),
                file.readText()
            )
        } catch (e: SerializationException) {
            emptyList()
        }
    }

    fun saveAll(collections: List<ItemCollection>) {
        val text = Json.encodeToString(
            ListSerializer(ItemCollection.serializer()),
            collections
        )
        writeAtomic(file, text)
    }
}