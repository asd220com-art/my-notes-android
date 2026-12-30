package com.mynotes.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.mynotes.app.data.model.AppLanguage
import com.mynotes.app.data.model.AppSettings
import com.mynotes.app.data.model.DarkTone
import com.mynotes.app.data.model.LightTone
import com.mynotes.app.data.model.ThemeMode
import java.util.Locale

val LocalAppPalette = compositionLocalOf { DarkGrayPalette }
val LocalIsArabic = compositionLocalOf { true }
val LocalNoteFontSize = compositionLocalOf { 16 }

@Composable
fun MyNotesTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val palette = when {
        useDark && settings.darkTone == DarkTone.BLACK -> DarkBlackPalette
        useDark -> DarkGrayPalette
        !useDark && settings.lightTone == LightTone.WHITE -> LightWhitePalette
        else -> LightPaperPalette
    }

    val isArabic = when (settings.language) {
        AppLanguage.AR -> true
        AppLanguage.EN -> false
        AppLanguage.SYSTEM -> Locale.getDefault().language == "ar"
    }

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color(0xFF002022),
            secondary = palette.accent,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surface2,
            onSurfaceVariant = palette.muted,
            error = palette.danger,
            outline = palette.line
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            secondary = palette.accent,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surface2,
            onSurfaceVariant = palette.muted,
            error = palette.danger,
            outline = palette.line
        )
    }

    val typography = Typography(
        headlineMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = 34.sp
        ),
        titleLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 28.sp
        ),
        titleMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = 24.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 16.sp,
            lineHeight = 26.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 14.sp,
            lineHeight = 22.sp
        ),
        labelMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
    )

    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalAppPalette provides palette,
        LocalIsArabic provides isArabic,
        LocalNoteFontSize provides settings.fontSizeSp,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
