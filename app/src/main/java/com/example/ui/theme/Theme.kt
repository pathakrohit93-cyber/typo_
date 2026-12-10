package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NocturnalDeskLampColorScheme = darkColorScheme(
    primary = AmberLampGlow,
    onPrimary = NocturnalChassis,
    primaryContainer = Color(0xFF3E2B14),
    onPrimaryContainer = AmberLampCore,
    secondary = BrassGold,
    onSecondary = NocturnalChassis,
    secondaryContainer = Color(0xFF2B2219),
    onSecondaryContainer = BrassHighlight,
    tertiary = MarginRuleRed,
    background = NocturnalChassis,
    onBackground = AmberTextInk,
    surface = NocturnalSurface,
    onSurface = AmberTextInk,
    surfaceVariant = NocturnalPaper,
    onSurfaceVariant = Color(0xFFD6C3A5),
    outline = BrassDeep
)

private val DaylightStudioColorScheme = lightColorScheme(
    primary = BrassGold,
    onPrimary = CastIronDark,
    primaryContainer = Color(0xFF3C3126),
    onPrimaryContainer = BrassHighlight,
    secondary = MarginRuleRed,
    onSecondary = Color.White,
    secondaryContainer = ParchmentShadow,
    onSecondaryContainer = CastIronDark,
    tertiary = BrassDeep,
    background = CastIronMid,
    onBackground = ParchmentLight,
    surface = CastIronSurface,
    onSurface = ParchmentLight,
    surfaceVariant = ParchmentLight,
    onSurfaceVariant = TypewriterInkBlack,
    outline = BrassGold
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        NocturnalDeskLampColorScheme
    } else {
        DaylightStudioColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
