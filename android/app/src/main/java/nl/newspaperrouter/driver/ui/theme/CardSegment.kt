package nl.newspaperrouter.driver.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * One row's slice of a brand card, for a card whose rows are separate items: rounded where the card begins and
 * ends, with a hairline around the card and above every later row.
 */
fun Modifier.cardSegment(colors: BrandColors, isFirst: Boolean, isLast: Boolean): Modifier {
    val shape = Radius.card.copy(
        topStart = if (isFirst) Radius.card.topStart else ZeroCornerSize,
        topEnd = if (isFirst) Radius.card.topEnd else ZeroCornerSize,
        bottomEnd = if (isLast) Radius.card.bottomEnd else ZeroCornerSize,
        bottomStart = if (isLast) Radius.card.bottomStart else ZeroCornerSize,
    )
    return fillMaxWidth().clip(shape).background(colors.card).drawBehind {
        val line = Sizes.hairline.toPx()
        val corner = Radius.cardCorner.toPx()
        val top = if (isFirst) 0f else -corner
        val bottom = if (isLast) size.height else size.height + corner
        drawRoundRect(
            color = colors.hair,
            topLeft = Offset(line / 2, top + line / 2),
            size = Size(size.width - line, bottom - top - line),
            cornerRadius = CornerRadius(corner),
            style = Stroke(line),
        )
        if (!isFirst) drawRect(colors.hair, size = Size(size.width, line))
    }
}
