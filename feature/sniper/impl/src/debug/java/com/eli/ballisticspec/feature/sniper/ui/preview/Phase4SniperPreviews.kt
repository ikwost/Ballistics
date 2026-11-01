package com.eli.ballisticspec.feature.sniper.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "Range card compact font 2", widthDp = 320, heightDp = 1400, fontScale = 2f)
@Composable
fun RangeCardLargeFontRepairPreview() = SniperRangeCardPreview()

@Preview(name = "Sensor strip German font 1.3", widthDp = 360, heightDp = 1400, locale = "de", fontScale = 1.3f)
@Composable
fun SensorStripGermanRepairPreview() = SniperWeatherSheetLoadingPreview()
