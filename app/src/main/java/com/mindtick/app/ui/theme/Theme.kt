package com.mindtick.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import com.mindtick.app.data.model.AccentColor
import com.mindtick.app.data.model.ReminderPriority
import com.mindtick.app.data.model.ThemeMode

private fun buildLightColorScheme(accent: AccentColor) = run {
    val primary = Color(accent.lightHex)
    val primaryContainer = lerp(primary, Color.White, 0.86f)
    val onPrimaryContainer = lerp(primary, Color(0xFF0E1015), 0.52f)
    lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = Color(0xFF4F5668),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFEBEEF4),
        onSecondaryContainer = Color(0xFF1A1F2C),
        tertiary = SuccessGreenLight,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFDDF5E9),
        onTertiaryContainer = Color(0xFF0A3924),
        background = LightBackground,
        onBackground = LightOnSurface,
        surface = LightSurface,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceContainer,
        onSurfaceVariant = LightOnSurfaceVariant,
        outline = LightOutline,
        outlineVariant = LightOutlineVariant,
        surfaceContainerLowest = LightSurfaceLowest,
        surfaceContainerLow = LightSurfaceLow,
        surfaceContainer = LightSurfaceContainer,
        surfaceContainerHigh = LightSurfaceHigh,
        surfaceContainerHighest = LightSurfaceHighest,
        error = ErrorLight,
        onError = Color.White,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight
    )
}

private fun buildDarkColorScheme(accent: AccentColor) = run {
    val primary = Color(accent.darkHex)
    val primaryContainer = lerp(primary, DarkBackground, 0.72f)
    val onPrimaryContainer = lerp(primary, Color.White, 0.68f)
    darkColorScheme(
        primary = primary,
        onPrimary = Color(0xFF111521),
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = Color(0xFFB5BDCE),
        onSecondary = Color(0xFF1F2430),
        secondaryContainer = Color(0xFF252A36),
        onSecondaryContainer = Color(0xFFE5E8F0),
        tertiary = SuccessGreenDark,
        onTertiary = Color(0xFF06291A),
        tertiaryContainer = Color(0xFF123C2A),
        onTertiaryContainer = Color(0xFFC5F4DC),
        background = DarkBackground,
        onBackground = DarkOnSurface,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceContainer,
        onSurfaceVariant = DarkOnSurfaceVariant,
        outline = DarkOutline,
        outlineVariant = DarkOutlineVariant,
        surfaceContainerLowest = DarkSurfaceLowest,
        surfaceContainerLow = DarkSurfaceLow,
        surfaceContainer = DarkSurfaceContainer,
        surfaceContainerHigh = DarkSurfaceHigh,
        surfaceContainerHighest = DarkSurfaceHighest,
        error = ErrorDark,
        onError = Color(0xFF4C0D16),
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark
    )
}

data class MindTickSemanticColors(
    val highPriority: Color,
    val mediumPriority: Color,
    val lowPriority: Color,
    val success: Color,
    val isDark: Boolean
) {
    fun priorityColor(priority: ReminderPriority): Color = when (priority) {
        ReminderPriority.HIGH -> highPriority
        ReminderPriority.MEDIUM -> mediumPriority
        ReminderPriority.LOW -> lowPriority
    }
}

val LocalSemanticColors = staticCompositionLocalOf {
    MindTickSemanticColors(
        highPriority = PriorityHighLight,
        mediumPriority = PriorityMediumLight,
        lowPriority = PriorityLowLight,
        success = SuccessGreenLight,
        isDark = false
    )
}

@Composable
fun MindTickTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    accentColor: AccentColor = AccentColor.INDIGO,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> buildDarkColorScheme(accentColor)
        else -> buildLightColorScheme(accentColor)
    }

    val semanticColors = if (useDark) {
        MindTickSemanticColors(
            highPriority = PriorityHighDark,
            mediumPriority = PriorityMediumDark,
            lowPriority = PriorityLowDark,
            success = SuccessGreenDark,
            isDark = true
        )
    } else {
        MindTickSemanticColors(
            highPriority = PriorityHighLight,
            mediumPriority = PriorityMediumLight,
            lowPriority = PriorityLowLight,
            success = SuccessGreenLight,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MindTickTypography,
            shapes = MindTickShapes,
            content = content
        )
    }
}
