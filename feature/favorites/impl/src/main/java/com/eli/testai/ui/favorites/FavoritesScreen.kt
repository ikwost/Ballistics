package com.eli.testai.ui.favorites

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecButton
import com.eli.testai.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.testai.core.designsystem.ui.components.BallisticSpecCard
import com.eli.testai.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.testai.core.designsystem.ui.components.BallisticSpecIconButton
import com.eli.testai.core.designsystem.ui.components.BallisticSpecTopAppBar
import com.eli.testai.core.model.GunTypePreset
import com.eli.testai.core.model.MeasurementUnit
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.TurretIncrement
import com.eli.testai.core.ui.mapper.displayName
import com.eli.testai.core.ui.mapper.shortLabel
import org.koin.androidx.compose.koinViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

@Composable
fun FavoritesRoute(
    onNavigateBack: () -> Unit,
    onNavigateToAddProfile: () -> Unit,
    onNavigateToEditProfile: (ShootingProfile) -> Unit,
    onProfileApplied: (ShootingProfile) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavoritesViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    FavoritesScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onNavigateToAddProfile = onNavigateToAddProfile,
        onNavigateToEditProfile = onNavigateToEditProfile,
        onSelectProfile = { profile ->
            viewModel.onAction(FavoritesUiAction.SelectProfile(profile))
            onProfileApplied(profile)
        },
        onAction = viewModel::onAction,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    uiState: FavoritesUiState,
    onNavigateBack: () -> Unit,
    onNavigateToAddProfile: () -> Unit,
    onNavigateToEditProfile: (ShootingProfile) -> Unit,
    onSelectProfile: (ShootingProfile) -> Unit,
    onAction: (FavoritesUiAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var profileToDelete by remember { mutableStateOf<ShootingProfile?>(null) }
    val lazyListState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    val userMessages = (uiState as? FavoritesUiState.Loaded)?.userMessages ?: emptyList()

    val context = LocalContext.current
    LaunchedEffect(userMessages) {
        if (userMessages.isNotEmpty()) {
            val message = userMessages.first()
            val text = message.message ?: message.messageResId?.let { context.getString(it, *message.formatArgs.toTypedArray()) } ?: ""
            snackbarHostState.showSnackbar(text)
            onAction(FavoritesUiAction.MessageConsumed(message.id))
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            BallisticSpecTopAppBar(
                title = stringResource(R.string.favorites_title),
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            val isExpanded = !lazyListState.isScrollInProgress
            ExtendedFloatingActionButton(
                onClick = onNavigateToAddProfile,
                expanded = isExpanded,
                icon = { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_profile_title)) },
                text = { Text(text = stringResource(R.string.add_profile_title), fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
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
                        Text(
                            text = stringResource(R.string.err_generic_prefix, uiState.message),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is FavoritesUiState.Loaded -> {
                    if (uiState.profiles.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    modifier = Modifier.size(96.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            modifier = Modifier.size(48.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    text = stringResource(R.string.empty_favorites_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.empty_favorites_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                BallisticSpecButton(
                                    onClick = onNavigateToAddProfile,
                                    text = stringResource(R.string.add_profile_title),
                                    icon = Icons.Default.Add,
                                    variant = BallisticSpecButtonVariant.PRIMARY,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = lazyListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = uiState.profiles,
                                key = { it.id }
                            ) { profile ->
                                val isActive = profile.id == uiState.activeProfileId
                                ProfileItemCard(
                                    profile = profile,
                                    isActive = isActive,
                                    onSelect = { onSelectProfile(profile) },
                                    onEdit = { onNavigateToEditProfile(profile) },
                                    onDelete = { profileToDelete = profile }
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
            onDismissRequest = { profileToDelete = null },
            title = stringResource(R.string.delete_profile_title),
            message = stringResource(R.string.delete_profile_confirm_msg, profile.title),
            confirmText = stringResource(R.string.delete),
            onConfirm = {
                onAction(FavoritesUiAction.DeleteProfile(profile.id))
                profileToDelete = null
            },
            dismissText = stringResource(R.string.cancel),
            onDismiss = { profileToDelete = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileItemCard(
    profile: ShootingProfile,
    isActive: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedTurret = TurretIncrement.fromString(profile.turretIncrementName).shortLabel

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
            // Row 1: Profile Name + Active Badge + Edit/Delete Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                                .clip(RoundedCornerShape(8.dp))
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
                        icon = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.edit_profile_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    BallisticSpecIconButton(
                        onClick = onDelete,
                        icon = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.delete_profile_title),
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                    )
                }
            }

            // Row 2: Badges in FlowRow with clean concise chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isActive) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.active_profile_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                val gunTypePreset = GunTypePreset.fromValue(profile.gunTypeName)
                val gunTypeName = gunTypePreset.displayName.substringBefore(" / ")
                ProfileSpecBadge(
                    icon = Icons.Default.Adjust,
                    label = gunTypeName
                )

                val caliberPreset = com.eli.testai.core.model.CaliberPreset.fromValue(profile.caliberName)
                val caliberLabel = caliberPreset.displayName.substringBefore(" / ").substringBefore(" (")
                ProfileSpecBadge(
                    icon = Icons.Default.Adjust,
                    label = caliberLabel
                )

                val isMetricProfile = profile.distanceUnitName == com.eli.testai.core.model.DistanceUnit.METERS.name ||
                        profile.unitSymbol == "cm" ||
                        profile.unitSymbol == MeasurementUnit.CENTIMETERS.name
                val distanceText = if (isMetricProfile) {
                    "${profile.distanceYards.toInt()} m"
                } else {
                    "${profile.distanceYards.toInt()} yd"
                }
                val velText = if (profile.velocityFps.isNotBlank()) {
                    val velNum = profile.velocityFps.toFloatOrNull()
                    if (isMetricProfile && velNum != null) {
                        val mpsVal = (velNum * 0.3048f).let { if (abs(it - round(it)) < 0.05f) it.toInt().toString() else String.format(Locale.US, "%.1f", it) }
                        "$mpsVal m/s"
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

                ProfileSpecBadge(
                    icon = Icons.Default.Straighten,
                    label = combinedMetricSummary
                )
            }
        }
    }
}

@Composable
private fun ProfileSpecBadge(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


