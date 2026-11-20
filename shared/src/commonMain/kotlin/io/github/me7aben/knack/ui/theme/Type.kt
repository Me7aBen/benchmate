package io.github.me7aben.knack.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Base = Typography()

/**
 * Compact, sturdy type scale: heavier headings and labels so instructions read at arm's length on a
 * bench, and slightly larger body text for step instructions. Uses the platform font for now.
 */
internal val KnackTypography: Typography =
    Typography(
        displayLarge = Base.displayLarge.copy(fontWeight = FontWeight.SemiBold),
        displayMedium = Base.displayMedium.copy(fontWeight = FontWeight.SemiBold),
        displaySmall = Base.displaySmall.copy(fontWeight = FontWeight.SemiBold),
        headlineLarge = Base.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
        headlineMedium = Base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
        headlineSmall = Base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = Base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = Base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = Base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = Base.bodyLarge.copy(fontSize = 17.sp, lineHeight = 26.sp),
        bodyMedium = Base.bodyMedium.copy(fontSize = 15.sp, lineHeight = 22.sp),
        bodySmall = Base.bodySmall,
        labelLarge = Base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        labelMedium = Base.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        labelSmall = Base.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
    )

/** Style for numbers the learner reads off a dial or counter. */
val NumericStyle: TextStyle = Base.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
