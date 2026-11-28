package io.booky.ui.reader

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import io.booky.model.ReaderParagraph
import io.booky.model.ReadingPosition
import io.booky.util.pdfGestures
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object ScrollViewer : BookViewer {


    @Composable
    override fun Show(
        content: ReaderContent,
        startPosition: ReadingPosition?,
        onPositionChange: (ReadingPosition) -> Unit,
        barsVisible: Boolean,
    ) {
        when (content) {
            is ReaderContent.Pdf -> ShowPdf(content, startPosition, onPositionChange)
            is ReaderContent.Text -> ShowText(content.paragraphs, startPosition, onPositionChange)
        }
    }

    @Composable
    private fun ShowText(
        content: List<ReaderParagraph>,
        startPosition: ReadingPosition?,
        onPositionChange: (ReadingPosition) -> Unit
    ) {
        val startIndex = content.indexOfFirst { it.id == startPosition?.anchor }
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex.coerceAtLeast(0))

        RestorePosition(startIndex, startPosition, listState)
        ReportPosition(listState, onPositionChange)
        ParagraphList(content, listState)
    }


    @Composable
    private fun ShowPdf(pdf: ReaderContent.Pdf, start: ReadingPosition?, onChange: (ReadingPosition) -> Unit) {
        val startPage = start?.anchor?.toIntOrNull() ?: 0
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = startPage)
        RestorePosition(startPage, start, listState)

        LaunchedEffect(listState) {
            snapshotFlow {
                listState.layoutInfo.visibleItemsInfo.firstOrNull()?.let {
                    ReadingPosition(
                        it.index.toString(),
                        listState.firstVisibleItemScrollOffset / it.size.coerceAtLeast(1).toFloat()
                    )
                }
            }.filterNotNull().collect(onChange)
        }

        BoxWithConstraints(
            Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
        ){
            val viewport = maxWidth
            val pageWidth = minOf(viewport, 720.dp) * pdf.zoom
            val hState = rememberScrollState()

            Box(
                Modifier.fillMaxHeight()
                .pdfGestures(pdf, onPan = { hState.dispatchRawDelta(-it.x); listState.dispatchRawDelta(-it.y) })
                .horizontalScroll(hState)
            ) {
                // widthIn(min = viewport) keeps the pages centered while they're narrower than the window
                Box(Modifier.widthIn(min = viewport).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.width(pageWidth).fillMaxHeight().arrowKeyScroll(listState),
                        contentPadding = PaddingValues(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(pdf.doc.pageCount) { index ->
                            PdfPage(pdf, index, Modifier.fillMaxWidth().aspectRatio(pdf.aspectRatios[index]), ContentScale.FillWidth)
                        }
                    }
                }
            }
        }
    }


    @Composable
    private fun Modifier.arrowKeyScroll(listState: LazyListState): Modifier {
        val scope = rememberCoroutineScope()
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusRequester.requestFocus() }

        return this
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionDown -> { scope.launch { listState.animateScrollBy(100f) }; true }
                    Key.DirectionUp -> { scope.launch { listState.animateScrollBy(-100f) }; true }
                    else -> false
                }
            }
    }


    @Composable
    private fun ParagraphList(content: List<ReaderParagraph>, listState: LazyListState) {
        val scope = rememberCoroutineScope()
        val focusRequester = remember { FocusRequester() }

        LaunchedEffect(Unit) { focusRequester.requestFocus() }

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .fillMaxHeight()
                .focusRequester(focusRequester)
                .focusable()
                .onKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when (event.key) {
                        Key.DirectionDown -> {
                            scope.launch { listState.animateScrollBy(100f) }
                            true
                        }
                        Key.DirectionUp -> {
                            scope.launch { listState.animateScrollBy(-100f) }
                            true
                        }
                        else -> false
                    }
                },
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
    private fun RestorePosition(index: Int, start: ReadingPosition?, listState: LazyListState) {
        LaunchedEffect(index) {
            if (start == null || index < 0) return@LaunchedEffect

            val size = snapshotFlow {
                listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.size
            }.filterNotNull().first()

            listState.scrollToItem(index, (start.fraction * size).toInt())
        }
    }


    @Composable
    private fun ReportPosition(listState: LazyListState, onChange: (ReadingPosition) -> Unit) {
        LaunchedEffect(listState) {
            snapshotFlow {
                listState.layoutInfo.visibleItemsInfo.firstOrNull()?.let {
                    ReadingPosition(
                        it.key as String,
                        listState.firstVisibleItemScrollOffset / it.size.coerceAtLeast(1).toFloat()
                    )
                }
            }.filterNotNull().collect(onChange) // Every half a second.
        }
    }
}
