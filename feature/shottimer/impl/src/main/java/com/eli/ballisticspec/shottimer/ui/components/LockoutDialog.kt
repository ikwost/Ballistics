package com.eli.ballisticspec.shottimer.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSelectionListBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import kotlinx.collections.immutable.persistentListOf

@Composable
fun LockoutDialog(
    currentLockoutMs: Int,
    onSelectLockout: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val lockouts = persistentListOf(50, 80, 100, 120, 150, 200)
    val context = LocalContext.current

    BallisticSpecSelectionListBottomSheet(
        title = stringResource(R.string.shot_timer_lockout_title),
        subtitle = stringResource(R.string.shot_timer_lockout_desc),
        items = lockouts,
        selectedItem = currentLockoutMs,
        onItemSelected = {
            onSelectLockout(it)
            onDismiss()
        },
        itemLabel = { context.getString(R.string.unit_time_ms_format, it) },
        itemLeadingIcon = {
            Icon(
                imageVector = BallisticIcons.Tune,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        },
        onDismiss = onDismiss
    )
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun LockoutDialogLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        LockoutDialog(
            currentLockoutMs = 100,
            onSelectLockout = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun LockoutDialogDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        LockoutDialog(
            currentLockoutMs = 150,
            onSelectLockout = {},
            onDismiss = {}
        )
    }
}

