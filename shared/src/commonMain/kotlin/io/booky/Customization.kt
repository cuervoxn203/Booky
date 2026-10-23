package io.booky

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.sp

// Should update this later to user's preferences
fun setTextStyle() : TextStyle {
    return TextStyle(textIndent = TextIndent(firstLine = 24.sp))
}