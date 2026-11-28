package io.booky.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.booky.isDesktop
import io.booky.model.ReaderParagraph
import io.booky.model.ReadingPosition
import io.booky.util.pdfGestures
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

object PageViewer : BookViewer {

    @Composable
    override fun Show(
        content: ReaderContent,
        startPosition: ReadingPosition?,
        onPositionChange: (ReadingPosition) -> Unit,
        barsVisible: Boolean
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        val isHovered by interactionSource.collectIsHoveredAsState()

        BoxWithConstraints(
            Modifier.fillMaxSize()
                .padding(start = 16.dp)
                .hoverable(interactionSource)
                .windowInsetsPadding(WindowInsets.safeDrawing
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.TopCenter) {

            when (content){
                is ReaderContent.Text -> ShowText(content, startPosition, onPositionChange, isHovered, barsVisible)
                is ReaderContent.Pdf -> {
                    ShowPdf(content, startPosition, onPositionChange, isHovered, barsVisible)
                }
            }
        }
    }


    @Composable
    private fun ShowPdf(
        pdf: ReaderContent.Pdf,
        start: ReadingPosition?,
        onChange: (ReadingPosition) -> Unit,
        isHovered: Boolean,
        barsVisible: Boolean,) {
        val count = pdf.doc.pageCount
        val startPage = (start?.page ?: 0).coerceIn(0, count - 1)
        val pagerState = rememberPagerState(initialPage = startPage) { count }

        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.currentPage }
                .drop(1)
                .collect { onChange(ReadingPosition(it.toString())) }
        }

        PagerNavigation(pagerState, isHovered, barsVisible, sliderLabel = { "Page ${it + 1}" }) {
            HorizontalPager(pagerState, Modifier.fillMaxSize(), userScrollEnabled = pdf.zoom <= 1f) { index ->
                BoxWithConstraints(
                    Modifier.fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing
                            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                ) {
                    val pageWidth = maxWidth * pdf.zoom
                    val pageHeight = maxHeight * pdf.zoom
                    val hState = rememberScrollState()
                    val vState = rememberScrollState()

                    Box(
                        Modifier.fillMaxSize()
                            .pdfGestures(
                                pdf,
                                onPan = { hState.dispatchRawDelta(-it.x); vState.dispatchRawDelta(-it.y) },
                                onWheel = { vState.dispatchRawDelta(it) },
                            )
                            .verticalScroll(vState, enabled = false)
                            .horizontalScroll(hState, enabled = false)
                    ) {
                        PdfPage(pdf, index, Modifier.size(pageWidth, pageHeight), ContentScale.Fit)
                    }
                }
            }
        }
    }


    @Composable
    private fun BoxWithConstraintsScope.ShowText(
        content: ReaderContent.Text,
        startPosition: ReadingPosition?,
        onPositionChange: (ReadingPosition) -> Unit,
        isHovered: Boolean,
        barsVisible: Boolean,
    ) {
        val pageWidth = minOf(maxWidth, 720.dp) - 48.dp
        val pageHeight = maxHeight - 32.dp
        val styles = (0..6).map { readerStyle(it) }

        // Split the book into pages. Redone if the screen size changes.
        val result = rememberPages(content.paragraphs, styles, pageWidth, pageHeight)
        val pages = result.pages
        val startFound = startPosition == null || pages.any { page -> page.any { it.id == startPosition.anchor } }

        if (pages.isEmpty() || !(startFound || result.done)) {
            LoadingText()
        } else {
            key(pages) { PagerContent(pages, styles, startPosition, onPositionChange, pageWidth, isHovered, barsVisible) }
        }
    }


    @Composable
    private fun PageSlider(
        pagerState: PagerState,
        label: (Int) -> String,
        modifier: Modifier = Modifier
    ) {
        val scope = rememberCoroutineScope()
        val last = pagerState.pageCount - 1
        if (last < 1) return

        var dragging by remember { mutableStateOf(false) }

        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedVisibility(
                visible = dragging,
                enter = ReaderAnim.fadeEnter,
                exit = ReaderAnim.fadeExit
            ){
                Surface(
                    modifier= Modifier.padding(12.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 4.dp
                ) {
                    Text(
                        label(pagerState.currentPage),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                tonalElevation = 4.dp
            ) {
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                    Slider(
                        value = pagerState.currentPage.toFloat(),
                        onValueChange = {
                            dragging = true
                            scope.launch { pagerState.scrollToPage(it.roundToInt()) }
                        },
                        onValueChangeFinished = { dragging = false },
                        valueRange = 0f..last.toFloat(),
                        modifier = Modifier.height(28.dp).padding(horizontal = 16.dp),
                        thumb = {
                            Box(
                                Modifier
                                    .size(if (dragging) 18.dp else 14.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                            )
                        },
                        track = { state ->
                            val fraction = state.value / state.valueRange.endInclusive
                            Box(
                                Modifier.fillMaxWidth().height(4.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f))
                            ) {
                                Box(
                                    Modifier.fillMaxWidth(fraction).fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    )
                }
            }
        }
    }


    @Composable
    private fun PagerNavigation(
        pagerState: PagerState,
        isHovered: Boolean,
        barsVisible: Boolean,
        sliderLabel: (Int) -> String,
        content: @Composable BoxScope.() -> Unit,
    ) {
        val scope = rememberCoroutineScope()
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusRequester.requestFocus() }

        Box(
            Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .focusable()
                .pointerInput(pagerState) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        val up = waitForUpOrCancellation() ?: return@awaitEachGesture // null = it was a swipe

                        val third = size.width / 3
                        val step = when {
                            up.position.x < third -> -1
                            up.position.x > size.width - third -> 1
                            else -> return@awaitEachGesture // middle. don't consume, ReaderScreen toggles the bars
                        }
                        up.consume() // side tap. handled here, bars stay as they are
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + step) }
                    }
                }
                .onKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when (event.key) {
                        Key.DirectionRight -> {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            true
                        }
                        Key.DirectionLeft -> {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            true
                        }
                        else -> false
                    }
                }
        ) {
            content()
            AnimatedVisibility(
                visible = barsVisible,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 36.dp),
                enter = ReaderAnim.bottomEnter,
                exit = ReaderAnim.bottomExit
            ) {
                PageSlider(pagerState, label = sliderLabel, modifier = Modifier.padding(horizontal = 24.dp))
            }
            if (isDesktop) DesktopNavigation(scope, pagerState, isHovered && !barsVisible)
        }
    }


    @Composable
    private fun PagerContent(
        pages: List<List<ReaderParagraph>>,
        styles: List<TextStyle>,
        startPosition: ReadingPosition?,
        onPositionChange: (ReadingPosition) -> Unit,
        pageWidth: Dp,
        isHovered: Boolean,
        barsVisible: Boolean,
    ) {
        // Find the page that contains the saved paragraph
        val startPage = pages.indexOfFirst { page -> page.any { it.id == startPosition?.anchor } }
        val pagerState = rememberPagerState(initialPage = startPage.coerceAtLeast(0)) { pages.size }

        PagerNavigation(pagerState, isHovered, barsVisible,
            sliderLabel = { i ->
                val chapter = (i downTo 0).firstNotNullOfOrNull { p ->
                    pages[p].lastOrNull { it.level in 1..2 }?.text?.toString()
                }
                "Page ${i + 1}" + (chapter?.let { " · $it" } ?: "")
            }) {
            Pager(pages, pagerState, styles, onPositionChange, pageWidth)
        }
    }


    @Composable
    private fun BoxScope.DesktopNavigation(
        scope: CoroutineScope,
        pagerState: PagerState,
        visible: Boolean,
    ) {
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomStart),
            enter = slideInHorizontally(tween(ReaderAnim.MS)) { -it } + ReaderAnim.fadeEnter,
            exit = slideOutHorizontally(tween(ReaderAnim.MS)) { -it } + ReaderAnim.fadeExit
        ){
            IconButton(
                onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Page")
            }
        }

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomEnd),
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut()
        ){
            IconButton(
                onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Page")
            }
        }
    }


    // Each page is just a list of paragraphs
    private suspend fun paginate(
        content: List<ReaderParagraph>,
        styles: List<TextStyle>,
        measurer: TextMeasurer,
        density: Density,
        width: Dp,
        height: Dp,
        onPage: (List<ReaderParagraph>) -> Unit
    ) {
        val widthPx = with(density) { width.roundToPx() }
        val heightPx = with(density) { height.roundToPx() }

        var current = mutableListOf<ReaderParagraph>()
        var used = 0

        for (p in content) {
            currentCoroutineContext().ensureActive() // stops early if the size changed (rotation)

            var part = p
            while (true) {
                val style = styles[part.level.coerceIn(0, 6)]
                val (above, below) = readerSpacing(part.level)
                val spacing = with(density) { (above + below).roundToPx() }
                val layout = measurer.measure(part.text, style, constraints = Constraints(maxWidth = widthPx))
                val h = layout.size.height + spacing

                // Fits: place it and move on
                if (used + h <= heightPx) {
                    current.add(part); used += h
                    break
                }

                // Doesn't fit: how many lines would fit?
                val room = heightPx - used - spacing
                var lines = 0
                while (lines < layout.lineCount && layout.getLineBottom(lines) <= room) lines++

                if (lines >= 2 && lines < layout.lineCount) {
                    // Split: first lines stay here, the rest continues on a new page
                    val cut = layout.getLineEnd(lines - 1)
                    current.add(part.copy(text = part.text.subSequence(0, cut)))
                    onPage(current); current = mutableListOf(); used = 0
                    part = part.copy(text = part.text.subSequence(cut, part.text.length))
                } else if (current.isNotEmpty()) {
                    // Too little room to split: close the page and retry on an empty one
                    onPage(current); current = mutableListOf(); used = 0
                } else {
                    // Empty page and still can't split: place it as is
                    current.add(part); used += h
                    break
                }
            }
        }
        if (current.isNotEmpty()) onPage(current)
    }


    @Composable
    private fun Pager(
        pages: List<List<ReaderParagraph>>,
        pagerState: PagerState,
        styles: List<TextStyle>,
        onPositionChange: (ReadingPosition) -> Unit,
        pageWidth: Dp
    ) {
        // Report the first paragraph of the current page
        LaunchedEffect(pagerState, pages) {
            snapshotFlow { pagerState.currentPage }
                .drop(1)   // ignore the initial page, only react to page turns
                .collect { index ->
                    pages.getOrNull(index)?.firstOrNull()?.let {
                        onPositionChange(ReadingPosition(it.id))
                    }
                }
        }

        HorizontalPager(pagerState, Modifier.fillMaxSize()) { index ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter){
                Column(Modifier.width(pageWidth).padding(vertical = 16.dp)) {
                    for (p in pages[index]) {
                        val (above, below) = readerSpacing(p.level)
                        Text(
                            p.text,
                            style = styles[p.level.coerceIn(0, 6)],
                            modifier = Modifier.fillMaxWidth().padding(top = above, bottom = below)
                        )
                    }
                }
            }
        }
    }


    @Composable
    private fun rememberPages(
        content: List<ReaderParagraph>,
        styles: List<TextStyle>,
        width: Dp,
        height: Dp
    ): Pagination {
        val density = LocalDensity.current
        val fontResolver = LocalFontFamilyResolver.current
        val direction = LocalLayoutDirection.current
        val result = remember(content, width, height) { Pagination() }

        LaunchedEffect(result) {
            withContext(Dispatchers.Default) {
                val measurer = TextMeasurer(fontResolver, density, direction)
                paginate(content, styles, measurer, density, width, height) { result.pages.add(it) }
            }
            result.done = true
        }
        return result
    }


    private class Pagination {
        val pages = mutableStateListOf<List<ReaderParagraph>>()
        var done by mutableStateOf(false)
    }
}
