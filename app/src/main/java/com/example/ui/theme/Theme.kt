package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.AppStrings
import com.example.core.EnglishStrings
import com.example.core.UrduStrings

@Immutable
data class EduExtraColors(
    val sidebar: Color = EduSidebar,
    val sidebarActive: Color = EduSidebarActive,
    val onSidebar: Color = EduOnDark,
    val onSidebarMuted: Color = EduOnDarkMuted,
    val cardMain: Color = EduCardMain,
    val cardSecondary: Color = EduCardSecondary,
    val border: Color = EduBorder,
    val success: Color = EduSuccess,
    val warning: Color = EduWarning,
    val highlight: Color = EduHighlight,
    val textSecondary: Color = EduTextSecondary
)

val LocalEduColors = staticCompositionLocalOf { EduExtraColors() }
val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }
val LocalIsUrdu = staticCompositionLocalOf { false }

private val EduMediumColorScheme = lightColorScheme(
    primary = EduPrimary,
    onPrimary = Color(0xFFF5F7FA),
    primaryContainer = EduCardSecondary,
    onPrimaryContainer = EduTextMain,
    secondary = EduSecondary,
    onSecondary = Color(0xFFF5F7FA),
    secondaryContainer = Color(0xFFD5DFEC),
    onSecondaryContainer = EduTextMain,
    tertiary = EduHighlight,
    onTertiary = Color(0xFFFAF8FC),
    tertiaryContainer = Color(0xFFE7E0F1),
    onTertiaryContainer = EduTextMain,
    background = EduBackground,
    onBackground = EduTextMain,
    surface = EduCardMain,
    onSurface = EduTextMain,
    surfaceVariant = EduCardSecondary,
    onSurfaceVariant = EduTextSecondary,
    surfaceContainerLowest = EduCardMain,
    surfaceContainerLow = Color(0xFFECEFF4),
    surfaceContainer = EduCardSecondary,
    surfaceContainerHigh = Color(0xFFD4DDE8),
    surfaceContainerHighest = Color(0xFFCBD6E3),
    outline = EduBorder,
    outlineVariant = Color(0xFFD5DCE5),
    error = EduError,
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF4DFE1),
    onErrorContainer = Color(0xFF5D2529)
)

private val EduShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun EduMindTheme(
    appLanguage: String = "EN",
    content: @Composable () -> Unit
) {
    val isUrdu = appLanguage.equals("UR", ignoreCase = true)
    val layoutDirection = if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = if (isUrdu) UrduStrings else EnglishStrings

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalEduColors provides EduExtraColors(),
        LocalAppStrings provides strings,
        LocalIsUrdu provides isUrdu
    ) {
        MaterialTheme(
            colorScheme = EduMediumColorScheme,
            typography = eduMindTypography(isUrdu = isUrdu),
            shapes = EduShapes,
            content = content
        )
    }
}
