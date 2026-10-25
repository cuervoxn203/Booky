package io.booky.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import io.booky.model.ReaderParagraph
import io.booky.setTextStyle
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import kotlin.time.Duration.Companion.milliseconds

// Singleton for the main view handler
object Renderer {
    @Composable
    fun MainScreenSelector(books: List<Book>) {
        var selectedBook by remember { mutableStateOf<Book?>(null) }
        val book = selectedBook

        if (book == null) {
            Column {
                BookList(books, onBookClick = { selectedBook = it })
            }
        }
        else {
            ReaderScreen(book, onBack = { selectedBook = null })
        }
    }

    @Composable
    fun BookList(books: List<Book>, onBookClick: (Book) -> Unit) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ){
            items(books, key = { it.filePath } )
            { book -> BookCard(book, onClick = {onBookClick(book) })}
        }
    }

    @Composable
    fun BookCard(book: Book, onClick: () -> Unit) {
        Card(onClick = onClick){
            Column(Modifier.padding(12.dp)) {
                Text(book.title?: "Unknown", style = MaterialTheme.typography.titleMedium)
                Text(book.author?: "Unknown", style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    @Composable
    fun StickyMenuReaderScreen(currentPercentage: Float, expanded: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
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

    @OptIn(FlowPreview::class)
    @Composable
    fun ReaderScreen(book: Book, onBack: () -> Unit) {
        var stickyExpanded by remember { mutableStateOf(false) }

        val paragraphs by produceState<List<ReaderParagraph>?>(initialValue = null, book) {
            value = withContext(Dispatchers.IO) {
                runCatching { IO.getTextChapters(book) }
                    .getOrElse { listOf(ReaderParagraph(
                        id = "-1:-1",
                        text = AnnotatedString("Couldn't open this book: ${it.message}"))) }
            }
        }

        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxSize()) {
                Button(onClick = onBack, modifier = Modifier.padding(8.dp)) { Text("Back") }

                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                )
                {
                    val content = paragraphs
                    if (content == null) {
                        Text("Loading…", modifier = Modifier.padding(16.dp))
                    } else {
                        val startIndex = content.indexOfFirst { it.id == book.savedIndex }
                        val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex.coerceAtLeast(0))
                        val cumulative = remember(content){
                            LongArray(content.size + 1).also{
                                sums -> content.forEachIndexed { index, paragraph ->
                                    sums[index + 1] = sums[index] + paragraph.text.length }
                            }
                        }
                        val percentage by remember(content){
                            derivedStateOf {
                                val total = cumulative.last()
                                when {
                                    total == 0L -> 0f
                                    !listState.canScrollForward -> 1f
                                    else -> cumulative[listState.firstVisibleItemIndex
                                        .coerceIn(0, content.lastIndex)] / total.toFloat()
                                }
                            }
                        }

                        LaunchedEffect(listState) {
                            snapshotFlow {
                                listState.layoutInfo.visibleItemsInfo.firstOrNull()?.key as? String }
                                .filterNotNull()
                                .debounce(500.milliseconds)
                                .collect { id ->
                                    book.savedIndex = id
                                    book.savedPercentage = percentage
                                }
                        }

                        LazyColumn(
                            modifier = Modifier.widthIn(max = 720.dp).fillMaxHeight(),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            state = listState
                        ) {
                            items(content, key = { it.id } ) { paragraph ->
                                val (above, below) = readerSpacing(paragraph.level)
                                Text(paragraph.text,
                                    style = readerStyle(paragraph.level),
                                    modifier = Modifier.fillMaxWidth().padding(top = above, bottom = below)
                                )
                            }
                        }

                        StickyMenuReaderScreen(
                            percentage,
                            stickyExpanded,
                            onClick = { stickyExpanded = !stickyExpanded },
                            modifier = Modifier.align(Alignment.CenterEnd),
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun FolderPrompt(onChosen: (String) -> Unit) {
        val scope = rememberCoroutineScope()

        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("Choose the folder where your books are")
            Button(onClick = {
                scope.launch {
                    val directory = FileKit.openDirectoryPicker()
                    if (directory != null) onChosen(directory.path)
                }
            }) {
                Text("Choose folder")
            }
        }
    }

    @Composable
    private fun readerStyle(level: Int): TextStyle {
        val body = MaterialTheme.typography.bodyLarge.merge(
            TextStyle(fontFamily = FontFamily.Serif, fontSize = 18.sp, lineHeight = 29.sp)
        )
        return when(level){
            1 -> body.merge(TextStyle(fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
            2 -> body.merge(TextStyle(fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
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