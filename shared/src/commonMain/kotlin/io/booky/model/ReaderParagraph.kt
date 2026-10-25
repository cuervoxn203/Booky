package io.booky.model

import androidx.compose.ui.text.AnnotatedString

data class ReaderParagraph(
    val id : String,
    val text: AnnotatedString,
    val level: Int = 0,
)
