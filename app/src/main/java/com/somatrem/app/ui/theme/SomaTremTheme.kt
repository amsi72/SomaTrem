package com.somatrem.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.ColorScheme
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

val LocalScorecardColors = staticCompositionLocalOf { ClassicLightScorecard }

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

private fun buildDarkScheme(
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    background: Color,
    surface: Color,
    surfaceVariant: Color,
    outline: Color
): ColorScheme = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = primary,
    onSecondary = onPrimary,
    secondaryContainer = primaryContainer,
    onSecondaryContainer = onPrimaryContainer,
    background = background,
    onBackground = Color(0xFFF0F4F8),
    surface = surface,
    onSurface = Color(0xFFF0F4F8),
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = Color(0xFFB8C2CC),
    outline = outline,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private val DarkBlueScheme = buildDarkScheme(
    primary = Color(0xFF3B9DF8),
    onPrimary = Color(0xFF002D54),
    primaryContainer = Color(0xFF10385C),
    onPrimaryContainer = Color(0xFFD0E7FF),
    background = Color(0xFF0B1420),
    surface = Color(0xFF121E2E),
    surfaceVariant = Color(0xFF1A2A40),
    outline = Color(0xFF334C6B)
)

private val AmoledScheme = buildDarkScheme(
    primary = Color(0xFF5ED498),
    onPrimary = Color(0xFF003820),
    primaryContainer = Color(0xFF0F3D28),
    onPrimaryContainer = Color(0xFFD6EFE1),
    background = Color(0xFF000000),
    surface = Color(0xFF0B0E11),
    surfaceVariant = Color(0xFF151B20),
    outline = Color(0xFF34424E)
)

private val GraphiteScheme = buildDarkScheme(
    primary = Color(0xFF8AA4B5),
    onPrimary = Color(0xFF16242D),
    primaryContainer = Color(0xFF283742),
    onPrimaryContainer = Color(0xFFDCE8F0),
    background = Color(0xFF14181B),
    surface = Color(0xFF1C2126),
    surfaceVariant = Color(0xFF262D34),
    outline = Color(0xFF42505D)
)

private val EmeraldScheme = buildDarkScheme(
    primary = Color(0xFF2DD493),
    onPrimary = Color(0xFF003822),
    primaryContainer = Color(0xFF10402D),
    onPrimaryContainer = Color(0xFFC8F7E3),
    background = Color(0xFF0B1612),
    surface = Color(0xFF12211B),
    surfaceVariant = Color(0xFF1B3027),
    outline = Color(0xFF325949)
)

private val DeepPurpleScheme = buildDarkScheme(
    primary = Color(0xFF9C72FF),
    onPrimary = Color(0xFF24005C),
    primaryContainer = Color(0xFF321E5E),
    onPrimaryContainer = Color(0xFFE7DCFF),
    background = Color(0xFF120C21),
    surface = Color(0xFF1B132E),
    surfaceVariant = Color(0xFF261C3F),
    outline = Color(0xFF4A3B70)
)

private val DarkAmberScheme = buildDarkScheme(
    primary = Color(0xFFF5A623),
    onPrimary = Color(0xFF3B2400),
    primaryContainer = Color(0xFF4E330B),
    onPrimaryContainer = Color(0xFFFFE5B8),
    background = Color(0xFF181209),
    surface = Color(0xFF221A0E),
    surfaceVariant = Color(0xFF2E2414),
    outline = Color(0xFF5A4627)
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

private fun buildDarkScorecard(
    bg: Color,
    cell: Color,
    header: Color,
    gameTotal: Color,
    activeRound: Color,
    leaderCell: Color,
    leaderAccent: Color,
    gridBorder: Color,
    columnDivider: Color,
    totalBorder: Color
): ScorecardColors = ScorecardColors(
    paperBackground = bg,
    cellBackground = cell,
    headerBackground = header,
    subTotalBackground = header,
    gameTotalBackground = gameTotal,
    activeRoundBackground = activeRound,
    leaderCellBackground = leaderCell,
    leaderAccent = leaderAccent,
    gridBorder = gridBorder,
    columnDivider = columnDivider,
    totalBorder = totalBorder,
    primaryText = Color(0xFFF0F4F8),
    secondaryText = Color(0xFFB4C0CC),
    dominoFace = Color(0xFFF4F1EA),
    dominoBorder = Color(0xFF4D5963),
    dominoPip = Color(0xFF14181C)
)

private val DarkBlueScorecard = buildDarkScorecard(
    bg = Color(0xFF0B1420),
    cell = Color(0xFF101B2B),
    header = Color(0xFF17263B),
    gameTotal = Color(0xFF12304E),
    activeRound = Color(0xFF1B2D45),
    leaderCell = Color(0xFF10385C),
    leaderAccent = Color(0xFF3B9DF8),
    gridBorder = Color(0xFF2D4360),
    columnDivider = Color(0xFF5A82B0),
    totalBorder = Color(0xFF8AB4E0)
)

private val AmoledScorecard = buildDarkScorecard(
    bg = Color(0xFF000000),
    cell = Color(0xFF07090B),
    header = Color(0xFF10151A),
    gameTotal = Color(0xFF0E241A),
    activeRound = Color(0xFF26200D),
    leaderCell = Color(0xFF0C2B1D),
    leaderAccent = Color(0xFF5ED498),
    gridBorder = Color(0xFF35424E),
    columnDivider = Color(0xFF667E92),
    totalBorder = Color(0xFF92A8BA)
)

private val GraphiteScorecard = buildDarkScorecard(
    bg = Color(0xFF14181B),
    cell = Color(0xFF1B2025),
    header = Color(0xFF232A31),
    gameTotal = Color(0xFF25323B),
    activeRound = Color(0xFF2B3137),
    leaderCell = Color(0xFF213644),
    leaderAccent = Color(0xFF8AA4B5),
    gridBorder = Color(0xFF42505D),
    columnDivider = Color(0xFF728A9E),
    totalBorder = Color(0xFF9EB3C4)
)

private val EmeraldScorecard = buildDarkScorecard(
    bg = Color(0xFF0B1612),
    cell = Color(0xFF101F19),
    header = Color(0xFF182C24),
    gameTotal = Color(0xFF113527),
    activeRound = Color(0xFF1D352B),
    leaderCell = Color(0xFF10402D),
    leaderAccent = Color(0xFF2DD493),
    gridBorder = Color(0xFF2D5142),
    columnDivider = Color(0xFF55937A),
    totalBorder = Color(0xFF82C4A9)
)

private val DeepPurpleScorecard = buildDarkScorecard(
    bg = Color(0xFF120C21),
    cell = Color(0xFF19122B),
    header = Color(0xFF23193C),
    gameTotal = Color(0xFF2A1C4D),
    activeRound = Color(0xFF2D2247),
    leaderCell = Color(0xFF321E5E),
    leaderAccent = Color(0xFF9C72FF),
    gridBorder = Color(0xFF413266),
    columnDivider = Color(0xFF7862B3),
    totalBorder = Color(0xFFA893DE)
)

private val DarkAmberScorecard = buildDarkScorecard(
    bg = Color(0xFF181209),
    cell = Color(0xFF21190D),
    header = Color(0xFF2B2111),
    gameTotal = Color(0xFF3B2A10),
    activeRound = Color(0xFF3D2E14),
    leaderCell = Color(0xFF4E330B),
    leaderAccent = Color(0xFFF5A623),
    gridBorder = Color(0xFF514024),
    columnDivider = Color(0xFF967540),
    totalBorder = Color(0xFFC8A366)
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
    val isLight = themeMode.isLight

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isLight) dynamicLightColorScheme(context) else dynamicDarkColorScheme(context)
        }
        themeMode == AppThemeMode.CLASSIC_LIGHT -> ClassicLightScheme
        themeMode == AppThemeMode.DARK_BLUE -> DarkBlueScheme
        themeMode == AppThemeMode.AMOLED -> AmoledScheme
        themeMode == AppThemeMode.GRAPHITE -> GraphiteScheme
        themeMode == AppThemeMode.EMERALD -> EmeraldScheme
        themeMode == AppThemeMode.DEEP_PURPLE -> DeepPurpleScheme
        themeMode == AppThemeMode.DARK_AMBER -> DarkAmberScheme
        else -> ClassicLightScheme
    }

    val scorecardColors = when (themeMode) {
        AppThemeMode.CLASSIC_LIGHT -> ClassicLightScorecard
        AppThemeMode.DARK_BLUE -> DarkBlueScorecard
        AppThemeMode.AMOLED -> AmoledScorecard
        AppThemeMode.GRAPHITE -> GraphiteScorecard
        AppThemeMode.EMERALD -> EmeraldScorecard
        AppThemeMode.DEEP_PURPLE -> DeepPurpleScorecard
        AppThemeMode.DARK_AMBER -> DarkAmberScorecard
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
