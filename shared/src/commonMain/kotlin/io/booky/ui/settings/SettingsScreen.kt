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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.booky.data.AppSettings
import io.booky.data.JsonStorage
import io.booky.model.LibraryItem
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


@Composable
fun SettingsContent(items: List<LibraryItem>, onFolderChange: (String) -> Unit) {
    // Placeholder state
    var theme by remember { mutableStateOf("System") }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

        SettingsSection("Library")
        SettingRow(
            title = "Library location",
            value = AppSettings.libraryFolder ?: "Not set",
            onClick = {
                scope.launch {
                    val directory = FileKit.openDirectoryPicker() ?: return@launch
                    withContext(Dispatchers.IO) { JsonStorage.saveAll(items) } // old folder
                    onFolderChange(directory.path) //reload
                }
            }
        )

        SettingsSection("Appearance")
        Text("Theme", Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        listOf("System", "Light", "Dark").forEach { option ->
            Row(
                Modifier.fillMaxWidth().clickable { theme = option }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = theme == option, onClick = { theme = option })
                Text(option)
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