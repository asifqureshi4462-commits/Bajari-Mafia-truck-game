package com.example.ui.components

import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import android.view.MotionEvent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.HornSkin
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.BajariGold
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.HighwayGo
import com.example.ui.theme.MafiaCrimson
import com.example.ui.theme.PoliceBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Multi-touch safe generic hold button (left/right arrows, handbrake, horn).
 * Guarantees >= 48.dp touch target.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun HoldControlButton(
    label: String,
    accent: Color,
    width: Dp,
    height: Dp,
    opacity: Float,
    testTag: String,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, label = "holdScale")
    val shape = RoundedCornerShape(12.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width = width.coerceAtLeast(48.dp), height = height.coerceAtLeast(48.dp))
            .scale(scale)
            .alpha(opacity.coerceIn(0.3f, 1f))
            .shadow(if (pressed) 2.dp else 6.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (pressed) listOf(accent.copy(alpha = 0.85f), accent.copy(alpha = 0.55f))
                    else listOf(Color(0xFF33363B).copy(alpha = 0.92f), Color(0xFF191B1F).copy(alpha = 0.94f))
                )
            )
            .border(1.8.dp, if (pressed) Color.White else accent.copy(alpha = 0.9f), shape)
            .testTag(testTag)
            .pointerInteropFilter { ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                        if (!pressed) { pressed = true; onPressedChange(true) }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                        if (pressed) { pressed = false; onPressedChange(false) }
                        true
                    }
                    else -> true
                }
            }
    ) {
        Text(
            text = label,
            fontFamily = DisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = if (pressed) Color.Black else Color.White,
            letterSpacing = 0.6.sp
        )
    }
}

/**
 * Realistic pneumatic truck air horn button with brushed-steel riveted collar,
 * crimson-brass domed plunger, custom twin-trumpet highway horn graphic,
 * live pulsing sound waves, and high-frequency buzz jitter synced to audio & vibration.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PneumaticAirHornButton(
    label: String,
    isActiveExternal: Boolean,
    width: Dp,
    height: Dp,
    opacity: Float,
    testTag: String,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    skin: HornSkin = HornSkin.BRASS_CLASSIC
) {
    var pressed by remember { mutableStateOf(false) }
    val engaged = pressed || isActiveExternal
    val scale by animateFloatAsState(
        targetValue = if (engaged) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessHigh),
        label = "airHornScale"
    )
    val pressOffset by animateDpAsState(
        targetValue = if (engaged) 2.5.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessHigh),
        label = "airHornOff"
    )

    // Continuous pulsing waves & subtle tactile shake while pneumatic horn is blowing
    val waveProgress: Float
    val buzzOffsetDp: Float
    if (engaged) {
        val inf = rememberInfiniteTransition(label = "pneumaticHornAnim")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 460, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hornWavePhase"
        )
        val b by inf.animateFloat(
            initialValue = -1.1f,
            targetValue = 1.1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 36, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hornBuzzX"
        )
        waveProgress = p
        buzzOffsetDp = b
    } else {
        waveProgress = 0f
        buzzOffsetDp = 0f
    }

    val outerShape = RoundedCornerShape(14.dp)
    val innerShape = RoundedCornerShape(10.dp)
    val rimColors = when (skin) {
        HornSkin.BRASS_CLASSIC -> if (engaged) listOf(Color(0xFFFFD86F), Color(0xFFB5720A), Color(0xFFFFE699))
            else listOf(Color(0xFFBFC7D0), Color(0xFF4F5660), Color(0xFF8C96A3))
        HornSkin.CHROME_HEAVY -> if (engaged) listOf(Color(0xFFFFFFFF), Color(0xFF90CAF9), Color(0xFFE3F2FD))
            else listOf(Color(0xFFECEFF1), Color(0xFF607D8B), Color(0xFFB0BEC5))
        HornSkin.MAFIA_GOLD -> if (engaged) listOf(Color(0xFFFFF59D), Color(0xFFD4A017), Color(0xFFFFEB3B))
            else listOf(Color(0xFFFFE082), Color(0xFF996515), Color(0xFFD4AF37))
    }
    val borderColor = when (skin) {
        HornSkin.BRASS_CLASSIC -> if (engaged) BajariGold else Color(0xFFD5DCE3).copy(alpha = 0.7f)
        HornSkin.CHROME_HEAVY -> if (engaged) Color(0xFF90CAF9) else Color(0xFFE0E6ED)
        HornSkin.MAFIA_GOLD -> if (engaged) Color(0xFFFFF176) else BajariGold
    }
    val rimBrush = Brush.linearGradient(rimColors)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width = width.coerceAtLeast(80.dp), height = height.coerceAtLeast(48.dp))
            .offset(x = buzzOffsetDp.dp, y = pressOffset)
            .scale(scale)
            .alpha(opacity.coerceIn(0.4f, 1f))
            .shadow(if (engaged) 3.dp else 9.dp, outerShape)
            .clip(outerShape)
            .background(rimBrush)
            .border(
                width = if (engaged) 2.2.dp else 1.5.dp,
                color = borderColor,
                shape = outerShape
            )
            .semantics { contentDescription = "Pneumatic air horn button" }
            .testTag(testTag)
            .pointerInteropFilter { ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                        if (!pressed) {
                            pressed = true
                            onPressedChange(true)
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (pressed) {
                            pressed = false
                            onPressedChange(false)
                        }
                        true
                    }
                    MotionEvent.ACTION_POINTER_UP -> {
                        if (ev.pointerCount <= 1 && pressed) {
                            pressed = false
                            onPressedChange(false)
                        }
                        true
                    }
                    else -> true
                }
            }
            .padding(3.dp)
    ) {
        // Recessed pneumatic valve housing & crimson/amber push pad
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerShape)
                .background(
                    Brush.verticalGradient(
                        if (engaged) listOf(Color(0xFFD84315), Color(0xFF8E1F0F))
                        else listOf(Color(0xFF3A1A16), Color(0xFF1A1212))
                    )
                )
        ) {
            // Corner brass rivets + twin-trumpet air horn + acoustic waves (density-independent!)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val u = size.minDimension // scales cleanly across mdpi..xxxhdpi

                // Brushed corner rivets
                val rivetColor = if (engaged) BajariGold else Color(0xFF9EA7B2)
                val rivetOff = u * 0.12f
                val rivetR = u * 0.044f
                for (rx in floatArrayOf(rivetOff, w - rivetOff)) {
                    for (ry in floatArrayOf(rivetOff, h - rivetOff)) {
                        drawCircle(Color.Black.copy(alpha = 0.55f), radius = rivetR * 1.2f, center = Offset(rx, ry + u * 0.015f))
                        drawCircle(rivetColor, radius = rivetR, center = Offset(rx, ry))
                    }
                }

                // Glowing pressure ring behind trumpets when blowing
                val cx = w * 0.43f
                val cy = h * 0.37f
                if (engaged) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(BajariGold.copy(alpha = 0.55f), Color.Transparent),
                            center = Offset(cx + u * 0.14f, cy),
                            radius = u * 0.85f
                        ),
                        radius = u * 0.85f,
                        center = Offset(cx + u * 0.14f, cy)
                    )
                }

                val brassColors = when (skin) {
                    HornSkin.BRASS_CLASSIC -> if (engaged) listOf(Color(0xFFFFF3B0), Color(0xFFF5B041), Color(0xFFCA6F1E))
                        else listOf(Color(0xFFE5C467), Color(0xFFB58322), Color(0xFF7D5510))
                    HornSkin.CHROME_HEAVY -> if (engaged) listOf(Color(0xFFFFFFFF), Color(0xFFCFD8DC), Color(0xFF90A4AE))
                        else listOf(Color(0xFFECEFF1), Color(0xFF90A4AE), Color(0xFF455A64))
                    HornSkin.MAFIA_GOLD -> if (engaged) listOf(Color(0xFFFFFFCC), Color(0xFFFFD700), Color(0xFFB8860B))
                        else listOf(Color(0xFFFFE082), Color(0xFFD4AF37), Color(0xFF8B6914))
                }
                val brassBrush = Brush.verticalGradient(brassColors)
                val outlineW = (u * 0.025f).coerceAtLeast(1f)

                // Air manifold valve block on left
                drawRoundRect(
                    color = Color(0xFF23272D),
                    topLeft = Offset(cx - u * 0.46f, cy - u * 0.16f),
                    size = Size(u * 0.20f, u * 0.32f),
                    cornerRadius = CornerRadius(u * 0.05f, u * 0.05f)
                )
                drawRoundRect(
                    color = Color(0xFF9EA7B2),
                    topLeft = Offset(cx - u * 0.46f, cy - u * 0.16f),
                    size = Size(u * 0.20f, u * 0.32f),
                    cornerRadius = CornerRadius(u * 0.05f, u * 0.05f),
                    style = Stroke(width = outlineW)
                )

                // Upper long flared trumpet
                val horn1 = Path().apply {
                    moveTo(cx - u * 0.26f, cy - u * 0.11f)
                    lineTo(cx + u * 0.24f, cy - u * 0.14f)
                    lineTo(cx + u * 0.50f, cy - u * 0.26f)
                    lineTo(cx + u * 0.50f, cy + u * 0.02f)
                    lineTo(cx + u * 0.24f, cy - u * 0.05f)
                    lineTo(cx - u * 0.26f, cy - u * 0.03f)
                    close()
                }
                drawPath(horn1, brush = brassBrush)
                drawPath(horn1, color = Color(0xFF1A120A).copy(alpha = 0.72f), style = Stroke(width = outlineW))

                // Lower shorter flared trumpet (dual-tone chord visual)
                val horn2 = Path().apply {
                    moveTo(cx - u * 0.26f, cy + u * 0.04f)
                    lineTo(cx + u * 0.12f, cy + u * 0.08f)
                    lineTo(cx + u * 0.36f, cy + u * 0.02f)
                    lineTo(cx + u * 0.36f, cy + u * 0.27f)
                    lineTo(cx + u * 0.12f, cy + u * 0.16f)
                    lineTo(cx - u * 0.26f, cy + u * 0.12f)
                    close()
                }
                drawPath(horn2, brush = brassBrush)
                drawPath(horn2, color = Color(0xFF1A120A).copy(alpha = 0.72f), style = Stroke(width = outlineW))

                // Dark/glowing acoustic throat openings
                val throatColor = if (engaged) Color(0xFFFFE599) else Color(0xFF2B1B0E)
                drawOval(
                    color = throatColor,
                    topLeft = Offset(cx + u * 0.45f, cy - u * 0.245f),
                    size = Size(u * 0.095f, u * 0.25f)
                )
                drawOval(
                    color = throatColor,
                    topLeft = Offset(cx + u * 0.315f, cy + u * 0.035f),
                    size = Size(u * 0.088f, u * 0.22f)
                )

                // Pulsing golden acoustic sound-wave arcs while active
                if (engaged) {
                    val mouth = Offset(cx + u * 0.48f, cy)
                    for (k in 0..2) {
                        val p = (waveProgress + k / 3f) % 1f
                        val r = u * (0.20f + p * 0.65f)
                        val a = (1f - p).coerceIn(0f, 1f) * 0.92f
                        drawArc(
                            color = BajariGold.copy(alpha = a),
                            startAngle = -52f,
                            sweepAngle = 104f,
                            useCenter = false,
                            topLeft = Offset(mouth.x - r * 0.62f, mouth.y - r * 0.62f),
                            size = Size(r * 1.24f, r * 1.24f),
                            style = Stroke(width = u * 0.055f, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            Text(
                text = label,
                fontFamily = DisplayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.9.sp,
                color = if (engaged) Color(0xFFFFF8DC) else BajariGold.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
            )
        }
    }
}

/**
 * Large, realistic 3D metallic-bezel & ribbed rubber truck driving pedal/button
 * for BRAKE and RACE (accelerator), reflecting live physics pressure level.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TruckPedalButton(
    label: String,
    subLabel: String,
    accent: Color,
    pressureLevel: Float,
    width: Dp,
    height: Dp,
    opacity: Float,
    testTag: String,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val pressOffset by animateDpAsState(if (pressed) 3.dp else 0.dp, spring(), label = "pedalOff")
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .size(width = width.coerceAtLeast(66.dp), height = height.coerceAtLeast(88.dp))
            .alpha(opacity.coerceIn(0.35f, 1f))
            .offset(y = pressOffset)
            .shadow(if (pressed) 2.dp else 10.dp, shape)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF7D858E), Color(0xFF2B2E34), Color(0xFF565D66))
                )
            )
            .border(
                width = if (pressed) 2.4.dp else 1.8.dp,
                color = if (pressed) accent else Color(0xFF9EA7B0),
                shape = shape
            )
            .testTag(testTag)
            .pointerInteropFilter { ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                        if (!pressed) { pressed = true; onPressedChange(true) }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                        if (pressed) { pressed = false; onPressedChange(false) }
                        true
                    }
                    else -> true
                }
            }
            .padding(4.dp)
    ) {
        // Inner dark ribbed rubber pad + pressure glow meter
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(
                        if (pressed) listOf(Color(0xFF1A1C20), Color(0xFF0E0F12))
                        else listOf(Color(0xFF2A2D32), Color(0xFF131518))
                    )
                )
        ) {
            // Live pressure fill rising from bottom
            val clamped = pressureLevel.coerceIn(0f, 1f)
            if (clamped > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(clamped)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(accent.copy(alpha = 0.25f), accent.copy(alpha = 0.58f))
                            )
                        )
                )
            }

            // Ribbed rubber traction grooves
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 14.dp)) {
                val lines = 5
                val step = size.height / (lines + 1)
                for (i in 1..lines) {
                    val y = step * i
                    drawRoundRect(
                        color = Color(0xFF090A0C),
                        topLeft = Offset(0f, y - 3f),
                        size = Size(size.width, 6f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.14f),
                        start = Offset(2f, y + 3.5f),
                        end = Offset(size.width - 2f, y + 3.5f),
                        strokeWidth = 1.2f
                    )
                }
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = label,
                    fontFamily = DisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (pressed) Color.White else accent,
                    letterSpacing = 1.sp
                )
                Text(
                    text = subLabel,
                    fontSize = 8.sp,
                    color = TextPrimary.copy(alpha = 0.72f),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Realistic 3D-shaded round truck steering wheel inspired directly by the attached
 * reference images: black textured rubber rim, perforated side grips, fine stitching,
 * silver 12-o'clock center marker, brushed metallic-silver U-shaped lower spoke bezel,
 * glossy black inner switch pods, wide textured center airbag horn pad, chrome oval emblem,
 * and behind-wheel silver '-' / '+' paddle shifters.
 */
@Composable
fun TataStyleSteeringWheel(
    sizeDp: Dp,
    opacity: Float,
    showPaddles: Boolean,
    onSteerChange: (Float) -> Unit,
    onHornChange: (Boolean) -> Unit,
    onGearShift: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var targetAngleDeg by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val smoothAngle by animateFloatAsState(
        targetValue = targetAngleDeg,
        animationSpec = if (dragging) androidx.compose.animation.core.snap<Float>() else spring<Float>(dampingRatio = 0.85f, stiffness = 260f),
        label = "wheelRot"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp.coerceAtLeast(148.dp))
            .alpha(opacity.coerceIn(0.4f, 1f))
            .testTag("steering_wheel")
    ) {
        // Behind-wheel brushed-silver paddle shifters (- left, + right) from ref #2
        if (showPaddles) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(bottom = 34.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PaddleButton(label = "-", testTag = "paddle_down") { onGearShift(-1) }
                PaddleButton(label = "+", testTag = "paddle_up") { onGearShift(1) }
            }
        }

        // Turn the wheel by dragging around its centre; hold the middle for the horn
        val steer by androidx.compose.runtime.rememberUpdatedState(onSteerChange)
        val horn by androidx.compose.runtime.rememberUpdatedState(onHornChange)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("wheel_horn_hub")
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val onHub = kotlin.math.hypot(down.position.x - cx, down.position.y - cy) < size.width * 0.18f
                        var last = kotlin.math.atan2(down.position.y - cy, down.position.x - cx)
                        if (onHub) horn(true) else dragging = true
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                change.consume()
                                if (onHub) continue
                                val now = kotlin.math.atan2(change.position.y - cy, change.position.x - cx)
                                var delta = Math.toDegrees((now - last).toDouble()).toFloat()
                                if (delta > 180f) delta -= 360f
                                if (delta < -180f) delta += 360f
                                last = now
                                targetAngleDeg = (targetAngleDeg + delta).coerceIn(-135f, 135f)
                                steer(targetAngleDeg / 135f)
                            }
                        } finally {
                            if (onHub) horn(false) else {
                                dragging = false
                                targetAngleDeg = 0f
                                steer(0f)
                            }
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRealisticTruckWheel(smoothAngle)
            }
        }
    }
}

@Composable
private fun PaddleButton(label: String, testTag: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 48.dp, height = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFF9EA7B2), Color(0xFF4C535B), Color(0xFF2B3036)))
            )
            .border(1.dp, Color(0xFFD5DCE3), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(label, fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
    }
}

private fun DrawScope.drawRealisticTruckWheel(angleDeg: Float) {
    val c = Offset(size.width * 0.5f, size.height * 0.5f)
    val outerR = size.minDimension * 0.45f
    val rimW = outerR * 0.175f

    rotate(degrees = angleDeg, pivot = c) {
        // 1. Soft drop shadow rim depth
        drawCircle(
            color = Color.Black.copy(alpha = 0.55f),
            radius = outerR + 3f,
            center = Offset(c.x, c.y + 4f),
            style = Stroke(width = rimW + 4f)
        )

        // 2. Sculpted brushed metallic-silver U-shaped lower spoke bezel (matches ref #1 & #2)
        val uBezel = Path().apply {
            moveTo(c.x - outerR * 0.88f, c.y + outerR * 0.04f)
            quadraticTo(c.x - outerR * 0.46f, c.y + outerR * 0.24f, c.x - outerR * 0.36f, c.y + outerR * 0.82f)
            lineTo(c.x + outerR * 0.36f, c.y + outerR * 0.82f)
            quadraticTo(c.x + outerR * 0.46f, c.y + outerR * 0.24f, c.x + outerR * 0.88f, c.y + outerR * 0.04f)
            lineTo(c.x + outerR * 0.82f, c.y - outerR * 0.14f)
            lineTo(c.x - outerR * 0.82f, c.y - outerR * 0.14f)
            close()
        }
        drawPath(
            path = uBezel,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFC2CAD3), Color(0xFF6B737D), Color(0xFF9EA7B2), Color(0xFF424850)),
                startY = c.y - outerR * 0.2f,
                endY = c.y + outerR * 0.88f
            )
        )
        drawPath(path = uBezel, color = Color(0xFF1A1D21), style = Stroke(width = 2.5f))

        // Inner cutout inside bottom U-spoke
        val uHole = Path().apply {
            moveTo(c.x - outerR * 0.23f, c.y + outerR * 0.34f)
            lineTo(c.x + outerR * 0.23f, c.y + outerR * 0.34f)
            lineTo(c.x + outerR * 0.17f, c.y + outerR * 0.67f)
            lineTo(c.x - outerR * 0.17f, c.y + outerR * 0.67f)
            close()
        }
        drawPath(path = uHole, color = Color(0xFF0A0B0D).copy(alpha = 0.72f))
        drawPath(path = uHole, color = Color(0xFFCED5DC).copy(alpha = 0.45f), style = Stroke(width = 1.6f))

        // Subtle crimson accent pill on lower bezel (inspired by ref #2 bottom rim accent)
        drawRoundRect(
            color = MafiaCrimson,
            topLeft = Offset(c.x - outerR * 0.14f, c.y + outerR * 0.71f),
            size = Size(outerR * 0.28f, outerR * 0.065f),
            cornerRadius = CornerRadius(6f, 6f)
        )

        // 3. Glossy piano-black left & right switch pods
        for (dir in floatArrayOf(-1f, 1f)) {
            val pod = Path().apply {
                moveTo(c.x + dir * outerR * 0.36f, c.y - outerR * 0.14f)
                lineTo(c.x + dir * outerR * 0.84f, c.y - outerR * 0.11f)
                lineTo(c.x + dir * outerR * 0.84f, c.y + outerR * 0.14f)
                lineTo(c.x + dir * outerR * 0.36f, c.y + outerR * 0.20f)
                close()
            }
            drawPath(
                path = pod,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF282C33), Color(0xFF0F1115), Color(0xFF1D2127)),
                    startY = c.y - outerR * 0.15f,
                    endY = c.y + outerR * 0.2f
                )
            )
            drawPath(path = pod, color = Color(0xFF8C96A3).copy(alpha = 0.55f), style = Stroke(width = 1.5f))
            // Tactile switch divider lines
            drawLine(
                color = Color(0xFF606873),
                start = Offset(c.x + dir * outerR * 0.44f, c.y + outerR * 0.02f),
                end = Offset(c.x + dir * outerR * 0.78f, c.y + outerR * 0.02f),
                strokeWidth = 2f
            )
        }

        // 4. Outer black textured-rubber steering rim (layered 3D cylindrical shading)
        drawCircle(
            color = Color(0xFF0C0D10),
            radius = outerR,
            center = c,
            style = Stroke(width = rimW)
        )
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color(0xFF3E424A), Color(0xFF14161A), Color(0xFF3A3E45),
                    Color(0xFF101215), Color(0xFF474C55), Color(0xFF16181C), Color(0xFF3E424A)
                ),
                center = c
            ),
            radius = outerR,
            center = c,
            style = Stroke(width = rimW * 0.78f)
        )
        // Specular top sheen along rim edge
        drawCircle(
            brush = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.32f), Color.Transparent, Color.White.copy(alpha = 0.12f)),
                startY = c.y - outerR,
                endY = c.y + outerR
            ),
            radius = outerR + rimW * 0.18f,
            center = c,
            style = Stroke(width = rimW * 0.22f)
        )
        // Fine leather inner seam stitching
        val stitchR = outerR - rimW * 0.33f
        for (deg in 0 until 360 step 10) {
            if (deg in 72..108 || deg in 252..288) continue
            val rad = Math.toRadians(deg.toDouble()).toFloat()
            val p1 = Offset(c.x + cos(rad) * stitchR, c.y + sin(rad) * stitchR)
            val rad2 = Math.toRadians((deg + 4).toDouble()).toFloat()
            val p2 = Offset(c.x + cos(rad2) * stitchR, c.y + sin(rad2) * stitchR)
            drawLine(Color(0xFFD5DCE3).copy(alpha = 0.28f), p1, p2, strokeWidth = 1.2f)
        }

        // Perforated rubber dimples on left & right grip arcs (ref #1!)
        for (arcStart in intArrayOf(-28, 152)) {
            for (d in arcStart..(arcStart + 58) step 7) {
                val rad = Math.toRadians(d.toDouble()).toFloat()
                for (rOff in floatArrayOf(-rimW * 0.18f, 0f, rimW * 0.18f)) {
                    val rr = outerR + rOff
                    drawCircle(
                        color = Color(0xFF07080A),
                        radius = 1.4f,
                        center = Offset(c.x + cos(rad) * rr, c.y + sin(rad) * rr)
                    )
                }
            }
        }

        // Metallic brushed-silver 12-o'clock centering stripe (ref #2!)
        drawLine(
            brush = Brush.verticalGradient(listOf(Color(0xFFEBF0F5), Color(0xFF8C949E))),
            start = Offset(c.x, c.y - outerR - rimW * 0.50f),
            end = Offset(c.x, c.y - outerR + rimW * 0.50f),
            strokeWidth = rimW * 0.42f,
            cap = StrokeCap.Butt
        )

        // 5. Center textured airbag horn pad (trapezoid silhouette matching ref #1 & #2)
        val hub = Path().apply {
            moveTo(c.x - outerR * 0.31f, c.y - outerR * 0.24f)
            quadraticTo(c.x, c.y - outerR * 0.30f, c.x + outerR * 0.31f, c.y - outerR * 0.24f)
            quadraticTo(c.x + outerR * 0.42f, c.y, c.x + outerR * 0.34f, c.y + outerR * 0.26f)
            quadraticTo(c.x, c.y + outerR * 0.35f, c.x - outerR * 0.34f, c.y + outerR * 0.26f)
            quadraticTo(c.x - outerR * 0.42f, c.y, c.x - outerR * 0.31f, c.y - outerR * 0.24f)
            close()
        }
        drawPath(
            path = hub,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF343840), Color(0xFF191B20), Color(0xFF0E1013)),
                center = Offset(c.x, c.y - outerR * 0.08f),
                radius = outerR * 0.48f
            )
        )
        drawPath(path = hub, color = Color(0xFF555D67).copy(alpha = 0.65f), style = Stroke(width = 2.0f))

        // 6. Iconic chrome oval centerpiece emblem (fictional arched mountain-T silhouette)
        val ovalW = outerR * 0.34f
        val ovalH = outerR * 0.22f
        val topLeft = Offset(c.x - ovalW * 0.5f, c.y - ovalH * 0.5f)
        drawOval(
            color = Color(0xFF0E1217),
            topLeft = topLeft,
            size = Size(ovalW, ovalH)
        )
        drawOval(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFF5F8FA), Color(0xFF6B7785), Color(0xFFDDE3EA), Color(0xFF47505A)),
                start = topLeft,
                end = Offset(topLeft.x + ovalW, topLeft.y + ovalH)
            ),
            topLeft = topLeft,
            size = Size(ovalW, ovalH),
            style = Stroke(width = 4.2f)
        )
        // Sculpted chrome center arch inside oval
        val arch = Path().apply {
            moveTo(c.x - ovalW * 0.34f, c.y - ovalH * 0.06f)
            quadraticTo(c.x, c.y - ovalH * 0.36f, c.x + ovalW * 0.34f, c.y - ovalH * 0.06f)
            moveTo(c.x - ovalW * 0.03f, c.y - ovalH * 0.16f)
            quadraticTo(c.x - ovalW * 0.08f, c.y + ovalH * 0.22f, c.x - ovalW * 0.12f, c.y + ovalH * 0.40f)
            moveTo(c.x + ovalW * 0.03f, c.y - ovalH * 0.16f)
            quadraticTo(c.x + ovalW * 0.08f, c.y + ovalH * 0.22f, c.x + ovalW * 0.12f, c.y + ovalH * 0.40f)
        }
        drawPath(
            path = arch,
            brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFF9EAAB8))),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Interactive metallic H-gate truck gear selector with R, N, 1, 2, 3, 4, 5.
 * Features a sliding 3D chrome/leather gear lever knob that smoothly animates
 * along engraved H-gate rails into the active slot, instant tactile haptic feedback,
 * and a quick horizontal recoil shake if an unsafe high-speed shift is blocked.
 */
@Composable
fun TruckGearSelector(
    activeGear: Int,
    shifting: Boolean,
    shiftBlockedPulse: Int,
    opacity: Float,
    onSelectGear: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val slotSize = 48.dp
    val gap = 4.dp
    val stepX = slotSize + gap // 52.dp per column
    val stepY = slotSize + gap // 52.dp per row

    // Map each gear to a crisp 2-row x 4-col metallic H-gate slot (R, 1, 3, 5 top? Keep R/N/1 top & 2/3/4/5 bottom matching exact layout)
    val (targetCol, targetRow) = when (activeGear) {
        -1 -> 0f to 0f // R
        0 -> 1.5f to 0f // N (centered on top rail)
        1 -> 3f to 0f // 1
        2 -> 0f to 1f // 2
        3 -> 1f to 1f // 3
        4 -> 2f to 1f // 4
        else -> 3f to 1f // 5
    }

    val knobX by animateDpAsState(
        targetValue = stepX * targetCol,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "gearKnobX"
    )
    val knobY by animateDpAsState(
        targetValue = stepY * targetRow,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "gearKnobY"
    )
    val knobAccent = when (activeGear) {
        -1 -> MafiaCrimson
        0 -> PoliceBlue
        5 -> HighwayGo
        else -> BajariGold
    }

    // Horizontal recoil shake when unsafe shift is blocked
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(shiftBlockedPulse) {
        if (shiftBlockedPulse > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            shakeX.animateTo(8f, tween(45))
            shakeX.animateTo(-7f, tween(45))
            shakeX.animateTo(5f, tween(45))
            shakeX.animateTo(0f, tween(55))
        }
    }

    val shape = RoundedCornerShape(14.dp)
    val totalW = slotSize * 4 + gap * 3
    val totalH = slotSize * 2 + gap

    Column(
        modifier = modifier
            .alpha(opacity.coerceIn(0.4f, 1f))
            .offset(x = shakeX.value.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(Color(0xFF2B3037).copy(alpha = 0.94f), Color(0xFF121418).copy(alpha = 0.96f)))
            )
            .border(1.5.dp, Color(0xFF9EA7B2).copy(alpha = 0.78f), shape)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("gear_selector_panel"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = if (shifting) "SHIFTING..." else "GEAR  •  ${when (activeGear) { -1 -> "R"; 0 -> "N"; else -> activeGear.toString() }}",
            fontFamily = DisplayFont,
            fontSize = 9.sp,
            color = if (shifting) BajariGold else knobAccent,
            letterSpacing = 1.sp
        )

        Box(modifier = Modifier.size(width = totalW, height = totalH)) {
            // Engraved brushed-steel H-gate guide channels beneath buttons
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cR = Offset(24.dp.toPx(), 24.dp.toPx())
                val cN = Offset((stepX * 1.5f + 24.dp).toPx(), 24.dp.toPx())
                val c1 = Offset((stepX * 3f + 24.dp).toPx(), 24.dp.toPx())
                val c2 = Offset(24.dp.toPx(), (stepY + 24.dp).toPx())
                val c5 = Offset((stepX * 3f + 24.dp).toPx(), (stepY + 24.dp).toPx())
                val railColor = Color(0xFF0A0B0E)
                val bevelColor = Color(0xFF8C96A3).copy(alpha = 0.25f)

                // Top & bottom horizontal rails
                drawLine(bevelColor, cR, c1, strokeWidth = 10f, cap = StrokeCap.Round)
                drawLine(railColor, cR, c1, strokeWidth = 6f, cap = StrokeCap.Round)
                drawLine(bevelColor, c2, c5, strokeWidth = 10f, cap = StrokeCap.Round)
                drawLine(railColor, c2, c5, strokeWidth = 6f, cap = StrokeCap.Round)
                // Vertical center gate connectors
                drawLine(railColor, cR, c2, strokeWidth = 6f, cap = StrokeCap.Round)
                drawLine(railColor, c1, c5, strokeWidth = 6f, cap = StrokeCap.Round)
                drawLine(railColor, cN, Offset(cN.x, c2.y), strokeWidth = 6f, cap = StrokeCap.Round)
            }

            // Sliding glowing gear lever halo + chrome shifter ring (moves smoothly between slots!)
            Box(
                modifier = Modifier
                    .offset(x = knobX, y = knobY)
                    .size(slotSize)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(knobAccent.copy(alpha = 0.88f), knobAccent.copy(alpha = 0.42f))
                        )
                    )
                    .border(2.2.dp, Color.White, RoundedCornerShape(12.dp))
                    .shadow(8.dp, RoundedCornerShape(12.dp))
            )

            // Interactive gear slot buttons layered on top (48.dp touch targets!)
            GearSlotOverlay("R", 0f, 0f, stepX, stepY, slotSize, activeGear == -1, MafiaCrimson) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectGear(-1)
            }
            GearSlotOverlay("N", 1.5f, 0f, stepX, stepY, slotSize, activeGear == 0, PoliceBlue) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectGear(0)
            }
            GearSlotOverlay("1", 3f, 0f, stepX, stepY, slotSize, activeGear == 1, BajariGold) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectGear(1)
            }
            GearSlotOverlay("2", 0f, 1f, stepX, stepY, slotSize, activeGear == 2, BajariGold) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectGear(2)
            }
            GearSlotOverlay("3", 1f, 1f, stepX, stepY, slotSize, activeGear == 3, BajariGold) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectGear(3)
            }
            GearSlotOverlay("4", 2f, 1f, stepX, stepY, slotSize, activeGear == 4, BajariGold) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectGear(4)
            }
            GearSlotOverlay("5", 3f, 1f, stepX, stepY, slotSize, activeGear == 5, HighwayGo) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectGear(5)
            }
        }
    }
}

@Composable
private fun GearSlotOverlay(
    label: String,
    col: Float,
    row: Float,
    stepX: Dp,
    stepY: Dp,
    slotSize: Dp,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "slotScale_$label"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset(x = stepX * col, y = stepY * row)
            .size(slotSize)
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color.Transparent else Color(0xAA191C22))
            .border(
                width = if (selected) 0.dp else 1.dp,
                color = if (selected) Color.Transparent else Color(0xFF565E68).copy(alpha = 0.7f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .testTag("gear_btn_$label")
    ) {
        Text(
            text = label,
            fontFamily = DisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = if (selected) 17.sp else 14.sp,
            color = if (selected && accent != MafiaCrimson && accent != PoliceBlue) AsphaltDark else Color.White
        )
    }
}

/**
 * Compact glowing blue-ring analog Speedometer & RPM tachometer cluster
 * inspired directly by the upper dashboard pod in the second reference image.
 */
@Composable
fun TruckInstrumentCluster(
    speedKmh: Int,
    rpm: Float,
    gearLabel: String,
    headlightsOn: Boolean,
    handbrakeOn: Boolean,
    offroad: Boolean,
    fuelPct: Float,
    damagePct: Float,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xEE101319), Color(0xF508090C)))
            )
            .border(1.5.dp, PoliceBlue.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left Analog Speedometer Dial
        AnalogDial(
            valueFraction = (speedKmh / 90f).coerceIn(0f, 1f),
            valueText = "$speedKmh",
            unitText = "km/h",
            redlineFrom = 0.85f,
            modifier = Modifier.size(64.dp)
        )

        // Center OLED Info Pod (Warning icons + active gear + Fuel/Damage bars)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.width(66.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("⛨", fontSize = 9.sp, color = if (offroad) BajariGold else Color(0xFF2B313B))
                Text("≡D", fontSize = 9.sp, color = if (headlightsOn) PoliceBlue else Color(0xFF2B313B), fontWeight = FontWeight.Bold)
                Text("(P)", fontSize = 9.sp, color = if (handbrakeOn) MafiaCrimson else Color(0xFF2B313B), fontWeight = FontWeight.Bold)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 40.dp, height = 28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0A1B33))
                    .border(1.dp, PoliceBlue.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
            ) {
                Text(
                    text = gearLabel,
                    fontFamily = DisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = when (gearLabel) {
                        "R" -> MafiaCrimson
                        "N" -> PoliceBlue
                        else -> BajariGold
                    }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF23272F))) {
                    Box(modifier = Modifier.fillMaxWidth(fuelPct.coerceIn(0f, 1f)).fillMaxHeight().background(BajariGold))
                }
                Box(modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF23272F))) {
                    Box(modifier = Modifier.fillMaxWidth(damagePct.coerceIn(0f, 1f)).fillMaxHeight().background(MafiaCrimson))
                }
            }
        }

        // Right Analog RPM Tachometer Dial
        AnalogDial(
            valueFraction = rpm.coerceIn(0f, 1f),
            valueText = "${(rpm * 25).toInt()}",
            unitText = "RPM",
            redlineFrom = 0.72f,
            modifier = Modifier.size(64.dp)
        )
    }
}

@Composable
private fun AnalogDial(
    valueFraction: Float,
    valueText: String,
    unitText: String,
    redlineFrom: Float,
    modifier: Modifier = Modifier
) {
    val needleFrac by animateFloatAsState(targetValue = valueFraction, label = "needle")
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val r = size.minDimension * 0.45f
            drawCircle(color = Color(0xFF0A0D14), radius = r, center = c)
            // Neon blue glowing bezel ring
            drawCircle(
                color = PoliceBlue.copy(alpha = 0.9f),
                radius = r,
                center = c,
                style = Stroke(width = 3.2f)
            )
            // Arc track (green -> amber -> redline)
            val startDeg = 135f
            val sweepTotal = 270f
            drawArc(
                color = HighwayGo.copy(alpha = 0.7f),
                startAngle = startDeg,
                sweepAngle = sweepTotal * redlineFrom,
                useCenter = false,
                topLeft = Offset(c.x - r * 0.80f, c.y - r * 0.80f),
                size = Size(r * 1.60f, r * 1.60f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
            drawArc(
                color = MafiaCrimson,
                startAngle = startDeg + sweepTotal * redlineFrom,
                sweepAngle = sweepTotal * (1f - redlineFrom),
                useCenter = false,
                topLeft = Offset(c.x - r * 0.80f, c.y - r * 0.80f),
                size = Size(r * 1.60f, r * 1.60f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
            // Red needle
            val needleRad = ((startDeg + sweepTotal * needleFrac.coerceIn(0f, 1f)) * PI / 180.0).toFloat()
            drawLine(
                color = Color(0xFFFF3B30),
                start = c,
                end = Offset(c.x + cos(needleRad) * r * 0.72f, c.y + sin(needleRad) * r * 0.72f),
                strokeWidth = 3.0f,
                cap = StrokeCap.Round
            )
            drawCircle(color = Color.White, radius = 3.5f, center = c)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 26.dp)) {
            Text(valueText, fontFamily = DisplayFont, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
            Text(unitText, fontSize = 7.sp, color = TextMuted)
        }
    }
}
