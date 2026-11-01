package com.eli.ballisticspec.core.ui.preview

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.ui.components.picker.ParameterExplanationContentView
import com.eli.ballisticspec.core.ui.components.picker.ParameterExplanations

@Preview(name = "Turret MOA German", widthDp = 360, heightDp = 800, locale = "de", fontScale = 1.3f)
@Composable
fun TurretMoaGermanPreview() = TurretEducationPreview(TurretIncrement.MOA_QUARTER)

@Preview(name = "Turret MIL Arabic", widthDp = 360, heightDp = 800, locale = "ar", uiMode = 32)
@Composable
fun TurretMilArabicPreview() = TurretEducationPreview(TurretIncrement.MIL_TENTH, LayoutDirection.Rtl)

@Preview(name = "Turret MOA Hebrew", widthDp = 360, heightDp = 800, locale = "he")
@Composable
fun TurretMoaHebrewPreview() = TurretEducationPreview(TurretIncrement.MOA_EIGHTH, LayoutDirection.Rtl)

@Preview(name = "Turret MIL Persian", widthDp = 360, heightDp = 800, locale = "fa")
@Composable
fun TurretMilPersianPreview() = TurretEducationPreview(TurretIncrement.MIL_HALF_TENTH, LayoutDirection.Rtl)

@Composable
private fun TurretEducationPreview(increment: TurretIncrement, direction: LayoutDirection = LayoutDirection.Ltr) {
    BallisticPreviewEnvironment {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
          Column(Modifier.fillMaxSize().padding(16.dp)) {
            ParameterExplanationContentView(
                explanation = ParameterExplanations.TURRET_INCREMENT,
                activeSelectedItem = increment
            )
          }
        }
    }
}
