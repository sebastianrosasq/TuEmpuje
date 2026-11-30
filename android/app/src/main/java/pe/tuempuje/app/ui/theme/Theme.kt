package pe.tuempuje.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.tuempuje.app.ui.VisualStyle
import pe.tuempuje.app.ui.InterfaceStyle
import pe.tuempuje.app.ui.LocalAppPreferences

val Ink = Color(0xFF202B3D)
val Slate = Color(0xFF506174)
val Canvas = Color(0xFFF5F7FA)
val Quiet = Color(0xFFE7ECF2)
val Gold = Color(0xFFD6B88C)
val EmpuTeal = Color(0xFF187F76)
val EmpuLight = Color(0xFFE9F1F4)
val EmpuInk = Color(0xFF101A23)

object AppSpacing {
    val small = 8.dp
    val medium = 12.dp
    val large = 18.dp
    val screen = 22.dp
}

private val LightColors = lightColorScheme(
    // Un 8 % más oscuro que EmpuTeal para superar 4.5:1 también sobre el papel de Editorial y Pasaporte.
    primary = Color(0xFF14736B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC9EAE5),
    onPrimaryContainer = Color(0xFF103B36),
    secondary = Slate,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E8F1),
    onSecondaryContainer = Color(0xFF223245),
    tertiary = Color(0xFF854C43),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDAD3),
    onTertiaryContainer = Color(0xFF39201B),
    background = Canvas,
    onBackground = Ink,
    surface = Color(0xFFFFFFFF),
    onSurface = Ink,
    surfaceVariant = Quiet,
    onSurfaceVariant = Color(0xFF46576B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9FBFD),
    surfaceContainer = Color(0xFFF1F5F8),
    surfaceContainerHigh = Color(0xFFEAF0F4),
    surfaceContainerHighest = Color(0xFFE2E9EF),
    outline = Color(0xFF708196),
    outlineVariant = Color(0xFFCBD5E0),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AD5C9),
    onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF16433F),
    onPrimaryContainer = Color(0xFFC4EEE7),
    secondary = Color(0xFFB4C7DB),
    onSecondary = Color(0xFF203044),
    secondaryContainer = Color(0xFF37485A),
    onSecondaryContainer = Color(0xFFD9E6F4),
    tertiary = Color(0xFFFFB4A7),
    onTertiary = Color(0xFF552C24),
    tertiaryContainer = Color(0xFF563A35),
    onTertiaryContainer = Color(0xFFFFDAD3),
    background = EmpuInk,
    onBackground = EmpuLight,
    surface = Color(0xFF1D2B3A),
    onSurface = EmpuLight,
    surfaceVariant = Color(0xFF354857),
    onSurfaceVariant = Color(0xFFCCDADF),
    surfaceContainerLowest = Color(0xFF0C151D),
    surfaceContainerLow = Color(0xFF14212C),
    surfaceContainer = Color(0xFF1A2935),
    surfaceContainerHigh = Color(0xFF223442),
    surfaceContainerHighest = Color(0xFF2A3D4B),
    outline = Color(0xFF91A3B5),
    outlineVariant = Color(0xFF455565),
)

private fun futuristicColors(background: Color, surface: Color, accent: Color, container: Color, onAccent: Color, secondary: Color) = darkColorScheme(
    primary = accent, onPrimary = onAccent, primaryContainer = container, onPrimaryContainer = Color(0xFFF2F6FA),
    secondary = secondary, onSecondary = background, secondaryContainer = surface, onSecondaryContainer = Color(0xFFE9F0F5),
    tertiary = accent, onTertiary = onAccent, tertiaryContainer = container, onTertiaryContainer = Color.White,
    background = background, onBackground = Color(0xFFF2F6FA), surface = surface, onSurface = Color(0xFFF2F6FA),
    surfaceVariant = container, onSurfaceVariant = Color(0xFFCBD7E2),
    surfaceContainerLowest = background, surfaceContainerLow = surface, surfaceContainer = surface,
    surfaceContainerHigh = container, surfaceContainerHighest = container,
    outline = Color(0xFF91A3B5), outlineVariant = Color(0xFF546778),
)

private val PrismaColors = futuristicColors(Color(0xFF1A1525), Color(0xFF272039), Color(0xFFCBB8FF), Color(0xFF403159), Color(0xFF24163F), Color(0xFFD3C5F1))
private val PulsoColors = futuristicColors(Color(0xFF111A22), Color(0xFF172F35), Color(0xFF50E3B1), Color(0xFF16443F), Color(0xFF062F25), Color(0xFFB3DDD2))
private val PetroleoColors = futuristicColors(Color(0xFF0E2023), Color(0xFF182F31), Color(0xFFFFB59B), Color(0xFF46362F), Color(0xFF482116), Color(0xFFB5DBD3))
private val TintaColors = futuristicColors(Color(0xFF121A28), Color(0xFF1B293B), Color(0xFFAAC5FF), Color(0xFF263D68), Color(0xFF08265D), Color(0xFFC0D4EB))
private val HorizonteColors = futuristicColors(Color(0xFF151B36), Color(0xFF242B4B), Color(0xFFFFA997), Color(0xFF4A304A), Color(0xFF4E1D17), Color(0xFFC7D8F0))
private val FlujoColors = futuristicColors(Color(0xFF0B1C20), Color(0xFF152E31), Color(0xFF69E5CF), Color(0xFF154A43), Color(0xFF00382F), Color(0xFFB7DED5))
private val PrismaLight = LightColors.copy(primary = Color(0xFF624A9B), onPrimary = Color.White, primaryContainer = Color(0xFFE9DFFF), onPrimaryContainer = Color(0xFF221342), secondaryContainer = Color(0xFFEDE6F6))
private val PulsoLight = LightColors.copy(primary = Color(0xFF006B5D), onPrimary = Color.White, primaryContainer = Color(0xFFB5F1E2), onPrimaryContainer = Color(0xFF00201B), secondaryContainer = Color(0xFFD7EDE6))
private val HorizonteLight = LightColors.copy(primary = Color(0xFF9C4337), onPrimary = Color.White, primaryContainer = Color(0xFFFFDAD2), onPrimaryContainer = Color(0xFF3D0802), secondaryContainer = Color(0xFFE0E6F7))

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val EditorialShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp), small = RoundedCornerShape(5.dp),
    medium = RoundedCornerShape(7.dp), large = RoundedCornerShape(10.dp), extraLarge = RoundedCornerShape(12.dp),
)

private val PassportShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp), small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(11.dp), large = RoundedCornerShape(14.dp), extraLarge = RoundedCornerShape(18.dp),
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.3).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.1.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
)

private val EditorialTypography = AppTypography.copy(
    headlineLarge = AppTypography.headlineLarge.copy(fontSize = 38.sp, lineHeight = 39.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, letterSpacing = (-1.15).sp),
    headlineMedium = AppTypography.headlineMedium.copy(fontSize = 31.sp, lineHeight = 33.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, letterSpacing = (-.8).sp),
    headlineSmall = AppTypography.headlineSmall.copy(fontSize = 25.sp, lineHeight = 27.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.45).sp),
    titleLarge = AppTypography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-.25).sp),
    labelLarge = AppTypography.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = .35.sp),
)

private val ImpulsoTypography = AppTypography.copy(
    headlineLarge = AppTypography.headlineLarge.copy(fontSize = 35.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold),
    headlineMedium = AppTypography.headlineMedium.copy(fontSize = 29.sp, lineHeight = 35.sp, fontWeight = FontWeight.ExtraBold),
)

private val PassportTypography = AppTypography.copy(
    headlineLarge = AppTypography.headlineLarge.copy(fontFamily = FontFamily.Serif, fontSize = 37.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.65).sp),
    headlineMedium = AppTypography.headlineMedium.copy(fontFamily = FontFamily.Serif, fontSize = 31.sp, lineHeight = 35.sp, fontWeight = FontWeight.Bold),
    headlineSmall = AppTypography.headlineSmall.copy(fontFamily = FontFamily.Serif, fontSize = 26.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold),
    titleLarge = AppTypography.titleLarge.copy(fontFamily = FontFamily.Serif, fontSize = 22.sp, fontWeight = FontWeight.Bold),
)

private fun interfaceColors(base: androidx.compose.material3.ColorScheme, style: InterfaceStyle, dark: Boolean) = when (style) {
    InterfaceStyle.IMPULSO -> base
    InterfaceStyle.EDITORIAL -> if (dark) base.copy(
        background = Color(0xFF090C0D), onBackground = Color(0xFFF5F7F6),
        surface = Color(0xFF111617), onSurface = Color(0xFFF5F7F6),
        surfaceContainerLowest = Color(0xFF0B0F10), surfaceContainerLow = Color(0xFF111617),
        surfaceContainer = Color(0xFF171D1E), surfaceContainerHigh = Color(0xFF1D2425), surfaceContainerHighest = Color(0xFF252D2E),
        outline = Color(0xFFA7B3B1), outlineVariant = Color(0xFF3A4645),
    ) else base.copy(
        background = Color(0xFFF4F5F1), onBackground = Color(0xFF111615),
        surface = Color(0xFFFFFEF8), onSurface = Color(0xFF111615),
        surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF9F9F4),
        surfaceContainer = Color(0xFFF0F1EC), surfaceContainerHigh = Color(0xFFE8EAE4), surfaceContainerHighest = Color(0xFFDDE1DA),
        outline = Color(0xFF44514E), outlineVariant = Color(0xFFBFC8C4),
    )
    InterfaceStyle.PASAPORTE -> if (dark) base.copy(
        background = Color(0xFF171411), onBackground = Color(0xFFF8EFE3),
        surface = Color(0xFF231F1A), onSurface = Color(0xFFF8EFE3),
        surfaceContainerLowest = Color(0xFF15120F), surfaceContainerLow = Color(0xFF211D19),
        surfaceContainer = Color(0xFF29231E), surfaceContainerHigh = Color(0xFF332B24), surfaceContainerHighest = Color(0xFF3D332A),
        outline = Color(0xFFBEA990), outlineVariant = Color(0xFF5B4C3D),
    ) else base.copy(
        background = Color(0xFFF7F0E5), onBackground = Color(0xFF28231F),
        surface = Color(0xFFFFFCF5), onSurface = Color(0xFF28231F),
        surfaceContainerLowest = Color(0xFFFFFEFA), surfaceContainerLow = Color(0xFFFAF3E8),
        surfaceContainer = Color(0xFFF2E7D9), surfaceContainerHigh = Color(0xFFEADCCB), surfaceContainerHighest = Color(0xFFDFCEB9),
        outline = Color(0xFF7E6B58), outlineVariant = Color(0xFFCDBDAA),
    )
}

/** Esquema final de color para una combinación de paleta, interfaz y modo. Se prueba en ThemeContrastTest. */
internal fun appColorScheme(visualStyle: VisualStyle, interfaceStyle: InterfaceStyle, darkTheme: Boolean): androidx.compose.material3.ColorScheme {
    val palette = when (visualStyle) {
        VisualStyle.ORIGINAL -> if (darkTheme) DarkColors else LightColors
        VisualStyle.PRISMA -> if (darkTheme) PrismaColors else PrismaLight
        VisualStyle.PULSO -> if (darkTheme) PulsoColors else PulsoLight
        VisualStyle.PETROLEO -> PetroleoColors
        VisualStyle.TINTA -> TintaColors
        VisualStyle.HORIZONTE -> if (darkTheme) HorizonteColors else HorizonteLight
        VisualStyle.FLUJO -> if (darkTheme) FlujoColors else LightColors
    }
    return interfaceColors(palette, interfaceStyle, darkTheme)
}

@Composable
fun TuEmpujeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    visualStyle: VisualStyle = VisualStyle.ORIGINAL,
    content: @Composable () -> Unit,
) {
    val interfaceStyle = LocalAppPreferences.current?.interfaceStyle ?: InterfaceStyle.IMPULSO
    MaterialExpressiveTheme(
        colorScheme = appColorScheme(visualStyle, interfaceStyle, darkTheme),
        typography = when (interfaceStyle) {
            InterfaceStyle.EDITORIAL -> EditorialTypography
            InterfaceStyle.IMPULSO -> ImpulsoTypography
            InterfaceStyle.PASAPORTE -> PassportTypography
        },
        shapes = when (interfaceStyle) {
            InterfaceStyle.EDITORIAL -> EditorialShapes
            InterfaceStyle.IMPULSO -> AppShapes
            InterfaceStyle.PASAPORTE -> PassportShapes
        },
        content = content,
    )
}
