package com.weldrite.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.weldrite.app.R

/** Headings on weldrite.in use Outfit; body copy uses DM Sans. Both are bundled (OFL). */
val Outfit = FontFamily(
    Font(R.font.outfit_medium, FontWeight.Medium),
    Font(R.font.outfit_semibold, FontWeight.SemiBold),
    Font(R.font.outfit_bold, FontWeight.Bold),
)

val DmSans = FontFamily(
    Font(R.font.dmsans_regular, FontWeight.Normal),
    Font(R.font.dmsans_medium, FontWeight.Medium),
    Font(R.font.dmsans_bold, FontWeight.Bold),
)

private fun outfit(size: Int, line: Int, weight: FontWeight = FontWeight.Bold) =
    TextStyle(fontFamily = Outfit, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

private fun dmSans(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Double = 0.0) =
    TextStyle(fontFamily = DmSans, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.sp)

val WeldriteTypography = Typography(
    displaySmall = outfit(34, 42),
    headlineLarge = outfit(30, 38),
    headlineMedium = outfit(26, 34),
    headlineSmall = outfit(22, 30),
    titleLarge = outfit(20, 26, FontWeight.SemiBold),
    titleMedium = outfit(17, 24, FontWeight.SemiBold),
    titleSmall = outfit(15, 20, FontWeight.SemiBold),
    bodyLarge = dmSans(16, 24),
    bodyMedium = dmSans(14, 21),
    bodySmall = dmSans(12, 17),
    labelLarge = dmSans(14, 20, FontWeight.Medium),
    labelMedium = dmSans(12, 16, FontWeight.Medium),
    labelSmall = dmSans(11, 16, FontWeight.Medium, tracking = 0.4),
)

/** The site's small upper-case maroon section labels ("WHAT WE DO"). */
val EyebrowStyle = TextStyle(
    fontFamily = DmSans, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.8.sp,
)
