package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.IndustryMode

private val RestaurantColorScheme = lightColorScheme(
    primary = RestOrange,
    onPrimary = PureWhite,
    primaryContainer = RestOrangeSoft,
    onPrimaryContainer = RestOrangeDark,
    secondary = Emerald,
    onSecondary = PureWhite,
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = EmeraldDark,
    tertiary = Slate700,
    onTertiary = PureWhite,
    background = Slate100,
    onBackground = Slate900,
    surface = PureWhite,
    onSurface = Slate900,
    surfaceVariant = Slate50,
    onSurfaceVariant = Slate600,
    outline = Slate200,
    outlineVariant = Slate300,
    error = RedDanger,
    onError = PureWhite,
    errorContainer = RedSoft,
    onErrorContainer = RedDanger
)

private val PharmacyColorScheme = lightColorScheme(
    primary = PharmIndigo,
    onPrimary = PureWhite,
    primaryContainer = PharmIndigoSoft,
    onPrimaryContainer = PharmIndigoDark,
    secondary = Emerald,
    onSecondary = PureWhite,
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = EmeraldDark,
    tertiary = ScheduleHRose,
    onTertiary = PureWhite,
    background = Slate100,
    onBackground = Slate900,
    surface = PureWhite,
    onSurface = Slate900,
    surfaceVariant = Slate50,
    onSurfaceVariant = Slate600,
    outline = Slate200,
    outlineVariant = Slate300,
    error = RedDanger,
    onError = PureWhite,
    errorContainer = RedSoft,
    onErrorContainer = RedDanger
)

private val PosShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun LedgerPosTheme(
    mode: IndustryMode = IndustryMode.RESTAURANT,
    content: @Composable () -> Unit
) {
    val colorScheme = when (mode) {
        IndustryMode.RESTAURANT -> RestaurantColorScheme
        IndustryMode.PHARMACY -> PharmacyColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = PosShapes,
        content = content
    )
}
