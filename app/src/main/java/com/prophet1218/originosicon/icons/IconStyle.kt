package com.prophet1218.originosicon.icons

import androidx.annotation.StringRes
import com.prophet1218.originosicon.R

enum class IconStyle(@StringRes val title: Int, @StringRes val description: Int) {
    MATERIAL_YOU(R.string.style_material_you, R.string.style_material_you_desc),
    DOT_MATRIX(R.string.style_dot_matrix, R.string.style_dot_matrix_desc),
    FULL_COLOR(R.string.style_full_color, R.string.style_full_color_desc),
    GLASS(R.string.style_glass, R.string.style_glass_desc),
    AMOLED(R.string.style_amoled, R.string.style_amoled_desc),
    COLOR_CUSHION(R.string.style_cushion, R.string.style_cushion_desc),
}
