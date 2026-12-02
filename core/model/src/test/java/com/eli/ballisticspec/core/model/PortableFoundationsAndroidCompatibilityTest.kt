package com.eli.ballisticspec.core.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

class PortableFoundationsAndroidCompatibilityTest {
    @Test
    fun keepsTheExistingOneDecimalDisplayContract() {
        val values = listOf(-1.25f, -0.05f, -0f, 0.047f, 1.25f, 100.05f, Float.MAX_VALUE, Float.NaN, Float.POSITIVE_INFINITY)
        for (value in values) {
            val expected = if (abs(value - round(value)) < 0.05f) {
                round(value).toInt().toString()
            } else {
                String.format(Locale.US, "%.1f", value)
            }
            assertEquals(expected, UnitConverterUtil.formatWholeOrDecimal(value))
        }
        assertEquals("0.9", UnitConverterUtil.convertYardsToMetersString(1f))
        assertEquals("1.1", UnitConverterUtil.convertMetersToYardsString(1f))
    }

    @Test
    fun keepsTheAndroidScoreWireShapeAndRecordedTotals() {
        val before = """{"powerFactor":"MAJOR","aHits":2,"cHits":1,"misses":1,"stageTimeSeconds":4.0}"""
        val score = Json.decodeFromString<HitFactorScore>(before)
        assertEquals(4, score.rawPoints)
        assertEquals(1.0, score.hitFactor, 0.0)
        assertEquals(Json.parseToJsonElement(before), Json.parseToJsonElement(Json.encodeToString(score)))
    }
}
