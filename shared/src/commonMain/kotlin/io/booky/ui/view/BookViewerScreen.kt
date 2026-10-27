package io.booky.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.booky.model.Book

object BookViewerScreen {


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
}