package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AppLanguage
import com.example.game.ControlMode
import com.example.game.GameSettings
import com.example.game.GraphicsQuality
import com.example.game.tr
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.BajariGold
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.MafiaCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onBack: () -> Unit,
    onUpdate: ((GameSettings) -> GameSettings) -> Unit,
    onResetSave: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = settings.language
    var confirmReset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDark.copy(alpha = 0.94f))
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BajariGold)
            }
            Text(tr(lang, "SETTINGS", "SETTINGS"), fontFamily = DisplayFont, fontSize = 22.sp, color = BajariGold)
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = { confirmReset = true },
                colors = ButtonDefaults.buttonColors(containerColor = MafiaCrimson, contentColor = Color.White),
                modifier = Modifier.height(48.dp).testTag("settings_reset_button")
            ) {
                Text(tr(lang, "RESET SAVE", "RESET SAVE"), fontFamily = DisplayFont, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left Column: Graphics, Performance & Language
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .clip(RoundedCornerShape(14.dp))
                    .background(AsphaltSurface)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionTitle(tr(lang, "GRAPHICS & PERFORMANCE", "GRAPHICS & PERFORMANCE"))
                ChipChoiceRow(
                    label = tr(lang, "Quality", "Quality"),
                    options = GraphicsQuality.entries.map { it.name },
                    selected = settings.graphicsQuality.name,
                    onSelect = { name -> onUpdate { it.copy(graphicsQuality = GraphicsQuality.valueOf(name)) } }
                )
                SliderRow(tr(lang, "View Distance (${settings.viewDistance.toInt()}m)", "View Distance (${settings.viewDistance.toInt()}m)"), settings.viewDistance, 600f..2200f) { v ->
                    onUpdate { it.copy(viewDistance = v) }
                }
                SwitchRow(tr(lang, "Soft Shadows (PCF)", "Soft Shadows (PCF)"), settings.shadowsEnabled) { v -> onUpdate { it.copy(shadowsEnabled = v) } }
                SwitchRow(tr(lang, "Planar Reflections", "Planar Reflections"), settings.planarReflectionsEnabled) { v -> onUpdate { it.copy(planarReflectionsEnabled = v) } }
                SwitchRow(tr(lang, "Volumetric Fog", "Volumetric Fog"), settings.volumetricFogEnabled) { v -> onUpdate { it.copy(volumetricFogEnabled = v) } }
                SwitchRow(tr(lang, "Bloom Glow", "Bloom Glow"), settings.bloomEnabled) { v -> onUpdate { it.copy(bloomEnabled = v) } }
                SwitchRow(tr(lang, "Motion Blur", "Motion Blur"), settings.motionBlurEnabled) { v -> onUpdate { it.copy(motionBlurEnabled = v) } }
                ChipChoiceRow(
                    label = tr(lang, "FPS Limit", "FPS Limit"),
                    options = listOf("30", "60"),
                    selected = settings.fpsLimit.toString(),
                    onSelect = { s -> onUpdate { it.copy(fpsLimit = s.toInt()) } }
                )
                SwitchRow(tr(lang, "FPS Counter dikhao", "Show FPS Counter"), settings.showFps) { v -> onUpdate { it.copy(showFps = v) } }

                SectionTitle(tr(lang, "LANGUAGE & AUDIO", "LANGUAGE & AUDIO"))
                ChipChoiceRow(
                    label = tr(lang, "Bhasha / Language", "Language"),
                    options = listOf("HINGLISH", "ENGLISH"),
                    selected = settings.language.name,
                    onSelect = { s -> onUpdate { it.copy(language = AppLanguage.valueOf(s)) } }
                )
                SliderRow(tr(lang, "SFX Volume (${(settings.sfxVolume * 100).toInt()}%)", "SFX Volume (${(settings.sfxVolume * 100).toInt()}%)"), settings.sfxVolume, 0f..1f) { v ->
                    onUpdate { it.copy(sfxVolume = v) }
                }
                SliderRow(tr(lang, "Ambience/Music (${(settings.musicVolume * 100).toInt()}%)", "Ambience/Music (${(settings.musicVolume * 100).toInt()}%)"), settings.musicVolume, 0f..1f) { v ->
                    onUpdate { it.copy(musicVolume = v) }
                }
            }

            // Right Column: Controls, Layout Customization & Map Attribution
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .clip(RoundedCornerShape(14.dp))
                    .background(AsphaltSurface)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionTitle(tr(lang, "CONTROLS & LAYOUT", "CONTROLS & LAYOUT"))
                ChipChoiceRow(
                    label = tr(lang, "Steering Mode", "Steering Mode"),
                    options = listOf("BUTTONS", "WHEEL", "TILT"),
                    selected = settings.controlMode.name,
                    onSelect = { s -> onUpdate { it.copy(controlMode = ControlMode.valueOf(s)) } }
                )
                SwitchRow(tr(lang, "Manual Gear (R/N/1-5)", "Manual Gear (R/N/1-5)"), settings.manualGear) { v ->
                    onUpdate { it.copy(manualGear = v) }
                }
                SliderRow(tr(lang, "Steering Sensitivity (${"%.1f".format(settings.steeringSensitivity)})", "Steering Sensitivity (${"%.1f".format(settings.steeringSensitivity)})"), settings.steeringSensitivity, 0.6f..1.5f) { v ->
                    onUpdate { it.copy(steeringSensitivity = v) }
                }
                SliderRow(tr(lang, "Button Size (${(settings.controlLayout.scale * 100).toInt()}%)", "Button Size (${(settings.controlLayout.scale * 100).toInt()}%)"), settings.controlLayout.scale, 0.7f..1.35f) { v ->
                    onUpdate { it.copy(controlLayout = it.controlLayout.copy(scale = v)) }
                }
                SliderRow(tr(lang, "Button Opacity (${(settings.controlLayout.opacity * 100).toInt()}%)", "Button Opacity (${(settings.controlLayout.opacity * 100).toInt()}%)"), settings.controlLayout.opacity, 0.35f..1.0f) { v ->
                    onUpdate { it.copy(controlLayout = it.controlLayout.copy(opacity = v)) }
                }
                SliderRow(tr(lang, "Controls Height Offset", "Controls Height Offset"), settings.controlLayout.pedalsOffsetY, -60f..30f) { v ->
                    onUpdate { it.copy(controlLayout = it.controlLayout.copy(pedalsOffsetY = v, steeringOffsetY = v)) }
                }

                Spacer(modifier = Modifier.height(6.dp))
                SectionTitle(tr(lang, "MAP CREDITS", "MAP CREDITS"))
                Text(
                    text = stringResource(id = R.string.map_attribution),
                    fontSize = 11.sp,
                    color = TextMuted,
                    lineHeight = 15.sp
                )
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = AsphaltSurface,
            title = { Text(tr(lang, "Save Reset Karein?", "Reset All Progress?"), fontFamily = DisplayFont, color = BajariGold) },
            text = { Text(tr(lang, "Paise, upgrades aur missions sab reset ho jayenge.", "Money, upgrades, and mission progress will be cleared."), color = TextPrimary) },
            confirmButton = {
                TextButton(onClick = { onResetSave(); confirmReset = false }) {
                    Text(tr(lang, "RESET", "RESET"), color = MafiaCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text(tr(lang, "CANCEL", "CANCEL"), color = TextPrimary)
                }
            }
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, fontFamily = DisplayFont, fontSize = 13.sp, color = BajariGold, letterSpacing = 1.sp)
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, color = TextPrimary)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 12.sp, color = TextMuted)
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = BajariGold, activeTrackColor = BajariGold, inactiveTrackColor = AsphaltElevated)
        )
    }
}

@Composable
private fun ChipChoiceRow(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 12.sp, color = TextMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            options.forEach { opt ->
                val active = opt == selected
                OutlinedButton(
                    onClick = { onSelect(opt) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (active) BajariGold else AsphaltElevated,
                        contentColor = if (active) AsphaltDark else TextPrimary
                    )
                ) {
                    Text(opt, fontFamily = DisplayFont, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
