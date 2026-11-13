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
        //appSettings.reset()

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background) {
            // Entry check to fill the library path. Persistent on restart.
            val currentFolder = AppSettings.libraryFolder
            if (currentFolder == null){
                Text(text = "No folder selected. Select one to continue.")
                FolderPrompt("Choose where your library is", onChosen = { chosen ->
                    AppSettings.libraryFolder = chosen
                })
            }
            else{
                LaunchApp(currentFolder)
            }
        }
    }
}

