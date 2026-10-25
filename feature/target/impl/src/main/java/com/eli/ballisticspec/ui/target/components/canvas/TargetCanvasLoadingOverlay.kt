package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme

/**
 * Minimalist, polished Material 3 Circular Loading Overlay centered in the target canvas.
 */
@Composable
fun TargetCanvasLoadingOverlay(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(48.dp),
            strokeWidth = 3.5.dp,
            strokeCap = StrokeCap.Round,
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TargetCanvasLoadingOverlayPreview() {
    BallisticSpecTheme {
        TargetCanvasLoadingOverlay()
    }
}
