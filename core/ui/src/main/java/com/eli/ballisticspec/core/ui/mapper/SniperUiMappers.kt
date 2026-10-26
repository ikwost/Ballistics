package com.eli.ballisticspec.core.ui.mapper

import androidx.annotation.StringRes
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.ReticleType

val ReticleType.displayNameRes: Int
    @StringRes get() = when (this) {
        ReticleType.MIL_DOT -> R.string.reticle_mil_dot_name
        ReticleType.CHRISTMAS_TREE_MIL -> R.string.reticle_christmas_tree_name
        ReticleType.MOA_HASH -> R.string.reticle_moa_hash_name
        ReticleType.BDC_GERMAN4 -> R.string.reticle_bdc_german4_name
    }
