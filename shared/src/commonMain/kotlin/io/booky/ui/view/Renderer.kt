package io.booky.ui.view

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import io.booky.IO
import io.booky.model.JsonStorage
import io.booky.model.LibraryItem
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// Singleton for the main view handler
object Renderer {

    private val readerScreen = ReaderScreen
    private val bookViewerScreen = BookViewerScreen
    private val io = IO

    @Composable
    fun ScreenSelector(items: List<LibraryItem>) {
        var selectedBook by remember { mutableStateOf<LibraryItem?>(null) }
        val item = selectedBook

        if (item == null) {
            Column {
                bookViewerScreen.LibraryItemList(items, onItemClick = { selectedBook = it })
            }
        }
        else {
            readerScreen.MainReaderScreen(
                items, // For periodical saves, give the reader all the states.
                item,
                onBack = {
                    selectedBook = null
                    JsonStorage.saveAll(items) // Save the state the book was left off when closed.
                }
            )
        }
    }


    @Composable
    fun FolderPrompt(onChosen: (String) -> Unit) {
        val scope = rememberCoroutineScope()

        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("Choose the folder where your books are")
            Button(onClick = {
                scope.launch {
                    val directory = FileKit.openDirectoryPicker()
                    if (directory != null) onChosen(directory.path)
                }
            }) {
                Text("Choose folder")
            }
        }
    }

    @Composable
    fun LaunchApp(currentFolder: String) {
        var loadingProgress by remember { mutableStateOf<Float?>(null) }
        var books by remember { mutableStateOf(emptyList<LibraryItem>()) }

        // Send the loading to another thread. Only show the main screen when it's done.
        LaunchedEffect(currentFolder){
            loadingProgress = 0f

            val saved = JsonStorage.loadAll().associateBy { it.id } // Get the saved on file first, if any.
            val scanned = io.loadLibrary(File(currentFolder)){
                    done, total -> loadingProgress = if (total == 0) 1f else done / total.toFloat()
            }
            books = scanned.map { saved[it.id] ?: it } // We merge so it doesn't overwrite the saved.
            // Save the file back (For any new books detected)
            withContext(Dispatchers.IO) {
                JsonStorage.saveAll(books)
            }
            loadingProgress = null
        }

        if (loadingProgress == null){
            ScreenSelector(books)
        }
        else{
            Column (
                modifier = Modifier.padding(30.dp).fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                LoadingProgress(loadingProgress, Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(4.dp)))
            }
        }
    }


    @Composable
    fun LoadingProgress(
        progress: Float?,
        modifier: Modifier = Modifier) {
        progress?.let { value ->
            val smooth by animateFloatAsState(value) //Maybe a bit overkill since it loads fast.
            LinearProgressIndicator(
                progress = {smooth},
                modifier = modifier
            )
        }
    }
}
