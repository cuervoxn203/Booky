package io.booky.data

import com.russhwolf.settings.Settings

object AppSettings{
    const val KEY_FOLDER = "booky.libraryFolder"
    private val settings: Settings = Settings()

    var libraryFolder: String?
        get() = settings.getStringOrNull(KEY_FOLDER)
        set(value) {
            if (value == null) settings.remove(KEY_FOLDER)
            else settings.putString(KEY_FOLDER, value)
        }

    fun reset() = settings.clear()
}