package io.booky

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.booky.model.AppComponents
import io.booky.ui.theme.AppTheme
import io.booky.ui.view.Renderer.FolderPrompt
import io.booky.ui.view.Renderer.LaunchApp

@Composable
@Preview
fun App() {
    AppTheme {
        val components = AppComponents
        //appSettings.reset()

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background) {
            // Entry check to fill the library path. Persistent on restart.
            val currentFolder = components.appSettings.libraryFolder
            if (currentFolder == null){
                Text(text = "No folder selected. Select one to continue.")
                FolderPrompt(onChosen = { chosen ->
                    components.appSettings.libraryFolder = chosen
                })
            }
            else{
                LaunchApp(currentFolder)
            }
        }
    }
}

