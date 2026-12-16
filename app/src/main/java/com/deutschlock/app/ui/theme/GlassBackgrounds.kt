package com.deutschlock.app.ui.theme

import com.deutschlock.app.R

data class LiquidGlassBackgroundOption(
    val id: String,
    val label: String,
    val drawableId: Int,
    val thumbnailId: Int,
    val photographer: String,
)

object LiquidGlassBackgrounds {
    const val DEFAULT_ID = "warm"

    val options = listOf(
        LiquidGlassBackgroundOption("warm", "Warm", R.drawable.glass_background_warm, R.drawable.glass_background_warm_thumb, "sirasit gullasu"),
        LiquidGlassBackgroundOption("mist", "Misty", R.drawable.glass_background_mist, R.drawable.glass_background_mist_thumb, "bmarcel"),
        LiquidGlassBackgroundOption("abstract", "Abstract", R.drawable.glass_background_abstract, R.drawable.glass_background_abstract_thumb, "Yue Ma"),
        LiquidGlassBackgroundOption("foliage", "Foliage", R.drawable.glass_background_foliage, R.drawable.glass_background_foliage_thumb, "Jason Mayer"),
        LiquidGlassBackgroundOption("ocean", "Ocean", R.drawable.glass_background_ocean, R.drawable.glass_background_ocean_thumb, "Ivan Bandura"),
    )

    fun drawableFor(id: String): Int = options.firstOrNull { it.id == id }?.drawableId
        ?: options.first { it.id == DEFAULT_ID }.drawableId
}
