package io.booky.ui.reader

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically

object ReaderAnim {
    const val MS = 250

    val fadeEnter = fadeIn(tween(MS))
    val fadeExit = fadeOut(tween(MS))

    val topEnter = slideInVertically(tween(MS)) { -it } + fadeIn(tween(MS))
    val topExit = slideOutVertically(tween(MS)) { -it } + fadeOut(tween(MS))

    val bottomEnter = slideInVertically(tween(MS)) { it } + fadeIn(tween(MS))
    val bottomExit = slideOutVertically(tween(MS)) { it } + fadeOut(tween(MS))
}
