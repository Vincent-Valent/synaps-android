package app.synaps.studio.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

data class SynapsPalette(
    val name: String,
    val bg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val cardBorder: Color,
    val accent: Color,
    val ok: Color,
    val warn: Color,
    val danger: Color,
    val muted: Color,
)

object SynapsThemes {
    val palettes = listOf(
        SynapsPalette(
            name = "Obsidian Glass",
            bg = Color(0xFF07080B),
            surface = Color(0xFF0F1218),
            surfaceElevated = Color(0xFF171C26),
            cardBorder = Color(0x26FFFFFF),
            accent = Color(0xFFFFFFFF),
            ok = Color(0xFF34D399),
            warn = Color(0xFFFBBF24),
            danger = Color(0xFFF87171),
            muted = Color(0xFF94A3B8),
        ),
        SynapsPalette(
            name = "Emerald Nocturne",
            bg = Color(0xFF050A08),
            surface = Color(0xFF0C1512),
            surfaceElevated = Color(0xFF13221C),
            cardBorder = Color(0x3034D399),
            accent = Color(0xFF6EE7B7),
            ok = Color(0xFF34D399),
            warn = Color(0xFFFBBF24),
            danger = Color(0xFFF87171),
            muted = Color(0xFF94A3B8),
        ),
        SynapsPalette(
            name = "Cobalt Studio",
            bg = Color(0xFF060912),
            surface = Color(0xFF0E1526),
            surfaceElevated = Color(0xFF16213B),
            cardBorder = Color(0x3060A5FA),
            accent = Color(0xFF93C5FD),
            ok = Color(0xFF34D399),
            warn = Color(0xFFFBBF24),
            danger = Color(0xFFF87171),
            muted = Color(0xFF94A3B8),
        ),
        SynapsPalette(
            name = "Crimson Carbon",
            bg = Color(0xFF0B0608),
            surface = Color(0xFF170D11),
            surfaceElevated = Color(0xFF24131A),
            cardBorder = Color(0x30F87171),
            accent = Color(0xFFFCA5A5),
            ok = Color(0xFF34D399),
            warn = Color(0xFFFBBF24),
            danger = Color(0xFFF87171),
            muted = Color(0xFF9CA3AF),
        ),
    )
}

@Composable
fun SynapsTheme(palette: SynapsPalette, content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = Color(0xFF07080B),
        background = palette.bg,
        surface = palette.surface,
        surfaceVariant = palette.surfaceElevated,
        onBackground = Color.White,
        onSurface = Color.White,
        outline = palette.cardBorder,
    )
    MaterialTheme(colorScheme = scheme, content = content)
}
