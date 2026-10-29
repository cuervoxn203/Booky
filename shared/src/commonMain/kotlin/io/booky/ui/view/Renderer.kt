package io.booky.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import io.booky.IO
import io.booky.model.Book
import io.booky.model.JsonStorage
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
    fun ScreenSelector(books: List<Book>) {
        var selectedBook by remember { mutableStateOf<Book?>(null) }
        val book = selectedBook

        if (book == null) {
            Column {
                bookViewerScreen.BookList(books, onBookClick = { selectedBook = it })
            }
        }
        else {
            readerScreen.MainReaderScreen(
                book, onBack = {
                    selectedBook = null
                    JsonStorage.saveAll(books)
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
        var books by remember { mutableStateOf(emptyList<Book>()) }

        // Send the loading to another thread. Only show the main screen when it's done.
        LaunchedEffect(currentFolder){
            loadingProgress = 0f
            books = io.loadLibrary(File(currentFolder)){
                    done, total -> loadingProgress = if (total == 0) 1f else done / total.toFloat()
            }
            // Save on the library folder for now
            withContext(Dispatchers.IO) {
                JsonStorage.saveAll(books)
            }
            loadingProgress = null
        }

        if (loadingProgress == null){
            ScreenSelector(books)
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
