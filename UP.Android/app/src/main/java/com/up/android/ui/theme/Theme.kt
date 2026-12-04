package com.up.android.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class UpSemanticColors(
    val isDark: Boolean,
    val topBarContainer: Color,
    val onTopBarContainer: Color,
    val cardBorder: Color,
    val accentText: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color
)

private val LightUpColors = UpSemanticColors(
    isDark = false,
    topBarContainer = UpAsphaltBlue,
    onTopBarContainer = UpPureWhite,
    cardBorder = UpBorderGray,
    accentText = UpElectricBlue,
    success = UpAvailableGreen,
    successContainer = UpLightSuccessContainer,
    onSuccessContainer = UpLightOnSuccessContainer,
    warning = UpAlertAmber,
    warningContainer = UpLightWarningContainer,
    onWarningContainer = UpLightOnWarningContainer,
    danger = UpOccupiedRed,
    dangerContainer = UpLightDangerContainer,
    onDangerContainer = UpLightOnDangerContainer
)

private val DarkUpColors = UpSemanticColors(
    isDark = true,
    topBarContainer = UpDarkBackground,
    onTopBarContainer = UpDarkTextPrimary,
    cardBorder = UpDarkBorder,
    accentText = UpDarkAccentText,
    success = UpAvailableGreen,
    successContainer = UpDarkSuccessContainer,
    onSuccessContainer = UpDarkOnSuccessContainer,
    warning = UpAlertAmber,
    warningContainer = UpDarkWarningContainer,
    onWarningContainer = UpDarkOnWarningContainer,
    danger = UpOccupiedRed,
    dangerContainer = UpDarkDangerContainer,
    onDangerContainer = UpDarkOnDangerContainer
)

val LocalUpColors = staticCompositionLocalOf { LightUpColors }

object UpTheme {
    val colors: UpSemanticColors
        @Composable get() = LocalUpColors.current
}

private val LightColorScheme = lightColorScheme(
    primary = UpElectricBlue,
    onPrimary = UpPureWhite,
    primaryContainer = UpLightPrimaryContainer,
    onPrimaryContainer = UpLightOnPrimaryContainer,
    secondary = UpAsphaltBlue,
    onSecondary = UpPureWhite,
    secondaryContainer = UpLightSurfaceSubtle,
    onSecondaryContainer = UpAsphaltBlue,
    tertiary = UpAvailableGreen,
    onTertiary = UpPureWhite,
    background = UpMistGray,
    onBackground = UpAsphaltBlue,
    surface = UpPureWhite,
    onSurface = UpAsphaltBlue,
    surfaceVariant = UpLightSurfaceSubtle,
    onSurfaceVariant = UpLightTextSecondary,
    surfaceContainerLowest = UpPureWhite,
    surfaceContainerLow = UpMistGray,
    surfaceContainer = UpPureWhite,
    surfaceContainerHigh = UpLightSurfaceSubtle,
    surfaceContainerHighest = UpBorderGray,
    outline = UpBorderGray,
    outlineVariant = UpLightSurfaceSubtle,
    error = UpOccupiedRed,
    onError = UpPureWhite,
    errorContainer = UpLightDangerContainer,
    onErrorContainer = UpLightOnDangerContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = UpDarkElectricBlue,
    onPrimary = UpPureWhite,
    primaryContainer = UpDarkPrimaryContainer,
    onPrimaryContainer = UpDarkOnPrimaryContainer,
    secondary = UpDarkTextSecondary,
    onSecondary = UpDarkBackground,
    secondaryContainer = UpDarkSurfaceVariant,
    onSecondaryContainer = UpDarkTextPrimary,
    tertiary = UpAvailableGreen,
    onTertiary = UpDarkBackground,
    background = UpDarkBackground,
    onBackground = UpDarkTextPrimary,
    surface = UpDarkSurface,
    onSurface = UpDarkTextPrimary,
    surfaceVariant = UpDarkSurfaceVariant,
    onSurfaceVariant = UpDarkTextSecondary,
    surfaceContainerLowest = UpDarkBackground,
    surfaceContainerLow = UpDarkBackground,
    surfaceContainer = UpDarkSurface,
    surfaceContainerHigh = UpDarkSurfaceElevated,
    surfaceContainerHighest = UpDarkSurfaceVariant,
    outline = UpDarkBorder,
    outlineVariant = UpDarkSurfaceVariant,
    error = UpOccupiedRed,
    onError = UpPureWhite,
    errorContainer = UpDarkDangerContainer,
    onErrorContainer = UpDarkOnDangerContainer
)

/**
 * Lineamientos de bordes: 8dp para botones/inputs, 12dp para tarjetas.
 */
val UpShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun UPAndroidTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val upColors = if (darkTheme) DarkUpColors else LightUpColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = upColors.topBarContainer.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = colorScheme.surfaceContainer.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            // El encabezado siempre usa un tono oscuro (#1E293B en claro, #0F172A en oscuro)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalUpColors provides upColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = UpShapes,
            content = content
        )
    }
}
