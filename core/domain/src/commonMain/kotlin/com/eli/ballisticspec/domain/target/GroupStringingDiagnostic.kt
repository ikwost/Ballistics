package com.eli.ballisticspec.domain.target

/**
 * Qualitative directional dispersion classification (`T19` digital coach diagnostic).
 */
enum class GroupStringingDiagnosis {
    VERTICAL_STRINGING,
    HORIZONTAL_STRINGING,
    UNIFORM
}

/**
 * Pure classifier for horizontal vs. vertical shot-group dispersion stringing (`T19`).
 */
object GroupStringingClassifier {
    const val MIN_SHOTS = 3
    const val MIN_EXTENT_INCHES = 0.01f
    const val RATIO_THRESHOLD = 1.6f

    fun classify(
        horizontalSpreadInches: Float,
        verticalSpreadInches: Float,
        shotCount: Int
    ): GroupStringingDiagnosis? {
        if (shotCount < MIN_SHOTS ||
            !horizontalSpreadInches.isFinite() ||
            !verticalSpreadInches.isFinite() ||
            (horizontalSpreadInches <= MIN_EXTENT_INCHES && verticalSpreadInches <= MIN_EXTENT_INCHES)
        ) {
            return null
        }

        val isVertical = verticalSpreadInches >
            RATIO_THRESHOLD * horizontalSpreadInches.coerceAtLeast(MIN_EXTENT_INCHES)
        val isHorizontal = horizontalSpreadInches >
            RATIO_THRESHOLD * verticalSpreadInches.coerceAtLeast(MIN_EXTENT_INCHES)

        return when {
            isVertical -> GroupStringingDiagnosis.VERTICAL_STRINGING
            isHorizontal -> GroupStringingDiagnosis.HORIZONTAL_STRINGING
            else -> GroupStringingDiagnosis.UNIFORM
        }
    }
}
