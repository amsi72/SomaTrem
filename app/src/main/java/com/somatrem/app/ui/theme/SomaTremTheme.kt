package com.somatrem.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.somatrem.app.data.model.AppThemeMode

@Immutable
data class ScorecardColors(
    val paperBackground: Color,
    val cellBackground: Color,
    val headerBackground: Color,
    val subTotalBackground: Color,
    val gameTotalBackground: Color,
    val activeRoundBackground: Color,
    val leaderCellBackground: Color,
    val leaderAccent: Color,
    val gridBorder: Color,
    val columnDivider: Color,
    val totalBorder: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val dominoFace: Color,
    val dominoBorder: Color,
    val dominoPip: Color
)

val LocalScorecardColors = staticCompositionLocalOf {
    ScorecardColors(
        paperBackground = Color(0xFFFAF8F3),
        cellBackground = Color(0xFFFFFFFF),
        headerBackground = Color(0xFFF0ECE1),
        subTotalBackground = Color(0xFFECE6D8),
        gameTotalBackground = Color(0xFFDFD7C4),
        activeRoundBackground = Color(0xFFFFF5D6),
        leaderCellBackground = Color(0xFFE3F3EA),
        leaderAccent = Color(0xFF1B6B46),
        gridBorder = Color(0xFFC6C0B4),
        columnDivider = Color(0xFFA8A193),
        totalBorder = Color(0xFF2B353D),
        primaryText = Color(0xFF172129),
        secondaryText = Color(0xFF4F5D67),
        dominoFace = Color(0xFFFDFBF7),
        dominoBorder = Color(0xFF303840),
        dominoPip = Color(0xFF171C20)
    )
}

private val ClassicLightScheme = lightColorScheme(
    primary = Color(0xFF1B6B46),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6EFE1),
    onPrimaryContainer = Color(0xFF0A301E),
    secondary = Color(0xFF9C7212),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF6E7C1),
    onSecondaryContainer = Color(0xFF362500),
    background = Color(0xFFFAF8F3),
    onBackground = Color(0xFF172129),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF172129),
    surfaceVariant = Color(0xFFF0ECE1),
    onSurfaceVariant = Color(0xFF46525B),
    outline = Color(0xFFC6C0B4),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF54C08A),
    onPrimary = Color(0xFF003820),
    primaryContainer = Color(0xFF145235),
    onPrimaryContainer = Color(0xFFD6EFE1),
    secondary = Color(0xFFE0B450),
    onSecondary = Color(0xFF3A2800),
    secondaryContainer = Color(0xFF594008),
    onSecondaryContainer = Color(0xFFF9E9C2),
    background = Color(0xFF121619),
    onBackground = Color(0xFFE8EEF2),
    surface = Color(0xFF1A2025),
    onSurface = Color(0xFFE8EEF2),
    surfaceVariant = Color(0xFF232B32),
    onSurfaceVariant = Color(0xFFB5C0C9),
    outline = Color(0xFF3A454F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private val AmoledScheme = darkColorScheme(
    primary = Color(0xFF5ED498),
    onPrimary = Color(0xFF003820),
    primaryContainer = Color(0xFF0F3D28),
    onPrimaryContainer = Color(0xFFD6EFE1),
    secondary = Color(0xFFE8BE5A),
    onSecondary = Color(0xFF3A2800),
    secondaryContainer = Color(0xFF4A3506),
    onSecondaryContainer = Color(0xFFF9E9C2),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F5F7),
    surface = Color(0xFF0B0E11),
    onSurface = Color(0xFFF2F5F7),
    surfaceVariant = Color(0xFF151B20),
    onSurfaceVariant = Color(0xFFB9C4CD),
    outline = Color(0xFF2C353D),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private val ClassicLightScorecard = ScorecardColors(
    paperBackground = Color(0xFFFAF8F3),
    cellBackground = Color(0xFFFFFFFF),
    headerBackground = Color(0xFFF0ECE1),
    subTotalBackground = Color(0xFFECE6D8),
    gameTotalBackground = Color(0xFFDFD7C4),
    activeRoundBackground = Color(0xFFFFF5D6),
    leaderCellBackground = Color(0xFFE3F3EA),
    leaderAccent = Color(0xFF1B6B46),
    gridBorder = Color(0xFFC6C0B4),
    columnDivider = Color(0xFFA8A193),
    totalBorder = Color(0xFF2B353D),
    primaryText = Color(0xFF172129),
    secondaryText = Color(0xFF4F5D67),
    dominoFace = Color(0xFFFDFBF7),
    dominoBorder = Color(0xFF2C353D),
    dominoPip = Color(0xFF171C20)
)

private val DarkScorecard = ScorecardColors(
    paperBackground = Color(0xFF121619),
    cellBackground = Color(0xFF1A2025),
    headerBackground = Color(0xFF21282F),
    subTotalBackground = Color(0xFF252E36),
    gameTotalBackground = Color(0xFF1E3229),
    activeRoundBackground = Color(0xFF332C16),
    leaderCellBackground = Color(0xFF18382A),
    leaderAccent = Color(0xFF54C08A),
    gridBorder = Color(0xFF42505D),
    columnDivider = Color(0xFF728A9E),
    totalBorder = Color(0xFF9EB3C4),
    primaryText = Color(0xFFEAF0F4),
    secondaryText = Color(0xFFB0BCC6),
    dominoFace = Color(0xFFF4F1EA),
    dominoBorder = Color(0xFF4D5963),
    dominoPip = Color(0xFF181C20)
)

private val AmoledScorecard = ScorecardColors(
    paperBackground = Color(0xFF000000),
    cellBackground = Color(0xFF07090B),
    headerBackground = Color(0xFF10151A),
    subTotalBackground = Color(0xFF141A20),
    gameTotalBackground = Color(0xFF0E241A),
    activeRoundBackground = Color(0xFF26200D),
    leaderCellBackground = Color(0xFF0C2B1D),
    leaderAccent = Color(0xFF5ED498),
    gridBorder = Color(0xFF35424E),
    columnDivider = Color(0xFF667E92),
    totalBorder = Color(0xFF92A8BA),
    primaryText = Color(0xFFF5F8FA),
    secondaryText = Color(0xFFB4C0CA),
    dominoFace = Color(0xFFF4F1EA),
    dominoBorder = Color(0xFF47525C),
    dominoPip = Color(0xFF14181C)
)

private val SomaTremTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun SomaTremTheme(
    themeMode: AppThemeMode,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isLight = themeMode == AppThemeMode.CLASSIC_LIGHT

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isLight) dynamicLightColorScheme(context) else dynamicDarkColorScheme(context)
        }
        themeMode == AppThemeMode.CLASSIC_LIGHT -> ClassicLightScheme
        themeMode == AppThemeMode.DARK -> DarkScheme
        else -> AmoledScheme
    }

    val scorecardColors = when (themeMode) {
        AppThemeMode.CLASSIC_LIGHT -> ClassicLightScorecard
        AppThemeMode.DARK -> DarkScorecard
        AppThemeMode.AMOLED -> AmoledScorecard
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.Transparent.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = Color.Transparent.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = isLight
            controller.isAppearanceLightNavigationBars = isLight
        }
    }

    CompositionLocalProvider(LocalScorecardColors provides scorecardColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SomaTremTypography,
            content = content
        )
    }
}
