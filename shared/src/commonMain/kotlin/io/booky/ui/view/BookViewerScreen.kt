package io.booky.ui.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.booky.model.Book
import io.booky.model.LibraryItem
import java.io.File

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
        Card(onClick = onClick, modifier = Modifier.width(140.dp)) {
            Column {
                ItemCover(item)
                ItemData(item)
            }
        }
    }

    @Composable
    private fun ItemData(item: LibraryItem) {
        Column(Modifier.padding(8.dp)) {
            Text(
                item.title ?: "Unknown",
                style = MaterialTheme.typography.titleSmall,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (item is Book) {
                Text(
                    item.author ?: "Unknown",
                    style = MaterialTheme.typography.bodySmall,
                    minLines = 1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "%.2f".format((item.savedPercentage?.times(100)) ?: 0f) + "%",
                    style = MaterialTheme.typography.bodySmall,
                    minLines = 1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    @Composable
    private fun ItemCover(item: LibraryItem) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            // Placeholder letter first, so it shows while loading or if the image fails
            Text(
                text = item.title?.firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.displayMedium
            )

            // Cover on top, only if the book has one
            item.coverPath?.let { path ->
                AsyncImage(
                    model = File(path),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
