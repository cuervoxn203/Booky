package io.booky.ui.library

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.booky.manager.LibraryManager
import io.booky.model.Book
import io.booky.model.LibraryItem
import java.io.File


@Composable
fun LibraryContent(libraryManager: LibraryManager, onItemClick: (LibraryItem) -> Unit){
    LibraryItemList(libraryManager, onItemClick)
}


@Composable
fun LibraryItemList(libraryManager: LibraryManager, onItemClick: (LibraryItem) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ){
        items(libraryManager.items, key = { it.filePath } )
        { item -> LibraryItemCard(item, libraryManager, onClick = {onItemClick(item) })}
    }
}


@Composable
fun LibraryItemCard(item: LibraryItem, libraryManager: LibraryManager, onClick: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }

    Card(onClick = onClick, modifier = Modifier.width(140.dp)) {
        Box{
            Column {
                LibraryItemCover(item)
                LibraryItemData(item)
            }
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.align(Alignment.TopEnd)
                    .padding(4.dp)
                    .background(Color.Black.copy(alpha = 0.4f), shape = CircleShape)
            ){
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "Edit",
                    tint = Color.White
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Edit details") },
                        onClick = { menuOpen = false; showEdit = true }
                    )
                }
            }
            if (showEdit) {
                EditItemDialog(
                    item = item,
                    onDismiss = { showEdit = false },
                    onConfirm = { edit ->
                        libraryManager.update(edit)
                        showEdit = false
                    }
                )
            }
        }
    }
}


@Composable
fun EditItemDialog(item: LibraryItem, onDismiss: () -> Unit, onConfirm: (LibraryItem) -> Unit) {
    var title by remember { mutableStateOf(item.customTitle ?: item.title ?: "") }
    var author by remember { mutableStateOf((item as? Book)?.let { it.customAuthor ?: it.author } ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true
                )
                if (item is Book) {
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text("Author") },
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val updated = when (item) {
                        is Book -> item.copy(
                            customTitle = title.trim().takeIf { it != item.title },
                            customAuthor = author.trim().takeIf { it.isNotBlank() && it != item.author }
                        )
                        else -> item // no other types yet
                    }
                    onConfirm(updated)
                },
                enabled = title.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}


@Composable
fun LibraryItemData(item: LibraryItem) {
    Column(Modifier.padding(8.dp)) {
        Text(
            item.displayTitle,
            style = MaterialTheme.typography.titleSmall,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (item is Book) {
            Text(
                item.displayAuthor,
                style = MaterialTheme.typography.bodySmall,
                minLines = 1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "%.2f".format((item.savedPercentage.times(100))) + "%",
                style = MaterialTheme.typography.bodySmall,
                minLines = 1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


@Composable
fun LibraryItemCover(item: LibraryItem) {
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

