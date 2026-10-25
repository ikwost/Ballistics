from pathlib import Path
p=Path('core/domain/src/main/java/com/eli/ballisticspec/domain/util/MvTempInterpolator.kt')
p.write_text('''package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.MvTempNode

/** Stored nodes use Celsius and FPS; equal represented temperatures are ambiguous. */
internal fun isMvTempTableValid(table: List<MvTempNode>): Boolean {
    val temperatures = HashSet<Float>()
    return table.all { node ->
        node.temperatureCelsius.isFinite() && node.velocityFps.isFinite() &&
            node.velocityFps > 0f &&
            temperatures.add(if (node.temperatureCelsius == 0f) 0f else node.temperatureCelsius)
    }
}

object MvTempInterpolator {
    /**
     * Interpolates/extrapolates FPS at a represented Celsius temperature.
     * Empty tables use a 15 C baseline; single nodes use their own temperature.
     * Sensitivity is FPS per Fahrenheit degree, including finite negative values.
     * Invalid inputs or a nonpositive/nonfinite final Float throw IllegalArgumentException.
     */
    fun interpolateVelocity(
        table: List<MvTempNode>,
        targetTempCelsius: Float,
        fallbackVelocityFps: Float,
        sensitivityFpsPerF: Float = 0f
    ): Float {
        require(targetTempCelsius.isFinite() && sensitivityFpsPerF.isFinite())
        require(fallbackVelocityFps.isFinite() && fallbackVelocityFps > 0f)
        require(isMvTempTableValid(table))

        val query = targetTempCelsius.toDouble()
        val velocity = when (table.size) {
            0 -> fallbackVelocityFps.toDouble() + (query - 15.0) * 1.8 * sensitivityFpsPerF.toDouble()
            1 -> table.single().let { node ->
                node.velocityFps.toDouble() +
                    (query - node.temperatureCelsius.toDouble()) * 1.8 * sensitivityFpsPerF.toDouble()
            }
            else -> {
                val sorted = table.sortedBy { it.temperatureCelsius }
                val exact = sorted.firstOrNull { it.temperatureCelsius == targetTempCelsius }
                if (exact != null) exact.velocityFps.toDouble() else {
                    val upper = sorted.indexOfFirst { it.temperatureCelsius > targetTempCelsius }
                    val left = when {
                        upper == 0 -> 0
                        upper == -1 -> sorted.lastIndex - 1
                        else -> upper - 1
                    }
                    val a = sorted[left]
                    val b = sorted[left + 1]
                    val ratio = (query - a.temperatureCelsius.toDouble()) /
                        (b.temperatureCelsius.toDouble() - a.temperatureCelsius.toDouble())
                    a.velocityFps.toDouble() + ratio * (b.velocityFps.toDouble() - a.velocityFps.toDouble())
                }
            }
        }
        val result = velocity.toFloat()
        require(result.isFinite() && result > 0f)
        return result
    }
}
''',encoding='utf-8')

def replace(path, old, new):
 p=Path(path); text=p.read_text(encoding='utf-8'); assert text.count(old)==1,old
 p.write_text(text.replace(old,new),encoding='utf-8')
replace('core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/validation/ValidateProfileInputUseCase.kt',
 'class ValidateProfileInputUseCase () {', '''class ValidateProfileInputUseCase () {

    internal fun validateMvTempTable(table: List<com.eli.ballisticspec.core.model.MvTempNode>): Boolean =
        com.eli.ballisticspec.domain.util.isMvTempTableValid(table)''')
replace('core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SaveFavoriteProfileUseCase.kt',
 '        val existingProfile = input.id?.let { id -> existingProfiles.firstOrNull { it.id == id } }',
 '''        if (!validateProfileInput.validateMvTempTable(input.mvTempTable)) {
            return Result.Error(ProfileSaveError.DatabaseError)
        }

        val existingProfile = input.id?.let { id -> existingProfiles.firstOrNull { it.id == id } }''')
vm='feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt'
replace(vm,'''                val newTable = (state.mvTempTable + action.node).sortedBy { it.temperatureCelsius }
                state.copy(mvTempTable = newTable)''', '''                val proposed = state.mvTempTable + action.node
                if (isMvTempTableValid(proposed)) {
                    state.copy(mvTempTable = proposed.sortedBy { it.temperatureCelsius })
                } else state''')
replace(vm,'    private fun persistDraft(state: AddEditProfileUiState) {','''    // Feature-private equivalent: the domain predicate is internal to its module.
    private fun isMvTempTableValid(table: List<com.eli.ballisticspec.core.model.MvTempNode>): Boolean {
        val temperatures = HashSet<Float>()
        return table.all { node ->
            node.temperatureCelsius.isFinite() && node.velocityFps.isFinite() &&
                node.velocityFps > 0f &&
                temperatures.add(if (node.temperatureCelsius == 0f) 0f else node.temperatureCelsius)
        }
    }

    private fun persistDraft(state: AddEditProfileUiState) {
        if (!isMvTempTableValid(state.mvTempTable)) return''')
replace(vm,'    fun saveProfile() {','''    fun saveProfile() {
        if (!isMvTempTableValid(uiState.value.mvTempTable)) return''')
