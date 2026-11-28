package io.booky.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.rememberCoroutineScope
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
import io.booky.data.coversFolder
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.extension
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File


@Composable
fun LibraryContent(libraryManager: LibraryManager, onItemClick: (LibraryItem) -> Unit, onRefresh: () -> Unit){
    Column(Modifier.fillMaxSize()) {
        LibraryToolsBar(onRefresh)
        LibraryItemList(libraryManager, onItemClick, Modifier.weight(1f))
    }
}


@Composable
fun LibraryItemList(libraryManager: LibraryManager, onItemClick: (LibraryItem) -> Unit, modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        modifier = modifier,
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
fun LibraryToolsBar(onRefresh: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onRefresh) {
            Icon(Icons.Default.Refresh, contentDescription = "Refresh library")
        }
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
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(item.customTitle ?: item.title ?: "") }
    var author by remember { mutableStateOf((item as? Book)?.let { it.customAuthor ?: it.author } ?: "") }
    var customCover by remember { mutableStateOf(item.customCover) }

    val coverPicker = rememberFilePickerLauncher(type = FileKitType.Image) { file ->
        if (file != null) scope.launch {
            customCover = withContext(Dispatchers.IO) { importCover(file, item.id) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Cover preview: the custom one if there is one, otherwise the original
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .width(80.dp)
                            .aspectRatio(2f / 3f)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(title.firstOrNull()?.uppercase() ?: "?")
                        (customCover ?: item.coverPath)?.let { path ->
                            AsyncImage(
                                model = File(path),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column(Modifier.padding(start = 16.dp)) {
                        TextButton(onClick = { coverPicker.launch() }) { Text("Change cover") }
                        if (customCover != null) {
                            TextButton(onClick = { customCover = null }) { Text("Reset cover") }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    trailingIcon = {
                        if (title != (item.title ?: "")) {
                            IconButton(onClick = { title = item.title ?: "" }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Reset title")
                            }
                        }
                    }
                )
                if (item is Book) {
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text("Author") },
                        singleLine = true,
                        trailingIcon = {
                            if (author != (item.author ?: "")) {
                                IconButton(onClick = { author = item.author ?: "" }) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Reset author")
                                }
                            }
                        }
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
                            customAuthor = author.trim().takeIf { it.isNotBlank() && it != item.author },
                            customCover = customCover
                        )
                        else -> item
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
            text = item.displayTitle.firstOrNull()?.uppercase() ?: "?",
            style = MaterialTheme.typography.displayMedium
        )

        // Cover on top, only if the book has one
        item.displayCover?.let { path ->
            AsyncImage(
                model = File(path),
                contentDescription = item.displayTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}


suspend fun importCover(picked: PlatformFile, itemId: String): String {
    val extension = picked.extension.ifEmpty { "jpg" }
    val target = File(coversFolder(), "$itemId-custom.$extension")
    target.writeBytes(picked.readBytes())
    return target.path
}

