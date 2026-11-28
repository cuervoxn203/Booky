package io.booky.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class Destination(val label: String, val icon: ImageVector) {
    Library("Library", Icons.Default.Book),
    Collections("Collections", Icons.Default.Folder),
    Settings("Settings", Icons.Default.Settings),
    Sync("Sync", Icons.Default.Refresh),
}