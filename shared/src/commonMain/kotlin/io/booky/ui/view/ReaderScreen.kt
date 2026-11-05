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
import io.booky.model.Book
import io.booky.model.JsonStorage
import io.booky.model.LibraryItem
import io.booky.model.ReaderParagraph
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
                    ReaderContent(
                        item, paragraphs, stickyExpanded,
                        onToggleSticky = { stickyExpanded = !stickyExpanded }
                    )
                }
            }
        }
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
    private fun BoxScope.ReaderContent(
        item: LibraryItem,
        content: List<ReaderParagraph>,
        stickyExpanded: Boolean,
        onToggleSticky: () -> Unit
    ) {

        val startIndex = content.indexOfFirst { it.id == item.savedProgress() }
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex.coerceAtLeast(0))
        val percentage = rememberReadingPercentage(content, listState)

        RememberFraction(content, startIndex, listState, item)
        SaveProgressEffect(item, listState, percentage)
        ParagraphList(content, listState)
        StickyMenuReaderScreen(
            percentage.value, stickyExpanded, onClick = onToggleSticky,
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }


    @Composable
    private fun RememberFraction(content: List<ReaderParagraph>,
                                 startIndex: Int,
                                 listState: LazyListState,
                                 item: LibraryItem){
        val startFraction = remember { (item as? Book)?.savedFraction ?: 0f}
        LaunchedEffect(content) {
            if (startIndex < 0) return@LaunchedEffect
            val size = snapshotFlow {
                listState.layoutInfo.visibleItemsInfo.firstOrNull{
                    it.index == startIndex
                }?.size
            }.filterNotNull().first()
            listState.scrollToItem(startIndex, (startFraction * size).toInt()) // Fraction to pixels
        }
    }


    @Composable
    private fun rememberReadingPercentage(content: List<ReaderParagraph>, listState: LazyListState): ComposeState<Float> {
        // The percentage here is actually a value between 0.0 and 1.0. To get actual percentage
        // multiply it by 100.
        val cumulative = remember(content) {
            content.runningFold(0L) { sum, p -> sum + p.text.length }
        }
        return remember(content) {
            derivedStateOf {
                val total = cumulative.last()
                when {
                    total == 0L -> 0f
                    !listState.canScrollForward -> 1f
                    else -> cumulative[listState.firstVisibleItemIndex.coerceIn(0, content.lastIndex)] / total.toFloat()
                }
            }
        }
    }


    @OptIn(FlowPreview::class)
    @Composable
    private fun SaveProgressEffect(item: LibraryItem,
                                   listState: LazyListState,
                                   percentage: ComposeState<Float>) {
        when (item) {
            is Book -> {
                LaunchedEffect(listState) {
                    snapshotFlow {
                        val first = listState.layoutInfo.visibleItemsInfo.firstOrNull()
                        first?.let {
                            Triple(it.key as String, listState.firstVisibleItemScrollOffset, it.size) // Get the offset
                        }
                    }
                        .filterNotNull()
                        .debounce(500.milliseconds)
                        .collect { (id, offset, size) ->
                            item.savedIndex = id
                            item.savedFraction = offset / size.coerceAtLeast(1).toFloat() //pixels to fraction
                            item.savedPercentage = percentage.value
                        }
                }
            }
        }
    }


    @Composable
    private fun ParagraphList(content: List<ReaderParagraph>, listState: LazyListState) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxHeight(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            state = listState
        ) {
            items(content, key = { it.id }) { paragraph ->
                val (above, below) = readerSpacing(paragraph.level)
                Text(
                    paragraph.text,
                    style = readerStyle(paragraph.level),
                    modifier = Modifier.fillMaxWidth().padding(top = above, bottom = below)
                )
            }
        }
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


    @Composable
    private fun readerStyle(level: Int): TextStyle {
        val body = MaterialTheme.typography.bodyLarge.merge(
            TextStyle(fontFamily = FontFamily.Serif, fontSize = 18.sp, lineHeight = 29.sp)
        )
        return when(level){
            1 -> body.merge(TextStyle(fontSize = 32.sp, lineHeight = 40.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
            2 -> body.merge(TextStyle(fontSize = 26.sp, lineHeight = 34.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
            3 -> body.merge(TextStyle(fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold))
            4 -> body.merge(TextStyle(fontSize = 19.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold))
            5, 6 -> body.merge(TextStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
            else -> body
        }
    }


    private fun readerSpacing(level: Int): Pair<Dp, Dp> = when (level) {   // above to below
        1 -> 32.dp to 20.dp
        2 -> 28.dp to 16.dp
        3 -> 24.dp to 12.dp
        4 -> 20.dp to 8.dp
        5, 6 -> 16.dp to 8.dp
        else -> 0.dp to 14.dp
    }
}
