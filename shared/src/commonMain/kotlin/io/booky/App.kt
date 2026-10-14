package io.booky

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import io.booky.model.Book
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
@Preview
fun App() {
    val scope = rememberCoroutineScope()
    val folder = File("/mnt/HDD2/Archivos/Libros/Literatura/")
    var books by remember { mutableStateOf(emptyList<Book>()) }

    var selectedBook by remember { mutableStateOf<Book?>(null) }
    val book = selectedBook
    if (book == null) {
        Column {
            Button(onClick = { scope.launch { books = loadLibrary(folder)} }) {
                Text("Refresh")
            }
            BookList(books, onBookClick = { selectedBook = it})
        }
    }
    else{
        ReaderScreen(book, onBack = { selectedBook = null })
    }

    /*MaterialTheme {
        //EpubParser.parse("/mnt/HDD2/Archivos/Libros/Literatura/(The Witcher 3) Andrzej Sapkowski - Blood of Elves.epub")
        var showContent by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer)
                .safeContentPadding()
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Button(onClick = { showContent = !showContent }) {
                Text("Click me!")
            }
            AnimatedVisibility(showContent) {
                val greeting = remember { Greeting().greet() }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(painterResource(Res.drawable.compose_multiplatform), null)
                    Text("Compose: $greeting")
                }
            }
        }
    }*/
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
fun ReaderScreen(book: Book, onBack: () -> Unit) {
    val text by produceState<String?>(initialValue = null, book) {
        value = withContext(Dispatchers.IO) {
            runCatching { getTextChapters(book) }
                .getOrElse { "Couldn't open this book: ${it.message}" }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Button(onClick = onBack, modifier = Modifier.padding(8.dp)) {
            Text("Back")
        }

        val content = text
        if (content == null) {
            Text("Loading…", modifier = Modifier.padding(16.dp))
        } else {
            val paragraphs = remember(content) { content.split("\n\n").filter { it.isNotBlank() } }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(paragraphs) { _, paragraph ->
                    Text(paragraph, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
