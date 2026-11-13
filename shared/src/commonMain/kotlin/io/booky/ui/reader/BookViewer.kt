package io.booky.ui.reader

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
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

interface BookViewer {

    @Composable
    fun Show(
        content: List<ReaderParagraph>,
        startPosition: ReadingPosition?,
        onPositionChange: (ReadingPosition) -> Unit
    )


    @Composable
    fun readerStyle(level: Int): TextStyle {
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


    fun readerSpacing(level: Int): Pair<Dp, Dp> = when (level) {   // above to below
        1 -> 32.dp to 20.dp
        2 -> 28.dp to 16.dp
        3 -> 24.dp to 12.dp
        4 -> 20.dp to 8.dp
        5, 6 -> 16.dp to 8.dp
        else -> 0.dp to 14.dp
    }
}