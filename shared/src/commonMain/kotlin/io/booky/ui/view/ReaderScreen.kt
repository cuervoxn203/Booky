package io.booky.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.State as ComposeState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import booky.shared.generated.resources.Res
import booky.shared.generated.resources.sticky_menu
import io.booky.IO
import io.booky.ProgressCalculator
import io.booky.model.Book
import io.booky.model.JsonStorage
import io.booky.model.LibraryItem
import io.booky.model.ReaderParagraph
import io.booky.model.ReadingPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

object ReaderScreen {


    @Composable
    fun MainReaderScreen(items: List<LibraryItem>, item: LibraryItem, onBack: () -> Unit) {
        PeriodicalSavingEffect(item, items)

        var stickyExpanded by remember { mutableStateOf(false) }
        val paragraphs = rememberParagraphs(item)

        Column(Modifier.fillMaxSize()) {
            Button(onClick = onBack, modifier = Modifier.padding(8.dp)) { Text("Back") }

            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                if (paragraphs == null) {
                    Text("Loading…", Modifier.padding(16.dp))
                } else {
                    val viewer = ScrollViewer
                    ReaderContent(
                        item, paragraphs, viewer, stickyExpanded,
                        onToggleSticky = { stickyExpanded = !stickyExpanded }
                    )
                }
            }
        }
    }


    @Composable
    private fun BoxScope.ReaderContent(
        item: LibraryItem,
        content: List<ReaderParagraph>,
        viewer: BookViewer,
        stickyExpanded: Boolean,
        onToggleSticky: () -> Unit
    ) {
        val start = remember { (item as? Book)?.savedPosition }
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
    private fun PeriodicalSavingEffect(item: LibraryItem, items: List<LibraryItem>) {
        LaunchedEffect(item) {
            // Periodical saves to avoid losing progress on bad close, crash, etc.
            while (true) {
                delay(30.seconds)
                JsonStorage.saveAll(items)
            }
        }
    }


    @Composable
    private fun rememberParagraphs(item: LibraryItem): List<ReaderParagraph>? {
        if (item is Book){
            val paragraphs by produceState<List<ReaderParagraph>?>(null, item) {
                value = withContext(Dispatchers.IO) {
                    runCatching { IO.getParagraphs(item) }
                        .getOrElse { listOf(ReaderParagraph("-1:-1",
                            AnnotatedString("Couldn't open this book: ${it.message}"))) }
                }
            }
            return paragraphs
        }
        return null // Leave null for now
    }


    @Composable
    private fun StickyMenuReaderScreen(currentPercentage: Float, expanded: Boolean,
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
}
