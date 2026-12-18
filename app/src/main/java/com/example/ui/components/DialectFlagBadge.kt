package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.model.ArabDialect
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.ObsidianDeep
import kotlin.math.cos
import kotlin.math.sin

private val FlagRed = Color(0xFFCE1126)
private val FlagGreen = Color(0xFF007A3D)
private val FlagSaudiGreen = Color(0xFF006C35)
private val FlagBlack = Color(0xFF111318)
private val FlagWhite = Color(0xFFF8FAFC)
private val FlagGold = Color(0xFFC09300)
private val FlagMaroon = Color(0xFF8D1B3D)

@Composable
fun DialectFlagBadge(
    dialect: ArabDialect,
    modifier: Modifier = Modifier,
    width: Dp = 28.dp,
    height: Dp = 19.dp
) {
    val trianglePath = remember { Path() }
    val auxPath = remember { Path() }
    val shape = remember { RoundedCornerShape(5.dp) }

    Canvas(
        modifier = modifier
            .size(width = width, height = height)
            .clip(shape)
            .border(0.75.dp, GlassBorderBright, shape)
    ) {
        val w = size.width
        val h = size.height

        when (dialect) {
            ArabDialect.MSA -> {
                drawRect(ObsidianDeep, size = size)
                drawCircle(
                    color = AmberGold,
                    radius = h * 0.30f,
                    center = Offset(w * 0.50f, h * 0.50f),
                    style = Stroke(width = h * 0.08f)
                )
                drawLine(
                    color = AmberSoft,
                    start = Offset(w * 0.32f, h * 0.50f),
                    end = Offset(w * 0.68f, h * 0.50f),
                    strokeWidth = h * 0.08f
                )
                drawLine(
                    color = AmberGold,
                    start = Offset(w * 0.50f, h * 0.20f),
                    end = Offset(w * 0.50f, h * 0.80f),
                    strokeWidth = h * 0.08f
                )
            }

            ArabDialect.SA -> {
                drawRect(FlagSaudiGreen, size = size)
                // Stylized white calligraphy stroke + sword beneath
                drawLine(
                    color = FlagWhite,
                    start = Offset(w * 0.22f, h * 0.40f),
                    end = Offset(w * 0.78f, h * 0.40f),
                    strokeWidth = h * 0.14f
                )
                drawLine(
                    color = FlagWhite,
                    start = Offset(w * 0.25f, h * 0.68f),
                    end = Offset(w * 0.75f, h * 0.68f),
                    strokeWidth = h * 0.09f
                )
            }

            ArabDialect.EG -> {
                drawTriBand(FlagRed, FlagWhite, FlagBlack)
                drawCircle(FlagGold, radius = h * 0.09f, center = Offset(w * 0.50f, h * 0.50f))
            }

            ArabDialect.IQ -> {
                drawTriBand(FlagRed, FlagWhite, FlagBlack)
                drawLine(
                    color = FlagGreen,
                    start = Offset(w * 0.30f, h * 0.50f),
                    end = Offset(w * 0.70f, h * 0.50f),
                    strokeWidth = h * 0.11f
                )
            }

            ArabDialect.SY -> {
                drawTriBand(FlagGreen, FlagWhite, FlagBlack)
                drawCircle(FlagRed, radius = h * 0.06f, center = Offset(w * 0.33f, h * 0.50f))
                drawCircle(FlagRed, radius = h * 0.06f, center = Offset(w * 0.50f, h * 0.50f))
                drawCircle(FlagRed, radius = h * 0.06f, center = Offset(w * 0.67f, h * 0.50f))
            }

            ArabDialect.YE -> {
                drawTriBand(FlagRed, FlagWhite, FlagBlack)
            }

            ArabDialect.AE -> {
                drawTriBand(FlagGreen, FlagWhite, FlagBlack)
                drawRect(FlagRed, topLeft = Offset.Zero, size = Size(w * 0.27f, h))
            }

            ArabDialect.KW -> {
                drawTriBand(FlagGreen, FlagWhite, FlagRed)
                trianglePath.reset()
                trianglePath.moveTo(0f, 0f)
                trianglePath.lineTo(w * 0.28f, h * 0.333f)
                trianglePath.lineTo(w * 0.28f, h * 0.666f)
                trianglePath.lineTo(0f, h)
                trianglePath.close()
                drawPath(trianglePath, FlagBlack)
            }

            ArabDialect.LB -> {
                drawRect(FlagRed, topLeft = Offset.Zero, size = Size(w, h * 0.25f))
                drawRect(FlagWhite, topLeft = Offset(0f, h * 0.25f), size = Size(w, h * 0.50f))
                drawRect(FlagRed, topLeft = Offset(0f, h * 0.75f), size = Size(w, h * 0.25f))
                trianglePath.reset()
                trianglePath.moveTo(w * 0.50f, h * 0.30f)
                trianglePath.lineTo(w * 0.39f, h * 0.68f)
                trianglePath.lineTo(w * 0.61f, h * 0.68f)
                trianglePath.close()
                drawPath(trianglePath, FlagGreen)
            }

            ArabDialect.JO -> {
                drawTriBand(FlagBlack, FlagWhite, FlagGreen)
                drawHoistTriangle(trianglePath, FlagRed, w * 0.42f, h)
                drawCircle(FlagWhite, radius = h * 0.08f, center = Offset(w * 0.14f, h * 0.50f))
            }

            ArabDialect.PS -> {
                drawTriBand(FlagBlack, FlagWhite, FlagGreen)
                drawHoistTriangle(trianglePath, FlagRed, w * 0.40f, h)
            }

            ArabDialect.SD -> {
                drawTriBand(FlagRed, FlagWhite, FlagBlack)
                drawHoistTriangle(trianglePath, FlagGreen, w * 0.40f, h)
            }

            ArabDialect.MA -> {
                drawRect(FlagRed, size = size)
                drawStarOutline(auxPath, Offset(w * 0.50f, h * 0.50f), h * 0.25f, FlagGreen)
            }

            ArabDialect.DZ -> {
                drawRect(FlagGreen, topLeft = Offset.Zero, size = Size(w * 0.50f, h))
                drawRect(FlagWhite, topLeft = Offset(w * 0.50f, 0f), size = Size(w * 0.50f, h))
                drawCircle(FlagRed, radius = h * 0.22f, center = Offset(w * 0.50f, h * 0.50f))
                drawCircle(FlagWhite, radius = h * 0.17f, center = Offset(w * 0.54f, h * 0.50f))
                drawCircle(FlagRed, radius = h * 0.06f, center = Offset(w * 0.58f, h * 0.50f))
            }

            ArabDialect.TN -> {
                drawRect(FlagRed, size = size)
                drawCircle(FlagWhite, radius = h * 0.28f, center = Offset(w * 0.50f, h * 0.50f))
                drawCircle(FlagRed, radius = h * 0.18f, center = Offset(w * 0.49f, h * 0.50f))
                drawCircle(FlagWhite, radius = h * 0.14f, center = Offset(w * 0.53f, h * 0.50f))
                drawCircle(FlagRed, radius = h * 0.055f, center = Offset(w * 0.56f, h * 0.50f))
            }

            ArabDialect.OM -> {
                drawTriBand(FlagWhite, FlagRed, FlagGreen)
                drawRect(FlagRed, topLeft = Offset.Zero, size = Size(w * 0.28f, h))
                drawCircle(FlagWhite, radius = h * 0.08f, center = Offset(w * 0.14f, h * 0.25f))
            }

            ArabDialect.QA -> {
                drawSerratedHoist(trianglePath, FlagMaroon, FlagWhite, w * 0.30f)
            }

            ArabDialect.BH -> {
                drawSerratedHoist(trianglePath, FlagRed, FlagWhite, w * 0.30f)
            }
        }
    }
}

private fun DrawScope.drawTriBand(top: Color, middle: Color, bottom: Color) {
    val h3 = size.height / 3f
    drawRect(top, topLeft = Offset.Zero, size = Size(size.width, h3 + 0.5f))
    drawRect(middle, topLeft = Offset(0f, h3), size = Size(size.width, h3 + 0.5f))
    drawRect(bottom, topLeft = Offset(0f, h3 * 2f), size = Size(size.width, h3 + 0.5f))
}

private fun DrawScope.drawHoistTriangle(path: Path, color: Color, apexX: Float, height: Float) {
    path.reset()
    path.moveTo(0f, 0f)
    path.lineTo(apexX, height * 0.50f)
    path.lineTo(0f, height)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawSerratedHoist(path: Path, fieldColor: Color, hoistColor: Color, baseWidth: Float) {
    drawRect(fieldColor, size = size)
    path.reset()
    path.moveTo(0f, 0f)
    val teeth = 5
    val toothH = size.height / teeth
    for (i in 0 until teeth) {
        val yTop = i * toothH
        val yMid = yTop + toothH * 0.5f
        val yBot = yTop + toothH
        path.lineTo(baseWidth, yTop)
        path.lineTo(baseWidth + size.width * 0.08f, yMid)
        path.lineTo(baseWidth, yBot)
    }
    path.lineTo(0f, size.height)
    path.close()
    drawPath(path, hoistColor)
}

private fun DrawScope.drawStarOutline(path: Path, center: Offset, radius: Float, color: Color) {
    path.reset()
    // Connect vertices of 5-pointed star (step = 2 around pentagon)
    val stepOrder = intArrayOf(0, 2, 4, 1, 3)
    for (idx in stepOrder.indices) {
        val angle = -Math.PI / 2.0 + stepOrder[idx] * (2.0 * Math.PI / 5.0)
        val px = center.x + (radius * cos(angle)).toFloat()
        val py = center.y + (radius * sin(angle)).toFloat()
        if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color, style = Stroke(width = radius * 0.28f))
}
