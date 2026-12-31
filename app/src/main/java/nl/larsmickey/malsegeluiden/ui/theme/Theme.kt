package nl.larsmickey.malsegeluiden.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Original Malse Geluiden brand palette extracted from v2.1.1 resources.arsc
val MalseCrimson = Color(0xFFE81C4F)
val MalseCrimsonDark = Color(0xFFB1183F)
val MalseCrimsonExtraDark = Color(0xFF700C25)
val MalsePinkTint = Color(0xFFF8BBD0)
val MalseAmber = Color(0xFFFFAB40)
val MalseAmberDark = Color(0xFFFF6D00)
val MalseSuccess = Color(0xFF42BD41)
val MalseWarning = Color(0xFFF36C60)

private val LightColorScheme = lightColorScheme(
    primary = MalseCrimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9DF),
    onPrimaryContainer = MalseCrimsonExtraDark,
    secondary = MalseAmberDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE0B2),
    onSecondaryContainer = Color(0xFF4E2600),
    tertiary = MalseAmber,
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF212121),
    surface = Color.White,
    onSurface = Color(0xFF212121),
    surfaceVariant = Color(0xFFF3E5E8),
    onSurfaceVariant = Color(0xFF5D4B4F),
    outline = Color(0xFFBDBDBD),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF5C80),
    onPrimary = Color(0xFF5C001A),
    primaryContainer = MalseCrimsonDark,
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = MalseAmber,
    onSecondary = Color(0xFF3E1C00),
    secondaryContainer = Color(0xFF5D3200),
    onSecondaryContainer = Color(0xFFFFE0B2),
    background = Color(0xFF141112),
    onBackground = Color(0xFFF4EFF0),
    surface = Color(0xFF1E191B),
    onSurface = Color(0xFFF4EFF0),
    surfaceVariant = Color(0xFF2E2528),
    onSurfaceVariant = Color(0xFFD5C2C6),
    outline = Color(0xFF59494D),
)

@Composable
fun MalseGeluidenTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        content = content,
    )
}
