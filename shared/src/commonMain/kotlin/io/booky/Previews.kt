package io.booky

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import io.booky.ui.view.Renderer

class ProgressProvider : PreviewParameterProvider<Float> {
    override val values = sequenceOf(0f, 0.25f, 0.5f, 1f)
}

@Preview(showBackground = true)
@Composable
fun LoadingProgressPreview(
    @PreviewParameter(ProgressProvider::class) progress: Float
) {
    Renderer.LoadingProgress(progress, Modifier.fillMaxWidth())
}