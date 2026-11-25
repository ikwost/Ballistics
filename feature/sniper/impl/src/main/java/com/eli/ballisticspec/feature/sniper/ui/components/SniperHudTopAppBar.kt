package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecAutoResizeText

/**
 * Top app bar for Sniper Tactical HUD with profile information and quick-access utility toggles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SniperHudTopAppBar(
    activeProfileTitle: String,
    isNightVisionMode: Boolean,
    isSensorLocked: Boolean,
    onNavigateBack: (() -> Unit)?,
    onOpenDrawer: (() -> Unit)?,
    onToggleNightVision: () -> Unit,
    onOpenAtmosphereSheet: () -> Unit,
    onOpenTacticalToolsSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Column {
                BallisticSpecAutoResizeText(
                    text = stringResource(R.string.sniper_hud_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    minFontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                BallisticSpecAutoResizeText(
                    text = activeProfileTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    minFontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        navigationIcon = {
            if (onOpenDrawer != null) {
                IconButton(onClick = onOpenDrawer) {
                    Icon(imageVector = Icons.Default.Menu, contentDescription = stringResource(R.string.sniper_navigation_menu_cd))
                }
            } else if (onNavigateBack != null) {
                IconButton(onClick = onNavigateBack) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            }
        },
        actions = {
            // 1. Night Vision Mode 1-Tap Toggle
            IconButton(onClick = onToggleNightVision) {
                Icon(
                    imageVector = if (isNightVisionMode) Icons.Default.NightsStay else Icons.Default.LightMode,
                    contentDescription = stringResource(R.string.sniper_toggle_night_vision_cd),
                    tint = if (isNightVisionMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }

            // 2. Atmosphere & Sensor Controls Button with Status Dot
            IconButton(onClick = onOpenAtmosphereSheet) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(imageVector = Icons.Default.Sensors, contentDescription = stringResource(R.string.sniper_sensors_weather_cd))
                    val dotColor = if (isSensorLocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            // 3. Consolidated Tactical Mission Tools Action Sheet
            IconButton(onClick = onOpenTacticalToolsSheet) {
                Icon(
                    imageVector = Icons.Default.Widgets,
                    contentDescription = stringResource(R.string.sniper_mission_tools_cd)
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}
