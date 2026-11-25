package io.booky.data

import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.atomicMove
import io.github.vinceglb.filekit.div
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.parent
import io.github.vinceglb.filekit.path
import io.github.vinceglb.filekit.writeString

suspend fun writeAtomic(file: PlatformFile, text: String) {
    val parent = file.parent()

    // Android content URIs: renaming isn't reliable there, so write directly
    if (parent == null || file.path.startsWith("content:")) {
        file.writeString(text)
        return
    }

    // Desktop: temp file first, then swap it in
    val temp = parent / (file.name + ".tmp")
    temp.writeString(text)
    temp.atomicMove(file)
}
