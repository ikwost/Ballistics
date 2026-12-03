package com.eli.ballisticspec.feature.hitfactor.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecIconButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSegmentedControl
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTopAppBar
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticBackground
import com.eli.ballisticspec.core.model.HitFactorScore
import com.eli.ballisticspec.core.model.ScoringPowerFactor
import com.eli.ballisticspec.feature.hitfactor.ui.components.HitFactorHeroCard
import com.eli.ballisticspec.feature.hitfactor.ui.components.HitFactorPenaltiesCard
import com.eli.ballisticspec.feature.hitfactor.ui.components.HitFactorScoringCard
import com.eli.ballisticspec.feature.hitfactor.ui.components.HitFactorStageTimeCard
import com.eli.ballisticspec.feature.hitfactor.ui.components.HitFactorTacticalCard
import kotlinx.collections.immutable.persistentListOf
import dev.zacsweers.metrox.viewmodel.metroViewModel
import java.util.Locale

fun generateHitFactorShareText(context: Context, score: HitFactorScore, majorLabel: String, minorLabel: String): String {
    return buildString {
        appendLine("ðŸŽ¯ ${context.getString(R.string.shot_timer_hit_factor_title)}")
        appendLine("â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”")
        appendLine("${context.getString(R.string.shot_timer_hf_hero_label)}: ${String.format(Locale.US, "%.4f", score.hitFactor)}")
        appendLine(if (score.powerFactor == ScoringPowerFactor.MAJOR) majorLabel else minorLabel)
        appendLine(context.getString(R.string.shot_timer_hf_points_summary, score.rawPoints, score.maxPossiblePoints, score.pointsPercentage))
        appendLine(context.getString(R.string.shot_timer_hf_time_summary, score.stageTimeSeconds))
        appendLine(context.getString(R.string.shot_timer_hf_accuracy_summary, score.accuracyPercentage))
        appendLine("â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”")
        appendLine("• A: ${score.aHits} (${score.aHits.toLong() * 5L} pts)")
        val cPts = if (score.powerFactor == ScoringPowerFactor.MAJOR) 4L else 3L
        appendLine("• C: ${score.cHits} (${score.cHits.toLong() * cPts} pts)")
        val dPts = if (score.powerFactor == ScoringPowerFactor.MAJOR) 2L else 1L
        appendLine("• D: ${score.dHits} (${score.dHits.toLong() * dPts} pts)")
        appendLine("• Misses: ${score.misses} (-${score.misses.toLong() * 10L} pts)")
        appendLine("• No-Shoots: ${score.noShoots} (-${score.noShoots.toLong() * 10L} pts)")
        appendLine("• Procedurals: ${score.procedurals} (-${score.procedurals.toLong() * 10L} pts)")
        if (score.hitFactor > 0.0) {
            appendLine("â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”â”")
            appendLine("âš¡ ${context.getString(R.string.shot_timer_hf_break_even_ca, score.cToABreakEvenTimeSeconds)}")
            appendLine("âš¡ ${context.getString(R.string.shot_timer_hf_break_even_miss, score.missMakeupBreakEvenTimeSeconds)}")
        }
    }
}

@Composable
fun HitFactorScreen(
    initialTimeSeconds: Double = 0.0,
    initialShotsCount: Int = 0,
    sessionId: String? = null,
    onNavigateBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onOpenDrawer: (() -> Unit)? = null,
    viewModel: HitFactorViewModel = metroViewModel(
        key = hitFactorTransferKey(sessionId, initialTimeSeconds, initialShotsCount)
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(initialTimeSeconds, initialShotsCount, sessionId) {
        viewModel.initialize(initialTimeSeconds, initialShotsCount, sessionId)
    }

    val minorLabel = stringResource(R.string.shot_timer_hf_minor_short)
    val majorLabel = stringResource(R.string.shot_timer_hf_major_short)
    val shareChooserTitle = stringResource(R.string.shot_timer_hf_share_btn)
    HitFactorContent(
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onShare = { score ->
            val shareText = generateHitFactorShareText(context, score, majorLabel, minorLabel)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_TEXT, shareText)
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(sendIntent, shareChooserTitle)
            context.startActivity(shareIntent)
        },
        modifier = modifier,
        onOpenDrawer = onOpenDrawer
    )
}

@Composable
fun HitFactorContent(
    state: HitFactorUiState,
    onAction: (HitFactorUiAction) -> Unit,
    onNavigateBack: (() -> Unit)?,
    onShare: (HitFactorScore) -> Unit,
    modifier: Modifier = Modifier,
    onOpenDrawer: (() -> Unit)? = null
) {
    BallisticBackground(modifier = modifier) {
        when (val readyState = state) {
            is HitFactorUiState.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                }
            }
            is HitFactorUiState.Ready -> {
                val minorLabel = stringResource(R.string.shot_timer_hf_minor_short)
                val majorLabel = stringResource(R.string.shot_timer_hf_major_short)

                val powerFactorItems = remember(minorLabel, majorLabel) {
                    persistentListOf(
                        ScoringPowerFactor.MINOR to minorLabel,
                        ScoringPowerFactor.MAJOR to majorLabel
                    )
                }

                Scaffold(
                    topBar = {
                        BallisticSpecTopAppBar(
                            title = stringResource(R.string.hit_factor_title),
                            onBackClick = onNavigateBack,
                            onOpenDrawer = onOpenDrawer,
                            actions = {
                                BallisticSpecIconButton(
                                    icon = BallisticIcons.Share,
                                    contentDescription = stringResource(R.string.shot_timer_hf_share_btn),
                                    onClick = { onShare(readyState.score) }
                                )
                            }
                        )
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .imePadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. Hero Hit Factor Highlight Card
                        HitFactorHeroCard(score = readyState.score)

                        // 2. Power Factor Segmented Control
                        BallisticSpecSegmentedControl(
                            items = powerFactorItems,
                            selectedIndex = if (readyState.score.powerFactor == ScoringPowerFactor.MINOR) 0 else 1,
                            onItemSelected = { index ->
                                val pf = if (index == 0) ScoringPowerFactor.MINOR else ScoringPowerFactor.MAJOR
                                onAction(HitFactorUiAction.SetPowerFactor(pf))
                            },
                            itemLabel = { it.second },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 3. Stage Time Card
                        HitFactorStageTimeCard(
                            timeSeconds = readyState.score.stageTimeSeconds,
                            rawTimeString = readyState.rawTimeString,
                            initialTimerSeconds = readyState.initialTimerSeconds,
                            onTimeChange = { newTime ->
                                onAction(HitFactorUiAction.SetStageTime(newTime))
                            },
                            onRawTimeChange = { newRawString ->
                                onAction(HitFactorUiAction.SetRawTimeString(newRawString))
                            }
                        )

                        // 4. Target Scoring Card (Hits)
                        HitFactorScoringCard(
                            aHits = readyState.score.aHits,
                            cHits = readyState.score.cHits,
                            dHits = readyState.score.dHits,
                            powerFactor = readyState.score.powerFactor,
                            totalShots = readyState.score.totalShots,
                            totalHits = readyState.score.totalHits,
                            initialShotsCount = readyState.initialShotsCount,
                            onIncrementA = { onAction(HitFactorUiAction.IncrementA) },
                            onDecrementA = { onAction(HitFactorUiAction.DecrementA) },
                            onIncrementC = { onAction(HitFactorUiAction.IncrementC) },
                            onDecrementC = { onAction(HitFactorUiAction.DecrementC) },
                            onIncrementD = { onAction(HitFactorUiAction.IncrementD) },
                            onDecrementD = { onAction(HitFactorUiAction.DecrementD) }
                        )

                        // 5. Penalties & Procedurals Card
                        HitFactorPenaltiesCard(
                            misses = readyState.score.misses,
                            noShoots = readyState.score.noShoots,
                            procedurals = readyState.score.procedurals,
                            onIncrementMisses = { onAction(HitFactorUiAction.IncrementMiss) },
                            onDecrementMisses = { onAction(HitFactorUiAction.DecrementMiss) },
                            onIncrementNoShoots = { onAction(HitFactorUiAction.IncrementNoShoot) },
                            onDecrementNoShoots = { onAction(HitFactorUiAction.DecrementNoShoot) },
                            onIncrementProcedurals = { onAction(HitFactorUiAction.IncrementProcedural) },
                            onDecrementProcedurals = { onAction(HitFactorUiAction.DecrementProcedural) }
                        )

                        // 6. Tactical Insights Card
                        if (readyState.score.hitFactor > 0.0) {
                            HitFactorTacticalCard(
                                score = readyState.score,
                                tacticalAnalysis = readyState.tacticalAnalysis,
                                isExpanded = readyState.isTacticalExpanded,
                                onToggleExpand = { onAction(HitFactorUiAction.ToggleTacticalExpand) }
                            )
                        }

                        // 7. Action Buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onAction(HitFactorUiAction.ResetScores) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.shot_timer_hf_reset_btn))
                            }
                            if (onNavigateBack != null) {
                                Button(
                                    onClick = onNavigateBack,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.shot_timer_done))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

private fun hitFactorTransferKey(sessionId: String?, initialTimeSeconds: Double, initialShotsCount: Int): String {
    val timeBits = initialTimeSeconds.toRawBits().toString()
    val count = initialShotsCount.toString()
    return buildString {
        append("HitFactor|T").append(timeBits.length).append(':').append(timeBits)
        append("|C").append(count.length).append(':').append(count)
        if (sessionId == null) append("|N")
        else append("|S").append(sessionId.length).append(':').append(sessionId)
    }
}
