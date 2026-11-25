package io.booky.data

import io.booky.model.LibraryItem
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.div
import io.github.vinceglb.filekit.exists
import io.github.vinceglb.filekit.readString
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

object JsonStorage : LibraryStorage<LibraryItem> {

    private val file get() = PlatformFile(AppSettings.libraryFolder!!) / "library.json"

    override suspend fun loadAll(): List<LibraryItem> {
        if (!file.exists()) return emptyList()
        return try {
            Json.decodeFromString(
                ListSerializer(LibraryItem.serializer()),
                file.readString()
            )
        } catch (e: SerializationException) {
            emptyList()
        }
    }

    override suspend fun saveAll(items: List<LibraryItem>) {
        val text = Json.encodeToString(ListSerializer(LibraryItem.serializer()), items)
        writeAtomic(file, text)
    }
}
