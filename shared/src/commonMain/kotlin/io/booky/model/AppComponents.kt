package io.booky.model

import io.booky.AppSettings

// Singleton for generic app components that are required throughout the systems.
object AppComponents{
    val appSettings: AppSettings = AppSettings()
}
