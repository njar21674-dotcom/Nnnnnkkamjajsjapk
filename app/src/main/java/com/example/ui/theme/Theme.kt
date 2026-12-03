package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.example.data.local.AccentPreset
import com.example.data.local.ThemeMode

val SmartRemoteShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun SmartRemoteProTheme(
    themeMode: ThemeMode = ThemeMode.AMOLED_DARK,
    accentPreset: AccentPreset = AccentPreset.CYAN,
    content: @Composable () -> Unit
) {
    val accent = Color(accentPreset.hex)
    val secondary = when (accentPreset) {
        AccentPreset.CYAN -> NeonPurple
        AccentPreset.BLUE -> ElectricCyan
        AccentPreset.PURPLE -> ElectricCyan
        AccentPreset.GREEN -> ElectricCyan
        AccentPreset.RED -> VividOrange
        AccentPreset.ORANGE -> GoldAmber
        AccentPreset.PINK -> NeonPurple
    }

    val colorScheme = when (themeMode) {
        ThemeMode.AMOLED_DARK -> darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF041018),
            primaryContainer = accent.copy(alpha = 0.18f),
            onPrimaryContainer = accent,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = secondary.copy(alpha = 0.18f),
            onSecondaryContainer = secondary,
            tertiary = NeonGreen,
            background = AmoledBlack,
            onBackground = Color(0xFFF3F6FF),
            surface = ObsidianSurface,
            onSurface = Color(0xFFF3F6FF),
            surfaceVariant = GlassCardDark,
            onSurfaceVariant = Color(0xFFA7B4D0),
            surfaceContainerHigh = ElevatedCardDark,
            outline = SlateBorderDark,
            error = CrimsonRed
        )
        ThemeMode.DARK -> darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF041018),
            primaryContainer = accent.copy(alpha = 0.2f),
            onPrimaryContainer = accent,
            secondary = secondary,
            onSecondary = Color.White,
            tertiary = NeonGreen,
            background = ObsidianSurface,
            onBackground = Color(0xFFF3F6FF),
            surface = GlassCardDark,
            onSurface = Color(0xFFF3F6FF),
            surfaceVariant = ElevatedCardDark,
            onSurfaceVariant = Color(0xFFB3C0DA),
            outline = SlateBorderDark,
            error = CrimsonRed
        )
        ThemeMode.LIGHT -> lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.14f),
            onPrimaryContainer = Color(0xFF0B1E33),
            secondary = secondary,
            onSecondary = Color.White,
            tertiary = Color(0xFF009650),
            background = LightBackground,
            onBackground = Color(0xFF0D1422),
            surface = LightSurface,
            onSurface = Color(0xFF0D1422),
            surfaceVariant = LightCard,
            onSurfaceVariant = Color(0xFF47556E),
            outline = Color(0xFFCBD5E8),
            error = CrimsonRed
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SmartRemoteTypography,
        shapes = SmartRemoteShapes,
        content = content
    )
}
