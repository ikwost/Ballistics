package com.eli.ballisticspec.domain.test

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TestResourceReaderContractTest {

    @Serializable
    private data class SampleFixture(
        val schema: Int,
        val label: String,
        val values: List<Int>
    )

    @Test
    fun readsUtf8JsonFixtureWithOrWithoutLeadingSlash() {
        val withoutSlash = readTestResourceText("test-infra/sample-fixture.json")
        val withSlash = readTestResourceText("/test-infra/sample-fixture.json")

        assertEquals(withoutSlash, withSlash)
        assertTrue(withoutSlash.contains("fixture-utf8-\u03bc"))

        val parsed = Json.decodeFromString<SampleFixture>(withoutSlash)
        assertEquals(1, parsed.schema)
        assertEquals("fixture-utf8-\u03bc", parsed.label)
        assertEquals(listOf(1, 2, 3), parsed.values)
    }

    @Test
    fun failsWhenResourceIsMissing() {
        assertFailsWith<IllegalStateException> {
            readTestResourceText("test-infra/does-not-exist.json")
        }
    }

    @Test
    fun rejectsInvalidOrTraversalResourcePaths() {
        val invalidPaths = listOf(
            "",
            "   ",
            "/",
            "../secret.json",
            "test-infra/../sample-fixture.json",
            "./sample-fixture.json",
            "test-infra//sample-fixture.json",
            "test-infra\\sample-fixture.json",
            "C:/abs.json",
            "bad\u0000path"
        )
        for (path in invalidPaths) {
            assertFailsWith<IllegalArgumentException>("Expected rejection for '$path'") {
                readTestResourceText(path)
            }
        }
    }
}
