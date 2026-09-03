package com.eli.testai.feature.sniper.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class MirageCard(
    val title: String,
    val speedMphRange: String,
    val representativeMps: Float,
    val visualCue: String,
    val foliageIndicator: String
)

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
            title = "Light Lean (~60° Wave Angle)",
            speedMphRange = "3 - 5 mph (1.3 - 2.2 m/s)",
            representativeMps = 1.8f,
            visualCue = "Waves slant noticeably at ~60° angle from horizontal.",
            foliageIndicator = "Breeze felt on face; leaves rustle gently."
        ),
        MirageCard(
            title = "Fast Diagonal (~45° Wave Angle)",
            speedMphRange = "5 - 8 mph (2.2 - 3.6 m/s)",
            representativeMps = 2.9f,
            visualCue = "Waves stream steadily at ~45° angle across target.",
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

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = "Mirage & Foliage Wind Guide",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(
                modifier = modifier
                    .fillMaxWidth()
                    .height(380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(cards) { card ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            .clickable {
                                onSelectWindSpeedMps(card.representativeMps)
                                onDismissRequest()
                            }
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
                            Text(
                                text = card.speedMphRange,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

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
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Close")
            }
        }
    )
}
