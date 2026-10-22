package io.booky

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.booky.model.AppComponents
import io.booky.model.Book
import io.booky.ui.theme.AppTheme
import io.booky.ui.view.Renderer
import io.booky.ui.view.Renderer.FolderPrompt
import java.io.File

@Composable
@Preview
fun App() {
    AppTheme {
        val renderer = Renderer
        val components = AppComponents
        val io = IO

        var loadingProgress by remember { mutableStateOf<Float?>(null) }

        var books by remember { mutableStateOf(emptyList<Book>()) }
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
                // Send the loading to another thread. Only show the main screen when it's done.
                LaunchedEffect(currentFolder){
                    loadingProgress = 0f
                    books = io.loadLibrary(File(currentFolder)){
                        done, total -> loadingProgress = if (total == 0) 1f else done / total.toFloat()
                    }
                    loadingProgress = null
                }

                if (loadingProgress == null){
                    renderer.MainScreenSelector(books)
                }
                else{
                    loadingProgress?.let { value ->
                        LinearProgressIndicator(
                            progress = {value},
                            //Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

