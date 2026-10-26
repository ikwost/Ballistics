package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits

data class MirageCard(
    @StringRes val titleRes: Int,
    val speedMphRange: String,
    val representativeMps: Float,
    @StringRes val visualCueRes: Int,
    @StringRes val foliageIndicatorRes: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MirageWindGuideDialog(
    onDismissRequest: () -> Unit,
    onSelectWindSpeedMps: (speedMps: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val cards = listOf(
        MirageCard(
            titleRes = R.string.mirage_boiling_title,
            speedMphRange = "0 - 2 mph (0.0 - 0.9 m/s)",
            representativeMps = 0.5f,
            visualCueRes = R.string.mirage_boiling_optical,
            foliageIndicatorRes = R.string.mirage_boiling_foliage
        ),
        MirageCard(
            titleRes = R.string.mirage_light_title,
            speedMphRange = "3 - 5 mph (1.3 - 2.2 m/s)",
            representativeMps = 1.8f,
            visualCueRes = R.string.mirage_light_optical,
            foliageIndicatorRes = R.string.mirage_light_foliage
        ),
        MirageCard(
            titleRes = R.string.mirage_diagonal_title,
            speedMphRange = "5 - 8 mph (2.2 - 3.6 m/s)",
            representativeMps = 2.9f,
            visualCueRes = R.string.mirage_diagonal_optical,
            foliageIndicatorRes = R.string.mirage_diagonal_foliage
        ),
        MirageCard(
            titleRes = R.string.mirage_horizontal_title,
            speedMphRange = "8 - 12 mph (3.6 - 5.4 m/s)",
            representativeMps = 4.5f,
            visualCueRes = R.string.mirage_horizontal_optical,
            foliageIndicatorRes = R.string.mirage_horizontal_foliage
        ),
        MirageCard(
            titleRes = R.string.mirage_washout_title,
            speedMphRange = "13+ mph (5.8+ m/s)",
            representativeMps = 6.7f,
            visualCueRes = R.string.mirage_washout_optical,
            foliageIndicatorRes = R.string.mirage_washout_foliage
        )
    )

    BallisticSpecBottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.tools_mirage_title),
        modifier = modifier
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(cards, key = { it.titleRes }) { card ->
                BallisticSpecCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onSelectWindSpeedMps(card.representativeMps)
                        onDismissRequest()
                    },
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(card.titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            ) {
                                Text(
                                    text = card.speedMphRange,
                                    style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = stringResource(R.string.mirage_optical_format, stringResource(card.visualCueRes)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = stringResource(R.string.mirage_foliage_format, stringResource(card.foliageIndicatorRes)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

