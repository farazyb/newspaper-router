package nl.newspaperrouter.driver.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Brand colour tokens from `specs/brand.md`; one set for light and one for dark. */
@Immutable
data class BrandColors(
    val ground: Color,
    val card: Color,
    val alt: Color,
    val ink: Color,
    val mute: Color,
    val hair: Color,
    val dark: Color,
    val onDark: Color,
    val darkSoft: Color,
    val ok: Color,
    val warn: Color,
)

internal val LightColors =
    BrandColors(
        ground = Color(0xFFF4F3EF),
        card = Color(0xFFFFFFFF),
        alt = Color(0xFFEBE9E3),
        ink = Color(0xFF1C1B18),
        mute = Color(0xFF5E5C56),
        hair = Color(0x1F1C1B18),
        dark = Color(0xFF1C1B18),
        onDark = Color(0xFFF4F3EF),
        darkSoft = Color(0x1FF4F3EF),
        ok = Color(0xFF2F7D4F),
        warn = Color(0xFFA4501A),
    )

internal val DarkColors =
    BrandColors(
        ground = Color(0xFF121211),
        card = Color(0xFF1C1C1A),
        alt = Color(0xFF2A2A27),
        ink = Color(0xFFEDECE8),
        mute = Color(0xFFA8A69E),
        hair = Color(0x1FEDECE8),
        dark = Color(0xFF2A2A27),
        onDark = Color(0xFFEDECE8),
        darkSoft = Color(0x1AEDECE8),
        ok = Color(0xFF6FCF97),
        warn = Color(0xFFE79A63),
    )
