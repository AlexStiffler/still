package app.still.minimalist.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class StillSurfacePreset(val bg: Color, val surface: Color, val elevated: Color, val border: Color) {
    OledBlack(StillOledBlack, StillSurface, StillSurfaceElevated, StillBorderHairline),
    MatteGraphite(StillGraphiteBg, StillGraphiteSurface, Color(0xFF1C1C1F), Color(0xFF2B2B30)),
    WarmObsidian(StillObsidianBg, StillObsidianSurface, Color(0xFF1F1C18), Color(0xFF302C27))
}

enum class StillAccentPreset(val color: Color, val onColor: Color) {
    Bone(StillAccentBone, Color(0xFF0A0A0B)),
    Sage(StillAccentSage, Color(0xFF0E130E)),
    Amber(StillAccentAmber, Color(0xFF1A120A)),
    Slate(StillAccentSlate, Color(0xFF0C1217))
}

@Composable
fun StillMinimalistDarkTheme(
    surfacePreset: StillSurfacePreset = StillSurfacePreset.OledBlack,
    accentPreset: StillAccentPreset = StillAccentPreset.Bone,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = accentPreset.color,
        onPrimary = accentPreset.onColor,
        secondary = StillTextSecondary,
        onSecondary = surfacePreset.bg,
        tertiary = StillStatusWarn,
        background = surfacePreset.bg,
        onBackground = StillTextPrimary,
        surface = surfacePreset.surface,
        onSurface = StillTextPrimary,
        surfaceVariant = surfacePreset.elevated,
        onSurfaceVariant = StillTextSecondary,
        outline = surfacePreset.border,
        error = StillStatusLow,
        onError = surfacePreset.bg
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StillTypography,
        shapes = StillShapes,
        content = content
    )
}
