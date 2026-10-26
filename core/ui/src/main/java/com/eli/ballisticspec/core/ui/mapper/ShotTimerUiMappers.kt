package com.eli.ballisticspec.core.ui.mapper

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.DrillPreset

val DrillPreset.displayNameRes: Int
    @StringRes get() = when (this) {
        DrillPreset.FREE_PRACTICE -> R.string.drill_free_practice_name
        DrillPreset.BILL_DRILL -> R.string.drill_bill_drill_name
        DrillPreset.EL_PRESIDENTE -> R.string.drill_el_presidente_name
        DrillPreset.MOZAMBIQUE -> R.string.drill_mozambique_drill_name
        DrillPreset.FAST_DRILL -> R.string.drill_fast_drill_name
        DrillPreset.STEEL_CHALLENGE -> R.string.drill_steel_challenge_name
        DrillPreset.DRAW_FIRST_SHOT -> R.string.drill_draw_first_shot_name
        DrillPreset.CUSTOM -> R.string.drill_custom_drill_name
    }

val DrillPreset.descriptionRes: Int
    @StringRes get() = when (this) {
        DrillPreset.FREE_PRACTICE -> R.string.drill_free_practice_desc
        DrillPreset.BILL_DRILL -> R.string.drill_bill_drill_desc
        DrillPreset.EL_PRESIDENTE -> R.string.drill_el_presidente_desc
        DrillPreset.MOZAMBIQUE -> R.string.drill_mozambique_drill_desc
        DrillPreset.FAST_DRILL -> R.string.drill_fast_drill_desc
        DrillPreset.STEEL_CHALLENGE -> R.string.drill_steel_challenge_desc
        DrillPreset.DRAW_FIRST_SHOT -> R.string.drill_draw_first_shot_desc
        DrillPreset.CUSTOM -> R.string.drill_custom_drill_desc
    }
