package io.booky

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.tooling.preview.Preview
import io.booky.data.AppSettings
import io.booky.parser.pdf.PdfEngine
import io.booky.ui.loading.LaunchApp
import io.booky.ui.settings.ThemeMode
import io.booky.ui.theme.AppTheme
import io.booky.ui.setup.FolderPrompt

expect val isDesktop: Boolean
expect val pdfEngine: PdfEngine
expect fun plainTextClipEntry(text: String): ClipEntry

@Composable
@Preview
fun App() {
    AppTheme {
        //AppSettings.reset()

        val darkTheme = when (AppSettings.themeMode) {
            ThemeMode.System -> isSystemInDarkTheme()
            ThemeMode.Light -> false
            ThemeMode.Dark -> true
        }
        AppTheme(darkTheme) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                val currentFolder = AppSettings.libraryFolder
                if (currentFolder == null) {
                    Text("No folder selected. Select one to continue.")
                    FolderPrompt("Choose where your library is", onChosen = { AppSettings.libraryFolder = it })
                } else {
                    LaunchApp(currentFolder)
                }
            }
        }
    }
}

