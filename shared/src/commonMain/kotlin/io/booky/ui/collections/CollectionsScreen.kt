package io.booky.ui.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.booky.manager.CollectionManager
import io.booky.manager.LibraryManager
import io.booky.model.ItemCollection
import io.booky.model.LibraryItem
import io.booky.ui.library.LibraryItemCard
import java.io.File
import java.util.UUID

@Composable
fun CollectionsContent(
    libraryManager: LibraryManager,
    collectionManager: CollectionManager,
    onItemClick: (LibraryItem) -> Unit,
    ){
    var openCollectionId by remember { mutableStateOf<String?>(null) }
    val openCollection = collectionManager.items.find { it.id == openCollectionId }

    if (openCollection == null) {
        CollectionList(
            libraryManager.items,
            collectionManager.items,
            collectionManager::add,
            onCollectionClick = {openCollectionId = it.id})
    } else{
        CollectionDetail(
            collectionManager = collectionManager,
            openCollection,
            libraryManager,
            onItemClick,
            onBack = { openCollectionId = null },
        )
    }
}


@Composable
fun CollectionDetail(
    collectionManager: CollectionManager,
    collection: ItemCollection,
    libraryManager: LibraryManager,
    onItemClick: (LibraryItem) -> Unit,
    onBack: () -> Unit
) {
    val allItems = libraryManager.items
    val items = remember(collection, allItems) {
        allItems.filter { it.id in collection.itemIds }
    }
    var menuOpen by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(collection.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions= {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More Options")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text("Rename") }, onClick = { menuOpen = false; showRename = true })
                        DropdownMenuItem(text = { Text("Edit Content") }, onClick = { menuOpen = false; showEdit = true })
                        DropdownMenuItem(text = { Text("Delete") }, onClick = { menuOpen = false; showDelete = true })
                    }
                }
            )
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(padding)
        ) {
            items(items, key = { it.id }) { item ->
                LibraryItemCard(item, libraryManager, onClick = { onItemClick(item) })
            }
        }
    }
    if (showRename) {
        RenameDialog(
            currentName = collection.name,
            onDismiss = { showRename = false },
            onConfirm = { newName ->
                collectionManager.update(collection.copy(name = newName))
                showRename = false
            }
        )
    }

    if (showEdit) {
        ItemPickerSheet(
            items = allItems,
            initialName = collection.name,
            initialSelected = collection.itemIds.toSet(),
            confirmLabel = "Save",
            onDismiss = { showEdit = false },
            onConfirm = { newName, newIds ->
                collectionManager.update(collection.copy(name = newName, itemIds = newIds))
                showEdit = false
            }
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete collection?") },
            text = { Text("The items stay in your library.") },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    collectionManager.delete(collection)
                    onBack()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } }
        )
    }
}


@Composable
fun RenameDialog(currentName: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename collection") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim()) },
                enabled = name.isNotBlank()
            ) { Text("Rename") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}


@Composable
fun CollectionList(
    items: List<LibraryItem>,
    itemCollections: List<ItemCollection>,
    onCollectionCreate: (ItemCollection) -> Unit,
    onCollectionClick: (ItemCollection) -> Unit){
    var showPicker by remember { mutableStateOf(false) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ){
        item { CollectionAddCard(onClick = {showPicker = true}) }

        items(itemCollections, key = { it.id })
        { itemCollection -> CollectionCard(itemCollection,items, onClick = {onCollectionClick(itemCollection)})}
    }

    if (showPicker) {
        ItemPickerSheet(
            items,
            onDismiss = { showPicker = false },
            onConfirm = { name, selected ->
                showPicker = false
                onCollectionCreate(ItemCollection(id= UUID.randomUUID().toString(), name = name, itemIds = selected))
            }
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemPickerSheet(
    items: List<LibraryItem>,
    onDismiss: () -> Unit,
    onConfirm: (String, List<String>) -> Unit,
    initialName: String = "",
    initialSelected: Set<String> = emptySet(),
    confirmLabel: String = "Create"
) {
    var selected by remember { mutableStateOf(initialSelected) }
    var name by remember { mutableStateOf(initialName) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Collection name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )

        LazyColumn(Modifier.weight(1f, fill = false)) {
            items(items, key = { it.id }) { item ->
                val isSelected = item.id in selected
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            selected = if (isSelected) selected - item.id
                            else selected + item.id
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = isSelected, onCheckedChange = null)
                    Text(item.title ?: "Unknown", Modifier.padding(start = 16.dp))
                }
            }
        }
        Button(
            onClick = { onConfirm(name.trim(), selected.toList()) },
            enabled = name.isNotBlank() && selected.isNotEmpty(),
            modifier = Modifier.padding(16.dp)
        ) { Text(confirmLabel) }
    }
}


@Composable
fun CollectionAddCard(onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.width(140.dp)) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add collection",
                    modifier = Modifier.size(48.dp)
                )
            }
            Text("Add Collection", Modifier.padding(8.dp))
        }
    }
}


@Composable
fun CollectionCover(items: List<LibraryItem>) {
    val covers = items.take(4) // only the first four

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .background(MaterialTheme.colorScheme.secondaryContainer)
    ) {
        for (row in 0..1) {
            Row(Modifier.weight(1f)) {
                for (col in 0..1) {
                    val item = covers.getOrNull(row * 2 + col) // null if fewer than 4
                    Box(
                        Modifier.weight(1f).fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        item?.let {
                            // Placeholder letter first, the cover covers it if there is one
                            Text(
                                text = it.title?.firstOrNull()?.uppercase() ?: "?",
                                style = MaterialTheme.typography.titleLarge
                            )
                            it.coverPath?.let { path ->
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = it.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun CollectionCard(collection: ItemCollection, allItems: List<LibraryItem>, onClick: () -> Unit) {
    val items = remember(collection, allItems) {
        allItems.filter { it.id in collection.itemIds }
    }

    Card(onClick = onClick, modifier = Modifier.width(140.dp)) {
        Column {
            CollectionCover(items)
            Text(
                collection.name,
                modifier = Modifier.padding(8.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
