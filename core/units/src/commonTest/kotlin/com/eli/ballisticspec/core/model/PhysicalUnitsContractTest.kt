package com.eli.ballisticspec.core.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class PhysicalUnitsContractTest {
    @Test
    fun keepsSerializedNamesAndExistingAliases() {
        assertEquals("\"YARDS\"", Json.encodeToString(DistanceUnit.YARDS))
        assertEquals(DistanceUnit.METERS, DistanceUnit.fromValue(" meters "))
        assertEquals(MeasurementUnit.CENTIMETERS, MeasurementUnit.fromValue("centimeters"))
        assertEquals(VelocityUnit.METERS_PER_SECOND, VelocityUnit.fromValue("mps"))
        assertEquals(PressureUnit.HECTOPASCALS, PressureUnit.fromValue("mbar"))
        assertEquals(TemperatureUnit.CELSIUS, TemperatureUnit.fromValue("C"))
        assertEquals(WindSpeedUnit.KILOMETERS_PER_HOUR, WindSpeedUnit.fromValue("km/h"))
        assertEquals(EnergyUnit.JOULES, EnergyUnit.fromValue("J"))
    }

    @Test
    fun preservesRepresentativeConversions() {
        assertEquals(91.44f, PhysicalUnitConversions.convertYardsToMeters(100f), 0.0001f)
        assertEquals(2.54f, PhysicalUnitConversions.inchesToCm(1f))
        assertEquals(0.3048f, PhysicalUnitConversions.fpsToMps(1f))
        assertEquals(32f, PhysicalUnitConversions.celsiusToFahrenheit(0f))
        assertEquals(25.4f, PhysicalUnitConversions.inHgToMmHg(1f))
        assertEquals(0.44704f, PhysicalUnitConversions.mphToMps(1f))
        assertEquals(1.355818f, PhysicalUnitConversions.ftLbsToJoules(1f))
    }
}
