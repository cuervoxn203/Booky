package io.booky.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import booky.shared.generated.resources.Res
import booky.shared.generated.resources.sticky_menu
import io.booky.IO
import io.booky.model.Book
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource

// Singleton for the main view handler
object Renderer {
    @Composable
    fun MainScreenSelector(books: List<Book>) {
        var selectedBook by remember { mutableStateOf<Book?>(null) }
        val book = selectedBook

        if (book == null) {
            Column {
                BookList(books, onBookClick = { selectedBook = it })
            }
        }
        else {
            ReaderScreen(book, onBack = { selectedBook = null })
        }
    }

    @Composable
    fun BookList(books: List<Book>, onBookClick: (Book) -> Unit) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ){
            items(books, key = { it.filePath } )
            { book -> BookCard(book, onClick = {onBookClick(book) })}
        }
    }

    @Composable
    fun BookCard(book: Book, onClick: () -> Unit) {
        Card(onClick = onClick){
            Column(Modifier.padding(12.dp)) {
                Text(book.title?: "Unknown", style = MaterialTheme.typography.titleMedium)
                Text(book.author?: "Unknown", style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    @Composable
    fun StickyMenuReaderScreen(expanded: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer
            )
        ) {
            Column(){
                if (expanded) {
                    Text("CHAPTER... n")
                } else{
                    Icon(
                        painter = painterResource(Res.drawable.sticky_menu),
                        contentDescription = "Sticky Menu",
                    )
                }
            }
        }
    }

    @Composable
    fun ReaderScreen(book: Book, onBack: () -> Unit) {
        var stickyExpanded by remember { mutableStateOf(false) }

        val paragraphs by produceState<List<AnnotatedString>?>(initialValue = null, book) {
            value = withContext(Dispatchers.IO) {
                runCatching { IO.getTextChapters(book) }
                    .getOrElse { listOf(AnnotatedString("Couldn't open this book: ${it.message}")) }
            }
        }

        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                Button(onClick = onBack, modifier = Modifier.padding(8.dp)) { Text("Back") }

                val content = paragraphs
                if (content == null) {
                    Text("Loading…", modifier = Modifier.padding(16.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(content) { paragraph ->
                            Text(paragraph, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
            StickyMenuReaderScreen(
                stickyExpanded,
                onClick = { stickyExpanded = !stickyExpanded },
                modifier = Modifier.align(Alignment.CenterEnd),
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
}