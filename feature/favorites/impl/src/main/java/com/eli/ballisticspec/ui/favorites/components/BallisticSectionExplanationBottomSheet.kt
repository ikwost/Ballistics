package com.eli.ballisticspec.ui.favorites.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.designsystem.ui.util.UiText

data class BallisticSpecSectionParamInfoItem(
    val title: UiText,
    val description: UiText,
    val influence: UiText? = null
)

/**
 * Section parameter explanation modal sheet composable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BallisticSpecSectionExplanationBottomSheet(
    title: String,
    items: List<BallisticSpecSectionParamInfoItem>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    BallisticSpecBottomSheet(
        onDismissRequest = onDismiss,
        title = title,
        maxHeightRatio = 0.75f,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Text(
                            text = item.title.asString(context),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.description.asString(context),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (item.influence != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.label_influence_prefix, item.influence.asString(context)),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticSpecSectionExplanationBottomSheetLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticSpecSectionExplanationBottomSheet(
            title = "Profile Identity Info",
            items = listOf(
                BallisticSpecSectionParamInfoItem(
                    title = UiText.DynamicString("Profile Name"),
                    description = UiText.DynamicString("A unique name identifier for your rifle setup.")
                )
            ),
            onDismiss = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticSpecSectionExplanationBottomSheetDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticSpecSectionExplanationBottomSheet(
            title = "Profile Identity Info",
            items = listOf(
                BallisticSpecSectionParamInfoItem(
                    title = UiText.DynamicString("Profile Name"),
                    description = UiText.DynamicString("A unique name identifier for your rifle setup.")
                )
            ),
            onDismiss = {}
        )
    }
}

