package com.nerdius.game.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.nerdius.game.R

/** "Playful Rocket" — the web version's heading/game font (var(--game-font-family)). */
val GameFont = FontFamily(Font(R.font.playful_rocket))

/** Nunito — the web version's body font (var(--game-font-body)). Variable font, so each weight is a variation. */
@OptIn(ExperimentalTextApi::class)
val BodyFont = FontFamily(
    listOf(400, 500, 600, 700, 800, 900).map { w ->
        Font(
            R.font.nunito,
            weight = FontWeight(w),
            variationSettings = FontVariation.Settings(FontVariation.weight(w))
        )
    }
)
