package com.eli.ballisticspec.core.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class PointFContractTest {

    @Test
    fun equalityCopyAndDestructuringPreserveCoordinates() {
        val origin = PointF(0.0f, 0.0f)
        val point = PointF(-12.5f, 48.25f)
        val (x, y) = point

        assertEquals(-12.5f, x)
        assertEquals(48.25f, y)
        assertEquals(point, point.copy())
        assertNotEquals(origin, point)
        assertEquals(PointF(1.5f, 48.25f), point.copy(x = 1.5f))
    }

    @Test
    fun jsonSerializationPreservesExactWireShape() {
        val sample = PointF(0.25f, 0.75f)
        val encoded = Json.encodeToString(sample)
        assertEquals(
            Json.parseToJsonElement("""{"x":0.25,"y":0.75}"""),
            Json.parseToJsonElement(encoded)
        )

        val decoded = Json.decodeFromString<PointF>("""{"x":-12.5,"y":48.25}""")
        assertEquals(PointF(-12.5f, 48.25f), decoded)
    }
}
