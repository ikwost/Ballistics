package com.eli.ballisticspec.core.ui.components.picker

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet

/**
 * Modal explanation bottom sheet displaying parameter definitions, formula references, and unit guides.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BallisticParameterExplanationBottomSheet(
    explanation: ParameterExplanation,
    onDismiss: () -> Unit,
    activeSelectedItem: Any? = null
) {
    val context = LocalContext.current
    val titleText = explanation.title.asString(context)

    BallisticSpecBottomSheet(
        onDismissRequest = onDismiss,
        title = titleText,
        maxHeightRatio = 0.50f
    ) {
        ParameterExplanationContentView(
            explanation = explanation,
            activeSelectedItem = activeSelectedItem
        )
    }
}

