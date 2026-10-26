package com.eli.ballisticspec.ui.favorites.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSegmentedControl
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import kotlinx.collections.immutable.persistentListOf

@Composable
internal fun GyroscopicStabilityAndOpticsSubSection(
    twistDirection: com.eli.ballisticspec.core.model.TwistDirection,
    onTwistDirectionSelected: (com.eli.ballisticspec.core.model.TwistDirection) -> Unit,
    bulletDimensionUnit: com.eli.ballisticspec.core.model.BulletDimensionUnit,
    barrelTwistInches: String,
    onBarrelTwistChange: (String) -> Unit,
    barrelTwistErrorMessage: String? = null,
    bulletLengthInches: String,
    onBulletLengthChange: (String) -> Unit,
    bulletLengthErrorMessage: String? = null,
    stabilityFactor: Float? = null,
    stabilityClassification: com.eli.ballisticspec.core.model.StabilityClassification? = null,
    ssfElevation: String,
    onSsfElevationChange: (String) -> Unit,
    ssfElevationErrorMessage: String? = null,
    ssfWindage: String,
    onSsfWindageChange: (String) -> Unit,
    ssfWindageErrorMessage: String? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Rifling & Bullet Dynamics (Advanced Sniper Parameters)
        Text(
            text = stringResource(R.string.stability_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.twist_direction_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            BallisticSpecSegmentedControl(
                items = persistentListOf(
                    com.eli.ballisticspec.core.model.TwistDirection.RIGHT_HAND,
                    com.eli.ballisticspec.core.model.TwistDirection.LEFT_HAND
                ),
                selectedIndex = if (twistDirection == com.eli.ballisticspec.core.model.TwistDirection.LEFT_HAND) 1 else 0,
                itemLabel = { dir ->
                    if (dir == com.eli.ballisticspec.core.model.TwistDirection.LEFT_HAND) stringResource(R.string.twist_left_hand)
                    else stringResource(R.string.twist_right_hand)
                },
                onItemSelected = { index ->
                    onTwistDirectionSelected(
                        if (index == 1) com.eli.ballisticspec.core.model.TwistDirection.LEFT_HAND
                        else com.eli.ballisticspec.core.model.TwistDirection.RIGHT_HAND
                    )
                }
            )
        }

        BallisticSpecTextField(
            value = barrelTwistInches,
            onValueChange = onBarrelTwistChange,
            label = stringResource(R.string.barrel_twist_label),
            unit = "1:${bulletDimensionUnit.symbol}",
            isNumericOnly = true,
            errorText = barrelTwistErrorMessage,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )

        BallisticSpecTextField(
            value = bulletLengthInches,
            onValueChange = onBulletLengthChange,
            label = stringResource(R.string.bullet_length_label),
            unit = bulletDimensionUnit.symbol,
            isNumericOnly = true,
            errorText = bulletLengthErrorMessage,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )

        // Live Gyroscopic Stability Indicator
        if (stabilityFactor != null && stabilityClassification != null) {
            val badgeColor = when (stabilityClassification) {
                com.eli.ballisticspec.core.model.StabilityClassification.OPTIMAL -> MaterialTheme.colorScheme.primary
                com.eli.ballisticspec.core.model.StabilityClassification.MARGINAL -> MaterialTheme.colorScheme.tertiary
                com.eli.ballisticspec.core.model.StabilityClassification.UNSTABLE -> MaterialTheme.colorScheme.error
            }
            val containerColor = when (stabilityClassification) {
                com.eli.ballisticspec.core.model.StabilityClassification.OPTIMAL -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                com.eli.ballisticspec.core.model.StabilityClassification.MARGINAL -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                com.eli.ballisticspec.core.model.StabilityClassification.UNSTABLE -> MaterialTheme.colorScheme.errorContainer
            }
            val classificationText = when (stabilityClassification) {
                com.eli.ballisticspec.core.model.StabilityClassification.OPTIMAL -> stringResource(R.string.stability_optimal)
                com.eli.ballisticspec.core.model.StabilityClassification.MARGINAL -> stringResource(R.string.stability_marginal)
                com.eli.ballisticspec.core.model.StabilityClassification.UNSTABLE -> stringResource(R.string.stability_unstable)
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = containerColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.stability_title),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = String.format(java.util.Locale.US, "%.2f", stabilityFactor),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeColor
                        )
                    }
                    Text(
                        text = classificationText,
                        style = MaterialTheme.typography.bodySmall,
                        color = badgeColor
                    )
                }
            }
        }

        // Scope Scale Factor (Optics Calibration)
        Text(
            text = stringResource(R.string.section_optics_mounting),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )

        BallisticSpecTextField(
            value = ssfElevation,
            onValueChange = onSsfElevationChange,
            label = stringResource(R.string.ssf_elevation_label),
            isNumericOnly = true,
            errorText = ssfElevationErrorMessage,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )

        BallisticSpecTextField(
            value = ssfWindage,
            onValueChange = onSsfWindageChange,
            label = stringResource(R.string.ssf_windage_label),
            isNumericOnly = true,
            errorText = ssfWindageErrorMessage,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
