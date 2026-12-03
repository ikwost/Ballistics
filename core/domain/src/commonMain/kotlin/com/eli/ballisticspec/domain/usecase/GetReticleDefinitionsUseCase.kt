package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.ReticleDefinition
import com.eli.ballisticspec.core.model.ReticleElement
import com.eli.ballisticspec.core.model.ReticleType
import dev.zacsweers.metro.Inject

/**
 * Returns available First Focal Plane (FFP) mathematical vector reticle definitions.
 */
@Inject
class GetReticleDefinitionsUseCase {

    operator fun invoke(): List<ReticleDefinition> {
        return listOf(
            buildMilDotReticle(),
            buildChristmasTreeMilReticle(),
            buildMoaHashReticle(),
            buildBdcGerman4Reticle()
        )
    }

    private fun buildMilDotReticle(): ReticleDefinition {
        val elements = mutableListOf<ReticleElement>()

        // Fine crosshair axes extending to 10 MIL in all directions
        elements.add(ReticleElement.Line(-10f, 0f, 10f, 0f, strokeWidthDp = 1.2f))
        elements.add(ReticleElement.Line(0f, -10f, 0f, 10f, strokeWidthDp = 1.2f))

        // Thick duplex outer bars starting at 6 MIL
        elements.add(ReticleElement.Line(-10f, 0f, -6f, 0f, strokeWidthDp = 3.5f))
        elements.add(ReticleElement.Line(6f, 0f, 10f, 0f, strokeWidthDp = 3.5f))
        elements.add(ReticleElement.Line(0f, -10f, 0f, -6f, strokeWidthDp = 3.5f))
        elements.add(ReticleElement.Line(0f, 6f, 0f, 10f, strokeWidthDp = 3.5f))

        // Mil-dots at 1, 2, 3, 4, 5 MILs
        for (i in 1..5) {
            val d = i.toFloat()
            elements.add(ReticleElement.Dot(d, 0f, radiusDp = 2.2f))
            elements.add(ReticleElement.Dot(-d, 0f, radiusDp = 2.2f))
            elements.add(ReticleElement.Dot(0f, d, radiusDp = 2.2f))
            elements.add(ReticleElement.Dot(0f, -d, radiusDp = 2.2f))
        }

        return ReticleDefinition(
            id = "mil_dot",
            name = "Standard Mil-Dot",
            type = ReticleType.MIL_DOT,
            unit = AngularCorrectionUnit.MIL,
            elements = elements
        )
    }

    private fun buildChristmasTreeMilReticle(): ReticleDefinition {
        val elements = mutableListOf<ReticleElement>()

        // Primary Vertical and Horizontal Crosshairs
        elements.add(ReticleElement.Line(-12f, 0f, 12f, 0f, strokeWidthDp = 1.0f))
        elements.add(ReticleElement.Line(0f, -8f, 0f, 14f, strokeWidthDp = 1.0f))

        // Main axis 0.5 and 1.0 MIL hash marks
        for (i in -10..10) {
            if (i == 0) continue
            val x = i.toFloat()
            val len = if (i % 2 == 0) 0.4f else 0.2f
            elements.add(ReticleElement.Line(x, -len, x, len, strokeWidthDp = 0.8f))
        }

        // Elevation stadia line hashes and Christmas tree dots
        for (y in 1..12) {
            val yMil = y.toFloat()
            val len = if (y % 2 == 0) 0.6f else 0.3f
            elements.add(ReticleElement.Line(-len, yMil, len, yMil, strokeWidthDp = 0.8f))

            if (y % 2 == 0) {
                elements.add(ReticleElement.Label("$y", 1.0f, yMil, fontSizeSp = 7.5f))
            }

            // Wind hold dots spreading symmetrically as elevation increases
            val maxWind = (y * 0.7f).toInt().coerceAtMost(6)
            for (w in 1..maxWind) {
                val wMil = w.toFloat()
                elements.add(ReticleElement.Dot(wMil, yMil, radiusDp = 1.2f))
                elements.add(ReticleElement.Dot(-wMil, yMil, radiusDp = 1.2f))
            }
        }

        return ReticleDefinition(
            id = "christmas_tree_mil",
            name = "Tactical Christmas Tree (MIL)",
            type = ReticleType.CHRISTMAS_TREE_MIL,
            unit = AngularCorrectionUnit.MIL,
            elements = elements
        )
    }

    private fun buildMoaHashReticle(): ReticleDefinition {
        val elements = mutableListOf<ReticleElement>()

        // Fine crosshairs
        elements.add(ReticleElement.Line(-30f, 0f, 30f, 0f, strokeWidthDp = 1.0f))
        elements.add(ReticleElement.Line(0f, -20f, 0f, 40f, strokeWidthDp = 1.0f))

        // 2 MOA and 10 MOA hashmarks
        for (i in 2..30 step 2) {
            val pos = i.toFloat()
            val len = if (i % 10 == 0) 1.5f else 0.8f

            // Horizontal axis
            elements.add(ReticleElement.Line(pos, -len, pos, len, strokeWidthDp = 0.8f))
            elements.add(ReticleElement.Line(-pos, -len, -pos, len, strokeWidthDp = 0.8f))

            // Vertical axis (Elevation drop)
            elements.add(ReticleElement.Line(-len, pos, len, pos, strokeWidthDp = 0.8f))
            if (i <= 20) {
                elements.add(ReticleElement.Line(-len, -pos, len, -pos, strokeWidthDp = 0.8f))
            }

            if (i % 10 == 0) {
                elements.add(ReticleElement.Label("$i", 2.2f, pos, fontSizeSp = 7.5f))
            }
        }

        return ReticleDefinition(
            id = "moa_hash",
            name = "MOA Hash Target",
            type = ReticleType.MOA_HASH,
            unit = AngularCorrectionUnit.MOA,
            elements = elements
        )
    }

    private fun buildBdcGerman4Reticle(): ReticleDefinition {
        val elements = mutableListOf<ReticleElement>()

        // Fine center hair
        elements.add(ReticleElement.Line(-15f, 0f, 15f, 0f, strokeWidthDp = 1.0f))
        elements.add(ReticleElement.Line(0f, -12f, 0f, 15f, strokeWidthDp = 1.0f))

        // Thick German #4 posts
        elements.add(ReticleElement.Line(-15f, 0f, -3.5f, 0f, strokeWidthDp = 4.5f))
        elements.add(ReticleElement.Line(3.5f, 0f, 15f, 0f, strokeWidthDp = 4.5f))
        elements.add(ReticleElement.Line(0f, 3.5f, 0f, 15f, strokeWidthDp = 4.5f))

        // Center dot
        elements.add(ReticleElement.Dot(0f, 0f, radiusDp = 1.8f))

        // BDC hold marks at 1.5, 3.0, 5.0 MIL
        elements.add(ReticleElement.Line(-0.6f, 1.5f, 0.6f, 1.5f, strokeWidthDp = 1.0f))
        elements.add(ReticleElement.Line(-1.0f, 3.0f, 1.0f, 3.0f, strokeWidthDp = 1.2f))
        elements.add(ReticleElement.Line(-1.4f, 5.0f, 1.4f, 5.0f, strokeWidthDp = 1.4f))

        return ReticleDefinition(
            id = "bdc_german4",
            name = "BDC / German #4",
            type = ReticleType.BDC_GERMAN4,
            unit = AngularCorrectionUnit.MIL,
            elements = elements
        )
    }
}
