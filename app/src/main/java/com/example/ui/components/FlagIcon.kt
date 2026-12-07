package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CalcTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FlagIcon(
    currencyCode: String,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val borderColor = CalcTheme.colors.keyBorder
    val code = currencyCode.uppercase()
    Canvas(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(0.6.dp, borderColor, CircleShape)
    ) {
        if (!drawWorldFlag(code)) {
            drawEuFlag()
        }
    }
}

internal fun DrawScope.drawHorizontalBicolor(top: Color, bottom: Color, centerDot: Color? = null) {
    val h = size.height / 2f
    drawRect(top, Offset.Zero, Size(size.width, h))
    drawRect(bottom, Offset(0f, h), Size(size.width, h + 1f))
    if (centerDot != null) {
        drawCircle(centerDot, size.minDimension * 0.14f, center)
    }
}

internal fun DrawScope.drawHorizontalTricolor(
    top: Color,
    mid: Color,
    bot: Color,
    centerDot: Color? = null,
    midWeight: Float = 1f
) {
    if (midWeight == 1f) {
        val h = size.height / 3f
        drawRect(top, Offset.Zero, Size(size.width, h))
        drawRect(mid, Offset(0f, h), Size(size.width, h))
        drawRect(bot, Offset(0f, h * 2f), Size(size.width, h + 1f))
    } else {
        val total = 2f + midWeight
        val hSide = size.height / total
        val hMid = hSide * midWeight
        drawRect(top, Offset.Zero, Size(size.width, hSide))
        drawRect(mid, Offset(0f, hSide), Size(size.width, hMid))
        drawRect(bot, Offset(0f, hSide + hMid), Size(size.width, hSide + 1f))
    }
    if (centerDot != null) {
        drawCircle(centerDot, size.minDimension * 0.11f, center)
    }
}

internal fun DrawScope.drawVerticalTricolor(
    left: Color,
    mid: Color,
    right: Color,
    centerDot: Color? = null
) {
    val w = size.width / 3f
    drawRect(left, Offset.Zero, Size(w, size.height))
    drawRect(mid, Offset(w, 0f), Size(w, size.height))
    drawRect(right, Offset(w * 2f, 0f), Size(w + 1f, size.height))
    if (centerDot != null) {
        drawCircle(centerDot, size.minDimension * 0.12f, center)
    }
}

internal fun DrawScope.drawVerticalBicolor(left: Color, right: Color, centerDot: Color? = null) {
    val w = size.width / 2f
    drawRect(left, Offset.Zero, Size(w, size.height))
    drawRect(right, Offset(w, 0f), Size(w + 1f, size.height))
    if (centerDot != null) {
        drawCircle(centerDot, size.minDimension * 0.13f, center)
    }
}

internal fun DrawScope.drawLeftTriangleOverHorizontal(
    top: Color,
    mid: Color?,
    bot: Color,
    triangle: Color,
    starColor: Color? = null
) {
    if (mid != null) {
        drawHorizontalTricolor(top, mid, bot)
    } else {
        drawHorizontalBicolor(top, bot)
    }
    val path = Path().apply {
        moveTo(0f, 0f)
        lineTo(size.width * 0.48f, center.y)
        lineTo(0f, size.height)
        close()
    }
    drawPath(path, triangle)
    if (starColor != null) {
        drawCircle(starColor, size.minDimension * 0.08f, Offset(size.width * 0.18f, center.y))
    }
}

internal fun DrawScope.drawNordicCross(bg: Color, cross: Color, innerCross: Color? = null) {
    drawRect(bg)
    val x = size.width * 0.36f
    val w = size.minDimension * 0.20f
    drawLine(cross, Offset(x, 0f), Offset(x, size.height), w)
    drawLine(cross, Offset(0f, center.y), Offset(size.width, center.y), w)
    if (innerCross != null) {
        val iw = size.minDimension * 0.10f
        drawLine(innerCross, Offset(x, 0f), Offset(x, size.height), iw)
        drawLine(innerCross, Offset(0f, center.y), Offset(size.width, center.y), iw)
    }
}

internal fun DrawScope.drawUnionCanton(bg: Color, starColor: Color? = null, fimbriated: Boolean = false) {
    drawRect(bg)
    val cw = size.width * 0.50f
    val ch = size.height * 0.54f
    drawRect(Color(0xFF012169), Offset.Zero, Size(cw, ch))
    drawLine(Color.White, Offset.Zero, Offset(cw, ch), size.minDimension * 0.08f)
    drawLine(Color.White, Offset(cw, 0f), Offset(0f, ch), size.minDimension * 0.08f)
    drawLine(Color.White, Offset(cw / 2f, 0f), Offset(cw / 2f, ch), size.minDimension * 0.14f)
    drawLine(Color.White, Offset(0f, ch / 2f), Offset(cw, ch / 2f), size.minDimension * 0.14f)
    drawLine(Color(0xFFC8102E), Offset(cw / 2f, 0f), Offset(cw / 2f, ch), size.minDimension * 0.07f)
    drawLine(Color(0xFFC8102E), Offset(0f, ch / 2f), Offset(cw, ch / 2f), size.minDimension * 0.07f)
    if (starColor != null) {
        val r = size.minDimension * 0.055f
        drawCircle(starColor, r, Offset(size.width * 0.75f, size.height * 0.32f))
        drawCircle(starColor, r, Offset(size.width * 0.83f, size.height * 0.52f))
        drawCircle(starColor, r, Offset(size.width * 0.68f, size.height * 0.54f))
        drawCircle(starColor, r, Offset(size.width * 0.75f, size.height * 0.72f))
    } else if (fimbriated) {
        drawCircle(Color.White, size.minDimension * 0.15f, Offset(size.width * 0.74f, size.height * 0.52f))
        drawCircle(Color(0xFF009B3A), size.minDimension * 0.10f, Offset(size.width * 0.74f, size.height * 0.52f))
    }
}

internal fun DrawScope.drawDiagonalBandFlag(bg: Color, band: Color, rim: Color? = null, centerDot: Color? = null) {
    drawRect(bg)
    if (rim != null) {
        drawLine(rim, Offset(0f, size.height), Offset(size.width, 0f), size.minDimension * 0.32f)
    }
    drawLine(band, Offset(0f, size.height), Offset(size.width, 0f), size.minDimension * 0.20f)
    if (centerDot != null) {
        drawCircle(centerDot, size.minDimension * 0.10f, Offset(size.width * 0.26f, size.height * 0.28f))
    }
}

internal fun DrawScope.drawCrescentFlag(bg: Color, fg: Color, withStar: Boolean = true) {
    drawRect(bg)
    drawCircle(fg, size.minDimension * 0.22f, Offset(size.width * 0.44f, center.y))
    drawCircle(bg, size.minDimension * 0.17f, Offset(size.width * 0.50f, center.y))
    if (withStar) {
        drawCircle(fg, size.minDimension * 0.07f, Offset(size.width * 0.66f, center.y))
    }
}

internal fun DrawScope.drawEuFlag() {
    drawRect(Color(0xFF003399))
    val ringR = size.minDimension * 0.31f
    val starR = size.minDimension * 0.042f
    val gold = Color(0xFFFFCC00)
    for (i in 0 until 12) {
        val angle = (i * 30.0) * PI / 180.0
        val x = center.x + (ringR * cos(angle)).toFloat()
        val y = center.y + (ringR * sin(angle)).toFloat()
        drawCircle(gold, starR, Offset(x, y))
    }
}

internal fun DrawScope.drawUsFlag() {
    val red = Color(0xFFB22234)
    val blue = Color(0xFF3C3B6E)
    val stripes = 7
    val sh = size.height / stripes
    for (i in 0 until stripes) {
        drawRect(if (i % 2 == 0) red else Color.White, Offset(0f, i * sh), Size(size.width, sh + 0.5f))
    }
    val cw = size.width * 0.48f
    val ch = size.height * 0.54f
    drawRect(blue, Offset.Zero, Size(cw, ch))
    val r = size.minDimension * 0.03f
    for (row in 0..2) {
        for (col in 0..3) {
            drawCircle(
                Color.White,
                r,
                Offset(cw * (col + 0.7f) / 4.4f, ch * (row + 0.7f) / 3.4f)
            )
        }
    }
}

internal fun DrawScope.drawUkFlag() {
    val blue = Color(0xFF012169)
    val red = Color(0xFFC8102E)
    drawRect(blue)
    val diagW = size.minDimension * 0.16f
    val diagRedW = size.minDimension * 0.08f
    drawLine(Color.White, Offset.Zero, Offset(size.width, size.height), diagW)
    drawLine(Color.White, Offset(size.width, 0f), Offset(0f, size.height), diagW)
    drawLine(red, Offset.Zero, Offset(size.width, size.height), diagRedW)
    drawLine(red, Offset(size.width, 0f), Offset(0f, size.height), diagRedW)
    val crossW = size.minDimension * 0.28f
    val crossRedW = size.minDimension * 0.16f
    drawLine(Color.White, Offset(center.x, 0f), Offset(center.x, size.height), crossW)
    drawLine(Color.White, Offset(0f, center.y), Offset(size.width, center.y), crossW)
    drawLine(red, Offset(center.x, 0f), Offset(center.x, size.height), crossRedW)
    drawLine(red, Offset(0f, center.y), Offset(size.width, center.y), crossRedW)
}

internal fun DrawScope.drawIndiaFlag() {
    drawHorizontalTricolor(Color(0xFFFF9933), Color.White, Color(0xFF138808))
    drawCircle(
        Color(0xFF000080),
        radius = size.minDimension * 0.11f,
        center = center,
        style = Stroke(width = size.minDimension * 0.03f)
    )
    drawCircle(Color(0xFF000080), radius = size.minDimension * 0.03f, center = center)
}
