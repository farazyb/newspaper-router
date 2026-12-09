package nl.newspaperrouter.driver.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalBrandColors = staticCompositionLocalOf { LightColors }

/** Brand theme for every driver screen; dark colours follow the system dark mode setting. */
@Composable
fun DriverTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    CompositionLocalProvider(
        LocalBrandColors provides colors,
        LocalContentColor provides colors.ink,
        LocalTextStyle provides Typography.body,
        content = content,
    )
}

/** Reads the current brand theme values. */
object DriverTheme {
    /** Colour tokens for the current light or dark mode. */
    val colors: BrandColors
        @Composable @ReadOnlyComposable
        get() = LocalBrandColors.current

    /** Type scale; the same in light and dark. */
    val typography: BrandTypography = Typography
}
