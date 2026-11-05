package io.booky.ui.view

import androidx.compose.runtime.Composable
import io.booky.model.ReaderParagraph
import io.booky.model.ReadingPosition

interface BookViewer {

    @Composable
    fun Show(
        content: List<ReaderParagraph>,
        startPosition: ReadingPosition?,
        onPositionChange: (ReadingPosition) -> Unit
    )

}