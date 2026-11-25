package io.booky.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.booky.data.AppSettings
import io.booky.data.JsonStorage
import io.booky.model.LibraryItem
import io.booky.reader.ReaderViewerType
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.bookmarkData
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.io.encoding.Base64


@Composable
fun SettingsContent(items: List<LibraryItem>) {
    // Placeholder state
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

        SettingsSection("Library")
        SettingRow(
            title = "Library location",
            value = AppSettings.libraryFolder ?: "Not set",
            onClick = {
                scope.launch {
                    val directory = FileKit.openDirectoryPicker() ?: return@launch
                    withContext(Dispatchers.IO) { JsonStorage.saveAll(items) } // still the old folder
                    AppSettings.libraryBookmark = Base64.encode(directory.bookmarkData().bytes)
                    AppSettings.libraryFolder = directory.path //reload
                }
            }
        )

        SettingsSection("Appearance")
        Text("Theme", Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        ThemeMode.entries.forEach { option ->
            Row(
                Modifier.fillMaxWidth().clickable { AppSettings.themeMode = option }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = AppSettings.themeMode == option, onClick = { AppSettings.themeMode = option })
                Text(option.label)
            }
        }

        SettingsSection("Reader")
        Text("Default reader", Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        ReaderViewerType.entries.forEach { option ->
            Row(
                Modifier.fillMaxWidth().clickable { AppSettings.readerType = option }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = AppSettings.readerType == option, onClick = { AppSettings.readerType = option })
                Text(option.label)
            }
        }
    }
}


@Composable
fun SettingsSection(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
    )
}


@Composable
fun SettingRow(title: String, value: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp)) {
        Text(title)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}