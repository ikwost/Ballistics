package com.eli.ballisticspec.core.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class PointFAndroidCompatibilityTest {

    @Test
    fun coreModelCallersConstructAndEmbedPointF() {
        val p1 = PointF(0.1f, 0.2f)
        val p2 = PointF(0.9f, 0.8f)
        val aim = PointF(0.5f, 0.5f)
        val impact = BulletImpact(id = "shot-1", offset = PointF(0.55f, 0.45f))
        val calibration = TargetCalibration(
            referenceP1 = p1,
            referenceP2 = p2,
            aimPoint = aim
        )

        assertEquals(p1, calibration.referenceP1)
        assertEquals(p2, calibration.referenceP2)
        assertEquals(aim, calibration.aimPoint)
        assertEquals(0.55f, impact.offset.x, 0f)
        assertEquals(0.45f, impact.offset.y, 0f)
    }

    @Test
    fun androidConsumerPreservesPointFWireJson() {
        val raw = """{"x":12.5,"y":-3.25}"""
        val point = Json.decodeFromString<PointF>(raw)
        assertEquals(PointF(12.5f, -3.25f), point)
        assertEquals(
            Json.parseToJsonElement(raw),
            Json.parseToJsonElement(Json.encodeToString(point))
        )
    }
}
