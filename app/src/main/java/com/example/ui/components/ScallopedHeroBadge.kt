package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ApexTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class ScallopBadgeVariant {
    LOGIN,
    OTP,
}

/**
 * Real DevSam Academy circular/squircle brand mark rendered from the user-provided logo asset.
 */
@Composable
fun GurukulMonogramCircle(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val bg = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.8.dp, bg, CircleShape)
            .semantics { contentDescription = "DevSam Academy logo" },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_devsam_logo),
            contentDescription = "DevSam Academy logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
    }
}

/**
 * Scalloped pastel hero badge matching the Login (lemon) and OTP (mint + orange speech bubble) rhythm.
 */
@Composable
fun ScallopedHeroBadge(
    variant: ScallopBadgeVariant,
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
) {
    val colors = ApexTheme.colors
    val fill = if (variant == ScallopBadgeVariant.LOGIN) colors.lemon.background else colors.mint.background
    val phoneStroke = MaterialTheme.colorScheme.onBackground
    val phoneFill = MaterialTheme.colorScheme.background
    val loginBarColor = colors.amber.foreground.copy(alpha = 0.78f)
    val bubbleColor = colors.otpOrange

    Box(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = if (variant == ScallopBadgeVariant.LOGIN) {
                    "Mobile login illustration"
                } else {
                    "OTP verification illustration"
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val lobes = 12
            val outerR = w * 0.45f
            val innerR = w * 0.385f
            val path = Path()
            val steps = 120
            for (i in 0..steps) {
                val theta = (2.0 * PI * i) / steps
                val wave = 0.5 + 0.5 * cos(lobes * theta)
                val r = innerR + (outerR - innerR) * wave.toFloat()
                val x = cx + r * cos(theta).toFloat()
                val y = cy + r * sin(theta).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path = path, color = fill)
            drawPath(
                path = path,
                color = phoneStroke,
                style = Stroke(width = 2.6f, join = StrokeJoin.Round),
            )

            // Centered smartphone card
            val phoneW = w * 0.38f
            val phoneH = h * 0.62f
            val phoneLeft = cx - phoneW / 2f
            val phoneTop = cy - phoneH * 0.44f
            drawRoundRect(
                color = phoneFill,
                topLeft = Offset(phoneLeft, phoneTop),
                size = Size(phoneW, phoneH),
                cornerRadius = CornerRadius(14f, 14f),
            )
            drawRoundRect(
                color = phoneStroke,
                topLeft = Offset(phoneLeft, phoneTop),
                size = Size(phoneW, phoneH),
                cornerRadius = CornerRadius(14f, 14f),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // Top speaker notch
            drawRoundRect(
                color = phoneStroke,
                topLeft = Offset(cx - phoneW * 0.14f, phoneTop + phoneH * 0.08f),
                size = Size(phoneW * 0.28f, phoneH * 0.042f),
                cornerRadius = CornerRadius(8f, 8f),
            )

            if (variant == ScallopBadgeVariant.LOGIN) {
                // Two rounded warm accent bars below the monogram
                val barW = phoneW * 0.66f
                val barH = phoneH * 0.082f
                drawRoundRect(
                    color = loginBarColor,
                    topLeft = Offset(cx - barW / 2f, phoneTop + phoneH * 0.69f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(10f, 10f),
                )
                drawRoundRect(
                    color = loginBarColor,
                    topLeft = Offset(cx - barW / 2f, phoneTop + phoneH * 0.82f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(10f, 10f),
                )
            } else {
                // Orange OTP speech bubble perched at top right of phone
                val bw = phoneW * 0.92f
                val bh = phoneH * 0.24f
                val bx = cx - phoneW * 0.14f
                val by = phoneTop - bh * 0.28f
                val bubblePath = Path().apply {
                    moveTo(bx + 12f, by)
                    lineTo(bx + bw - 12f, by)
                    quadraticTo(bx + bw, by, bx + bw, by + 12f)
                    lineTo(bx + bw, by + bh - 12f)
                    quadraticTo(bx + bw, by + bh, bx + bw - 12f, by + bh)
                    lineTo(bx + bw * 0.34f, by + bh)
                    lineTo(bx + bw * 0.18f, by + bh + 16f)
                    lineTo(bx + bw * 0.18f, by + bh)
                    lineTo(bx + 12f, by + bh)
                    quadraticTo(bx, by + bh, bx, by + bh - 12f)
                    lineTo(bx, by + 12f)
                    quadraticTo(bx, by, bx + 12f, by)
                    close()
                }
                drawPath(path = bubblePath, color = bubbleColor)
                drawPath(
                    path = bubblePath,
                    color = phoneStroke,
                    style = Stroke(width = 2.6f, join = StrokeJoin.Round),
                )
                val dotY = by + bh * 0.5f
                val dotR = 4.6f
                listOf(0.28f, 0.5f, 0.72f).forEach { frac ->
                    drawCircle(
                        color = Color.White,
                        radius = dotR,
                        center = Offset(bx + bw * frac, dotY),
                    )
                }
            }
        }

        GurukulMonogramCircle(
            size = size * 0.28f,
            modifier = Modifier.offset(y = if (variant == ScallopBadgeVariant.LOGIN) (-6).dp else 8.dp),
        )
    }
}

/**
 * Small rounded pill indicator shown beside "Mobile Number" (amber ...) and "Enter OTP" (emerald ***).
 */
@Composable
fun HeadingDotsPill(
    label: String,
    backgroundColor: Color,
    borderColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                letterSpacing = 2.sp,
            )
        }
    }
}

/**
 * Pastel icon container for Goal Selection cards & drill-down sheets using
 * crisp multi-color preparatory vector illustrations (zero generic AI icons).
 */
@Composable
fun GoalIconBadge(
    iconKey: String,
    badgeToken: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val pastel = ApexTheme.colors.pastelFor(badgeToken)
    val innerBg = if (iconKey == "state_map") ApexTheme.colors.butter.background else pastel.background

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(pastel.background),
        contentAlignment = Alignment.Center,
    ) {
        if (iconKey == "state_map") {
            Box(
                modifier = Modifier
                    .size(size * 0.72f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(innerBg),
                contentAlignment = Alignment.Center,
            ) {
                GoalIllustratedIcon(
                    iconKey = iconKey,
                    size = size * 0.56f,
                )
            }
        } else {
            GoalIllustratedIcon(
                iconKey = iconKey,
                size = size * 0.74f,
            )
        }
    }
}
