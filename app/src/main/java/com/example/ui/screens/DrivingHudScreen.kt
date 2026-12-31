package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.engine.ControlInput
import com.example.engine.MapData
import com.example.game.CameraMode
import com.example.game.ControlMode
import com.example.game.GameSettings
import com.example.game.HudState
import com.example.game.WeatherMode
import com.example.game.formatMoney
import com.example.game.tr
import com.example.ui.components.CabinCompactTelemetryStrip
import com.example.ui.components.HoldControlButton
import com.example.ui.components.ImmersiveTruckTelemetryHud
import com.example.ui.components.PneumaticAirHornButton
import com.example.ui.components.RajouriMinimap
import com.example.ui.components.TataStyleSteeringWheel
import com.example.ui.components.TruckGearSelector
import com.example.ui.components.TruckPedalButton
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.BajariGold
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.HighwayGo
import com.example.ui.theme.MafiaCrimson
import com.example.ui.theme.PoliceBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlin.math.roundToInt

@Composable
fun DrivingHudScreen(
    hud: HudState,
    settings: GameSettings,
    mapData: MapData,
    input: ControlInput,
    onLookSwipe: (Float, Float) -> Unit,
    onPause: () -> Unit,
    onCycleCamera: () -> Unit,
    onToggleLights: () -> Unit,
    onHornChange: (Boolean) -> Unit,
    onGearShift: (Int) -> Unit,
    onSelectGear: (Int) -> Unit,
    onCheckpostPay: () -> Unit,
    onCheckpostRun: () -> Unit,
    onServiceAction: () -> Unit,
    onCycleTime: () -> Unit,
    onSetTimeHour: (Float) -> Unit,
    onCycleWeather: () -> Unit,
    onSetWeather: (WeatherMode) -> Unit,
    onToggleAutoCycle: () -> Unit,
    onToggleFastCycle: () -> Unit,
    onToggleWipers: () -> Unit,
    onToggleMirrors: () -> Unit,
    onRecenterLook: () -> Unit
) {
    BackHandler(onBack = onPause)
    val lang = settings.language
    val layout = settings.controlLayout
    val sc = layout.scale.coerceIn(0.75f, 1.3f)
    val op = layout.opacity.coerceIn(0.4f, 1.0f)
    val inCabin = hud.cameraMode == CameraMode.CABIN && !hud.bedTipping
    var envPanelOpen by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Swipe on empty center area to look around
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    onLookSwipe(drag.x, drag.y)
                }
            }
            .safeDrawingPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        // TOP-LEFT: Minimap + Mission badge
        Row(
            modifier = Modifier.align(Alignment.TopStart),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            RajouriMinimap(
                mapData = mapData,
                playerX = hud.playerX,
                playerZ = hud.playerZ,
                playerYawRad = hud.playerYawRad,
                targetX = hud.targetX,
                targetZ = hud.targetZ,
                blips = hud.blips
            )
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(AsphaltDark.copy(alpha = 0.80f))
                    .border(1.dp, BajariGold.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .width(142.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(hud.missionTitle, fontFamily = DisplayFont, fontSize = 12.sp, color = BajariGold, maxLines = 1)
                Text(hud.missionObjective, fontSize = 9.sp, color = TextPrimary, maxLines = 2, lineHeight = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hud.missionTimerSec >= 0) {
                        Text("${hud.missionTimerSec}s", fontFamily = DisplayFont, fontSize = 11.sp, color = if (hud.missionTimerSec < 20) MafiaCrimson else HighwayGo)
                    }
                    if (hud.distanceToTargetM >= 0) {
                        Text("${hud.distanceToTargetM}m", fontFamily = DisplayFont, fontSize = 11.sp, color = BajariGold)
                    }
                    if (settings.showFps) {
                        Text("${hud.fps} FPS", fontSize = 9.sp, color = TextMuted)
                    }
                }
            }
        }

        // TOP-CENTER: Sleek minimal strip in CABIN view (keeps center rearview mirror clear!), full blue-ring cluster outside
        Column(
            modifier = Modifier.align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (inCabin) {
                CabinCompactTelemetryStrip(
                    speedKmh = hud.speedKmh,
                    rpm = hud.rpm,
                    gearLabel = hud.gearLabel,
                    airPressureBar = hud.airPressureBar,
                    airAppliedBar = hud.airAppliedBar
                )
            } else {
                ImmersiveTruckTelemetryHud(
                    speedKmh = hud.speedKmh,
                    rpm = hud.rpm,
                    gearLabel = hud.gearLabel,
                    airPressureBar = hud.airPressureBar,
                    airAppliedBar = hud.airAppliedBar,
                    headlightsOn = hud.headlightsOn,
                    handbrakeOn = hud.handbrakeOn,
                    offroad = hud.offroad,
                    fuelPct = hud.fuelPct,
                    damagePct = hud.damagePct
                )
            }
            if (hud.wantedStars > 0) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AsphaltDark.copy(alpha = 0.85f))
                        .border(1.dp, if (hud.wantedEscaping) PoliceBlue else MafiaCrimson, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(5) { idx ->
                        Icon(
                            Icons.Default.Star,
                            contentDescription = "Wanted star",
                            tint = if (idx < hud.wantedStars) MafiaCrimson else AsphaltElevated,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                if (hud.wantedEscaping) {
                    LinearProgressIndicator(
                        progress = { hud.escapeProgress },
                        modifier = Modifier.width(110.dp).height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = PoliceBlue,
                        trackColor = AsphaltDark
                    )
                }
            }
            if (hud.slowMoActive) {
                Text("SLOW-MO!", fontFamily = DisplayFont, fontSize = 13.sp, color = BajariGold)
            }
        }

        // TOP-RIGHT: Money, Clock, Lights, Camera, Pause (+ Free Roam Day/Night & Weather switcher)
        Column(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AsphaltDark.copy(alpha = 0.80f))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(formatMoney(hud.money), fontFamily = DisplayFont, fontSize = 13.sp, color = BajariGold, fontWeight = FontWeight.Bold)
                    Text("${hud.clockText} • ${hud.timePhaseLabel}", fontSize = 9.sp, color = TextMuted)
                }
                HudIconChip(Icons.Default.Lightbulb, "Headlights", if (hud.headlightsOn) BajariGold else TextMuted, "hud_lights_button", onToggleLights)
                HudIconChip(Icons.Default.CameraAlt, "Camera", TextPrimary, "hud_camera_button", onCycleCamera)
                HudIconChip(Icons.Default.Pause, "Pause", BajariGold, "hud_pause_button", onPause)
            }
            if (hud.isFreeRoam) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val timeIcon = if (hud.isNight) Icons.Default.NightsStay else Icons.Default.WbSunny
                    HudTogglePill(
                        icon = timeIcon,
                        label = hud.timePhaseLabel,
                        tint = if (hud.isNight) PoliceBlue else BajariGold,
                        desc = "Cycle time of day",
                        testTag = "hud_time_button",
                        onClick = onCycleTime
                    )
                    val (weatherIcon, weatherLabel, weatherTint) = when (hud.weather) {
                        WeatherMode.CLEAR -> Triple(Icons.Default.WbSunny, "CLEAR", HighwayGo)
                        WeatherMode.FOG -> Triple(Icons.Default.Cloud, "FOG", TextPrimary)
                        WeatherMode.RAIN -> Triple(Icons.Default.Grain, "RAIN", PoliceBlue)
                    }
                    HudTogglePill(
                        icon = weatherIcon,
                        label = "$weatherLabel • ${hud.roadGripPct}%",
                        tint = if (hud.roadGripPct < 65) MafiaCrimson else weatherTint,
                        desc = "Cycle weather mode",
                        testTag = "hud_weather_button",
                        onClick = onCycleWeather
                    )
                    HudIconChip(
                        icon = if (envPanelOpen) Icons.Default.Close else Icons.Default.Tune,
                        desc = "Open Time and Weather controls",
                        tint = if (envPanelOpen) BajariGold else TextPrimary,
                        testTag = "hud_env_panel_button",
                        onClick = { envPanelOpen = !envPanelOpen }
                    )
                }
                AnimatedVisibility(visible = envPanelOpen) {
                    EnvironmentControlDrawer(
                        hud = hud,
                        lang = lang,
                        onSetTimeHour = onSetTimeHour,
                        onSetWeather = onSetWeather,
                        onToggleAutoCycle = onToggleAutoCycle,
                        onToggleFastCycle = onToggleFastCycle
                    )
                }
            }
            if (inCabin) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val wipersActive = hud.wipersOn || hud.weather == WeatherMode.RAIN
                    HudTogglePill(
                        icon = Icons.Default.WaterDrop,
                        label = if (wipersActive) "WIPER" else "OFF",
                        tint = if (wipersActive) HighwayGo else TextMuted,
                        desc = "Toggle windshield wipers",
                        testTag = "hud_wipers_button",
                        onClick = onToggleWipers
                    )
                    HudTogglePill(
                        icon = if (hud.mirrorsEnabled) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        label = "MIRROR",
                        tint = if (hud.mirrorsEnabled) PoliceBlue else TextMuted,
                        desc = "Toggle rearview mirrors",
                        testTag = "hud_mirrors_button",
                        onClick = onToggleMirrors
                    )
                    HudTogglePill(
                        icon = Icons.Default.MyLocation,
                        label = "VIEW",
                        tint = BajariGold,
                        desc = "Recenter cabin view",
                        testTag = "hud_recenter_button",
                        onClick = onRecenterLook
                    )
                }
            }
        }

        // CENTER TOAST / PROMPTS (Shift safety warning / Bed unloading / Checkpost / Diesel / Dhaba / Garage / Crusher)
        Column(
            modifier = Modifier.align(Alignment.Center).padding(top = 42.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AnimatedVisibility(visible = hud.bedTipping) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(AsphaltDark.copy(alpha = 0.92f))
                        .border(1.5.dp, BajariGold, RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = tr(lang, "BAJRI KHAALI HO RAHI HAI...", "UNLOADING BAJRI..."),
                        fontFamily = DisplayFont,
                        fontSize = 14.sp,
                        color = BajariGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            AnimatedVisibility(visible = hud.toastMessage != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(AsphaltDark.copy(alpha = 0.92f))
                        .border(1.dp, BajariGold, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(hud.toastMessage ?: "", fontFamily = DisplayFont, fontSize = 12.sp, color = BajariGold)
                }
            }
            hud.checkpostPrompt?.let { cp ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AsphaltSurface.copy(alpha = 0.96f),
                    modifier = Modifier.border(1.5.dp, MafiaCrimson, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            tr(lang, "NAKA: ${cp.name} — Kagaz Check!", "CHECKPOST: ${cp.name}"),
                            fontFamily = DisplayFont, fontSize = 13.sp, color = BajariGold
                        )
                        val totalFine = if (cp.hasOverload) cp.fine + 1500 else cp.fine
                        Text(
                            if (cp.hasOverload) tr(lang, "Overload pakda gaya! Challan: ${formatMoney(totalFine)}", "Overload detected! Fine: ${formatMoney(totalFine)}")
                            else tr(lang, "Challan: ${formatMoney(totalFine)}", "Fine: ${formatMoney(totalFine)}"),
                            fontSize = 11.sp, color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onCheckpostPay,
                                colors = ButtonDefaults.buttonColors(containerColor = HighwayGo, contentColor = AsphaltDark),
                                modifier = Modifier.height(48.dp).testTag("cp_pay_button")
                            ) {
                                Text(tr(lang, "CHALLAN BHARO", "PAY FINE"), fontFamily = DisplayFont, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onCheckpostRun,
                                modifier = Modifier.height(48.dp).testTag("cp_run_button")
                            ) {
                                Text(tr(lang, "BHAAGO!", "RUN!"), fontFamily = DisplayFont, color = MafiaCrimson, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            hud.servicePrompt?.let { sp ->
                Button(
                    onClick = onServiceAction,
                    colors = ButtonDefaults.buttonColors(containerColor = BajariGold, contentColor = AsphaltDark),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("hud_service_button")
                ) {
                    Icon(Icons.Default.LocalGasStation, contentDescription = sp.label, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (sp.cost > 0) "${sp.label} (${formatMoney(sp.cost)})" else sp.label,
                        fontFamily = DisplayFont, fontSize = 13.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // BOTTOM-LEFT: Direct 3D Cabin Steering Touch Pad in CABIN view, or full 2D Tata-style wheel outside
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset { IntOffset(layout.steeringOffsetX.roundToInt(), layout.steeringOffsetY.roundToInt()) }
        ) {
            when (settings.controlMode) {
                ControlMode.WHEEL -> {
                    TataStyleSteeringWheel(
                        sizeDp = (180 * sc).dp,
                        opacity = op,
                        showPaddles = false,
                        onSteerChange = { axis -> input.steerAxis = axis },
                        onHornChange = onHornChange,
                        onGearShift = onGearShift
                    )
                }
                ControlMode.BUTTONS -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HoldControlButton("◀", BajariGold, (76 * sc).dp, (72 * sc).dp, op, "hud_left_button", { input.left = it })
                        HoldControlButton("▶", BajariGold, (76 * sc).dp, (72 * sc).dp, op, "hud_right_button", { input.right = it })
                    }
                }
                ControlMode.TILT -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(AsphaltDark.copy(alpha = 0.78f))
                            .border(1.dp, BajariGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(tr(lang, "PHONE TILT KARO", "TILT TO STEER"), fontFamily = DisplayFont, fontSize = 12.sp, color = BajariGold)
                    }
                }
            }
        }

        // BOTTOM-RIGHT: Interactive R/N/1-5 Gear Selector + Large 3D BRAKE & RACE Pedals + HORN / HB
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset { IntOffset(layout.pedalsOffsetX.roundToInt(), layout.pedalsOffsetY.roundToInt()) },
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Interactive R / N / 1 / 2 / 3 / 4 / 5 H-Gate Shifter
            AutoGearSelector(activeGear = hud.gearInt, onSelectGear = onSelectGear)

            // Pedals column (HORN + HB on top, BRAKE + RACE below)
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    PneumaticAirHornButton(
                        label = tr(lang, "AIR HORN", "AIR HORN"),
                        isActiveExternal = hud.hornActive,
                        width = (88 * sc).dp,
                        height = (52 * sc).dp,
                        opacity = op,
                        skin = hud.hornSkin,
                        testTag = "hud_horn_button",
                        onPressedChange = onHornChange
                    )
                    HoldControlButton("HB", MafiaCrimson, (56 * sc).dp, (52 * sc).dp, op, "hud_handbrake_button", { input.handbrake = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    TruckPedalButton(
                        label = "BRAKE",
                        subLabel = tr(lang, "ROKO", "STOP"),
                        accent = MafiaCrimson,
                        pressureLevel = hud.brakeLevel,
                        width = (84 * sc).dp,
                        height = (100 * sc).dp,
                        opacity = op,
                        testTag = "hud_brake_button",
                        onPressedChange = { input.brake = it }
                    )
                    TruckPedalButton(
                        label = "GAS",
                        subLabel = if (hud.gearInt == -1) tr(lang, "PEECHE", "REV") else tr(lang, "CHALAO", "GAS"),
                        accent = if (hud.gearInt == -1) BajariGold else HighwayGo,
                        pressureLevel = hud.throttleLevel,
                        width = (92 * sc).dp,
                        height = (124 * sc).dp,
                        opacity = op,
                        testTag = "hud_gas_button",
                        onPressedChange = { input.throttle = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun HudIconChip(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, tint: Color, testTag: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(AsphaltDark.copy(alpha = 0.8f))
            .border(1.dp, BajariGold.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun CabinWheelTouchZone(
    sizeDp: androidx.compose.ui.unit.Dp,
    steerAxis: Float,
    onSteerChange: (Float) -> Unit,
    onHornChange: (Boolean) -> Unit,
    onGearShift: (Int) -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.coerceAtLeast(156.dp))
            .testTag("cabin_steering_touch_zone")
            .pointerInput(Unit) {
                var accum = 0f
                detectDragGestures(
                    onDragStart = { accum = 0f },
                    onDragEnd = {
                        accum = 0f
                        onSteerChange(0f)
                    },
                    onDragCancel = {
                        accum = 0f
                        onSteerChange(0f)
                    },
                    onDrag = { change, drag ->
                        change.consume()
                        accum = (accum + drag.x / (size.width * 0.65f)).coerceIn(-1f, 1f)
                        onSteerChange(accum)
                    }
                )
            }
    ) {
        // Minimal translucent grip-arc guides leaving the 3D steering wheel & dashboard gauges crystal clear
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = size.minDimension * 0.08f
            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
            val activeCol = if (steerAxis != 0f) BajariGold.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.25f)
            drawArc(
                color = activeCol,
                startAngle = 152f,
                sweepAngle = 56f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeCol,
                startAngle = -28f,
                sweepAngle = 56f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )
        }
        // Dedicated center horn hub (tap & hold to blast air horn without triggering while dragging rim)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(AsphaltDark.copy(alpha = 0.28f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                .testTag("cabin_horn_hub")
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            onHornChange(true)
                            tryAwaitRelease()
                            onHornChange(false)
                        }
                    )
                }
        ) {
            Text(
                text = "HORN",
                fontFamily = DisplayFont,
                fontSize = 8.sp,
                color = Color.White.copy(alpha = 0.6f),
                letterSpacing = 0.8.sp
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { onGearShift(-1) },
                shape = CircleShape,
                color = AsphaltDark.copy(alpha = 0.58f),
                modifier = Modifier
                    .size(48.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    .testTag("cabin_paddle_down")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("-", fontFamily = DisplayFont, fontSize = 18.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            Text(
                text = "STEER",
                fontFamily = DisplayFont,
                fontSize = 9.sp,
                color = Color.White.copy(alpha = 0.65f),
                letterSpacing = 1.sp
            )
            Surface(
                onClick = { onGearShift(1) },
                shape = CircleShape,
                color = AsphaltDark.copy(alpha = 0.58f),
                modifier = Modifier
                    .size(48.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    .testTag("cabin_paddle_up")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("+", fontFamily = DisplayFont, fontSize = 18.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun HudTogglePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    desc: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = AsphaltDark.copy(alpha = 0.82f),
        modifier = Modifier
            .height(48.dp)
            .border(1.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(16.dp))
            Text(label, fontFamily = DisplayFont, fontSize = 10.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EnvironmentControlDrawer(
    hud: HudState,
    lang: com.example.game.AppLanguage,
    onSetTimeHour: (Float) -> Unit,
    onSetWeather: (WeatherMode) -> Unit,
    onToggleAutoCycle: () -> Unit,
    onToggleFastCycle: () -> Unit
) {
    val gripColor = when {
        hud.roadGripPct >= 75 -> HighwayGo
        hud.roadGripPct >= 58 -> BajariGold
        else -> MafiaCrimson
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AsphaltSurface.copy(alpha = 0.94f),
        modifier = Modifier
            .width(276.dp)
            .heightIn(max = 220.dp)
            .border(1.dp, BajariGold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .testTag("env_control_drawer")
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().height(22.dp)
            ) {
                Text(
                    text = tr(lang, "MAUSAM & SAMAY", "TIME & WEATHER"),
                    fontFamily = DisplayFont,
                    fontSize = 11.sp,
                    color = BajariGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${hud.clockText} • ${hud.timePhaseLabel}",
                    fontFamily = DisplayFont,
                    fontSize = 10.sp,
                    color = TextPrimary
                )
            }

            // Live 0..24h Solar Arc Scrubber
            Slider(
                value = hud.clockHour.coerceIn(0f, 24f),
                onValueChange = onSetTimeHour,
                valueRange = 0f..24f,
                colors = SliderDefaults.colors(
                    thumbColor = BajariGold,
                    activeTrackColor = BajariGold,
                    inactiveTrackColor = AsphaltElevated
                ),
                modifier = Modifier.fillMaxWidth().testTag("env_time_slider")
            )

            // Instant Time-of-Day Presets (48.dp touch target height)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                EnvChip("DAWN", hud.timePhaseLabel == "DAWN", BajariGold, "env_dawn_btn", Modifier.weight(1f)) { onSetTimeHour(6.35f) }
                EnvChip("DAY", hud.timePhaseLabel == "DAY", BajariGold, "env_day_btn", Modifier.weight(1f)) { onSetTimeHour(12.25f) }
                EnvChip("DUSK", hud.timePhaseLabel == "DUSK", Color(0xFFFF8C42), "env_dusk_btn", Modifier.weight(1f)) { onSetTimeHour(17.75f) }
                EnvChip("NIGHT", hud.timePhaseLabel == "NIGHT", PoliceBlue, "env_night_btn", Modifier.weight(1f)) { onSetTimeHour(22.5f) }
            }

            // Auto & Timelapse Cycle Toggles
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EnvChip(
                    label = if (hud.autoTimeCycle) "AUTO ON" else "HOLD",
                    active = hud.autoTimeCycle,
                    accent = HighwayGo,
                    testTag = "env_auto_btn",
                    modifier = Modifier.weight(1f),
                    onClick = onToggleAutoCycle
                )
                EnvChip(
                    label = if (hud.fastTimeCycle) "20x FAST" else "1x SPEED",
                    active = hud.fastTimeCycle,
                    accent = BajariGold,
                    testTag = "env_fast_btn",
                    modifier = Modifier.weight(1f),
                    onClick = onToggleFastCycle
                )
            }

            // Weather Selector
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                EnvChip("CLEAR", hud.weather == WeatherMode.CLEAR, HighwayGo, "env_clear_btn", Modifier.weight(1f)) { onSetWeather(WeatherMode.CLEAR) }
                EnvChip("FOG", hud.weather == WeatherMode.FOG, TextPrimary, "env_fog_btn", Modifier.weight(1f)) { onSetWeather(WeatherMode.FOG) }
                EnvChip("RAIN", hud.weather == WeatherMode.RAIN, PoliceBlue, "env_rain_btn", Modifier.weight(1f)) { onSetWeather(WeatherMode.RAIN) }
            }

            // Live Road Traction & Surface Wetness Telemetry
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 2.dp)
                ) {
                    Icon(Icons.Default.Speed, contentDescription = "Road grip", tint = gripColor, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = tr(lang, "ROAD GRIP ${hud.roadGripPct}%  •  WET ${hud.wetnessPct}%", "GRIP ${hud.roadGripPct}%  •  WET ${hud.wetnessPct}%"),
                        fontFamily = DisplayFont,
                        fontSize = 9.sp,
                        color = gripColor
                    )
                }
                LinearProgressIndicator(
                    progress = { (hud.roadGripPct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                    color = gripColor,
                    trackColor = AsphaltDark
                )
            }
        }
    }
}

@Composable
private fun EnvChip(
    label: String,
    active: Boolean,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (active) accent.copy(alpha = 0.28f) else AsphaltElevated,
        modifier = modifier
            .height(48.dp)
            .border(1.2.dp, if (active) accent else Color.Transparent, RoundedCornerShape(8.dp))
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = DisplayFont,
                fontSize = 9.sp,
                color = if (active) accent else TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Automatic gearbox lever: D = forward, N = neutral, R = reverse. */
@Composable
private fun AutoGearSelector(activeGear: Int, onSelectGear: (Int) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AsphaltDark.copy(alpha = 0.78f))
            .padding(6.dp)
    ) {
        listOf("D" to 1, "N" to 0, "R" to -1).forEach { (label, gear) ->
            val selected = if (gear > 0) activeGear > 0 else activeGear == gear
            Button(
                onClick = { if (!selected) onSelectGear(gear) },
                shape = RoundedCornerShape(10.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selected) BajariGold else Color.DarkGray,
                    contentColor = if (selected) AsphaltDark else Color.White
                ),
                modifier = Modifier.size(52.dp).testTag("gear_$label")
            ) {
                Text(label, fontFamily = DisplayFont, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
