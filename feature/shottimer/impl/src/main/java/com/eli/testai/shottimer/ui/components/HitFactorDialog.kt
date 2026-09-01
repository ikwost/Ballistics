package com.eli.testai.shottimer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.testai.core.designsystem.ui.components.BallisticSpecCard
import com.eli.testai.core.designsystem.ui.components.BallisticSpecSegmentedControl
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
import com.eli.testai.core.model.HitFactorScore
import com.eli.testai.core.model.ScoringPowerFactor
import kotlinx.collections.immutable.persistentListOf
import java.util.Locale

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HitFactorDialog(
    initialTimeSeconds: Double,
    initialShotsCount: Int = 0,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var powerFactor by remember { mutableStateOf(ScoringPowerFactor.MINOR) }
    var aHits by remember { mutableIntStateOf(initialShotsCount) }
    var cHits by remember { mutableIntStateOf(0) }
    var dHits by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var noShoots by remember { mutableIntStateOf(0) }
    var procedurals by remember { mutableIntStateOf(0) }
    val timeSeconds by remember { mutableDoubleStateOf(initialTimeSeconds) }

    val score = remember(powerFactor, aHits, cHits, dHits, misses, noShoots, procedurals, timeSeconds) {
        HitFactorScore(
            powerFactor = powerFactor,
            aHits = aHits,
            cHits = cHits,
            dHits = dHits,
            misses = misses,
            noShoots = noShoots,
            procedurals = procedurals,
            stageTimeSeconds = timeSeconds
        )
    }

    val powerFactorItems = remember {
        persistentListOf(
            ScoringPowerFactor.MINOR to "Minor (5/3/1)",
            ScoringPowerFactor.MAJOR to "Major (5/4/2)"
        )
    }

    BallisticSpecBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.shot_timer_hit_factor_title),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hit Factor Highlight Hero Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "HIT FACTOR",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                    Text(
                        text = String.format(Locale.US, "%.4f", score.hitFactor),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 38.sp),
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Points: ${score.rawPoints}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "•",
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f)
                        )
                        Text(
                            text = String.format(Locale.US, "Time: %.2fs", score.stageTimeSeconds),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Power Factor Segmented Selector
            BallisticSpecSegmentedControl(
                items = powerFactorItems,
                selectedIndex = if (powerFactor == ScoringPowerFactor.MINOR) 0 else 1,
                onItemSelected = { index ->
                    powerFactor = if (index == 0) ScoringPowerFactor.MINOR else ScoringPowerFactor.MAJOR
                },
                itemLabel = { it.second },
                modifier = Modifier.fillMaxWidth()
            )

            // Hit Scoring Counters
            BallisticSpecCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HitCounterRow(
                        label = "A Zone (5 pts)",
                        count = aHits,
                        onIncrement = { aHits++ },
                        onDecrement = { if (aHits > 0) aHits-- },
                        badgeColor = MaterialTheme.colorScheme.primary
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    HitCounterRow(
                        label = if (powerFactor == ScoringPowerFactor.MAJOR) "C Zone (4 pts)" else "C Zone (3 pts)",
                        count = cHits,
                        onIncrement = { cHits++ },
                        onDecrement = { if (cHits > 0) cHits-- },
                        badgeColor = MaterialTheme.colorScheme.tertiary
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    HitCounterRow(
                        label = if (powerFactor == ScoringPowerFactor.MAJOR) "D Zone (2 pts)" else "D Zone (1 pt)",
                        count = dHits,
                        onIncrement = { dHits++ },
                        onDecrement = { if (dHits > 0) dHits-- },
                        badgeColor = MaterialTheme.colorScheme.secondary
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    HitCounterRow(
                        label = "Misses (-10 pts)",
                        count = misses,
                        onIncrement = { misses++ },
                        onDecrement = { if (misses > 0) misses-- },
                        badgeColor = MaterialTheme.colorScheme.error
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    HitCounterRow(
                        label = "No-Shoots (-10 pts)",
                        count = noShoots,
                        onIncrement = { noShoots++ },
                        onDecrement = { if (noShoots > 0) noShoots-- },
                        badgeColor = MaterialTheme.colorScheme.error
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    HitCounterRow(
                        label = "Procedurals (-10 pts)",
                        count = procedurals,
                        onIncrement = { procedurals++ },
                        onDecrement = { if (procedurals > 0) procedurals-- },
                        badgeColor = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        aHits = 0
                        cHits = 0
                        dHits = 0
                        misses = 0
                        noShoots = 0
                        procedurals = 0
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Reset Hits")
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.shot_timer_done))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HitCounterRow(
    label: String,
    count: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    badgeColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = onDecrement,
                enabled = count > 0,
                modifier = Modifier.size(32.dp)
            ) {
                Text(
                    text = "-",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.width(28.dp),
                textAlign = TextAlign.Center
            )
            FilledTonalIconButton(
                onClick = onIncrement,
                modifier = Modifier.size(32.dp)
            ) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Preview(name = "Hit Factor Dialog Light", showBackground = true)
@Composable
private fun HitFactorDialogLightPreview() {
    TestAiTheme(darkTheme = false) {
        HitFactorDialog(
            initialTimeSeconds = 6.80,
            initialShotsCount = 6,
            onDismiss = {}
        )
    }
}
