package io.booky.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.booky.data.JsonStorage
import io.booky.model.LibraryItem
import io.booky.ui.components.AppHeader
import io.booky.ui.library.LibraryContent
import io.booky.ui.navigation.AppNavigation
import io.booky.ui.navigation.Destination
import io.booky.ui.reader.ReaderScreen
import io.booky.ui.settings.SettingsContent

@Composable
fun ScreenSelector(
    items: List<LibraryItem>,
    destination: Destination,
    onDestinationChange: (Destination) -> Unit,
    onFolderChange: (String) -> Unit) {
    var selectedBook by remember { mutableStateOf<LibraryItem?>(null) }
    val item = selectedBook

    if (item == null) {
        Column {
            AppHeader(items.count())
            AppNavigation(destination, onDestinationChange) { destination ->
                when (destination) {
                    Destination.Library -> LibraryContent(items, onItemClick = { selectedBook = it })
                    Destination.Collections -> {}
                    Destination.Settings -> SettingsContent(items, onFolderChange)
                }
            }

        }
    }
    else {
        ReaderScreen(
            items, // For periodical saves, give the reader all the states.
            item,
            onBack = {
                selectedBook = null
                JsonStorage.saveAll(items) // Save the state the book was left off when closed.
            }
        )
    }
}