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
import io.booky.model.LibraryItem

object BookViewerScreen {

    @Composable
    fun Content(items: List<LibraryItem>, onItemClick: (LibraryItem) -> Unit){
        LibraryItemList(items, onItemClick)
    }


    @Composable
    private fun LibraryItemList(items: List<LibraryItem>, onItemClick: (LibraryItem) -> Unit) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ){
            items(items, key = { it.filePath } )
            { item -> LibraryItemCard(item, onClick = {onItemClick(item) })}
        }
    }


    @Composable
    private fun LibraryItemCard(item: LibraryItem, onClick: () -> Unit) {
        Card(onClick = onClick){
            Column(Modifier.padding(12.dp)) {
                Text(item.title?: "Unknown", style = MaterialTheme.typography.titleMedium)
                if (item is Book) Text(item.author?: "Unknown", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
