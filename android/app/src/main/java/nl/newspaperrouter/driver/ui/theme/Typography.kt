package nl.newspaperrouter.driver.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import nl.newspaperrouter.driver.R

/** Geist, bundled in `res/font` in the three brand weights. */
val Geist =
    FontFamily(
        Font(R.font.geist_regular, FontWeight.Normal),
        Font(R.font.geist_medium, FontWeight.Medium),
        Font(R.font.geist_semibold, FontWeight.SemiBold),
    )

/** Brand type scale from `specs/brand.md`. */
@Immutable
data class BrandTypography(
    val pageTitle: TextStyle,
    val sheetTitle: TextStyle,
    val statNumber: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val secondary: TextStyle,
    val label: TextStyle,
)

private fun brandStyle(
    size: Int,
    weight: FontWeight,
    lineHeight: Double,
    tracking: TextUnit = 0.em,
    lineBreak: LineBreak = LineBreak.Paragraph,
) = TextStyle(
    fontFamily = Geist,
    fontSize = size.sp,
    fontWeight = weight,
    lineHeight = lineHeight.em,
    letterSpacing = tracking,
    lineBreak = lineBreak,
    fontFeatureSettings = "tnum",
)

internal val Typography =
    BrandTypography(
        pageTitle = brandStyle(30, FontWeight.SemiBold, 1.15, (-0.025).em, LineBreak.Heading),
        sheetTitle = brandStyle(22, FontWeight.SemiBold, 1.2, (-0.02).em, LineBreak.Heading),
        statNumber = brandStyle(28, FontWeight.SemiBold, 1.1, (-0.02).em),
        body = brandStyle(16, FontWeight.Normal, 1.5),
        bodyStrong = brandStyle(16, FontWeight.SemiBold, 1.5),
        secondary = brandStyle(14, FontWeight.Normal, 1.45),
        label = brandStyle(13, FontWeight.Medium, 1.4),
    )
