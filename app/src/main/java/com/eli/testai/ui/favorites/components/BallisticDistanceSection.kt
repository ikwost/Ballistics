package com.eli.testai.ui.favorites.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.eli.testai.R
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.ui.components.BallisticSection
import com.eli.testai.ui.components.BallisticTextField
import com.eli.testai.ui.theme.TestAiTheme

@Composable
fun BallisticDistanceSection(
    distanceValue: String,
    onDistanceValueChange: (String) -> Unit,
    distanceErrorMessage: String? = null,
    selectedDistanceUnit: DistanceUnit,
    zeroDistanceValue: String,
    onZeroDistanceValueChange: (String) -> Unit,
    zeroDistanceErrorMessage: String? = null,
    onInfoClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    BallisticSection(
        title = stringResource(R.string.section_distance_settings),
        icon = Icons.Default.Straighten,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        BallisticTextField(
            value = distanceValue,
            onValueChange = onDistanceValueChange,
            label = stringResource(R.string.label_target_distance),
            unitBadge = selectedDistanceUnit.symbol,
            errorText = distanceErrorMessage,
            isNumericOnly = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )

        BallisticTextField(
            value = zeroDistanceValue,
            onValueChange = onZeroDistanceValueChange,
            label = stringResource(R.string.optic_zero_distance),
            unitBadge = selectedDistanceUnit.symbol,
            errorText = zeroDistanceErrorMessage,
            isNumericOnly = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticDistanceSectionLightPreview() {
    TestAiTheme(darkTheme = false) {
        BallisticDistanceSection(
            distanceValue = "100",
            onDistanceValueChange = {},
            selectedDistanceUnit = DistanceUnit.YARDS,
            zeroDistanceValue = "100",
            onZeroDistanceValueChange = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticDistanceSectionDarkPreview() {
    TestAiTheme(darkTheme = true) {
        BallisticDistanceSection(
            distanceValue = "100",
            onDistanceValueChange = {},
            selectedDistanceUnit = DistanceUnit.YARDS,
            zeroDistanceValue = "100",
            onZeroDistanceValueChange = {}
        )
    }
}
