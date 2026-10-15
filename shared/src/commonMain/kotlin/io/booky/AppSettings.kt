package io.booky

import com.russhwolf.settings.Settings

class AppSettings(private val settings: Settings = Settings()) {

    var libraryFolder: String?
        get() = settings.getStringOrNull(KEY_FOLDER)
        set(value) {
            if (value == null) settings.remove(KEY_FOLDER)
            else settings.putString(KEY_FOLDER, value)
        }
    private companion object {
        const val KEY_FOLDER = "booky.libraryFolder"
    }

    fun reset() = settings.clear()
}