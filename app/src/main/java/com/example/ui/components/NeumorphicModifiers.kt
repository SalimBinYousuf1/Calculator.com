package com.example.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private fun Shape.resolveCornerRadiusPx(
    size: Size,
    layoutDirection: LayoutDirection,
    density: Density
): Float {
    val maxCorner = minOf(size.width, size.height) / 2f
    return when (val outline = createOutline(size, layoutDirection, density)) {
        is Outline.Rounded -> outline.roundRect.topLeftCornerRadius.x.coerceIn(0f, maxCorner)
        is Outline.Rectangle -> 0f
        is Outline.Generic -> maxCorner
    }
}

fun Modifier.neumorphicRaised(
    shape: Shape = RoundedCornerShape(24.dp),
    surfaceColor: Color = Color(0xFFE0E5EC),
    offset: Dp = 6.dp,
    blurRadius: Dp = 12.dp,
    darkShadowColor: Color = Color(0x99A3B1C6),
    lightHighlightColor: Color = Color(0xCCFFFFFF)
): Modifier = this.drawBehind {
    val cornerPx = shape.resolveCornerRadiusPx(size, layoutDirection, this)
    val offsetPx = offset.toPx()
    val blurPx = blurRadius.toPx().coerceAtLeast(1f)
    drawIntoCanvas { canvas ->
        val nativeCanvas = canvas.nativeCanvas
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
        paint.color = darkShadowColor.toArgb()
        nativeCanvas.drawRoundRect(
            offsetPx,
            offsetPx,
            size.width + offsetPx,
            size.height + offsetPx,
            cornerPx,
            cornerPx,
            paint
        )
        paint.color = lightHighlightColor.toArgb()
        nativeCanvas.drawRoundRect(
            -offsetPx,
            -offsetPx,
            size.width - offsetPx,
            size.height - offsetPx,
            cornerPx,
            cornerPx,
            paint
        )
    }
    drawRoundRect(
        color = surfaceColor,
        cornerRadius = CornerRadius(cornerPx, cornerPx)
    )
}

fun Modifier.neumorphicInset(
    shape: Shape = RoundedCornerShape(24.dp),
    surfaceColor: Color = Color(0xFFE0E5EC),
    offset: Dp = 5.dp,
    blurRadius: Dp = 10.dp,
    darkShadowColor: Color = Color(0x99A3B1C6),
    lightHighlightColor: Color = Color(0xCCFFFFFF)
): Modifier = this.drawBehind {
    val cornerPx = shape.resolveCornerRadiusPx(size, layoutDirection, this)
    val offsetPx = offset.toPx()
    val blurPx = blurRadius.toPx().coerceAtLeast(1f)
    drawRoundRect(
        color = surfaceColor,
        cornerRadius = CornerRadius(cornerPx, cornerPx)
    )
    drawIntoCanvas { canvas ->
        val nativeCanvas = canvas.nativeCanvas
        val saveCount = nativeCanvas.save()
        val clipPath = AndroidPath().apply {
            addRoundRect(0f, 0f, size.width, size.height, cornerPx, cornerPx, AndroidPath.Direction.CW)
        }
        nativeCanvas.clipPath(clipPath)

        val pad = offsetPx + blurPx * 2f + 8f
        fun drawInnerShadow(dx: Float, dy: Float, colorInt: Int) {
            val framePath = AndroidPath().apply {
                fillType = AndroidPath.FillType.EVEN_ODD
                addRect(-pad, -pad, size.width + pad, size.height + pad, AndroidPath.Direction.CW)
                addRoundRect(
                    dx,
                    dy,
                    size.width + dx,
                    size.height + dy,
                    cornerPx,
                    cornerPx,
                    AndroidPath.Direction.CCW
                )
            }
            val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = colorInt
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
            nativeCanvas.drawPath(framePath, paint)
        }

        drawInnerShadow(+offsetPx, +offsetPx, darkShadowColor.toArgb())
        drawInnerShadow(-offsetPx, -offsetPx, lightHighlightColor.toArgb())

        nativeCanvas.restoreToCount(saveCount)
    }
}
