package com.example.britstolconnect.bins.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.britstolconnect.R

/**
 * Headings: Plus Jakarta Sans – modern, friendly and confident.
 * Bundled in res/font so it works offline. Headings never use light weights, so Normal and Medium
 * also map to SemiBold – that way nothing ever falls back to the default Roboto.
 */
val JakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold)
)

/**
 * Body text: Atkinson Hyperlegible, designed by the Braille Institute for low-vision readers.
 * Easily confused characters (I l 1, O 0, b d) are deliberately made different – handy for
 * postcodes, barcodes and reference numbers like "BB-261112-RUB".
 */
val AtkinsonHyperlegible = FontFamily(
    Font(R.font.atkinson_hyperlegible_regular, FontWeight.Normal),
    Font(R.font.atkinson_hyperlegible_bold, FontWeight.Bold)
)

/** Start from Material's standard sizes and swap in our two fonts. */
private val base = Typography()

val Typography = Typography(
    // ---- Big, bold headings: Plus Jakarta Sans ----
    displayLarge = base.displayLarge.copy(fontFamily = JakartaSans, fontWeight = FontWeight.ExtraBold),
    displayMedium = base.displayMedium.copy(fontFamily = JakartaSans, fontWeight = FontWeight.ExtraBold),
    displaySmall = base.displaySmall.copy(fontFamily = JakartaSans, fontWeight = FontWeight.Bold),
    headlineLarge = base.headlineLarge.copy(fontFamily = JakartaSans, fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontFamily = JakartaSans, fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontFamily = JakartaSans, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleLarge = base.titleLarge.copy(fontFamily = JakartaSans, fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontFamily = JakartaSans, fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontFamily = JakartaSans, fontWeight = FontWeight.SemiBold),

    // ---- Reading text: Atkinson Hyperlegible, a touch more line spacing for comfort ----
    bodyLarge = base.bodyLarge.copy(fontFamily = AtkinsonHyperlegible, lineHeight = 26.sp),
    bodyMedium = base.bodyMedium.copy(fontFamily = AtkinsonHyperlegible, lineHeight = 22.sp),
    bodySmall = base.bodySmall.copy(fontFamily = AtkinsonHyperlegible, lineHeight = 18.sp),

    // ---- Buttons and tabs: Jakarta for punch; small labels stay hyperlegible ----
    labelLarge = base.labelLarge.copy(fontFamily = JakartaSans, fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.copy(fontFamily = AtkinsonHyperlegible, fontWeight = FontWeight.Bold),
    labelSmall = base.labelSmall.copy(fontFamily = AtkinsonHyperlegible)
)
