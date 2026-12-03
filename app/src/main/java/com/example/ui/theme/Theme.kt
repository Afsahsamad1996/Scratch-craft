package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AtelierLightScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = SageSecondary,
    onSecondary = Color.White,
    secondaryContainer = SageContainer,
    onSecondaryContainer = OnSageContainer,
    tertiary = BrassTertiary,
    onTertiary = Color.White,
    tertiaryContainer = BrassContainer,
    onTertiaryContainer = OnBrassContainer,
    background = AtelierAlabaster,
    onBackground = AtelierInk,
    surface = AtelierSurface,
    onSurface = AtelierInk,
    surfaceVariant = AtelierClay,
    onSurfaceVariant = AtelierMutedInk,
    surfaceContainerLowest = AtelierSurface,
    surfaceContainerLow = AtelierAlabaster,
    surfaceContainer = AtelierClay,
    surfaceContainerHigh = AtelierClayDeep,
    outline = Color(0xFFD5C8B8),
    outlineVariant = Color(0xFFE7DDD0),
    error = CraftError,
    onError = Color.White,
    errorContainer = CraftErrorContainer
)

private val WorkshopDarkScheme = darkColorScheme(
    primary = TerracottaLight,
    onPrimary = Color(0xFF421505),
    primaryContainer = TerracottaDarkContainer,
    onPrimaryContainer = TerracottaContainer,
    secondary = SageLight,
    onSecondary = Color(0xFF0A241B),
    secondaryContainer = SageDarkContainer,
    onSecondaryContainer = SageContainer,
    tertiary = BrassLight,
    onTertiary = Color(0xFF332100),
    tertiaryContainer = BrassDarkContainer,
    onTertiaryContainer = BrassContainer,
    background = WorkshopObsidian,
    onBackground = WorkshopCream,
    surface = WorkshopSurface,
    onSurface = WorkshopCream,
    surfaceVariant = WorkshopSurfaceHigh,
    onSurfaceVariant = WorkshopMuted,
    surfaceContainerLowest = WorkshopObsidian,
    surfaceContainerLow = WorkshopSurface,
    surfaceContainer = WorkshopSurfaceHigh,
    surfaceContainerHigh = Color(0xFF3A312C),
    outline = Color(0xFF534840),
    outlineVariant = Color(0xFF38302B),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

val AtelierShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun ScratchCraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) WorkshopDarkScheme else AtelierLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AtelierShapes,
        content = content
    )
}
