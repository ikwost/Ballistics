package com.eli.ballisticspec.feature.sniper.ui.components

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits

data class MirageCard(
    val title: String,
    val speedMphRange: String,
    val representativeMps: Float,
    val visualCue: String,
    val foliageIndicator: String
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
            title = "Boiling Mirage (No Value)",
            speedMphRange = "0 - 2 mph (0.0 - 0.9 m/s)",
            representativeMps = 0.5f,
            visualCue = "Heat waves boil vertically straight up with no lateral drift.",
            foliageIndicator = "Dead calm or wind directly parallel to Line of Sight (12h/6h)."
        ),
        MirageCard(
            title = "Light Lean (~60Â° Wave Angle)",
            speedMphRange = "3 - 5 mph (1.3 - 2.2 m/s)",
            representativeMps = 1.8f,
            visualCue = "Waves slant noticeably at ~60Â° angle from horizontal.",
            foliageIndicator = "Breeze felt on face; leaves rustle gently."
        ),
        MirageCard(
            title = "Fast Diagonal (~45Â° Wave Angle)",
            speedMphRange = "5 - 8 mph (2.2 - 3.6 m/s)",
            representativeMps = 2.9f,
            visualCue = "Waves stream steadily at ~45Â° angle across target.",
            foliageIndicator = "Leaves and small twigs in constant motion; light range flags limp."
        ),
        MirageCard(
            title = "Flattened Stream (Horizontal)",
            speedMphRange = "8 - 12 mph (3.6 - 5.4 m/s)",
            representativeMps = 4.5f,
            visualCue = "Waves flattened almost parallel to the ground like flowing water.",
            foliageIndicator = "Small branches move; dust and loose paper raised; flags extended."
        ),
        MirageCard(
            title = "Turbulent Washout (Mirage Disappears)",
            speedMphRange = "13+ mph (5.8+ m/s)",
            representativeMps = 6.7f,
            visualCue = "Optical mirage is completely washed away by turbulent air mixing.",
            foliageIndicator = "Large tree branches sway; wind whistles in ears; umbrellas difficult."
        )
    )

    BallisticSpecBottomSheet(
        onDismissRequest = onDismissRequest,
        title = "Mirage & Foliage Wind Guide",
        modifier = modifier
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(cards) { card ->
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
                                text = card.title,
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
                            text = "Optical: ${card.visualCue}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = "Foliage: ${card.foliageIndicator}",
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

