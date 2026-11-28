package io.booky.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.booky.data.AppSettings
import io.booky.model.Book
import io.booky.data.JsonStorage
import io.booky.parser.epub.EpubParser.readParagraphs
import io.booky.model.LibraryItem
import io.booky.model.ReaderParagraph
import io.booky.pdfEngine
import io.booky.reader.ReaderViewerType
import io.booky.util.toLocalFile
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.time.Duration.Companion.seconds


@Composable
fun ReaderScreen(items: List<LibraryItem>, item: LibraryItem, onBack: () -> Unit) {
    PeriodicalSavingEffect(item, items)

    val content = rememberContent(item)
    val viewerType = AppSettings.readerType
    var showBars by remember { mutableStateOf(false) }

    if (content == null) {
        LoadingText()
    } else {
        val start = remember(viewerType) { (item as? Book)?.savedPosition }
        var percentage by remember { mutableFloatStateOf((item as? Book)?.savedPercentage ?: 0f) }

        Box(
            Modifier.fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { showBars = !showBars } },
            contentAlignment = Alignment.TopCenter
        ) {
            viewerType.viewer.Show(content, start,
                onPositionChange = { pos ->
                    percentage = content.percentageOf(pos)
                    (item as? Book)?.let {
                        it.savedPosition = pos
                        it.savedPercentage = percentage
                    }
                },
                barsVisible = showBars)

            // Thin line, only while the bars are hidden
            AnimatedVisibility(
                visible = !showBars,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = ReaderAnim.fadeEnter,
                exit = ReaderAnim.fadeExit
            ) {
                LinearProgressIndicator(
                    progress = { percentage },
                    modifier = Modifier.fillMaxWidth().height(6.dp)
                )
            }

            AnimatedVisibility(
                visible = showBars,
                modifier = Modifier.align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing
                        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
                enter = ReaderAnim.topEnter,
                exit = ReaderAnim.topExit
            ) {
                ReaderTopBar(
                    title = item.displayTitle,
                    viewerIcon = viewerType.icon,
                    onBack = onBack,
                    onNextViewer = {
                        val all = ReaderViewerType.entries
                        AppSettings.readerType = all[(viewerType.ordinal + 1) % all.size]
                    },
                    actions = {
                        if (content is ReaderContent.Pdf) {
                            IconButton(onClick = { content.zoomOut() }) { Icon(Icons.Filled.Remove, "Zoom out") }
                            IconButton(onClick = { content.zoomIn() }) { Icon(Icons.Filled.Add, "Zoom in") }
                        }
                    }
                )
            }

            /*AnimatedVisibility(
                visible = showBars,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = ReaderAnim.bottomEnter,
                exit = ReaderAnim.bottomExit
            ) {
                ReaderBottomBar(percentage)
            }*/
        }
    }
}


@Composable
fun ReaderTopBar(
    title: String,
    viewerIcon: ImageVector,
    onBack: () -> Unit,
    onNextViewer: () -> Unit,
    actions: @Composable () -> Unit = {}
) {
    Surface(tonalElevation = 3.dp) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(title, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            actions()
            IconButton(onClick = onNextViewer) {
                Icon(viewerIcon, contentDescription = "Choose viewer")
            }
        }
    }
}


@Composable
fun ReaderBottomBar(percentage: Float) {
    Surface(tonalElevation = 3.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("${(percentage * 100).toInt()}%")
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { percentage }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun PeriodicalSavingEffect(item: LibraryItem, items: List<LibraryItem>) {
    LaunchedEffect(item) {
        // Periodical saves to avoid losing progress on bad close, crash, etc.
        while (true) {
            delay(30.seconds)
            JsonStorage.saveAll(items)
        }
    }
}

@Composable
fun rememberContent(item: LibraryItem): ReaderContent? {
    if (item !is Book) return null
    val content by produceState<ReaderContent?>(null, item) {
        // Set only when we made a cache copy. On desktop, `local` is the user's real file.
        var cacheCopy: File? = null

        value = withContext(Dispatchers.IO) {
            runCatching {
                val local = PlatformFile(item.filePath)
                    .toLocalFile("${item.id}.${item.format}")
                if (item.filePath.startsWith("content:")) cacheCopy = local

                if (item.format == "pdf") ReaderContent.Pdf(pdfEngine.open(local.absolutePath))
                else ReaderContent.Text(readParagraphs(local.absolutePath))
            }.getOrElse {
                ReaderContent.Text(listOf(ReaderParagraph("-1:-1",
                    AnnotatedString("Couldn't open this book: ${it.message}"))))
            }
        }

        awaitDispose {
            (value as? ReaderContent.Pdf)?.doc?.close() // close first, then delete
            cacheCopy?.delete()
        }
    }
    return content
}


@Composable
fun PdfPage(pdf: ReaderContent.Pdf, index: Int, modifier: Modifier, contentScale: ContentScale) {
    BoxWithConstraints(modifier) {
        val widthPx = ((constraints.maxWidth + 127) / 128) * 128
        val bitmap by produceState<ImageBitmap?>(null, pdf, index, widthPx) {
            value = pdf.renderPage(index, widthPx)
        }
        bitmap?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = contentScale) }
    }
}


@Composable
fun LoadingText() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Loading…")
    }
}
