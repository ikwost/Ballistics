package com.eli.testai.core.model

sealed interface BallisticError {
    data object ReferencePointsMissing : BallisticError
    data object InvalidPixelsPerInch : BallisticError
    data object ZeroImpactsProvided : BallisticError
    data object CalculationFailed : BallisticError
}
