package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.models.ThemeMode

@Immutable
data class NovanexSemanticColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val pillSurface: Color = surfaceElevated,
    val accent: Color,
    val secondaryAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val warning: Color,
    val error: Color,
    val cardBorder: Color,
    val chartApps: Color = ChartApps,
    val chartImages: Color = ChartImages,
    val chartVideos: Color = ChartVideos,
    val chartAudio: Color = ChartAudio,
    val chartDocs: Color = ChartDocs,
    val chartDownloads: Color = ChartDownloads,
    val chartApk: Color = ChartApk,
    val chartOther: Color = ChartOther
)

val LocalNovanexColors = staticCompositionLocalOf {
    NovanexSemanticColors(
        isDark = false,
        background = LightBackground,
        surface = LightSurface,
        surfaceElevated = LightElevatedSurface,
        pillSurface = LightPillSurface,
        accent = LightAccent,
        secondaryAccent = LightSecondaryAccent,
        textPrimary = LightTextPrimary,
        textSecondary = LightTextSecondary,
        warning = LightWarning,
        error = LightError,
        cardBorder = LightCardBorder
    )
}

val LocalReduceMotion = staticCompositionLocalOf { false }

private val NovanexDarkColorScheme = darkColorScheme(
    primary = DarkAccent,
    onPrimary = Color(0xFF042215),
    primaryContainer = DarkElevatedSurface,
    onPrimaryContainer = DarkAccent,
    secondary = DarkSecondaryAccent,
    onSecondary = Color(0xFF042130),
    secondaryContainer = DarkElevatedSurface,
    onSecondaryContainer = DarkSecondaryAccent,
    tertiary = DarkWarning,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkElevatedSurface,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkCardBorder,
    error = DarkError,
    onError = Color(0xFF2B0606)
)

private val NovanexLightColorScheme = lightColorScheme(
    primary = LightSecondaryAccent,
    onPrimary = Color.White,
    primaryContainer = LightPillSurface,
    onPrimaryContainer = LightSecondaryAccent,
    secondary = LightAccent,
    onSecondary = Color.White,
    secondaryContainer = LightElevatedSurface,
    onSecondaryContainer = LightAccent,
    tertiary = LightWarning,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightElevatedSurface,
    onSurfaceVariant = LightTextSecondary,
    outline = LightCardBorder,
    error = LightError,
    onError = Color.White
)

private val NovanexShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NovanexCleanTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val semanticColors = if (useDark) {
        NovanexSemanticColors(
            isDark = true,
            background = DarkBackground,
            surface = DarkSurface,
            surfaceElevated = DarkElevatedSurface,
            pillSurface = DarkPillSurface,
            accent = DarkAccent,
            secondaryAccent = DarkSecondaryAccent,
            textPrimary = DarkTextPrimary,
            textSecondary = DarkTextSecondary,
            warning = DarkWarning,
            error = DarkError,
            cardBorder = DarkCardBorder
        )
    } else {
        NovanexSemanticColors(
            isDark = false,
            background = LightBackground,
            surface = LightSurface,
            surfaceElevated = LightElevatedSurface,
            pillSurface = LightPillSurface,
            accent = LightAccent,
            secondaryAccent = LightSecondaryAccent,
            textPrimary = LightTextPrimary,
            textSecondary = LightTextSecondary,
            warning = LightWarning,
            error = LightError,
            cardBorder = LightCardBorder
        )
    }

    val context = LocalContext.current
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = context.findActivity()
            if (activity != null) {
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    val reduceMotion = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }.getOrDefault(false)

    CompositionLocalProvider(
        LocalNovanexColors provides semanticColors,
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialTheme(
            colorScheme = if (useDark) NovanexDarkColorScheme else NovanexLightColorScheme,
            typography = NovanexTypography,
            shapes = NovanexShapes,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
