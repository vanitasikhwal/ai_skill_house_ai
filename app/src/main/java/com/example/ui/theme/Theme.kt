package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class KavachExtendedColors(
    val primaryFixed: Color,
    val primaryFixedDim: Color,
    val onPrimaryFixed: Color,
    val onPrimaryFixedVariant: Color,
    val secondaryFixed: Color,
    val secondaryFixedDim: Color,
    val onSecondaryFixed: Color,
    val onSecondaryFixedVariant: Color,
    val tertiaryFixed: Color,
    val tertiaryFixedDim: Color,
    val onTertiaryFixed: Color,
    val onTertiaryFixedVariant: Color,
    val surfaceDim: Color,
)

private val LightExtendedColors = KavachExtendedColors(
    primaryFixed = KavachPrimaryFixed,
    primaryFixedDim = KavachPrimaryFixedDim,
    onPrimaryFixed = KavachOnPrimaryFixed,
    onPrimaryFixedVariant = KavachOnPrimaryFixedVariant,
    secondaryFixed = KavachSecondaryFixed,
    secondaryFixedDim = KavachSecondaryFixedDim,
    onSecondaryFixed = KavachOnSecondaryFixed,
    onSecondaryFixedVariant = KavachOnSecondaryFixedVariant,
    tertiaryFixed = KavachTertiaryFixed,
    tertiaryFixedDim = KavachTertiaryFixedDim,
    onTertiaryFixed = KavachOnTertiaryFixed,
    onTertiaryFixedVariant = KavachOnTertiaryFixedVariant,
    surfaceDim = KavachSurfaceDim,
)

private val DarkExtendedColors = KavachExtendedColors(
    primaryFixed = KavachPrimaryFixed,
    primaryFixedDim = KavachPrimaryFixedDim,
    onPrimaryFixed = KavachOnPrimaryFixed,
    onPrimaryFixedVariant = KavachOnPrimaryFixedVariant,
    secondaryFixed = KavachSecondaryFixed,
    secondaryFixedDim = KavachSecondaryFixedDim,
    onSecondaryFixed = KavachOnSecondaryFixed,
    onSecondaryFixedVariant = KavachOnSecondaryFixedVariant,
    tertiaryFixed = KavachTertiaryFixed,
    tertiaryFixedDim = KavachTertiaryFixedDim,
    onTertiaryFixed = KavachOnTertiaryFixed,
    onTertiaryFixedVariant = KavachOnTertiaryFixedVariant,
    surfaceDim = KavachDarkSurfaceContainerHighest,
)

val LocalKavachColors = staticCompositionLocalOf { LightExtendedColors }

private val KavachLightColorScheme = lightColorScheme(
    primary = KavachPrimary,
    onPrimary = KavachOnPrimary,
    primaryContainer = KavachPrimaryContainer,
    onPrimaryContainer = KavachOnPrimaryContainer,
    secondary = KavachSecondary,
    onSecondary = KavachOnSecondary,
    secondaryContainer = KavachSecondaryContainer,
    onSecondaryContainer = KavachOnSecondaryContainer,
    tertiary = KavachTertiary,
    onTertiary = KavachOnTertiary,
    tertiaryContainer = KavachTertiaryContainer,
    onTertiaryContainer = KavachOnTertiaryContainer,
    error = KavachError,
    onError = KavachOnError,
    errorContainer = KavachErrorContainer,
    onErrorContainer = KavachOnErrorContainer,
    background = KavachSurface,
    onBackground = KavachOnSurface,
    surface = KavachSurface,
    onSurface = KavachOnSurface,
    surfaceVariant = KavachSurfaceVariant,
    onSurfaceVariant = KavachOnSurfaceVariant,
    surfaceContainerLowest = KavachSurfaceContainerLowest,
    surfaceContainerLow = KavachSurfaceContainerLow,
    surfaceContainer = KavachSurfaceContainer,
    surfaceContainerHigh = KavachSurfaceContainerHigh,
    surfaceContainerHighest = KavachSurfaceContainerHighest,
    outline = KavachOutline,
    outlineVariant = KavachOutlineVariant,
    inverseSurface = KavachInverseSurface,
    inverseOnSurface = KavachInverseOnSurface,
    inversePrimary = KavachInversePrimary,
    surfaceTint = KavachPrimary,
)

private val KavachDarkColorScheme = darkColorScheme(
    primary = KavachPrimaryFixedDim,
    onPrimary = KavachOnPrimaryFixed,
    primaryContainer = KavachPrimaryContainer,
    onPrimaryContainer = KavachOnPrimaryContainer,
    secondary = KavachSecondaryFixedDim,
    onSecondary = KavachOnSecondaryFixed,
    secondaryContainer = KavachSecondaryContainer,
    onSecondaryContainer = KavachOnSecondaryContainer,
    tertiary = KavachTertiaryFixedDim,
    onTertiary = KavachOnTertiaryFixed,
    tertiaryContainer = KavachTertiaryContainer,
    onTertiaryContainer = KavachOnTertiaryContainer,
    error = KavachSecondaryFixedDim,
    onError = KavachOnSecondaryFixed,
    errorContainer = KavachOnErrorContainer,
    onErrorContainer = KavachErrorContainer,
    background = KavachDarkSurface,
    onBackground = KavachDarkOnSurface,
    surface = KavachDarkSurface,
    onSurface = KavachDarkOnSurface,
    surfaceVariant = KavachDarkSurfaceContainerHighest,
    onSurfaceVariant = KavachDarkOnSurfaceVariant,
    surfaceContainerLowest = KavachDarkSurfaceContainerLowest,
    surfaceContainerLow = KavachDarkSurfaceContainerLow,
    surfaceContainer = KavachDarkSurfaceContainer,
    surfaceContainerHigh = KavachDarkSurfaceContainerHigh,
    surfaceContainerHighest = KavachDarkSurfaceContainerHighest,
    outline = KavachOutline,
    outlineVariant = KavachOnSurfaceVariant,
    inverseSurface = KavachSurface,
    inverseOnSurface = KavachOnSurface,
    inversePrimary = KavachPrimary,
    surfaceTint = KavachPrimaryFixedDim,
)

object KavachThemeTokens {
    val extended: KavachExtendedColors
        @Composable get() = LocalKavachColors.current
}

@Composable
fun KavachTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) KavachDarkColorScheme else KavachLightColorScheme
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalKavachColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KavachTypography,
            content = content,
        )
    }
}
