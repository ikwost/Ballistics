package com.eli.ballisticspec.ui.favorites

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSnackbarHost
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecEmptyState
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecIconButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTag
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTagVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTopAppBar
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticBackground
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.velocityUnit
import com.eli.ballisticspec.core.ui.ObserveUserMessages
import com.eli.ballisticspec.core.ui.mapper.displayName
import com.eli.ballisticspec.core.ui.mapper.shortLabel
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun FavoritesRoute(
    onNavigateBack: (() -> Unit)?,
    onNavigateToAddProfile: () -> Unit,
    onNavigateToEditProfile: (ShootingProfile) -> Unit,
    onProfileApplied: (ShootingProfile) -> Unit,
    modifier: Modifier = Modifier,
    onOpenDrawer: (() -> Unit)? = null,
    viewModel: FavoritesViewModel = metroViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val appliedProfile = (uiState as? FavoritesUiState.Loaded)?.appliedProfile
    LaunchedEffect(appliedProfile) {
        appliedProfile?.let { profile ->
            viewModel.onAction(FavoritesUiAction.ProfileAppliedConsumed(profile.id))
            onProfileApplied(profile)
        }
    }

    FavoritesScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onNavigateToAddProfile = onNavigateToAddProfile,
        onNavigateToEditProfile = onNavigateToEditProfile,
        onSelectProfile = { profile ->
            viewModel.onAction(FavoritesUiAction.SelectProfile(profile))
        },
        onAction = viewModel::onAction,
        onOpenDrawer = onOpenDrawer,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    uiState: FavoritesUiState,
    onNavigateBack: (() -> Unit)?,
    onNavigateToAddProfile: () -> Unit,
    onNavigateToEditProfile: (ShootingProfile) -> Unit,
    onSelectProfile: (ShootingProfile) -> Unit,
    onAction: (FavoritesUiAction) -> Unit,
    modifier: Modifier = Modifier,
    onOpenDrawer: (() -> Unit)? = null
) {
    var profileToDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val profileToDelete = (uiState as? FavoritesUiState.Loaded)?.profiles?.find { it.id == profileToDeleteId }
    val lazyListState = rememberLazyListState()
    val isExpanded by remember { derivedStateOf { !lazyListState.isScrollInProgress } }
    val snackbarHostState = remember { SnackbarHostState() }

    val userMessages = (uiState as? FavoritesUiState.Loaded)?.userMessages ?: emptyList()
    ObserveUserMessages(
        messages = userMessages,
        snackbarHostState = snackbarHostState,
        onMessageConsumed = { onAction(FavoritesUiAction.MessageConsumed(it)) }
    )

    BallisticBackground {
        Scaffold(
            modifier = modifier,
            topBar = {
                BallisticSpecTopAppBar(
                    title = stringResource(R.string.favorites_title),
                    onBackClick = onNavigateBack,
                    onOpenDrawer = onOpenDrawer
                )
            },
            snackbarHost = { BallisticSnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = onNavigateToAddProfile,
                    expanded = isExpanded,
                    icon = { Icon(BallisticIcons.Add, contentDescription = stringResource(R.string.add_profile_title)) },
                    text = { Text(text = stringResource(R.string.add_profile_title), fontWeight = FontWeight.Bold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = MaterialTheme.shapes.large
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
            ) {
                when (uiState) {
                    is FavoritesUiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    is FavoritesUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.err_generic_prefix, uiState.message),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                BallisticSpecButton(
                                    onClick = { onAction(FavoritesUiAction.Retry) },
                                    text = stringResource(R.string.btn_continue),
                                    icon = BallisticIcons.Refresh,
                                    variant = BallisticSpecButtonVariant.SECONDARY
                                )
                            }
                        }
                    }
                    is FavoritesUiState.Loaded -> {
                        if (uiState.profiles.isEmpty()) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (uiState.deleteRetryProfileId != null) {
                                    BallisticSpecButton(
                                        onClick = { onAction(FavoritesUiAction.RetryDelete) },
                                        text = stringResource(R.string.btn_continue),
                                        icon = BallisticIcons.Refresh,
                                        variant = BallisticSpecButtonVariant.SECONDARY,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                                BallisticSpecEmptyState(
                                    icon = BallisticIcons.Star,
                                    title = stringResource(R.string.empty_favorites_title),
                                    subtitle = stringResource(R.string.empty_favorites_subtitle),
                                    primaryActionText = stringResource(R.string.add_profile_title),
                                    onPrimaryAction = onNavigateToAddProfile,
                                    primaryActionIcon = BallisticIcons.Add,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp)
                                )
                            }
                        } else {
                            LazyColumn(
                                state = lazyListState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (uiState.deleteRetryProfileId != null) {
                                    item(key = "delete_retry") {
                                        BallisticSpecButton(
                                            onClick = { onAction(FavoritesUiAction.RetryDelete) },
                                            text = stringResource(R.string.btn_continue),
                                            icon = BallisticIcons.Refresh,
                                            variant = BallisticSpecButtonVariant.SECONDARY
                                        )
                                    }
                                }
                                items(
                                    items = uiState.profiles,
                                    key = { it.id },
                                    contentType = { "profile_card" }
                                ) { profile ->
                                    val isActive = profile.id == uiState.activeProfileId
                                    ProfileItemCard(
                                        profile = profile,
                                        isActive = isActive,
                                        onSelect = { onSelectProfile(profile) },
                                        onEdit = { onNavigateToEditProfile(profile) },
                                        onDelete = { profileToDeleteId = profile.id },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Delete Confirmation Dialog
        profileToDelete?.let { profile ->
            BallisticSpecDialog(
                onDismissRequest = { profileToDeleteId = null },
                title = stringResource(R.string.delete_profile_title),
                icon = BallisticIcons.Delete,
                message = stringResource(R.string.delete_profile_confirm_msg, profile.title),
                confirmText = stringResource(R.string.delete),
                onConfirm = {
                    onAction(FavoritesUiAction.DeleteProfile(profile.id))
                    profileToDeleteId = null
                },
                dismissText = stringResource(R.string.cancel),
                onDismiss = { profileToDeleteId = null }
            )
        }
    }
}

@Composable
private fun ProfileItemCard(
    profile: ShootingProfile,
    isActive: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    BallisticSpecCard(
        onClick = onSelect,
        containerColor = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProfileCardHeader(
                profile = profile,
                onEdit = onEdit,
                onDelete = onDelete
            )

            ProfileCardTagsRow(
                profile = profile,
                isActive = isActive
            )
        }
    }
}

@Composable
private fun ProfileCardHeader(
    profile: ShootingProfile,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (profile.imageUri != null) {
                AsyncImage(
                    model = profile.imageUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(MaterialTheme.shapes.small)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
                text = profile.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            BallisticSpecIconButton(
                onClick = onEdit,
                icon = BallisticIcons.Edit,
                contentDescription = stringResource(R.string.edit_profile_title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BallisticSpecIconButton(
                onClick = onDelete,
                icon = BallisticIcons.Delete,
                contentDescription = stringResource(R.string.delete_profile_title),
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileCardTagsRow(
    profile: ShootingProfile,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val formattedTurret = TurretIncrement.fromString(profile.turretIncrementName).shortLabel

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isActive) {
            BallisticSpecTag(
                label = stringResource(R.string.active_profile_badge),
                icon = BallisticIcons.CheckCircle,
                variant = BallisticSpecTagVariant.PRIMARY
            )
        }

        val gunTypePreset = GunTypePreset.fromValue(profile.gunTypeName)
        val gunTypeName = gunTypePreset.displayName.substringBefore(" / ")
        BallisticSpecTag(
            label = gunTypeName,
            icon = BallisticIcons.Target,
            variant = BallisticSpecTagVariant.TONAL
        )

        val caliberPreset = CaliberPreset.fromValue(profile.caliberName)
        val caliberLabel = caliberPreset.displayName.substringBefore(" / ").substringBefore(" (")
        BallisticSpecTag(
            label = caliberLabel,
            icon = BallisticIcons.Target,
            variant = BallisticSpecTagVariant.TONAL
        )

        val isDistanceMetric = profile.distanceUnitName == DistanceUnit.METERS.name
        val distanceText = if (isDistanceMetric) {
            "${profile.distanceYards.toInt()} m"
        } else {
            "${profile.distanceYards.toInt()} yd"
        }
        val isVelocityMps = profile.velocityUnit == VelocityUnit.METERS_PER_SECOND
        val velText = if (profile.velocityFps.isNotBlank()) {
            if (isVelocityMps) {
                "${profile.velocityFps} m/s"
            } else {
                "${profile.velocityFps} fps"
            }
        } else null

        val combinedMetricSummary = buildString {
            append(distanceText)
            append(" · ")
            append(formattedTurret)
            if (velText != null) {
                append(" · ")
                append(velText)
            }
        }

        BallisticSpecTag(
            label = combinedMetricSummary,
            icon = BallisticIcons.Straighten,
            variant = BallisticSpecTagVariant.OUTLINED
        )
    }
}
