package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ApexTheme
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.LightCanvas
import com.example.ui.theme.LightInk
import com.example.ui.theme.PastelAmberBg
import com.example.ui.theme.PastelAmberFg
import com.example.ui.theme.PastelCreamBg
import com.example.ui.theme.PastelCreamFg
import com.example.ui.theme.PastelLavenderBg
import com.example.ui.theme.PastelLavenderFg
import com.example.ui.theme.PastelMintBg
import com.example.ui.theme.PastelMintFg
import com.example.ui.theme.PastelRoseBg
import com.example.ui.theme.PastelRoseFg
import com.example.ui.theme.PastelSkyBg
import com.example.ui.theme.PastelSkyFg
import com.example.ui.theme.PastelTealBg
import com.example.ui.theme.PastelTealFg
import com.example.ui.theme.UpiAmazonDark
import com.example.ui.theme.UpiAmazonGold
import com.example.ui.theme.UpiBhimGreen
import com.example.ui.theme.UpiBhimOrange
import com.example.ui.theme.UpiCredBlack
import com.example.ui.theme.UpiGPayBlue
import com.example.ui.theme.UpiGPayGreen
import com.example.ui.theme.UpiGPayRed
import com.example.ui.theme.UpiGPayYellow
import com.example.ui.theme.UpiNaviEmerald
import com.example.ui.theme.UpiPaytmCyan
import com.example.ui.theme.UpiPaytmNavy
import com.example.ui.theme.UpiPhonePeColor
import com.example.ui.theme.WhatsAppBrand

/**
 * Maps a batch's bannerKey, board, or classTag to one of our 5 bundled high-resolution
 * 16:9 EdTech banner drawables so batch cards never appear blank offline or in emulators.
 */
@DrawableRes
fun batchBannerDrawable(
    bannerKey: String = "",
    board: String = "",
    classTag: String = "",
): Int {
    val key = bannerKey.lowercase().trim()
    when (key) {
        "arts_boards", "arts", "humanities", "history", "bihar_arts" ->
            return R.drawable.img_batch_arts_boards_1798463859088
        "science_physics", "science", "physics", "chemistry", "cbse_science" ->
            return R.drawable.img_batch_science_physics_1798463824370
        "maths_jee", "maths", "math", "jee", "commerce", "engineering" ->
            return R.drawable.img_batch_maths_jee_1798463930161
        "biology_neet", "biology", "neet", "medical", "bio" ->
            return R.drawable.img_batch_biology_neet_1798463824922
        "ssc_govt", "ssc", "govt", "bpsc", "railway", "police" ->
            return R.drawable.img_batch_ssc_govt_1798463826213
    }
    val combined = "$board $classTag".lowercase()
    return when {
        combined.contains("neet") || combined.contains("bio") -> R.drawable.img_batch_biology_neet_1798463824922
        combined.contains("jee") || combined.contains("math") || combined.contains("commerce") -> R.drawable.img_batch_maths_jee_1798463930161
        combined.contains("ssc") || combined.contains("bpsc") || combined.contains("govt") || combined.contains("gd") -> R.drawable.img_batch_ssc_govt_1798463826213
        combined.contains("science") || combined.contains("physics") || combined.contains("cbse") -> R.drawable.img_batch_science_physics_1798463824370
        else -> R.drawable.img_batch_arts_boards_1798463859088
    }
}

/**
 * Spring press-scale micro-interaction for cards, buttons, and interactive tiles.
 */
fun Modifier.pressScaleModifier(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.97f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "press_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Authentic WhatsApp green circular emblem with white speech bubble tail and handset.
 */
@Composable
fun WhatsAppBrandIcon(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.48f

        // Green circular badge
        drawCircle(
            color = WhatsAppBrand,
            radius = r,
            center = Offset(cx, cy),
        )

        // Outer white chat bubble ring
        val bubbleR = r * 0.56f
        val bubbleStroke = r * 0.14f
        drawCircle(
            color = LightCanvas,
            radius = bubbleR,
            center = Offset(cx + r * 0.02f, cy - r * 0.03f),
            style = Stroke(width = bubbleStroke),
        )

        // White tail pointing bottom-left
        val tail = Path().apply {
            moveTo(cx - bubbleR * 0.65f, cy + bubbleR * 0.48f)
            lineTo(cx - r * 0.55f, cy + r * 0.58f)
            lineTo(cx - bubbleR * 0.18f, cy + bubbleR * 0.85f)
            close()
        }
        drawPath(tail, color = LightCanvas)

        // Simplified white handset curve inside the bubble
        val phonePath = Path().apply {
            moveTo(cx - bubbleR * 0.34f, cy - bubbleR * 0.30f)
            cubicTo(
                cx - bubbleR * 0.44f, cy + bubbleR * 0.08f,
                cx - bubbleR * 0.08f, cy + bubbleR * 0.40f,
                cx + bubbleR * 0.34f, cy + bubbleR * 0.28f,
            )
        }
        drawPath(
            path = phonePath,
            color = LightCanvas,
            style = Stroke(
                width = bubbleStroke * 1.15f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
        // Earpiece & mouthpiece caps
        drawCircle(
            color = LightCanvas,
            radius = bubbleStroke * 0.72f,
            center = Offset(cx - bubbleR * 0.26f, cy - bubbleR * 0.28f),
        )
        drawCircle(
            color = LightCanvas,
            radius = bubbleStroke * 0.72f,
            center = Offset(cx + bubbleR * 0.28f, cy + bubbleR * 0.20f),
        )
    }
}

/**
 * Multi-color brand badges for popular Indian UPI apps (fallback when system app icon
 * isn't available in emulator or when displaying the QR payment support strip).
 */
@Composable
fun UpiAppBrandBadge(
    keyOrPackage: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    val norm = keyOrPackage.lowercase()
    when {
        norm.contains("phonepe") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.28f))
                    .background(UpiPhonePeColor),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "पे",
                    color = LightCanvas,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size.value * 0.48f).sp,
                )
            }
        }
        norm.contains("gpay") || norm.contains("nbu.paisa") || norm.contains("google") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.28f))
                    .background(LightCanvas)
                    .border(1.dp, ApexTheme.colors.border, RoundedCornerShape(size * 0.28f)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(size * 0.62f)) {
                    val s = this.size.minDimension
                    val stroke = s * 0.22f
                    val inset = stroke / 2f
                    val arcSize = Size(s - stroke, s - stroke)
                    val tl = Offset(inset, inset)
                    drawArc(UpiGPayRed, -155f, 105f, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
                    drawArc(UpiGPayYellow, 145f, 65f, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
                    drawArc(UpiGPayGreen, 45f, 105f, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
                    drawArc(UpiGPayBlue, -40f, 92f, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
                    drawLine(
                        color = UpiGPayBlue,
                        start = Offset(s * 0.52f, s * 0.5f),
                        end = Offset(s * 0.94f, s * 0.5f),
                        strokeWidth = stroke * 0.95f,
                        cap = StrokeCap.Butt,
                    )
                }
            }
        }
        norm.contains("paytm") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.28f))
                    .background(LightCanvas)
                    .border(1.dp, ApexTheme.colors.border, RoundedCornerShape(size * 0.28f)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        color = UpiPaytmNavy,
                        topLeft = Offset(0f, 0f),
                        size = Size(this.size.width * 0.5f, this.size.height * 0.16f),
                    )
                    drawRect(
                        color = UpiPaytmCyan,
                        topLeft = Offset(this.size.width * 0.5f, 0f),
                        size = Size(this.size.width * 0.5f, this.size.height * 0.16f),
                    )
                }
                Text(
                    text = "Pay",
                    color = UpiPaytmNavy,
                    fontWeight = FontWeight.Black,
                    fontSize = (size.value * 0.28f).sp,
                )
            }
        }
        norm.contains("bhim") || norm.contains("npci") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.28f))
                    .background(LightCanvas)
                    .border(1.dp, ApexTheme.colors.border, RoundedCornerShape(size * 0.28f)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(size * 0.62f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val p1 = Path().apply {
                        moveTo(w * 0.14f, h * 0.15f)
                        lineTo(w * 0.58f, h * 0.50f)
                        lineTo(w * 0.14f, h * 0.85f)
                        close()
                    }
                    val p2 = Path().apply {
                        moveTo(w * 0.44f, h * 0.15f)
                        lineTo(w * 0.88f, h * 0.50f)
                        lineTo(w * 0.44f, h * 0.85f)
                        close()
                    }
                    drawPath(p1, UpiBhimOrange)
                    drawPath(p2, UpiBhimGreen)
                }
            }
        }
        norm.contains("amazon") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.28f))
                    .background(UpiAmazonDark),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(size * 0.68f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val smile = Path().apply {
                        moveTo(w * 0.14f, h * 0.68f)
                        quadraticTo(w * 0.5f, h * 0.94f, w * 0.86f, h * 0.68f)
                    }
                    drawPath(smile, UpiAmazonGold, style = Stroke(w * 0.11f, cap = StrokeCap.Round))
                    drawCircle(UpiAmazonGold, radius = w * 0.08f, center = Offset(w * 0.86f, h * 0.68f))
                }
                Text(
                    text = "pay",
                    color = LightCanvas,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.28f).sp,
                    modifier = Modifier.padding(bottom = size * 0.12f),
                )
            }
        }
        norm.contains("cred") || norm.contains("dreamplug") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.28f))
                    .background(UpiCredBlack),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(size * 0.56f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val shield = Path().apply {
                        moveTo(w * 0.5f, h * 0.06f)
                        lineTo(w * 0.90f, h * 0.24f)
                        lineTo(w * 0.84f, h * 0.72f)
                        lineTo(w * 0.5f, h * 0.94f)
                        lineTo(w * 0.16f, h * 0.72f)
                        lineTo(w * 0.10f, h * 0.24f)
                        close()
                    }
                    drawPath(shield, LightCanvas, style = Stroke(w * 0.11f, join = StrokeJoin.Round))
                    val inner = Path().apply {
                        moveTo(w * 0.5f, h * 0.28f)
                        lineTo(w * 0.70f, h * 0.50f)
                        lineTo(w * 0.5f, h * 0.72f)
                        lineTo(w * 0.30f, h * 0.50f)
                        close()
                    }
                    drawPath(inner, LightCanvas, style = Stroke(w * 0.09f))
                }
            }
        }
        norm.contains("navi") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.28f))
                    .background(
                        Brush.linearGradient(listOf(UpiPhonePeColor, UpiNaviEmerald))
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "n",
                    color = LightCanvas,
                    fontWeight = FontWeight.Black,
                    fontSize = (size.value * 0.52f).sp,
                )
            }
        }
        else -> {
            // Crisp UPI QR / Generic UPI badge
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.28f))
                    .background(ApexTheme.colors.primarySoft)
                    .border(1.dp, ApexTheme.colors.border, RoundedCornerShape(size * 0.28f)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(size * 0.56f)) {
                    val s = this.size.minDimension
                    val box = s * 0.38f
                    drawRoundRect(LightInk, Offset(0f, 0f), Size(box, box), CornerRadius(3f, 3f), style = Stroke(s * 0.08f))
                    drawRoundRect(BrandIndigo, Offset(s - box, 0f), Size(box, box), CornerRadius(3f, 3f), style = Stroke(s * 0.08f))
                    drawRoundRect(BrandViolet, Offset(0f, s - box), Size(box, box), CornerRadius(3f, 3f), style = Stroke(s * 0.08f))
                    drawRect(LightInk, Offset(box * 0.28f, box * 0.28f), Size(box * 0.44f, box * 0.44f))
                    drawRect(EmeraldAccent, Offset(s - box * 0.85f, s - box * 0.85f), Size(box * 0.48f, box * 0.48f))
                    drawRect(LightInk, Offset(s * 0.54f, s * 0.54f), Size(box * 0.32f, box * 0.32f))
                }
            }
        }
    }
}

/**
 * Multi-color vector illustrations for "Explore DevSam Academy" quick tiles.
 */
@Composable
fun ExploreTileIllustration(
    key: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    when (key.lowercase()) {
        "notes" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(14.dp))
                    .background(PastelTealBg),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(size * 0.66f)) {
                    val w = this.size.width
                    val h = this.size.height
                    // Back notebook
                    drawRoundRect(PastelTealFg, Offset(w * 0.22f, h * 0.08f), Size(w * 0.64f, h * 0.78f), CornerRadius(w * 0.10f))
                    // Front white page
                    drawRoundRect(LightCanvas, Offset(w * 0.12f, h * 0.18f), Size(w * 0.64f, h * 0.74f), CornerRadius(w * 0.10f))
                    drawRoundRect(PastelTealFg, Offset(w * 0.12f, h * 0.18f), Size(w * 0.64f, h * 0.74f), CornerRadius(w * 0.10f), style = Stroke(w * 0.07f))
                    // Text lines
                    drawLine(PastelTealFg, Offset(w * 0.26f, h * 0.38f), Offset(w * 0.62f, h * 0.38f), w * 0.07f, StrokeCap.Round)
                    drawLine(EmeraldAccent, Offset(w * 0.26f, h * 0.54f), Offset(w * 0.56f, h * 0.54f), w * 0.07f, StrokeCap.Round)
                    drawLine(PastelTealFg, Offset(w * 0.26f, h * 0.70f), Offset(w * 0.48f, h * 0.70f), w * 0.07f, StrokeCap.Round)
                }
            }
        }
        "tests" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(14.dp))
                    .background(PastelAmberBg),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(size * 0.66f)) {
                    val w = this.size.width
                    val h = this.size.height
                    // Clipboard board
                    drawRoundRect(LightCanvas, Offset(w * 0.14f, h * 0.18f), Size(w * 0.72f, h * 0.74f), CornerRadius(w * 0.12f))
                    drawRoundRect(PastelAmberFg, Offset(w * 0.14f, h * 0.18f), Size(w * 0.72f, h * 0.74f), CornerRadius(w * 0.12f), style = Stroke(w * 0.07f))
                    // Clip top
                    drawRoundRect(PastelAmberFg, Offset(w * 0.32f, h * 0.08f), Size(w * 0.36f, h * 0.16f), CornerRadius(w * 0.06f))
                    // Checkmarks
                    drawLine(EmeraldAccent, Offset(w * 0.28f, h * 0.46f), Offset(w * 0.36f, h * 0.54f), w * 0.08f, StrokeCap.Round)
                    drawLine(EmeraldAccent, Offset(w * 0.36f, h * 0.54f), Offset(w * 0.50f, h * 0.38f), w * 0.08f, StrokeCap.Round)
                    drawLine(PastelAmberFg, Offset(w * 0.58f, h * 0.46f), Offset(w * 0.72f, h * 0.46f), w * 0.07f, StrokeCap.Round)
                    drawLine(PastelAmberFg, Offset(w * 0.28f, h * 0.70f), Offset(w * 0.72f, h * 0.70f), w * 0.07f, StrokeCap.Round)
                }
            }
        }
        "free_classes" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(14.dp))
                    .background(PastelRoseBg),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(size * 0.66f)) {
                    val w = this.size.width
                    val h = this.size.height
                    // Screen
                    drawRoundRect(LightCanvas, Offset(w * 0.08f, h * 0.18f), Size(w * 0.84f, h * 0.58f), CornerRadius(w * 0.12f))
                    drawRoundRect(PastelRoseFg, Offset(w * 0.08f, h * 0.18f), Size(w * 0.84f, h * 0.58f), CornerRadius(w * 0.12f), style = Stroke(w * 0.07f))
                    // Play triangle
                    val play = Path().apply {
                        moveTo(w * 0.42f, h * 0.34f)
                        lineTo(w * 0.66f, h * 0.47f)
                        lineTo(w * 0.42f, h * 0.60f)
                        close()
                    }
                    drawPath(play, PastelRoseFg)
                    // Stand
                    drawLine(PastelRoseFg, Offset(w * 0.32f, h * 0.86f), Offset(w * 0.68f, h * 0.86f), w * 0.08f, StrokeCap.Round)
                    // Live dot
                    drawCircle(EmeraldAccent, w * 0.09f, Offset(w * 0.84f, h * 0.22f))
                }
            }
        }
        else -> {
            // updates / notices / megaphone
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(14.dp))
                    .background(PastelLavenderBg),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(size * 0.66f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val cone = Path().apply {
                        moveTo(w * 0.18f, h * 0.44f)
                        lineTo(w * 0.72f, h * 0.18f)
                        lineTo(w * 0.72f, h * 0.74f)
                        lineTo(w * 0.18f, h * 0.54f)
                        close()
                    }
                    drawPath(cone, LightCanvas)
                    drawPath(cone, PastelLavenderFg, style = Stroke(w * 0.07f, join = StrokeJoin.Round))
                    drawRoundRect(PastelLavenderFg, Offset(w * 0.22f, h * 0.56f), Size(w * 0.14f, h * 0.28f), CornerRadius(w * 0.06f))
                    // Sound waves
                    drawArc(EmeraldAccent, -35f, 70f, false, Offset(w * 0.66f, h * 0.30f), Size(w * 0.26f, h * 0.32f), style = Stroke(w * 0.07f, cap = StrokeCap.Round))
                }
            }
        }
    }
}

/**
 * Custom multi-color subject folder illustrations for Batch Detail "All classes"
 * and "Checkout Your Schedule" cards, replacing plain generic Material icons.
 */
@Composable
fun SubjectFolderIllustration(
    iconKey: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    val norm = iconKey.lowercase()
    val (bg, fg, accent) = when {
        norm.contains("notice") || norm.contains("mega") -> Triple(PastelSkyBg, PastelSkyFg, BrandIndigo)
        norm.contains("hist") || norm.contains("scroll") -> Triple(PastelAmberBg, PastelAmberFg, BrandIndigo)
        norm.contains("geo") || norm.contains("globe") -> Triple(PastelMintBg, PastelMintFg, PastelSkyFg)
        norm.contains("polit") || norm.contains("civic") -> Triple(PastelLavenderBg, PastelLavenderFg, BrandIndigo)
        norm.contains("econ") || norm.contains("comm") -> Triple(PastelTealBg, PastelTealFg, EmeraldAccent)
        norm.contains("hindi") || norm.contains("urdu") || norm.contains("sanskrit") -> Triple(PastelCreamBg, PastelCreamFg, PastelAmberFg)
        norm.contains("eng") || norm.contains("book") -> Triple(PastelSkyBg, BrandIndigo, PastelSkyFg)
        norm.contains("phys") -> Triple(PastelLavenderBg, BrandIndigo, BrandViolet)
        norm.contains("chem") -> Triple(PastelMintBg, PastelTealFg, EmeraldAccent)
        norm.contains("math") -> Triple(PastelCreamBg, PastelRoseFg, PastelAmberFg)
        norm.contains("bio") -> Triple(PastelMintBg, EmeraldAccent, PastelTealFg)
        norm.contains("reason") || norm.contains("gk") -> Triple(PastelRoseBg, PastelRoseFg, BrandIndigo)
        else -> Triple(PastelSkyBg, BrandIndigo, BrandViolet)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size * 0.62f)) {
            val w = this.size.width
            val h = this.size.height
            val stroke = w * 0.08f
            when {
                norm.contains("notice") || norm.contains("mega") -> {
                    val cone = Path().apply {
                        moveTo(w * 0.12f, h * 0.42f)
                        lineTo(w * 0.68f, h * 0.16f)
                        lineTo(w * 0.68f, h * 0.72f)
                        lineTo(w * 0.12f, h * 0.56f)
                        close()
                    }
                    drawPath(cone, LightCanvas)
                    drawPath(cone, fg, style = Stroke(stroke, join = StrokeJoin.Round))
                    drawRoundRect(accent, Offset(w * 0.22f, h * 0.58f), Size(w * 0.13f, h * 0.26f), CornerRadius(w * 0.06f))
                    drawArc(accent, -35f, 70f, false, Offset(w * 0.62f, h * 0.28f), Size(w * 0.30f, h * 0.34f), style = Stroke(stroke * 0.9f, cap = StrokeCap.Round))
                }
                norm.contains("hist") || norm.contains("scroll") -> {
                    drawRoundRect(LightCanvas, Offset(w * 0.18f, h * 0.14f), Size(w * 0.62f, h * 0.72f), CornerRadius(w * 0.08f))
                    drawRoundRect(fg, Offset(w * 0.18f, h * 0.14f), Size(w * 0.62f, h * 0.72f), CornerRadius(w * 0.08f), style = Stroke(stroke))
                    drawLine(fg, Offset(w * 0.30f, h * 0.34f), Offset(w * 0.66f, h * 0.34f), stroke * 0.85f, StrokeCap.Round)
                    drawLine(fg, Offset(w * 0.30f, h * 0.50f), Offset(w * 0.58f, h * 0.50f), stroke * 0.85f, StrokeCap.Round)
                    drawCircle(accent, w * 0.16f, Offset(w * 0.74f, h * 0.72f))
                    drawLine(LightCanvas, Offset(w * 0.74f, h * 0.64f), Offset(w * 0.74f, h * 0.73f), stroke * 0.65f, StrokeCap.Round)
                    drawLine(LightCanvas, Offset(w * 0.74f, h * 0.73f), Offset(w * 0.81f, h * 0.76f), stroke * 0.65f, StrokeCap.Round)
                }
                norm.contains("geo") || norm.contains("globe") -> {
                    drawCircle(LightCanvas, w * 0.36f, Offset(w * 0.48f, h * 0.46f))
                    drawCircle(fg, w * 0.36f, Offset(w * 0.48f, h * 0.46f), style = Stroke(stroke))
                    drawOval(accent, Offset(w * 0.30f, h * 0.10f), Size(w * 0.36f, h * 0.72f), style = Stroke(stroke * 0.75f))
                    drawLine(fg, Offset(w * 0.14f, h * 0.46f), Offset(w * 0.82f, h * 0.46f), stroke * 0.75f)
                    drawLine(fg, Offset(w * 0.28f, h * 0.88f), Offset(w * 0.68f, h * 0.88f), stroke, StrokeCap.Round)
                }
                norm.contains("econ") || norm.contains("comm") -> {
                    drawLine(fg, Offset(w * 0.12f, h * 0.82f), Offset(w * 0.88f, h * 0.82f), stroke, StrokeCap.Round)
                    drawRoundRect(accent, Offset(w * 0.18f, h * 0.54f), Size(w * 0.14f, h * 0.28f), CornerRadius(3f, 3f))
                    drawRoundRect(fg, Offset(w * 0.43f, h * 0.38f), Size(w * 0.14f, h * 0.44f), CornerRadius(3f, 3f))
                    drawRoundRect(EmeraldAccent, Offset(w * 0.68f, h * 0.20f), Size(w * 0.14f, h * 0.62f), CornerRadius(3f, 3f))
                }
                norm.contains("phys") || norm.contains("atom") -> {
                    drawOval(fg, Offset(w * 0.10f, h * 0.34f), Size(w * 0.80f, h * 0.32f), style = Stroke(stroke * 0.85f))
                    drawOval(accent, Offset(w * 0.34f, h * 0.10f), Size(w * 0.32f, h * 0.80f), style = Stroke(stroke * 0.85f))
                    drawCircle(EmeraldAccent, w * 0.10f, Offset(w * 0.50f, h * 0.50f))
                }
                norm.contains("chem") || norm.contains("flask") -> {
                    val flask = Path().apply {
                        moveTo(w * 0.36f, h * 0.12f)
                        lineTo(w * 0.64f, h * 0.12f)
                        lineTo(w * 0.60f, h * 0.42f)
                        lineTo(w * 0.84f, h * 0.82f)
                        lineTo(w * 0.16f, h * 0.82f)
                        lineTo(w * 0.40f, h * 0.42f)
                        close()
                    }
                    drawPath(flask, LightCanvas)
                    drawPath(flask, fg, style = Stroke(stroke, join = StrokeJoin.Round))
                    drawLine(accent, Offset(w * 0.28f, h * 0.66f), Offset(w * 0.72f, h * 0.66f), stroke * 1.4f, StrokeCap.Round)
                    drawCircle(accent, w * 0.06f, Offset(w * 0.46f, h * 0.44f))
                    drawCircle(EmeraldAccent, w * 0.05f, Offset(w * 0.58f, h * 0.30f))
                }
                norm.contains("math") -> {
                    drawRoundRect(LightCanvas, Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.72f), CornerRadius(w * 0.12f))
                    drawRoundRect(fg, Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.72f), CornerRadius(w * 0.12f), style = Stroke(stroke))
                    drawLine(fg, Offset(w * 0.28f, h * 0.34f), Offset(w * 0.44f, h * 0.34f), stroke * 0.85f, StrokeCap.Round)
                    drawLine(fg, Offset(w * 0.36f, h * 0.26f), Offset(w * 0.36f, h * 0.42f), stroke * 0.85f, StrokeCap.Round)
                    drawLine(accent, Offset(w * 0.56f, h * 0.34f), Offset(w * 0.72f, h * 0.34f), stroke * 0.85f, StrokeCap.Round)
                    drawLine(EmeraldAccent, Offset(w * 0.28f, h * 0.66f), Offset(w * 0.72f, h * 0.66f), stroke * 0.85f, StrokeCap.Round)
                }
                norm.contains("bio") -> {
                    val leaf = Path().apply {
                        moveTo(w * 0.20f, h * 0.80f)
                        quadraticTo(w * 0.12f, h * 0.18f, w * 0.84f, h * 0.16f)
                        quadraticTo(w * 0.82f, h * 0.86f, w * 0.20f, h * 0.80f)
                        close()
                    }
                    drawPath(leaf, LightCanvas)
                    drawPath(leaf, fg, style = Stroke(stroke, join = StrokeJoin.Round))
                    drawLine(accent, Offset(w * 0.22f, h * 0.78f), Offset(w * 0.74f, h * 0.26f), stroke * 0.8f, StrokeCap.Round)
                }
                else -> {
                    // Crisp illustrated book / notes icon for English, Hindi, Polity, etc.
                    drawRoundRect(LightCanvas, Offset(w * 0.18f, h * 0.12f), Size(w * 0.64f, h * 0.76f), CornerRadius(w * 0.08f))
                    drawRoundRect(fg, Offset(w * 0.18f, h * 0.12f), Size(w * 0.64f, h * 0.76f), CornerRadius(w * 0.08f), style = Stroke(stroke))
                    drawLine(accent, Offset(w * 0.30f, h * 0.12f), Offset(w * 0.30f, h * 0.88f), stroke * 0.85f)
                    drawLine(fg, Offset(w * 0.42f, h * 0.34f), Offset(w * 0.70f, h * 0.34f), stroke * 0.8f, StrokeCap.Round)
                    drawLine(accent, Offset(w * 0.42f, h * 0.52f), Offset(w * 0.66f, h * 0.52f), stroke * 0.8f, StrokeCap.Round)
                    drawLine(fg, Offset(w * 0.42f, h * 0.70f), Offset(w * 0.58f, h * 0.70f), stroke * 0.8f, StrokeCap.Round)
                }
            }
        }
    }
}
