package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.BajariAmber
import com.example.ui.theme.BajariGold
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.HighwayGo
import com.example.ui.theme.HighwaySteel
import com.example.ui.theme.MafiaCrimson
import com.example.ui.theme.PoliceBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val DIAL_START_DEG = 135f
private const val DIAL_SWEEP_DEG = 270f
private const val LOW_AIR_THRESHOLD_BAR = 5.5f

/**
 * Immersive heavy-truck instrument cluster HUD overlay combining:
 * - Analog Speedometer (0–100 km/h) with amber/crimson speed zones
 * - Center OLED gear & warning telltale pod (offroad, lights, parking brake, low air)
 * - Analog Tachometer (0–30 x100 RPM) with eco-torque & redline bands
 * - Dual-arc Pneumatic Air Brake Pressure gauge (0–10 BAR tank + live applied brake arc)
 */
@Composable
fun ImmersiveTruckTelemetryHud(
    speedKmh: Int,
    rpm: Float,
    gearLabel: String,
    airPressureBar: Float,
    airAppliedBar: Float,
    headlightsOn: Boolean,
    handbrakeOn: Boolean,
    offroad: Boolean,
    fuelPct: Float,
    damagePct: Float,
    modifier: Modifier = Modifier
) {
    val lowAir = airPressureBar < LOW_AIR_THRESHOLD_BAR
    val alertPulse = rememberLowAirPulse(lowAir)
    val rimColor = if (lowAir) {
        MafiaCrimson.copy(alpha = 0.55f + alertPulse * 0.45f)
    } else {
        HighwaySteel.copy(alpha = 0.42f)
    }
    val housingShape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .shadow(10.dp, housingShape)
            .clip(housingShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xE81C1B19),
                        AsphaltDark.copy(alpha = 0.90f),
                        Color(0xF2080807)
                    )
                )
            )
            .border(1.4.dp, rimColor, housingShape)
            .padding(horizontal = 7.dp, vertical = 4.dp)
            .testTag("hud_telemetry_cluster"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // 1. Speedometer (0..100 km/h)
        TelemetryAnalogGauge(
            valueFraction = (speedKmh / 100f).coerceIn(0f, 1f),
            valueText = "$speedKmh",
            unitText = "KM/H",
            majorTicks = 5,
            minorPerMajor = 3,
            activeAccent = when {
                speedKmh >= 80 -> MafiaCrimson
                speedKmh >= 60 -> BajariGold
                else -> PoliceBlue
            },
            zones = listOf(
                GaugeZone(0f, 0.60f, HighwayGo.copy(alpha = 0.72f)),
                GaugeZone(0.60f, 0.80f, BajariGold.copy(alpha = 0.88f)),
                GaugeZone(0.80f, 1.0f, MafiaCrimson)
            ),
            contentDesc = "Speedometer $speedKmh kilometers per hour",
            testTag = "hud_speedometer_gauge",
            modifier = Modifier.size(60.dp)
        )

        // 2. Center OLED Gear & Telltale Warning Pod
        OledCenterPod(
            gearLabel = gearLabel,
            headlightsOn = headlightsOn,
            handbrakeOn = handbrakeOn,
            offroad = offroad,
            lowAir = lowAir,
            alertPulse = alertPulse,
            fuelPct = fuelPct,
            damagePct = damagePct
        )

        // 3. Tachometer (0..30 x100 RPM)
        val rpmHundreds = (rpm.coerceIn(0f, 1f) * 30f).roundToInt()
        TelemetryAnalogGauge(
            valueFraction = rpm.coerceIn(0f, 1f),
            valueText = "$rpmHundreds",
            unitText = "x100 RPM",
            majorTicks = 6,
            minorPerMajor = 2,
            activeAccent = when {
                rpm >= 0.74f -> MafiaCrimson
                rpm >= 0.60f -> BajariGold
                else -> HighwayGo
            },
            zones = listOf(
                GaugeZone(0f, 0.33f, TextMuted.copy(alpha = 0.45f)),
                GaugeZone(0.33f, 0.60f, HighwayGo.copy(alpha = 0.82f)),
                GaugeZone(0.60f, 0.74f, BajariGold.copy(alpha = 0.90f)),
                GaugeZone(0.74f, 1.0f, MafiaCrimson)
            ),
            contentDesc = "Tachometer ${rpmHundreds * 100} RPM",
            testTag = "hud_tachometer_gauge",
            modifier = Modifier.size(60.dp)
        )

        // 4. Dual-Arc Pneumatic Air Brake Pressure Gauge (0..10 BAR)
        AirBrakePressureGauge(
            tankPressureBar = airPressureBar,
            appliedPressureBar = airAppliedBar,
            lowAir = lowAir,
            alertPulse = alertPulse,
            modifier = Modifier.size(60.dp)
        )
    }
}

/**
 * Compact top-center telemetry strip used inside CABIN camera view so the
 * center rearview mirror remains completely clear while keeping speed, RPM,
 * gear, and live air brake pressure immediately legible.
 */
@Composable
fun CabinCompactTelemetryStrip(
    speedKmh: Int,
    rpm: Float,
    gearLabel: String,
    airPressureBar: Float,
    airAppliedBar: Float,
    modifier: Modifier = Modifier
) {
    val lowAir = airPressureBar < LOW_AIR_THRESHOLD_BAR
    val alertPulse = rememberLowAirPulse(lowAir)
    val barText = String.format(Locale.US, "%.1f", airPressureBar.coerceIn(0f, 10f))
    val airTint = when {
        lowAir -> MafiaCrimson.copy(alpha = 0.7f + alertPulse * 0.3f)
        airAppliedBar > 0.6f -> BajariAmber
        else -> PoliceBlue
    }
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .clip(shape)
            .background(AsphaltDark.copy(alpha = 0.78f))
            .border(1.1.dp, if (lowAir) airTint else PoliceBlue.copy(alpha = 0.50f), shape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .semantics {
                contentDescription = "Cabin telemetry: $speedKmh km/h, gear $gearLabel, air pressure $barText bar"
            }
            .testTag("hud_cabin_telemetry_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$speedKmh km/h",
            fontFamily = DisplayFont,
            fontSize = 12.sp,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Text("•", fontSize = 10.sp, color = TextMuted)
        Text(
            text = gearLabel,
            fontFamily = DisplayFont,
            fontSize = 13.sp,
            color = BajariGold,
            fontWeight = FontWeight.Bold
        )
        // Micro RPM bar
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
            modifier = Modifier.width(34.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(AsphaltElevated)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(rpm.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(if (rpm > 0.74f) MafiaCrimson else HighwayGo)
                )
            }
            Text("RPM", fontSize = 6.sp, color = TextMuted)
        }
        Text("•", fontSize = 10.sp, color = TextMuted)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "AIR",
                fontFamily = DisplayFont,
                fontSize = 8.sp,
                color = airTint,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$barText BAR",
                fontFamily = DisplayFont,
                fontSize = 11.sp,
                color = if (lowAir) MafiaCrimson else TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private data class GaugeZone(val from: Float, val to: Float, val color: Color)

@Composable
private fun OledCenterPod(
    gearLabel: String,
    headlightsOn: Boolean,
    handbrakeOn: Boolean,
    offroad: Boolean,
    lowAir: Boolean,
    alertPulse: Float,
    fuelPct: Float,
    damagePct: Float
) {
    val gearAccent = when (gearLabel) {
        "R" -> MafiaCrimson
        "N" -> PoliceBlue
        "5" -> HighwayGo
        else -> BajariGold
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.width(52.dp)
    ) {
        // Commercial telltale lamp strip
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
        ) {
            TelltaleLamp("4X", offroad, BajariGold)
            TelltaleLamp("≡D", headlightsOn, PoliceBlue)
            TelltaleLamp("P", handbrakeOn, MafiaCrimson)
            TelltaleLamp(
                label = "!",
                active = lowAir,
                activeColor = MafiaCrimson.copy(alpha = 0.55f + alertPulse * 0.45f)
            )
        }

        // Active Gear Readout Tile
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 38.dp, height = 27.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0A1420))
                .border(1.1.dp, gearAccent.copy(alpha = 0.78f), RoundedCornerShape(6.dp))
        ) {
            Text(
                text = gearLabel,
                fontFamily = DisplayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = gearAccent
            )
        }

        // Compact Fuel & Engine Health micro bars
        MicroTelemetryBar(label = "F", pct = fuelPct, fillColor = if (fuelPct < 0.2f) MafiaCrimson else BajariGold)
        MicroTelemetryBar(label = "E", pct = (1f - damagePct).coerceIn(0f, 1f), fillColor = if (damagePct > 0.65f) MafiaCrimson else HighwayGo)
    }
}

@Composable
private fun TelltaleLamp(label: String, active: Boolean, activeColor: Color) {
    Text(
        text = label,
        fontFamily = DisplayFont,
        fontSize = 7.sp,
        fontWeight = FontWeight.Bold,
        color = if (active) activeColor else Color(0xFF2E3238)
    )
}

@Composable
private fun MicroTelemetryBar(label: String, pct: Float, fillColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, fontFamily = DisplayFont, fontSize = 6.sp, color = TextMuted, fontWeight = FontWeight.Bold)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(3.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(AsphaltElevated)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(fillColor)
            )
        }
    }
}

@Composable
private fun TelemetryAnalogGauge(
    valueFraction: Float,
    valueText: String,
    unitText: String,
    majorTicks: Int,
    minorPerMajor: Int,
    activeAccent: Color,
    zones: List<GaugeZone>,
    contentDesc: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val needleFrac by animateFloatAsState(
        targetValue = valueFraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "dialNeedle_$testTag"
    )
    Box(
        modifier = modifier
            .semantics { contentDescription = contentDesc }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val r = size.minDimension * 0.46f

            drawDialBacking(c, r, activeAccent.copy(alpha = 0.65f))

            // Zone color arc segments
            val arcInset = r * 0.80f
            val arcTopLeft = Offset(c.x - arcInset, c.y - arcInset)
            val arcSize = Size(arcInset * 2f, arcInset * 2f)
            for (z in zones) {
                drawArc(
                    color = z.color,
                    startAngle = DIAL_START_DEG + DIAL_SWEEP_DEG * z.from,
                    sweepAngle = DIAL_SWEEP_DEG * (z.to - z.from),
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = r * 0.12f, cap = StrokeCap.Butt)
                )
            }

            // Sweeping live glow trail from 0 to needle position
            if (needleFrac > 0.01f) {
                drawArc(
                    color = activeAccent.copy(alpha = 0.42f),
                    startAngle = DIAL_START_DEG,
                    sweepAngle = DIAL_SWEEP_DEG * needleFrac,
                    useCenter = false,
                    topLeft = Offset(c.x - r * 0.65f, c.y - r * 0.65f),
                    size = Size(r * 1.30f, r * 1.30f),
                    style = Stroke(width = r * 0.12f, cap = StrokeCap.Round)
                )
            }

            drawRadialTicks(c, r, majorTicks, minorPerMajor, TextPrimary.copy(alpha = 0.88f))
            drawTaperedNeedle(c, r, needleFrac, Color(0xFFFF453A))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 28.dp)
        ) {
            Text(
                text = valueText,
                fontFamily = DisplayFont,
                fontSize = 12.sp,
                lineHeight = 12.sp,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = unitText,
                fontSize = 6.sp,
                lineHeight = 7.sp,
                color = TextMuted,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AirBrakePressureGauge(
    tankPressureBar: Float,
    appliedPressureBar: Float,
    lowAir: Boolean,
    alertPulse: Float,
    modifier: Modifier = Modifier
) {
    val tankFrac by animateFloatAsState(
        targetValue = (tankPressureBar / 10f).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
        label = "airTankNeedle"
    )
    val appliedFrac by animateFloatAsState(
        targetValue = (appliedPressureBar / 10f).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium),
        label = "airAppliedArc"
    )
    val barText = String.format(Locale.US, "%.1f", tankPressureBar.coerceIn(0f, 10f))
    val bezelTint = when {
        lowAir -> MafiaCrimson.copy(alpha = 0.6f + alertPulse * 0.4f)
        appliedPressureBar > 0.6f -> BajariAmber.copy(alpha = 0.9f)
        else -> PoliceBlue.copy(alpha = 0.72f)
    }

    Box(
        modifier = modifier
            .semantics {
                contentDescription = "Air brake pressure $barText bar" + if (lowAir) ", low air warning" else ""
            }
            .testTag("hud_air_brake_gauge"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val r = size.minDimension * 0.46f

            drawDialBacking(c, r, bezelTint)

            // Outer reservoir pressure zone arc: 0-5.5 crimson danger, 5.5-9.2 healthy green/cyan, 9.2-10 amber
            val outerR = r * 0.80f
            val outerTL = Offset(c.x - outerR, c.y - outerR)
            val outerSz = Size(outerR * 2f, outerR * 2f)
            drawArc(
                color = MafiaCrimson.copy(alpha = if (lowAir) 0.75f + alertPulse * 0.25f else 0.85f),
                startAngle = DIAL_START_DEG,
                sweepAngle = DIAL_SWEEP_DEG * 0.55f,
                useCenter = false,
                topLeft = outerTL,
                size = outerSz,
                style = Stroke(width = r * 0.12f, cap = StrokeCap.Butt)
            )
            drawArc(
                color = HighwayGo.copy(alpha = 0.82f),
                startAngle = DIAL_START_DEG + DIAL_SWEEP_DEG * 0.55f,
                sweepAngle = DIAL_SWEEP_DEG * 0.37f,
                useCenter = false,
                topLeft = outerTL,
                size = outerSz,
                style = Stroke(width = r * 0.12f, cap = StrokeCap.Butt)
            )
            drawArc(
                color = BajariGold.copy(alpha = 0.9f),
                startAngle = DIAL_START_DEG + DIAL_SWEEP_DEG * 0.92f,
                sweepAngle = DIAL_SWEEP_DEG * 0.08f,
                useCenter = false,
                topLeft = outerTL,
                size = outerSz,
                style = Stroke(width = r * 0.12f, cap = StrokeCap.Butt)
            )

            // Inner live brake-chamber applied pressure arc (lights up amber/crimson when braking)
            val innerR = r * 0.62f
            drawArc(
                color = AsphaltElevated.copy(alpha = 0.65f),
                startAngle = DIAL_START_DEG,
                sweepAngle = DIAL_SWEEP_DEG,
                useCenter = false,
                topLeft = Offset(c.x - innerR, c.y - innerR),
                size = Size(innerR * 2f, innerR * 2f),
                style = Stroke(width = r * 0.10f, cap = StrokeCap.Round)
            )
            if (appliedFrac > 0.01f) {
                drawArc(
                    color = BajariAmber,
                    startAngle = DIAL_START_DEG,
                    sweepAngle = DIAL_SWEEP_DEG * appliedFrac,
                    useCenter = false,
                    topLeft = Offset(c.x - innerR, c.y - innerR),
                    size = Size(innerR * 2f, innerR * 2f),
                    style = Stroke(width = r * 0.10f, cap = StrokeCap.Round)
                )
            }

            drawRadialTicks(c, r, majorTicks = 5, minorPerMajor = 1, color = TextPrimary.copy(alpha = 0.85f))
            drawTaperedNeedle(c, r, tankFrac, if (lowAir) MafiaCrimson else PoliceBlue)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 28.dp)
        ) {
            Text(
                text = barText,
                fontFamily = DisplayFont,
                fontSize = 11.sp,
                lineHeight = 11.sp,
                color = if (lowAir) MafiaCrimson else TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (lowAir) "LOW AIR" else if (appliedPressureBar > 0.6f) "BRK BAR" else "AIR BAR",
                fontSize = 5.5.sp,
                lineHeight = 6.5.sp,
                color = if (lowAir) MafiaCrimson else TextMuted,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun DrawScope.drawDialBacking(c: Offset, r: Float, bezelColor: Color) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF1F2227), Color(0xFF0B0C0E), Color(0xFF060607)),
            center = Offset(c.x, c.y - r * 0.18f),
            radius = r * 1.1f
        ),
        radius = r,
        center = c
    )
    // Brushed metallic outer ring + colored accent rim
    drawCircle(
        color = HighwaySteel.copy(alpha = 0.25f),
        radius = r,
        center = c,
        style = Stroke(width = r * 0.08f)
    )
    drawCircle(
        color = bezelColor,
        radius = r * 0.96f,
        center = c,
        style = Stroke(width = r * 0.045f)
    )
    // Subtle curved top glass sheen
    drawArc(
        color = Color.White.copy(alpha = 0.10f),
        startAngle = 210f,
        sweepAngle = 120f,
        useCenter = false,
        topLeft = Offset(c.x - r * 0.88f, c.y - r * 0.88f),
        size = Size(r * 1.76f, r * 1.76f),
        style = Stroke(width = r * 0.06f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawRadialTicks(
    c: Offset,
    r: Float,
    majorTicks: Int,
    minorPerMajor: Int,
    color: Color
) {
    val totalSteps = majorTicks * (minorPerMajor + 1)
    for (i in 0..totalSteps) {
        val frac = i.toFloat() / totalSteps
        val angleRad = ((DIAL_START_DEG + DIAL_SWEEP_DEG * frac) * PI / 180.0).toFloat()
        val isMajor = i % (minorPerMajor + 1) == 0
        val innerR = if (isMajor) r * 0.67f else r * 0.72f
        val outerR = r * 0.86f
        val cs = cos(angleRad)
        val sn = sin(angleRad)
        drawLine(
            color = if (isMajor) color else color.copy(alpha = 0.42f),
            start = Offset(c.x + cs * innerR, c.y + sn * innerR),
            end = Offset(c.x + cs * outerR, c.y + sn * outerR),
            strokeWidth = if (isMajor) 2.2f else 1.2f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawTaperedNeedle(c: Offset, r: Float, frac: Float, color: Color) {
    val rad = ((DIAL_START_DEG + DIAL_SWEEP_DEG * frac.coerceIn(0f, 1f)) * PI / 180.0).toFloat()
    val dirX = cos(rad)
    val dirY = sin(rad)
    val perpX = -dirY
    val perpY = dirX
    val tip = Offset(c.x + dirX * r * 0.74f, c.y + dirY * r * 0.74f)
    val tail = Offset(c.x - dirX * r * 0.16f, c.y - dirY * r * 0.16f)
    val halfBase = r * 0.065f

    val path = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(tail.x + perpX * halfBase, tail.y + perpY * halfBase)
        lineTo(tail.x - perpX * halfBase, tail.y - perpY * halfBase)
        close()
    }
    drawPath(path, color = color)
    drawCircle(color = Color(0xFF2B2E34), radius = r * 0.13f, center = c)
    drawCircle(color = HighwaySteel, radius = r * 0.08f, center = c)
}

@Composable
private fun rememberLowAirPulse(active: Boolean): Float {
    if (!active) return 0f
    val inf = rememberInfiniteTransition(label = "lowAirPulse")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lowAirAlpha"
    )
    return pulse
}
