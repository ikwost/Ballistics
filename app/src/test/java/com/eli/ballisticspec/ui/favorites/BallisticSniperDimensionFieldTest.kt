package com.eli.ballisticspec.ui.favorites

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.ui.favorites.components.BallisticSniperZeroSection
import com.eli.ballisticspec.ui.favorites.util.ProfileBulletDimensionEditor
import com.eli.ballisticspec.ui.favorites.util.ProfileBulletDimensionEditor.Field.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="en")
class BallisticSniperDimensionFieldTest {
    @get:Rule val rule=createComposeRule()
    private val source=MutableStateFlow(AddEditProfileUiState(barrelTwistInches="10.0",bulletLengthInches="1.2"))
    private val settings=MutableStateFlow(UserSettings(bulletDimensionUnit=BulletDimensionUnit.MILLIMETERS))
    private val commits=mutableListOf<Pair<ProfileBulletDimensionEditor.Field,String>>()
    private fun content(requestedUnit: BulletDimensionUnit? = null) {
        rule.setContent {
            val scope=rememberCoroutineScope()
            val editor=remember {ProfileBulletDimensionEditor(source,settings,scope) {field,text ->
                commits+=field to text
                source.value=when(field){TWIST->source.value.copy(barrelTwistInches=text);LENGTH->source.value.copy(bulletLengthInches=text)}
            }}
            val fields by editor.state.collectAsState(); val form by source.collectAsState()
            val twist=fields.getValue(TWIST); val length=fields.getValue(LENGTH)
            MaterialTheme {Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                BallisticSniperZeroSection(
                    zeroTemperatureCelsius="15",onZeroTemperatureChange={},zeroPressureHpa="1013.25",onZeroPressureChange={},
                    zeroRelativeHumidityPercent="50",onZeroRelativeHumidityChange={},zeroPowderTempCelsius="15",onZeroPowderTempChange={},
                    zeroLookAngleDegrees="0",onZeroLookAngleChange={},zeroAzimuthDegrees="0",onZeroAzimuthChange={},
                    zeroCrosswindMps="0",onZeroCrosswindChange={},zeroOffsetElevationCm="0",onZeroOffsetElevationChange={},
                    zeroOffsetWindageCm="0",onZeroOffsetWindageChange={},
                    bulletDimensionUnit=requestedUnit ?: twist.unit,barrelTwistInches=twist.text,bulletLengthInches=length.text,
                    onBarrelTwistChange={editor.edit(TWIST,it,twist.unit,twist.generation)},
                    onBulletLengthChange={editor.edit(LENGTH,it,length.unit,length.generation)},
                    bulletLengthErrorMessage=if(form.bulletLengthInches==".") "Invalid length" else null,
                    zeroHeightInches="0.25",zeroOffsetInches="0.5")
            }}
        }; rule.waitForIdle()
    }
    private fun field(label:String)=rule.onNode(hasSetTextAction() and hasText(label))
    @Test fun requestedMillimeterSuffixesAndValuesAreRealSectionPresentation() {
        content(BulletDimensionUnit.MILLIMETERS); field("Barrel Twist Rate").performScrollTo().assertTextContains("1:mm", substring=true)
        field("Barrel Twist Rate").assertTextContains("254 1:mm")
        field("Bullet Length").assertTextContains("30.48 mm")
        rule.runOnIdle {assertTrue(commits.isEmpty());assertEquals("10.0",source.value.barrelTwistInches)}
    }
    @Test fun reactivePreferenceReplacementUpdatesSuffixWithoutAffectingOffsetsOrCanonical() {
        content(); rule.runOnIdle {settings.value=settings.value.copy(bulletDimensionUnit=BulletDimensionUnit.INCHES)}
        field("Barrel Twist Rate").performScrollTo().assertTextContains("10.0 1:in")
        field("Bullet Length").assertTextContains("1.2 in")
        field("Zero Height Offset").performScrollTo().assertTextContains("0.25 in")
        rule.onNode(hasSetTextAction() and hasText("Zero Windage Offset") and hasText("0.5 in")).assertExists()
        rule.runOnIdle {assertTrue(commits.isEmpty());assertEquals("1.2",source.value.bulletLengthInches)}
    }
    @Test fun germanCommaEditingRemainsCanonicalAndRetainsTrailingDecimal() {
        val previous=Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY);content()
            field("Barrel Twist Rate").performScrollTo().performTextReplacement("508,")
            field("Barrel Twist Rate").assertTextContains("508.")
            field("Bullet Length").performTextReplacement("38,1")
            field("Bullet Length").assertTextContains("38.1")
            rule.runOnIdle {assertEquals("20",source.value.barrelTwistInches);assertEquals("1.5",source.value.bulletLengthInches)}
        } finally {Locale.setDefault(previous)}
    }
    @Test fun incompleteLengthShowsRawDraftAndExistingErrorPath() {
        content();field("Bullet Length").performScrollTo().performTextReplacement(".")
        field("Bullet Length").assertTextContains(".")
        rule.onNodeWithText("Invalid length",substring=true).assertExists()
        rule.runOnIdle {assertEquals(".",source.value.bulletLengthInches)}
    }
}