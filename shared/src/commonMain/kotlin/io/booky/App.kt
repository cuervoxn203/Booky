package io.booky

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.booky.data.AppSettings
import io.booky.ui.loading.LaunchApp
import io.booky.ui.theme.AppTheme
import io.booky.ui.setup.FolderPrompt

expect val isDesktop: Boolean

@Composable
@Preview
fun App() {
    AppTheme {
        //AppSettings.reset()


        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            var folder by remember { mutableStateOf(AppSettings.libraryFolder) }
            val currentFolder = folder // local copy, so Kotlin can smart-cast it

            val changeFolder: (String) -> Unit = {
                AppSettings.libraryFolder = it
                folder = it // makes Compose recompose
            }

            if (currentFolder == null) {
                Text(text = "No folder selected. Select one to continue.")
                FolderPrompt("Choose where your library is", onChosen = changeFolder)
            } else {
                LaunchApp(currentFolder, onFolderChange = changeFolder)
            }
        }
    }
}

