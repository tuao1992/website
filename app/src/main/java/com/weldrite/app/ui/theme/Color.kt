package com.weldrite.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** Colours sampled from weldrite.in; fixed across light and dark themes. */
object Brand {
    val Maroon = Color(0xFF8D3132)
    val DeepMaroon = Color(0xFF360606)
    val Navy = Color(0xFF020E28)
    val Cream = Color(0xFFFFFBD6)
    val Tan = Color(0xFFD8A265)
    val Rose = Color(0xFFFFF8F8)
    val Charcoal = Color(0xFF333333)
    val SectionGrey = Color(0xFFF8F8F8)

    /** Product photos sit on white in both themes, as on the website. */
    val PhotoPlate = Color.White
    val WhatsApp = Color(0xFF25D366)
}

internal val LightColors = lightColorScheme(
    primary = Brand.Maroon,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD6),
    onPrimaryContainer = Color(0xFF3B0909),
    secondary = Brand.Navy,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE2F5),
    onSecondaryContainer = Brand.Navy,
    tertiary = Color(0xFF8A5A1C),
    onTertiary = Color.White,
    tertiaryContainer = Brand.Cream,
    onTertiaryContainer = Color(0xFF3A2A00),
    background = Color.White,
    onBackground = Brand.Navy,
    surface = Color.White,
    onSurface = Brand.Navy,
    surfaceVariant = Color(0xFFF3EDEC),
    // The site's #848484 body grey fails WCAG AA on white; this keeps the look at 4.9:1.
    onSurfaceVariant = Color(0xFF5E5A59),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Brand.SectionGrey,
    surfaceContainer = Color(0xFFF3F3F3),
    surfaceContainerHigh = Color(0xFFEDEDED),
    surfaceContainerHighest = Color(0xFFE6E6E6),
    outline = Color(0xFFC9BDBC),
    outlineVariant = Color(0xFFE8DEDD),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB4AB),
    onPrimary = Color(0xFF561E1E),
    primaryContainer = Brand.Maroon,
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFB8C4FF),
    onSecondary = Color(0xFF0E1F4D),
    secondaryContainer = Color(0xFF1E2A52),
    onSecondaryContainer = Color(0xFFDCE1FF),
    tertiary = Color(0xFFF2BE80),
    onTertiary = Color(0xFF472A00),
    tertiaryContainer = Color(0xFF5E3F11),
    onTertiaryContainer = Color(0xFFFFDDB8),
    background = Color(0xFF15110F),
    onBackground = Color(0xFFEDE0DE),
    surface = Color(0xFF15110F),
    onSurface = Color(0xFFEDE0DE),
    surfaceVariant = Color(0xFF534341),
    onSurfaceVariant = Color(0xFFD8C2BF),
    surfaceContainerLowest = Color(0xFF100C0B),
    surfaceContainerLow = Color(0xFF1E1918),
    surfaceContainer = Color(0xFF231D1C),
    surfaceContainerHigh = Color(0xFF2D2726),
    surfaceContainerHighest = Color(0xFF383130),
    outline = Color(0xFFA08C8A),
    outlineVariant = Color(0xFF534341),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)
