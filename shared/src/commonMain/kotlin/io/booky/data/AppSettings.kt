package io.booky.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.russhwolf.settings.Settings
import io.booky.ui.settings.ThemeMode

object AppSettings {
    private const val KEY_FOLDER = "booky.libraryFolder"
    private const val KEY_THEME = "booky.themeMode"
    private val settings: Settings = Settings()

    private var folderState by mutableStateOf(settings.getStringOrNull(KEY_FOLDER)) // To trigger recomp
    private var themeState by mutableStateOf(
        runCatching { ThemeMode.valueOf(settings.getString(KEY_THEME, "")) }
            .getOrDefault(ThemeMode.System)
    )

    var libraryFolder: String?
        get() = folderState
        set(value) {
            folderState = value
            if (value == null) settings.remove(KEY_FOLDER)
            else settings.putString(KEY_FOLDER, value)
        }

    var themeMode: ThemeMode
        get() = themeState
        set(value) {
            themeState = value
            settings.putString(KEY_THEME, value.name)
        }

    fun reset() {
        settings.clear()
        folderState = null
        themeState = ThemeMode.System
    }
}