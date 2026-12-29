package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Ink = Color(0xFF1F2937)
private val AtomCyan = Color(0xFF06B6D4)
private val AtomBlue = Color(0xFF2563EB)
private val AtomTeal = Color(0xFF10B981)
private val LeafGreen = Color(0xFF16A34A)
private val LeafMint = Color(0xFF4ADE80)
private val TrophyGold = Color(0xFFFACC15)
private val TrophyAmber = Color(0xFFF59E0B)
private val PaperWhite = Color(0xFFFFFFFF)
private val GradeRed = Color(0xFFEF4444)
private val IndigoInk = Color(0xFF4F46E5)
private val CalcBody = Color(0xFFFB923C)
private val CalcScreen = Color(0xFFCFFAFE)
private val RoseFill = Color(0xFFFB7185)
private val CreamFill = Color(0xFFFDE68A)
private val SkyFill = Color(0xFF38BDF8)
private val LavenderFill = Color(0xFFA78BFA)

/**
 * Custom hand-illustrated preparatory vector badges matching the screenshot aesthetic:
 * crisp dark charcoal outlines + vibrant flat academic fills (no generic AI sparkle icons).
 */
@Composable
fun GoalIllustratedIcon(
    iconKey: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = (w * 0.055f).coerceAtLeast(1.4f)

        when (iconKey.lowercase()) {
            "atom" -> drawAtom(w, h, strokeW)
            "checklist" -> drawExamPaperA(w, h, strokeW)
            "laurel", "badge" -> drawLaurelStarBadge(w, h, strokeW)
            "calculator" -> drawCalculator(w, h, strokeW)
            "microscope" -> drawMicroscope(w, h, strokeW)
            "landmark", "building" -> drawInstitutionBuilding(w, h, strokeW)
            "medal" -> drawMedal(w, h, strokeW)
            "cap" -> drawGradCap(w, h, strokeW)
            "campus" -> drawCampus(w, h, strokeW)
            "map", "state_map" -> drawMapPin(w, h, strokeW)
            "laptop" -> drawLaptop(w, h, strokeW)
            "briefcase" -> drawBriefcase(w, h, strokeW)
            "trophy" -> drawTrophy(w, h, strokeW)
            "chat", "forum" -> drawSpeechBubble(w, h, strokeW)
            "bolt" -> drawBolt(w, h, strokeW)
            "heart" -> drawHeart(w, h, strokeW)
            "globe" -> drawGlobe(w, h, strokeW)
            "palette" -> drawPalette(w, h, strokeW)
            "book" -> drawBook(w, h, strokeW)
            else -> drawLaurelStarBadge(w, h, strokeW)
        }
    }
}

private fun DrawScope.drawAtom(w: Float, h: Float, strokeW: Float) {
    val c = Offset(w / 2f, h / 2f)
    val rx = w * 0.42f
    val ry = h * 0.16f
    val rectTopLeft = Offset(c.x - rx, c.y - ry)
    val rectSize = Size(rx * 2f, ry * 2f)

    // Soft orbital glow fills
    listOf(0f to AtomCyan, 60f to AtomBlue, -60f to AtomTeal).forEach { (deg, color) ->
        rotate(degrees = deg, pivot = c) {
            drawOval(
                color = color.copy(alpha = 0.14f),
                topLeft = rectTopLeft,
                size = rectSize,
            )
            drawOval(
                color = color,
                topLeft = rectTopLeft,
                size = rectSize,
                style = Stroke(width = strokeW * 1.15f),
            )
        }
    }
    // Thin crisp charcoal outline around center orbit for print-like contrast
    drawOval(
        color = Ink.copy(alpha = 0.72f),
        topLeft = rectTopLeft,
        size = rectSize,
        style = Stroke(width = strokeW * 0.55f),
    )

    // Nucleus core
    drawCircle(color = Ink, radius = w * 0.11f, center = c)
    drawCircle(color = AtomCyan, radius = w * 0.08f, center = c)

    // Electrons
    drawCircle(color = Ink, radius = w * 0.055f, center = Offset(w * 0.84f, h * 0.34f))
    drawCircle(color = TrophyGold, radius = w * 0.036f, center = Offset(w * 0.84f, h * 0.34f))
    drawCircle(color = Ink, radius = w * 0.052f, center = Offset(w * 0.22f, h * 0.72f))
    drawCircle(color = LeafMint, radius = w * 0.034f, center = Offset(w * 0.22f, h * 0.72f))
}

private fun DrawScope.drawExamPaperA(w: Float, h: Float, strokeW: Float) {
    // Paper sheet
    val left = w * 0.14f
    val top = h * 0.10f
    val pw = w * 0.62f
    val ph = h * 0.80f

    drawRoundRect(
        color = PaperWhite,
        topLeft = Offset(left, top),
        size = Size(pw, ph),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
    )
    drawRoundRect(
        color = Ink,
        topLeft = Offset(left, top),
        size = Size(pw, ph),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        style = Stroke(width = strokeW),
    )
    // Header ribbon
    drawRoundRect(
        color = LavenderFill,
        topLeft = Offset(left + w * 0.10f, top + h * 0.08f),
        size = Size(pw * 0.68f, h * 0.08f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
    )
    // "A" grade mark (hand-drawn bold vector)
    val aPath = Path().apply {
        moveTo(left + pw * 0.56f, top + ph * 0.44f)
        lineTo(left + pw * 0.72f, top + ph * 0.22f)
        lineTo(left + pw * 0.88f, top + ph * 0.44f)
    }
    drawPath(
        path = aPath,
        color = GradeRed,
        style = Stroke(width = strokeW * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawLine(
        color = GradeRed,
        start = Offset(left + pw * 0.61f, top + ph * 0.37f),
        end = Offset(left + pw * 0.83f, top + ph * 0.37f),
        strokeWidth = strokeW * 0.9f,
        cap = StrokeCap.Round,
    )
    // Answer lines
    listOf(0.56f, 0.70f, 0.84f).forEachIndexed { idx, fy ->
        drawLine(
            color = if (idx == 0) IndigoInk else Ink.copy(alpha = 0.55f),
            start = Offset(left + w * 0.09f, top + ph * fy),
            end = Offset(left + pw * (if (idx == 2) 0.62f else 0.84f), top + ph * fy),
            strokeWidth = strokeW * 0.8f,
            cap = StrokeCap.Round,
        )
    }
    // Small tilted yellow pencil on right side
    rotate(degrees = 26f, pivot = Offset(w * 0.80f, h * 0.56f)) {
        drawRoundRect(
            color = TrophyGold,
            topLeft = Offset(w * 0.75f, h * 0.30f),
            size = Size(w * 0.11f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
        )
        drawRoundRect(
            color = Ink,
            topLeft = Offset(w * 0.75f, h * 0.30f),
            size = Size(w * 0.11f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
            style = Stroke(width = strokeW * 0.75f),
        )
        val tip = Path().apply {
            moveTo(w * 0.75f, h * 0.74f)
            lineTo(w * 0.805f, h * 0.85f)
            lineTo(w * 0.86f, h * 0.74f)
            close()
        }
        drawPath(tip, color = PaperWhite)
        drawPath(tip, color = Ink, style = Stroke(width = strokeW * 0.65f, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawLaurelStarBadge(w: Float, h: Float, strokeW: Float) {
    val c = Offset(w / 2f, h * 0.47f)

    // Left & right laurel wreath arcs
    val leafAnglesLeft = listOf(130f, 160f, 190f, 220f, 248f)
    val radius = w * 0.35f
    leafAnglesLeft.forEach { deg ->
        val rad = deg * PI.toFloat() / 180f
        val lx = c.x + radius * cos(rad)
        val ly = c.y + radius * sin(rad)
        rotate(degrees = deg + 40f, pivot = Offset(lx, ly)) {
            drawOval(
                color = LeafGreen,
                topLeft = Offset(lx - w * 0.085f, ly - w * 0.036f),
                size = Size(w * 0.17f, w * 0.072f),
            )
            drawOval(
                color = Ink.copy(alpha = 0.75f),
                topLeft = Offset(lx - w * 0.085f, ly - w * 0.036f),
                size = Size(w * 0.17f, w * 0.072f),
                style = Stroke(width = strokeW * 0.48f),
            )
        }
        // Mirror right leaf
        val rx = c.x - (lx - c.x)
        rotate(degrees = -(deg + 40f), pivot = Offset(rx, ly)) {
            drawOval(
                color = LeafGreen,
                topLeft = Offset(rx - w * 0.085f, ly - w * 0.036f),
                size = Size(w * 0.17f, w * 0.072f),
            )
            drawOval(
                color = Ink.copy(alpha = 0.75f),
                topLeft = Offset(rx - w * 0.085f, ly - w * 0.036f),
                size = Size(w * 0.17f, w * 0.072f),
                style = Stroke(width = strokeW * 0.48f),
            )
        }
    }

    // Bottom bow ribbon
    val ribbon = Path().apply {
        moveTo(c.x, h * 0.80f)
        lineTo(c.x - w * 0.15f, h * 0.90f)
        lineTo(c.x - w * 0.11f, h * 0.76f)
        close()
    }
    val ribbonR = Path().apply {
        moveTo(c.x, h * 0.80f)
        lineTo(c.x + w * 0.15f, h * 0.90f)
        lineTo(c.x + w * 0.11f, h * 0.76f)
        close()
    }
    drawPath(ribbon, color = TrophyAmber)
    drawPath(ribbonR, color = TrophyAmber)
    drawPath(ribbon, color = Ink, style = Stroke(width = strokeW * 0.55f, join = StrokeJoin.Round))
    drawPath(ribbonR, color = Ink, style = Stroke(width = strokeW * 0.55f, join = StrokeJoin.Round))

    // Center shield medallion
    drawCircle(color = LeafMint, radius = w * 0.25f, center = c)
    drawCircle(color = Ink, radius = w * 0.25f, center = c, style = Stroke(width = strokeW * 0.85f))

    // 5-point golden star inside shield
    drawStar(center = c, outerR = w * 0.17f, innerR = w * 0.08f, fill = TrophyGold, stroke = Ink, strokeW = strokeW * 0.65f)
}

private fun DrawScope.drawStar(
    center: Offset,
    outerR: Float,
    innerR: Float,
    fill: Color,
    stroke: Color,
    strokeW: Float,
) {
    val path = Path()
    for (i in 0 until 10) {
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val r = if (i % 2 == 0) outerR else innerR
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = fill)
    drawPath(path, color = stroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))
}

private fun DrawScope.drawCalculator(w: Float, h: Float, strokeW: Float) {
    val left = w * 0.16f
    val top = h * 0.10f
    val cw = w * 0.68f
    val ch = h * 0.80f
    drawRoundRect(
        color = CalcBody,
        topLeft = Offset(left, top),
        size = Size(cw, ch),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
    )
    drawRoundRect(
        color = Ink,
        topLeft = Offset(left, top),
        size = Size(cw, ch),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
        style = Stroke(width = strokeW),
    )
    // LCD screen
    drawRoundRect(
        color = CalcScreen,
        topLeft = Offset(left + w * 0.08f, top + h * 0.09f),
        size = Size(cw - w * 0.16f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
    )
    drawRoundRect(
        color = Ink,
        topLeft = Offset(left + w * 0.08f, top + h * 0.09f),
        size = Size(cw - w * 0.16f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        style = Stroke(width = strokeW * 0.7f),
    )
    // Buttons grid (3x3)
    val startX = left + w * 0.10f
    val startY = top + h * 0.34f
    val btnW = (cw - w * 0.28f) / 3f
    val btnH = h * 0.10f
    val gapX = w * 0.04f
    val gapY = h * 0.04f
    for (r in 0..2) {
        for (cIdx in 0..2) {
            val bx = startX + cIdx * (btnW + gapX)
            val by = startY + r * (btnH + gapY)
            val fill = if (r == 2 && cIdx == 2) AtomTeal else PaperWhite
            drawRoundRect(
                color = fill,
                topLeft = Offset(bx, by),
                size = Size(btnW, btnH),
                cornerRadius = CornerRadius(w * 0.025f, w * 0.025f),
            )
            drawRoundRect(
                color = Ink,
                topLeft = Offset(bx, by),
                size = Size(btnW, btnH),
                cornerRadius = CornerRadius(w * 0.025f, w * 0.025f),
                style = Stroke(width = strokeW * 0.5f),
            )
        }
    }
}

private fun DrawScope.drawMicroscope(w: Float, h: Float, strokeW: Float) {
    // Base
    drawRoundRect(
        color = LeafMint,
        topLeft = Offset(w * 0.18f, h * 0.76f),
        size = Size(w * 0.64f, h * 0.12f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
    )
    drawRoundRect(
        color = Ink,
        topLeft = Offset(w * 0.18f, h * 0.76f),
        size = Size(w * 0.64f, h * 0.12f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
        style = Stroke(width = strokeW * 0.85f),
    )
    // Curved arm
    val arm = Path().apply {
        moveTo(w * 0.64f, h * 0.76f)
        cubicTo(w * 0.86f, h * 0.60f, w * 0.80f, h * 0.30f, w * 0.54f, h * 0.24f)
    }
    drawPath(arm, color = Ink, style = Stroke(width = strokeW * 1.4f, cap = StrokeCap.Round))
    // Tube
    rotate(degrees = -28f, pivot = Offset(w * 0.44f, h * 0.38f)) {
        drawRoundRect(
            color = AtomTeal,
            topLeft = Offset(w * 0.34f, h * 0.14f),
            size = Size(w * 0.20f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        )
        drawRoundRect(
            color = Ink,
            topLeft = Offset(w * 0.34f, h * 0.14f),
            size = Size(w * 0.20f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
            style = Stroke(width = strokeW * 0.85f),
        )
    }
    // Stage
    drawLine(
        color = Ink,
        start = Offset(w * 0.22f, h * 0.60f),
        end = Offset(w * 0.58f, h * 0.60f),
        strokeWidth = strokeW * 1.3f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawInstitutionBuilding(w: Float, h: Float, strokeW: Float) {
    // Roof pediment
    val roof = Path().apply {
        moveTo(w * 0.12f, h * 0.36f)
        lineTo(w * 0.50f, h * 0.12f)
        lineTo(w * 0.88f, h * 0.36f)
        close()
    }
    drawPath(roof, color = TrophyAmber)
    drawPath(roof, color = Ink, style = Stroke(width = strokeW * 0.9f, join = StrokeJoin.Round))
    // Pillars
    listOf(0.22f, 0.43f, 0.64f).forEach { fx ->
        drawRect(
            color = PaperWhite,
            topLeft = Offset(w * fx, h * 0.38f),
            size = Size(w * 0.13f, h * 0.36f),
        )
        drawRect(
            color = Ink,
            topLeft = Offset(w * fx, h * 0.38f),
            size = Size(w * 0.13f, h * 0.36f),
            style = Stroke(width = strokeW * 0.75f),
        )
    }
    // Base steps
    drawRoundRect(
        color = RoseFill,
        topLeft = Offset(w * 0.12f, h * 0.74f),
        size = Size(w * 0.76f, h * 0.13f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
    )
    drawRoundRect(
        color = Ink,
        topLeft = Offset(w * 0.12f, h * 0.74f),
        size = Size(w * 0.76f, h * 0.13f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
        style = Stroke(width = strokeW * 0.85f),
    )
}

private fun DrawScope.drawMedal(w: Float, h: Float, strokeW: Float) {
    val leftRibbon = Path().apply {
        moveTo(w * 0.30f, h * 0.10f)
        lineTo(w * 0.50f, h * 0.10f)
        lineTo(w * 0.50f, h * 0.46f)
        lineTo(w * 0.34f, h * 0.46f)
        close()
    }
    val rightRibbon = Path().apply {
        moveTo(w * 0.50f, h * 0.10f)
        lineTo(w * 0.70f, h * 0.10f)
        lineTo(w * 0.66f, h * 0.46f)
        lineTo(w * 0.50f, h * 0.46f)
        close()
    }
    drawPath(leftRibbon, color = GradeRed)
    drawPath(rightRibbon, color = AtomBlue)
    drawPath(leftRibbon, color = Ink, style = Stroke(width = strokeW * 0.7f, join = StrokeJoin.Round))
    drawPath(rightRibbon, color = Ink, style = Stroke(width = strokeW * 0.7f, join = StrokeJoin.Round))

    val c = Offset(w / 2f, h * 0.62f)
    drawCircle(color = TrophyGold, radius = w * 0.27f, center = c)
    drawCircle(color = Ink, radius = w * 0.27f, center = c, style = Stroke(width = strokeW * 0.9f))
    drawStar(center = c, outerR = w * 0.16f, innerR = w * 0.075f, fill = PaperWhite, stroke = Ink, strokeW = strokeW * 0.5f)
}

private fun DrawScope.drawGradCap(w: Float, h: Float, strokeW: Float) {
    // Base skullcap
    drawRoundRect(
        color = AtomBlue,
        topLeft = Offset(w * 0.26f, h * 0.46f),
        size = Size(w * 0.48f, h * 0.24f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
    )
    drawRoundRect(
        color = Ink,
        topLeft = Offset(w * 0.26f, h * 0.46f),
        size = Size(w * 0.48f, h * 0.24f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        style = Stroke(width = strokeW * 0.85f),
    )
    // Diamond top
    val diamond = Path().apply {
        moveTo(w * 0.50f, h * 0.18f)
        lineTo(w * 0.90f, h * 0.38f)
        lineTo(w * 0.50f, h * 0.56f)
        lineTo(w * 0.10f, h * 0.38f)
        close()
    }
    drawPath(diamond, color = IndigoInk)
    drawPath(diamond, color = Ink, style = Stroke(width = strokeW * 0.9f, join = StrokeJoin.Round))
    // Golden tassel
    drawLine(color = TrophyGold, start = Offset(w * 0.84f, h * 0.40f), end = Offset(w * 0.84f, h * 0.68f), strokeWidth = strokeW * 1.1f, cap = StrokeCap.Round)
    drawCircle(color = TrophyGold, radius = w * 0.055f, center = Offset(w * 0.84f, h * 0.70f))
    drawCircle(color = Ink, radius = w * 0.055f, center = Offset(w * 0.84f, h * 0.70f), style = Stroke(width = strokeW * 0.55f))
}

private fun DrawScope.drawCampus(w: Float, h: Float, strokeW: Float) {
    drawRoundRect(
        color = CreamFill,
        topLeft = Offset(w * 0.16f, h * 0.38f),
        size = Size(w * 0.68f, h * 0.48f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
    )
    drawRoundRect(
        color = Ink,
        topLeft = Offset(w * 0.16f, h * 0.38f),
        size = Size(w * 0.68f, h * 0.48f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
        style = Stroke(width = strokeW * 0.85f),
    )
    // Roof dome
    drawArc(
        color = CalcBody,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(w * 0.28f, h * 0.16f),
        size = Size(w * 0.44f, h * 0.44f),
    )
    drawArc(
        color = Ink,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.28f, h * 0.16f),
        size = Size(w * 0.44f, h * 0.44f),
        style = Stroke(width = strokeW * 0.85f),
    )
    // Arch door
    drawRoundRect(
        color = IndigoInk,
        topLeft = Offset(w * 0.41f, h * 0.58f),
        size = Size(w * 0.18f, h * 0.28f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
    )
}

private fun DrawScope.drawMapPin(w: Float, h: Float, strokeW: Float) {
    val pin = Path().apply {
        moveTo(w * 0.50f, h * 0.86f)
        cubicTo(w * 0.20f, h * 0.58f, w * 0.20f, h * 0.16f, w * 0.50f, h * 0.16f)
        cubicTo(w * 0.80f, h * 0.16f, w * 0.80f, h * 0.58f, w * 0.50f, h * 0.86f)
        close()
    }
    drawPath(pin, color = LavenderFill)
    drawPath(pin, color = Ink, style = Stroke(width = strokeW * 0.9f, join = StrokeJoin.Round))
    drawCircle(color = PaperWhite, radius = w * 0.13f, center = Offset(w * 0.50f, h * 0.40f))
    drawCircle(color = Ink, radius = w * 0.13f, center = Offset(w * 0.50f, h * 0.40f), style = Stroke(width = strokeW * 0.65f))
}

private fun DrawScope.drawLaptop(w: Float, h: Float, strokeW: Float) {
    drawRoundRect(
        color = SkyFill,
        topLeft = Offset(w * 0.18f, h * 0.22f),
        size = Size(w * 0.64f, h * 0.44f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
    )
    drawRoundRect(
        color = Ink,
        topLeft = Offset(w * 0.18f, h * 0.22f),
        size = Size(w * 0.64f, h * 0.44f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
        style = Stroke(width = strokeW * 0.85f),
    )
    drawRoundRect(
        color = PaperWhite,
        topLeft = Offset(w * 0.10f, h * 0.68f),
        size = Size(w * 0.80f, h * 0.12f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
    )
    drawRoundRect(
        color = Ink,
        topLeft = Offset(w * 0.10f, h * 0.68f),
        size = Size(w * 0.80f, h * 0.12f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
        style = Stroke(width = strokeW * 0.85f),
    )
}

private fun DrawScope.drawBriefcase(w: Float, h: Float, strokeW: Float) {
    drawRoundRect(
        color = IndigoInk,
        topLeft = Offset(w * 0.36f, h * 0.16f),
        size = Size(w * 0.28f, h * 0.16f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        style = Stroke(width = strokeW * 0.9f),
    )
    drawRoundRect(
        color = SkyFill,
        topLeft = Offset(w * 0.14f, h * 0.30f),
        size = Size(w * 0.72f, h * 0.52f),
        cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
    )
    drawRoundRect(
        color = Ink,
        topLeft = Offset(w * 0.14f, h * 0.30f),
        size = Size(w * 0.72f, h * 0.52f),
        cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
        style = Stroke(width = strokeW * 0.9f),
    )
    drawRoundRect(
        color = TrophyGold,
        topLeft = Offset(w * 0.42f, h * 0.50f),
        size = Size(w * 0.16f, h * 0.12f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
    )
}

private fun DrawScope.drawTrophy(w: Float, h: Float, strokeW: Float) {
    drawRoundRect(
        color = TrophyGold,
        topLeft = Offset(w * 0.26f, h * 0.16f),
        size = Size(w * 0.48f, h * 0.44f),
        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
    )
    drawRoundRect(
        color = Ink,
        topLeft = Offset(w * 0.26f, h * 0.16f),
        size = Size(w * 0.48f, h * 0.44f),
        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
        style = Stroke(width = strokeW * 0.9f),
    )
    drawLine(color = Ink, start = Offset(w * 0.50f, h * 0.60f), end = Offset(w * 0.50f, h * 0.76f), strokeWidth = strokeW * 1.3f)
    drawRoundRect(
        color = CalcBody,
        topLeft = Offset(w * 0.30f, h * 0.74f),
        size = Size(w * 0.40f, h * 0.12f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
    )
}

private fun DrawScope.drawSpeechBubble(w: Float, h: Float, strokeW: Float) {
    drawRoundRect(
        color = LavenderFill,
        topLeft = Offset(w * 0.14f, h * 0.18f),
        size = Size(w * 0.72f, h * 0.50f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
    )
    drawRoundRect(
        color = Ink,
        topLeft = Offset(w * 0.14f, h * 0.18f),
        size = Size(w * 0.72f, h * 0.50f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
        style = Stroke(width = strokeW * 0.9f),
    )
    val tail = Path().apply {
        moveTo(w * 0.32f, h * 0.66f)
        lineTo(w * 0.24f, h * 0.86f)
        lineTo(w * 0.46f, h * 0.66f)
        close()
    }
    drawPath(tail, color = LavenderFill)
    drawPath(tail, color = Ink, style = Stroke(width = strokeW * 0.75f, join = StrokeJoin.Round))
    listOf(0.36f, 0.50f, 0.64f).forEach { fx ->
        drawCircle(color = PaperWhite, radius = w * 0.055f, center = Offset(w * fx, h * 0.43f))
    }
}

private fun DrawScope.drawBolt(w: Float, h: Float, strokeW: Float) {
    val bolt = Path().apply {
        moveTo(w * 0.56f, h * 0.10f)
        lineTo(w * 0.22f, h * 0.54f)
        lineTo(w * 0.48f, h * 0.54f)
        lineTo(w * 0.42f, h * 0.90f)
        lineTo(w * 0.78f, h * 0.44f)
        lineTo(w * 0.52f, h * 0.44f)
        close()
    }
    drawPath(bolt, color = TrophyGold)
    drawPath(bolt, color = Ink, style = Stroke(width = strokeW * 0.85f, join = StrokeJoin.Round))
}

private fun DrawScope.drawHeart(w: Float, h: Float, strokeW: Float) {
    val heart = Path().apply {
        moveTo(w * 0.50f, h * 0.82f)
        cubicTo(w * 0.12f, h * 0.56f, w * 0.12f, h * 0.18f, w * 0.50f, h * 0.34f)
        cubicTo(w * 0.88f, h * 0.18f, w * 0.88f, h * 0.56f, w * 0.50f, h * 0.82f)
        close()
    }
    drawPath(heart, color = RoseFill)
    drawPath(heart, color = Ink, style = Stroke(width = strokeW * 0.9f, join = StrokeJoin.Round))
}

private fun DrawScope.drawGlobe(w: Float, h: Float, strokeW: Float) {
    val c = Offset(w / 2f, h / 2f)
    val r = w * 0.36f
    drawCircle(color = SkyFill, radius = r, center = c)
    drawCircle(color = Ink, radius = r, center = c, style = Stroke(width = strokeW * 0.9f))
    drawOval(
        color = Ink,
        topLeft = Offset(c.x - r * 0.48f, c.y - r),
        size = Size(r * 0.96f, r * 2f),
        style = Stroke(width = strokeW * 0.65f),
    )
    drawLine(color = Ink, start = Offset(c.x - r, c.y), end = Offset(c.x + r, c.y), strokeWidth = strokeW * 0.65f)
}

private fun DrawScope.drawPalette(w: Float, h: Float, strokeW: Float) {
    drawCircle(color = CreamFill, radius = w * 0.36f, center = Offset(w / 2f, h / 2f))
    drawCircle(color = Ink, radius = w * 0.36f, center = Offset(w / 2f, h / 2f), style = Stroke(width = strokeW * 0.9f))
    drawCircle(color = GradeRed, radius = w * 0.08f, center = Offset(w * 0.36f, h * 0.36f))
    drawCircle(color = AtomBlue, radius = w * 0.08f, center = Offset(w * 0.62f, h * 0.34f))
    drawCircle(color = LeafGreen, radius = w * 0.08f, center = Offset(w * 0.36f, h * 0.62f))
    drawCircle(color = IndigoInk, radius = w * 0.08f, center = Offset(w * 0.62f, h * 0.60f))
}

private fun DrawScope.drawBook(w: Float, h: Float, strokeW: Float) {
    drawRoundRect(
        color = AtomTeal,
        topLeft = Offset(w * 0.18f, h * 0.16f),
        size = Size(w * 0.64f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
    )
    drawRoundRect(
        color = Ink,
        topLeft = Offset(w * 0.18f, h * 0.16f),
        size = Size(w * 0.64f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        style = Stroke(width = strokeW * 0.9f),
    )
    drawLine(color = PaperWhite, start = Offset(w * 0.32f, h * 0.22f), end = Offset(w * 0.32f, h * 0.78f), strokeWidth = strokeW * 1.1f)
}
