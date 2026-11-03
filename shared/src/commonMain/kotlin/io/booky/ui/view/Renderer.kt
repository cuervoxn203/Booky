package io.booky.ui.view

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.booky.AppSettings
import io.booky.Destination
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
    fun AppNavigation(content: @Composable (Destination) -> Unit) {
        var current by remember { mutableStateOf(Destination.Library) }

        BoxWithConstraints {
            if (maxWidth >= 600.dp) {
                Row {
                    NavigationRail {
                        Destination.entries.forEach { dest ->
                            NavigationRailItem(
                                selected = current == dest,
                                onClick = { current = dest },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label) },
                            )
                        }
                    }
                    Box(Modifier.weight(1f)) { content(current) }
                }

            } else{
                Scaffold(bottomBar = {
                    NavigationBar {
                        Destination.entries.forEach { dest ->
                            NavigationBarItem(
                                selected = current == dest,
                                onClick = { current = dest },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label) },
                            )
                        }
                    }
                }){
                    padding -> Box(Modifier.padding(padding)) { content(current) }
                }
            }
        }
    }


    @Composable
    fun ScreenSelector(items: List<LibraryItem>) {
        var selectedBook by remember { mutableStateOf<LibraryItem?>(null) }
        val item = selectedBook

        if (item == null) {
            Column {
                AppHeader(items.count())
                AppNavigation { destination ->
                    when (destination) {
                        Destination.Library -> bookViewerScreen.Content(items, onItemClick = { selectedBook = it })
                        Destination.Collections -> {}
                        Destination.Settings -> {}
                    }
                }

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
    fun FolderPrompt(msg: String, onChosen: (String) -> Unit) {
        val scope = rememberCoroutineScope()

        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(msg, fontWeight = FontWeight.Bold)
            Button(onClick = {
                scope.launch {
                    val directory = FileKit.openDirectoryPicker()
                    if (directory != null) onChosen(directory.path)
                }
            }) {
                Text(msg, fontWeight = FontWeight.Bold)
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


    @Composable
    private fun AppHeader(bookCount: Int = 0) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
            modifier = Modifier.fillMaxWidth()
        ){
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Booky", style = MaterialTheme.typography.headlineMedium)
                    Text("$bookCount books", style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    text = "Library at " + shortPath(AppSettings.libraryFolder),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic
                    )
                )
            }
        }
    }


    private fun shortPath(path: String?): String {
        if (path == null) return "No folder selected"
        return path
            .replace("\\", "/") // so Windows paths work too
            .split("/")
            .filter { it.isNotEmpty() } // removes empty parts from leading/trailing slashes
            .takeLast(2) // keep only the last two folders
            .joinToString("/", prefix = ".../")
    }
}
