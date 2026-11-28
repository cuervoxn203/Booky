package io.booky.util

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.pointerInput
import io.booky.ui.reader.ReaderContent

fun Modifier.pdfGestures(
    pdf: ReaderContent.Pdf,
    onPan: ((Offset) -> Unit)? = null, // drag while zoomed in
    onWheel: ((Float) -> Unit)? = null, // plain mouse wheel while zoomed in
): Modifier = this
    .pointerInput(pdf) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            do {
                val event = awaitPointerEvent()
                val zoomChange = event.calculateZoom() // 1f unless two fingers
                val pan = event.calculatePan()
                if (zoomChange != 1f) {
                    pdf.zoomBy(zoomChange)
                    event.changes.forEach { it.consume() }
                } else if (onPan != null && pdf.zoom > 1f && pan != Offset.Zero) {
                    onPan(pan)
                    event.changes.forEach { it.consume() }
                }
            } while (event.changes.any { it.pressed })
        }
    }
    .pointerInput(pdf) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type != PointerEventType.Scroll) continue
                val dy = event.changes.first().scrollDelta.y
                if (event.keyboardModifiers.isCtrlPressed) {
                    pdf.zoomBy(if (dy < 0) 1.1f else 1 / 1.1f)
                    event.changes.forEach { it.consume() }
                } else if (onWheel != null && pdf.zoom > 1f) {
                    onWheel(dy * 60f)
                    event.changes.forEach { it.consume() }
                }
            }
        }
    }