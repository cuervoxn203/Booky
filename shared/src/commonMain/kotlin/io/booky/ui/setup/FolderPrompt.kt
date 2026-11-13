package io.booky.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.launch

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
            Text("Choose Folder", fontWeight = FontWeight.Bold)
        }
    }
}