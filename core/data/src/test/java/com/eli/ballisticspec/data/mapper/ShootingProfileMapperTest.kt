package com.eli.ballisticspec.data.mapper

import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.twistDirection
import com.eli.ballisticspec.data.entity.TargetAnalysisEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShootingProfileMapperTest {

    @Test
    fun `toShootingProfile maps all entity fields correctly`() {
        val entity = TargetAnalysisEntity(
            id = "test-id-123",
            title = ".308 Win Precision",
            distanceYards = 200f,
            caliberName = "308_WIN",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Remington 700",
            bulletGrain = "168",
            velocityFps = "2650",
            groupCount = 2,
            totalShotCount = 10,
            extremeSpreadInches = 0.85f,
            extremeSpreadMOA = 0.40f,
            extremeSpreadMIL = 0.12f,
            timestampEpochMillis = 1700000000000L,
            gunTypeName = "RIFLE",
            riserHeightInches = 1.5f,
            zeroDistanceYards = 100f,
            ballisticCoefficient = 0.462f,
            distanceUnitName = "METERS",
            notes = "Cold bore shot included",
            imageUri = "file:///test/image.jpg",
            isActive = true,
            isSession = false
        )

        val profile = entity.toShootingProfile()

        assertEquals("test-id-123", profile.id)
        assertEquals(".308 Win Precision", profile.title)
        assertEquals(200f, profile.distanceYards)
        assertEquals("308_WIN", profile.caliberName)
        assertEquals("Remington 700", profile.rifleName)
        assertEquals("168", profile.bulletGrain)
        assertEquals("2650", profile.velocityFps)
        assertEquals(0.462f, profile.ballisticCoefficient)
        assertEquals("METERS", profile.distanceUnitName)
        assertEquals("Cold bore shot included", profile.notes)
        assertTrue(profile.isActive)
    }

    @Test
    fun `toEntity maps all shooting profile fields back to entity correctly`() {
        val profile = ShootingProfile(
            id = "profile-456",
            title = "6.5 Creedmoor",
            distanceYards = 300f,
            caliberName = "6.5_CREEDMOOR",
            unitSymbol = "INCHES",
            turretIncrementName = "MIL_TENTH",
            rifleName = "Tikka T3x",
            bulletGrain = "140",
            velocityFps = "2710",
            gunTypeName = "RIFLE",
            riserHeightInches = 1.5f,
            zeroDistanceYards = 100f,
            ballisticCoefficient = 0.625f,
            distanceUnitName = "METERS",
            notes = "Match load test",
            imageUri = null,
            isActive = false,
            timestampEpochMillis = 1700000000500L
        )

        val entity = profile.toEntity()

        assertEquals("profile-456", entity.id)
        assertEquals("6.5 Creedmoor", entity.title)
        assertEquals(300f, entity.distanceYards)
        assertEquals("Tikka T3x", entity.rifleName)
        assertEquals("140", entity.bulletGrain)
        assertEquals("2710", entity.velocityFps)
        assertEquals(0.625f, entity.ballisticCoefficient)
        assertEquals("METERS", entity.distanceUnitName)
        assertEquals("Match load test", entity.notes)
        assertEquals(false, entity.isSession)
    }

    @Test
    fun `bidirectional mapping preserves advanced sniper parameters`() {
        val original = ShootingProfile(
            id = "sniper-prof-1",
            title = ".338 Lapua Magnum",
            distanceYards = 1000f,
            caliberName = "338_LAPUA",
            unitSymbol = "INCHES",
            turretIncrementName = "MIL_TENTH",
            rifleName = "AI AXMC",
            bulletGrain = "300",
            velocityFps = "2750",
            dragModelName = "G7",
            powderTempSensitivityFpsPerF = 1.25f,
            zeroTemperatureCelsius = 20.0f,
            zeroPressureHpa = 1010.0f,
            barrelTwistInches = 9.35f,
            bulletLengthInches = 1.62f,
            trueClickValueRatio = 0.985f,
            defaultReticleId = "reticle_christmas_tree"
        )

        val entity = original.toEntity()
        val mappedBack = entity.toShootingProfile()

        assertEquals("G7", mappedBack.dragModelName)
        assertEquals(1.25f, mappedBack.powderTempSensitivityFpsPerF)
        assertEquals(20.0f, mappedBack.zeroTemperatureCelsius)
        assertEquals(1010.0f, mappedBack.zeroPressureHpa)
        assertEquals(9.35f, mappedBack.barrelTwistInches)
        assertEquals(1.62f, mappedBack.bulletLengthInches)
        assertEquals(0.985f, mappedBack.trueClickValueRatio)
        assertEquals("reticle_christmas_tree", mappedBack.defaultReticleId)
        assertEquals(50.0f, mappedBack.zeroRelativeHumidityPercent)
        assertEquals(15.0f, mappedBack.zeroPowderTempCelsius)
        assertEquals(0.0f, mappedBack.zeroLookAngleDegrees)
        assertEquals(0.0f, mappedBack.zeroAzimuthDegrees)
        assertEquals(0.0f, mappedBack.zeroLatitudeDegrees)
        assertEquals(0.0f, mappedBack.zeroCrosswindMps)
        assertEquals(0.0f, mappedBack.zeroOffsetElevationMeters)
        assertEquals(0.0f, mappedBack.zeroOffsetWindageMeters)
        assertEquals("SIMPLE", mappedBack.zeroingLevelName)
    }

    @Test
    fun `bidirectional mapping preserves complex sniper zeroing parameters`() {
        val original = ShootingProfile(
            id = "sniper-prof-complex",
            title = "ELR 300 PRC",
            distanceYards = 1500f,
            caliberName = "300_PRC",
            unitSymbol = "INCHES",
            turretIncrementName = "MIL_TENTH",
            rifleName = "Custom Stiller",
            bulletGrain = "225",
            velocityFps = "2850",
            zeroRelativeHumidityPercent = 75.0f,
            zeroPowderTempCelsius = 22.0f,
            zeroLookAngleDegrees = 3.5f,
            zeroAzimuthDegrees = 145.0f,
            zeroLatitudeDegrees = 38.5f,
            zeroCrosswindMps = 4.2f,
            zeroOffsetElevationMeters = 0.025f,
            zeroOffsetWindageMeters = -0.010f,
            zeroingLevelName = "COMPLEX"
        )

        val entity = original.toEntity()
        val mappedBack = entity.toShootingProfile()

        assertEquals(75.0f, mappedBack.zeroRelativeHumidityPercent)
        assertEquals(22.0f, mappedBack.zeroPowderTempCelsius)
        assertEquals(3.5f, mappedBack.zeroLookAngleDegrees)
        assertEquals(145.0f, mappedBack.zeroAzimuthDegrees)
        assertEquals(38.5f, mappedBack.zeroLatitudeDegrees)
        assertEquals(4.2f, mappedBack.zeroCrosswindMps)
        assertEquals(0.025f, mappedBack.zeroOffsetElevationMeters)
        assertEquals(-0.010f, mappedBack.zeroOffsetWindageMeters)
        assertEquals("COMPLEX", mappedBack.zeroingLevelName)
    }

    @Test
    fun `bidirectional mapping preserves mv temp table and advanced rifle parameters`() {
        val original = ShootingProfile(
            id = "mv-temp-prof-1",
            title = "Custom PRS 6mm GT",
            distanceYards = 100f,
            caliberName = "6MM_GT",
            unitSymbol = "INCHES",
            turretIncrementName = "MIL_TENTH",
            rifleName = "Impact 737R",
            bulletGrain = "109",
            velocityFps = "2880",
            mvTempTable = listOf(
                com.eli.ballisticspec.core.model.MvTempNode(-5f, 2830f),
                com.eli.ballisticspec.core.model.MvTempNode(15f, 2880f),
                com.eli.ballisticspec.core.model.MvTempNode(35f, 2940f)
            ),
            isMvTempTableEnabled = true,
            twistDirectionName = "LEFT_HAND",
            zeroHeightInches = 1.5f,
            zeroHeightDirectionName = "UP",
            zeroOffsetInches = 0.5f,
            zeroOffsetDirectionName = "LEFT",
            ssfElevation = 1.015f,
            ssfWindage = 0.995f
        )

        val entity = original.toEntity()
        val mappedBack = entity.toShootingProfile()

        assertTrue(mappedBack.isMvTempTableEnabled)
        assertEquals(3, mappedBack.mvTempTable.size)
        assertEquals(-5f, mappedBack.mvTempTable[0].temperatureCelsius)
        assertEquals(2830f, mappedBack.mvTempTable[0].velocityFps)
        assertEquals(15f, mappedBack.mvTempTable[1].temperatureCelsius)
        assertEquals(2880f, mappedBack.mvTempTable[1].velocityFps)
        assertEquals(35f, mappedBack.mvTempTable[2].temperatureCelsius)
        assertEquals(2940f, mappedBack.mvTempTable[2].velocityFps)
        assertEquals("LEFT_HAND", mappedBack.twistDirectionName)
        assertEquals(com.eli.ballisticspec.core.model.TwistDirection.LEFT_HAND, mappedBack.twistDirection)
        assertEquals(1.5f, mappedBack.zeroHeightInches)
        assertEquals("UP", mappedBack.zeroHeightDirectionName)
        assertEquals(0.5f, mappedBack.zeroOffsetInches)
        assertEquals("LEFT", mappedBack.zeroOffsetDirectionName)
        assertEquals(1.015f, mappedBack.ssfElevation)
        assertEquals(0.995f, mappedBack.ssfWindage)
    }
}
