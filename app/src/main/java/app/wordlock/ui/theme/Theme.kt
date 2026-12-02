package app.wordlock.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object Palette {
    val BgTop = Color(0xFF0B1026)
    val BgMid = Color(0xFF1A1145)
    val BgBottom = Color(0xFF2B0F4D)

    val Violet = Color(0xFF8B5CF6)
    val Cyan = Color(0xFF22D3EE)
    val Pink = Color(0xFFF472B6)
    val Green = Color(0xFF34D399)
    val Red = Color(0xFFFB7185)
    val Amber = Color(0xFFFBBF24)

    val TextHigh = Color(0xFFF8FAFC)
    val TextMid = Color(0xB3F8FAFC)
    val TextLow = Color(0x80F8FAFC)

    val Glass = Color(0x14FFFFFF)
    val GlassBorder = Color(0x26FFFFFF)
}

private val Scheme = darkColorScheme(
    primary = Palette.Violet,
    secondary = Palette.Cyan,
    background = Palette.BgTop,
    surface = Palette.BgMid,
    onPrimary = Color.White,
    onBackground = Palette.TextHigh,
    onSurface = Palette.TextHigh,
)

@Composable
fun WordLockTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
