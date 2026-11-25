package io.booky.data

import io.booky.model.ItemCollection
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.div
import io.github.vinceglb.filekit.exists
import io.github.vinceglb.filekit.readString
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

object CollectionStorage {
    private val file get() = PlatformFile(AppSettings.libraryFolder!!) / "collection.json"

    suspend fun loadAll(): List<ItemCollection> {
        if (!file.exists()) return emptyList()
        return try {
            Json.decodeFromString(
                ListSerializer(ItemCollection.serializer()),
                file.readString()
            )
        } catch (e: SerializationException) {
            emptyList()
        }
    }

    suspend fun saveAll(collections: List<ItemCollection>) {
        val text = Json.encodeToString(
            ListSerializer(ItemCollection.serializer()),
            collections
        )
        writeAtomic(file, text)
    }
}