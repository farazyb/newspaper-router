package nl.newspaperrouter.driver.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** The only spacing values the brand allows (4 dp base). */
object Spacing {
    val s4 = 4.dp
    val s8 = 8.dp
    val s12 = 12.dp
    val s16 = 16.dp
    val s20 = 20.dp
    val s24 = 24.dp
    val s32 = 32.dp
    val s48 = 48.dp
    val s56 = 56.dp
}

/** Corner shapes of the brand's one round family. */
object Radius {
    val pill = CircleShape
    val cardCorner = 24.dp
    val card = RoundedCornerShape(cardCorner)
    val sheet = RoundedCornerShape(32.dp)
    val tile = RoundedCornerShape(12.dp)
}

/** Fixed component sizes from the brand. */
object Sizes {
    val hairline = 1.dp
    val statusDot = 8.dp
    val icon = 20.dp
    val barIcon = 22.dp
    val spinner = 20.dp
    val spinnerStroke = 2.dp
    val chip = 32.dp
    val numberColumn = 44.dp
    val placeholder = 56.dp
    val button = 56.dp
    val touchTarget = 44.dp
}
