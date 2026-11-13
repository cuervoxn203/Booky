package io.booky.ui.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import booky.shared.generated.resources.Res
import booky.shared.generated.resources.sticky_menu
import io.booky.reader.ProgressCalculator
import io.booky.model.Book
import io.booky.data.JsonStorage
import io.booky.epub.EpubParser.readParagraphs
import io.booky.model.LibraryItem
import io.booky.model.ReaderParagraph
import io.booky.reader.ReaderViewerType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import kotlin.time.Duration.Companion.seconds


@Composable
fun ReaderScreen(items: List<LibraryItem>, item: LibraryItem, onBack: () -> Unit) {
    PeriodicalSavingEffect(item, items)

    var stickyExpanded by remember { mutableStateOf(false) }
    val paragraphs = rememberParagraphs(item)
    var viewerType by remember { mutableStateOf(ReaderViewerType.Scroll)} // Default to scroll
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = onBack) { Text("Back") }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = {
                // go to the next type in the list, wrapping around
                val all = ReaderViewerType.entries
                viewerType = all[(viewerType.ordinal + 1) % all.size]
            }) { Text(viewerType.label) }
        }

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            if (paragraphs == null) {
                Text("Loading…", Modifier.padding(16.dp))
            } else {
                ReaderContent(
                    item, paragraphs, viewerType.viewer, stickyExpanded,
                    onToggleSticky = { stickyExpanded = !stickyExpanded }
                )
            }
        }
    }
}


@Composable
fun BoxScope.ReaderContent(
    item: LibraryItem,
    content: List<ReaderParagraph>,
    viewer: BookViewer,
    stickyExpanded: Boolean,
    onToggleSticky: () -> Unit
) {
    val start = remember(viewer) { (item as? Book)?.savedPosition }
    val calculator = remember(content) { ProgressCalculator(content) }
    var percentage by remember { mutableFloatStateOf((item as? Book)?.savedPercentage ?: 0f) }

    viewer.Show(content, start) { pos ->
        percentage = calculator.percentageOf(pos)
        (item as? Book)?.let {
            it.savedPosition = pos
            it.savedPercentage = percentage
        }
    }

    StickyMenuReaderScreen(
        percentage, stickyExpanded, onClick = onToggleSticky,
        modifier = Modifier.align(Alignment.CenterEnd)
    )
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
fun rememberParagraphs(item: LibraryItem): List<ReaderParagraph>? {
    if (item is Book){
        val paragraphs by produceState<List<ReaderParagraph>?>(null, item) {
            value = withContext(Dispatchers.IO) {
                runCatching { readParagraphs(item.filePath) }
                    .getOrElse { listOf(ReaderParagraph("-1:-1",
                        AnnotatedString("Couldn't open this book: ${it.message}"))) }
            }
        }
        return paragraphs
    }
    return null // Leave null for now
}


@Composable
fun StickyMenuReaderScreen(currentPercentage: Float, expanded: Boolean,
                                   onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Column(){
            if (expanded) {
                Text("${"%.2f".format(currentPercentage * 100)}%")
            } else{
                Icon(
                    painter = painterResource(Res.drawable.sticky_menu),
                    contentDescription = "Sticky Menu",
                )
            }
        }
    }
}

