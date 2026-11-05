package io.booky.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.booky.model.ReaderParagraph
import io.booky.model.ReadingPosition
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

object ScrollViewer : BookViewer {


    @Composable
    override fun Show(
        content: List<ReaderParagraph>,
        startPosition: ReadingPosition?,
        onPositionChange: (ReadingPosition) -> Unit
    ) {
        val startIndex = content.indexOfFirst { it.id == startPosition?.paragraphId }
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex.coerceAtLeast(0))

        RestorePosition(content, startPosition, listState)
        ReportPosition(listState, onPositionChange)
        ParagraphList(content, listState)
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
    private fun RestorePosition(
        content: List<ReaderParagraph>,
        start: ReadingPosition?,
        listState: LazyListState
    ) {
        LaunchedEffect(content) {
            if (start == null) return@LaunchedEffect
            val index = content.indexOfFirst { it.id == start.paragraphId }
            if (index < 0) return@LaunchedEffect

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
