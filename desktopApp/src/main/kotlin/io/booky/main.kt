package io.booky

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import booky.shared.generated.resources.Res
import booky.shared.generated.resources.icon
import org.jetbrains.compose.resources.painterResource

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Booky",
        icon = painterResource(Res.drawable.icon)
    ) {
        App()
    }
}