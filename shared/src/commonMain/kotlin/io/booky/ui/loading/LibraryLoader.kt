package io.booky.ui.loading

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.booky.data.AppSettings
import io.booky.data.CollectionStorage
import io.booky.data.JsonStorage
import io.booky.data.loadLibrary
import io.booky.manager.CollectionManager
import io.booky.manager.LibraryManager
import io.booky.manager.NetworkManager
import io.booky.ui.ScreenSelector
import io.booky.ui.navigation.Destination
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

@Composable
fun LaunchApp(currentFolder: String) {
    val scope = rememberCoroutineScope()
    val collectionManager = remember {
        CollectionManager { list ->
            scope.launch(Dispatchers.IO) { CollectionStorage.saveAll(list) }
        }
    }
    val libraryManager = remember {
        LibraryManager { list ->
        scope.launch(Dispatchers.IO) { JsonStorage.saveAll(list) }
        }
    }

    val networkManager = remember {
        NetworkManager(libraryManager)
    }

    var loadingProgress by remember { mutableStateOf<Float?>(0f) }
    var refreshCount by remember { mutableIntStateOf(0) } // For refresh
    var destination by remember {mutableStateOf(Destination.Library)}

    // Send the loading to another thread. Only show the main screen when it's done.
    LaunchedEffect(currentFolder, refreshCount){
        try {
            loadingProgress = 0f

            collectionManager.load(CollectionStorage.loadAll())
            val saved = JsonStorage.loadAll()

            // This reads system files directly. Not the save file. So we don't use the load() from the manager.
            val library = loadLibrary(PlatformFile(currentFolder), saved) { done, total ->
                loadingProgress = if (total == 0) 1f else done / total.toFloat()
            }
            libraryManager.replaceAll(library) // Save the file back (For any new books detected)

            loadingProgress = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            println(e)
            // lost permissions
            AppSettings.libraryFolder = null
            AppSettings.libraryBookmark = null
        }
    }

    if (loadingProgress == null){
        ScreenSelector(
            libraryManager,
            collectionManager,
            networkManager,
            destination,
            onDestinationChange= {destination = it},
            onRefresh = { loadingProgress = 0f; refreshCount++ }
            )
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
