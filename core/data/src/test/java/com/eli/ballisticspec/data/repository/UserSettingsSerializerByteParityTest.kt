package com.eli.ballisticspec.data.repository

import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.preferences.data.PortableUserSettingsSerializer
import kotlinx.coroutines.test.runTest
import okio.Buffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class UserSettingsSerializerByteParityTest {
    @Test
    fun androidAndKmpOkioSerializersProduceIdenticalBytes() = runTest {
        val sample = UserSettings(
            themeMode = ThemeMode.NIGHT_VISION,
            language = AppLanguage.POLISH,
            unitSystem = MeasurementUnitSystem.METRIC,
            distanceUnit = DistanceUnit.METERS,
            turretIncrement = TurretIncrement.MIL_TENTH,
            defaultParTimeMillis = 3250L,
            highVisRangeHudEnabled = true
        )

        val androidOut = ByteArrayOutputStream()
        UserSettingsSerializer.writeTo(sample, androidOut)
        val androidBytes = androidOut.toByteArray()

        val okioBuffer = Buffer()
        PortableUserSettingsSerializer.writeTo(sample, okioBuffer)
        val kmpBytes = okioBuffer.readByteArray()

        assertArrayEquals(androidBytes, kmpBytes)
        assertEquals(sample, UserSettingsSerializer.readFrom(ByteArrayInputStream(kmpBytes)))
        assertEquals(sample, PortableUserSettingsSerializer.readFrom(Buffer().write(androidBytes)))
    }
}
