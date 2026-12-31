package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AppLanguage
import com.example.game.BODY_COLORS
import com.example.game.DecalStyle
import com.example.game.HornSkin
import com.example.game.HornTune
import com.example.game.PaintFinish
import com.example.game.PaintScheme
import com.example.game.RoofLightStyle
import com.example.game.SaveData
import com.example.game.WheelRimStyle
import com.example.game.formatMoney
import com.example.game.tr
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.BajariGold
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.HighwayGo
import com.example.ui.theme.MafiaCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlin.math.cos
import kotlin.math.sin

private enum class CustomizerTab(val titleHi: String, val titleEn: String, val icon: ImageVector, val defaultFocus: Int) {
    PAINT("PAINT", "PAINT", Icons.Default.Palette, 0),
    DECALS("DECALS", "DECALS", Icons.Default.Brush, 1),
    RIMS("RIMS", "RIMS", Icons.Default.RadioButtonChecked, 2),
    EXTRAS("EXTRAS", "EXTRAS", Icons.Default.Tune, 3)
}

@Composable
fun TruckCustomizerScreen(
    save: SaveData,
    onBack: () -> Unit,
    onOrbitDrag: (Float, Float) -> Unit,
    onSetCameraFocus: (Int) -> Unit,
    onSetStudioHour: (Float?) -> Unit,
    onSelectScheme: (PaintScheme) -> Unit,
    onSelectSolidColor: (Int) -> Unit,
    onSelectFinish: (PaintFinish) -> Unit,
    onSelectDecal: (DecalStyle) -> Unit,
    onSelectRim: (WheelRimStyle) -> Unit,
    onSelectRoofLight: (RoofLightStyle) -> Unit,
    onSelectHornSkin: (HornSkin) -> Unit,
    onSelectHornTune: (HornTune) -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = save.settings.language
    var activeTabIdx by remember { mutableIntStateOf(0) }
    var activeFocus by remember { mutableIntStateOf(0) }
    var activeLightIdx by remember { mutableIntStateOf(0) } // 0=DAY, 1=DUSK, 2=NIGHT
    val activeTab = CustomizerTab.entries[activeTabIdx]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.50f to Color(0x180E0D0C),
                        0.66f to Color(0xAA0E0D0C),
                        1.0f to Color(0xF00E0D0C)
                    )
                )
            )
    ) {
        // Left interactive 3D orbit touch canvas leaving the Tata Signa 4825.TK crisp and unobstructed
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onOrbitDrag(dragAmount.x, dragAmount.y)
                    }
                }
                .testTag("customizer_orbit_area")
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Top-left header bar with Back, title & live cash badge
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = AsphaltSurface.copy(alpha = 0.85f),
                        modifier = Modifier.border(1.dp, BajariGold.copy(alpha = 0.5f), CircleShape)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("customizer_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = BajariGold
                            )
                        }
                    }
                    Column {
                        Text(
                            text = tr(lang, "SIGNA 4825 STUDIO", "CUSTOM STUDIO"),
                            fontFamily = DisplayFont,
                            fontSize = 20.sp,
                            color = BajariGold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "${save.currentTruck().name} • ${tr(lang, "Drag karke ghumao", "Drag to orbit 3D")}",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = AsphaltSurface.copy(alpha = 0.88f),
                        modifier = Modifier.border(1.dp, BajariGold.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                    ) {
                        Text(
                            text = formatMoney(save.money),
                            fontFamily = DisplayFont,
                            fontSize = 14.sp,
                            color = BajariGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Studio Lighting pills (DAY / DUSK / NIGHT)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LightingPill(
                        label = "DAY",
                        icon = Icons.Default.WbSunny,
                        selected = activeLightIdx == 0,
                        tag = "studio_light_day",
                        onClick = {
                            activeLightIdx = 0
                            onSetStudioHour(12.25f)
                        }
                    )
                    LightingPill(
                        label = "DUSK",
                        icon = Icons.Default.WbTwilight,
                        selected = activeLightIdx == 1,
                        tag = "studio_light_dusk",
                        onClick = {
                            activeLightIdx = 1
                            onSetStudioHour(17.75f)
                        }
                    )
                    LightingPill(
                        label = "NIGHT",
                        icon = Icons.Default.NightsStay,
                        selected = activeLightIdx == 2,
                        tag = "studio_light_night",
                        onClick = {
                            activeLightIdx = 2
                            onSetStudioHour(22.5f)
                        }
                    )
                }
            }

            // Bottom-left camera focus bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .horizontalScroll(rememberScrollState())
                    .clip(RoundedCornerShape(14.dp))
                    .background(AsphaltSurface.copy(alpha = 0.84f))
                    .border(1.dp, BajariGold.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                val focusItems = listOf(
                    0 to tr(lang, "HERO", "HERO"),
                    1 to tr(lang, "DECALS", "DECALS"),
                    2 to tr(lang, "RIMS", "RIMS"),
                    3 to tr(lang, "FRONT", "FRONT")
                )
                focusItems.forEach { (idx, label) ->
                    val selected = activeFocus == idx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) BajariGold else Color.Transparent)
                            .clickable {
                                activeFocus = idx
                                onSetCameraFocus(idx)
                            }
                            .padding(horizontal = 14.dp)
                            .testTag("studio_focus_${label.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            fontFamily = DisplayFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) AsphaltDark else TextPrimary
                        )
                    }
                }
            }

            // Right Studio Customization Panel
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = AsphaltSurface.copy(alpha = 0.94f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(344.dp)
                    .border(1.2.dp, BajariGold.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Tab bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AsphaltDark.copy(alpha = 0.65f))
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CustomizerTab.entries.forEachIndexed { idx, tab ->
                            val selected = activeTabIdx == idx
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) BajariGold else AsphaltElevated.copy(alpha = 0.55f))
                                    .clickable {
                                        activeTabIdx = idx
                                        activeFocus = tab.defaultFocus
                                        onSetCameraFocus(tab.defaultFocus)
                                    }
                                    .padding(vertical = 4.dp)
                                    .testTag("customizer_tab_${tab.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.titleEn,
                                    tint = if (selected) AsphaltDark else BajariGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = tr(lang, tab.titleHi, tab.titleEn),
                                    fontFamily = DisplayFont,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) AsphaltDark else TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Active tab content
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "customizer_tab_content"
                        ) { tab ->
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                when (tab) {
                                    CustomizerTab.PAINT -> PaintTabContent(
                                        save = save,
                                        lang = lang,
                                        onSelectScheme = onSelectScheme,
                                        onSelectSolidColor = onSelectSolidColor,
                                        onSelectFinish = onSelectFinish
                                    )
                                    CustomizerTab.DECALS -> DecalsTabContent(
                                        save = save,
                                        lang = lang,
                                        onSelectDecal = onSelectDecal
                                    )
                                    CustomizerTab.RIMS -> RimsTabContent(
                                        save = save,
                                        lang = lang,
                                        onSelectRim = onSelectRim
                                    )
                                    CustomizerTab.EXTRAS -> ExtrasTabContent(
                                        save = save,
                                        lang = lang,
                                        onSelectRoofLight = onSelectRoofLight,
                                        onSelectHornSkin = onSelectHornSkin,
                                        onSelectHornTune = onSelectHornTune
                                    )
                                }
                            }
                        }
                    }

                    // Bottom action bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AsphaltDark.copy(alpha = 0.72f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(lang, save.selectedPaintScheme.titleHi, save.selectedPaintScheme.titleEn),
                                fontFamily = DisplayFont,
                                fontSize = 12.sp,
                                color = TextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "${tr(lang, save.selectedDecal.titleHi, save.selectedDecal.titleEn)} • ${tr(lang, save.selectedWheelRim.titleHi, save.selectedWheelRim.titleEn)}",
                                fontSize = 10.sp,
                                color = TextMuted,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onBack,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BajariGold,
                                contentColor = AsphaltDark
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("customizer_done_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr(lang, "DONE", "DONE"), fontFamily = DisplayFont, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LightingPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) BajariGold.copy(alpha = 0.92f) else AsphaltSurface.copy(alpha = 0.80f))
            .border(1.dp, if (selected) BajariGold else TextMuted.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) AsphaltDark else BajariGold,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            fontFamily = DisplayFont,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) AsphaltDark else TextPrimary
        )
    }
}

@Composable
private fun PaintTabContent(
    save: SaveData,
    lang: AppLanguage,
    onSelectScheme: (PaintScheme) -> Unit,
    onSelectSolidColor: (Int) -> Unit,
    onSelectFinish: (PaintFinish) -> Unit
) {
    SectionHeader(tr(lang, "TWO-TONE PAINT SCHEMES", "TWO-TONE PAINT SCHEMES"))
    PaintScheme.entries.chunked(2).forEach { rowItems ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            rowItems.forEach { scheme ->
                val owned = save.unlockedPaintSchemes.contains(scheme)
                val active = save.selectedPaintScheme == scheme
                val cabColor = Color(0xFF000000 or (if (scheme.useCustomSolid) save.currentBodyColor().hex else scheme.cabHex).toLong())
                val bedColor = Color(0xFF000000 or (if (scheme.useCustomSolid) save.currentBodyColor().hex else scheme.bedHex).toLong())
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 68.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) BajariGold.copy(alpha = 0.18f) else AsphaltElevated)
                        .border(1.5.dp, if (active) BajariGold else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable { onSelectScheme(scheme) }
                        .padding(8.dp)
                        .testTag("customizer_scheme_${scheme.name.lowercase()}"),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Dual-tone truck cab + trolley miniature preview swatch
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(0.8.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                    ) {
                        val splitX = size.width * 0.42f
                        drawRect(color = cabColor, topLeft = Offset.Zero, size = Size(splitX, size.height))
                        drawRect(color = bedColor, topLeft = Offset(splitX, 0f), size = Size(size.width - splitX, size.height))
                        // Clearcoat diagonal highlight ribbon
                        drawLine(
                            color = Color.White.copy(alpha = 0.34f),
                            start = Offset(size.width * 0.14f, 0f),
                            end = Offset(size.width * 0.04f, size.height),
                            strokeWidth = 6f
                        )
                        drawLine(
                            color = Color.Black.copy(alpha = 0.35f),
                            start = Offset(splitX, 0f),
                            end = Offset(splitX, size.height),
                            strokeWidth = 2f
                        )
                    }
                    Text(
                        text = tr(lang, scheme.titleHi, scheme.titleEn),
                        fontFamily = DisplayFont,
                        fontSize = 11.sp,
                        color = TextPrimary,
                        maxLines = 1
                    )
                    PriceStatusLabel(owned = owned, active = active, price = scheme.price, money = save.money)
                }
            }
            if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
        }
    }

    SectionHeader(tr(lang, "SOLID CUSTOM COLOUR", "SOLID CUSTOM COLOUR"))
    BODY_COLORS.chunked(4).forEach { rowColors ->
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            rowColors.forEach { opt ->
                val active = save.selectedPaintScheme == PaintScheme.SOLID_CUSTOM && save.bodyColorId == opt.id
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF000000 or opt.hex.toLong()))
                        .border(2.5.dp, if (active) BajariGold else Color.White.copy(alpha = 0.25f), CircleShape)
                        .clickable { onSelectSolidColor(opt.id) }
                        .testTag("customizer_color_${opt.id}")
                ) {
                    if (active) {
                        val tint = if (opt.hex == 0xE8EEF4 || opt.hex == 0xD4AC0D) AsphaltDark else Color.White
                        Icon(Icons.Default.Check, contentDescription = opt.name, tint = tint, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }

    SectionHeader(tr(lang, "PBR PAINT FINISH", "PBR PAINT FINISH"))
    PaintFinish.entries.forEach { finish ->
        val owned = save.unlockedPaintFinishes.contains(finish)
        val active = save.selectedPaintFinish == finish
        val baseCol = Color(
            0xFF000000 or (if (save.selectedPaintScheme.useCustomSolid) save.currentBodyColor().hex else save.selectedPaintScheme.cabHex).toLong()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (active) BajariGold.copy(alpha = 0.18f) else AsphaltElevated)
                .border(1.5.dp, if (active) BajariGold else Color.Transparent, RoundedCornerShape(12.dp))
                .clickable { onSelectFinish(finish) }
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("customizer_finish_${finish.name.lowercase()}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // PBR Material sheen sphere preview
            Canvas(modifier = Modifier.size(34.dp)) {
                val r = size.minDimension * 0.48f
                val hiAlpha = (finish.clearcoat * 0.72f + finish.metallic * 0.25f).coerceIn(0.10f, 0.90f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = hiAlpha), baseCol, Color.Black.copy(alpha = 0.85f)),
                        center = Offset(size.width * 0.34f, size.height * 0.32f),
                        radius = r * 1.45f
                    ),
                    radius = r
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(tr(lang, finish.titleHi, finish.titleEn), fontFamily = DisplayFont, fontSize = 12.sp, color = TextPrimary)
                Text(
                    text = "Clearcoat ${(finish.clearcoat * 100).toInt()}% • Rough ${(finish.roughness * 100).toInt()}%",
                    fontSize = 10.sp,
                    color = TextMuted
                )
            }
            PriceStatusLabel(owned = owned, active = active, price = finish.price, money = save.money)
        }
    }
}

@Composable
private fun DecalsTabContent(
    save: SaveData,
    lang: AppLanguage,
    onSelectDecal: (DecalStyle) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MafiaCrimson.copy(alpha = 0.16f))
            .border(1.dp, MafiaCrimson.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = BajariGold, modifier = Modifier.size(16.dp))
        Text(
            text = tr(lang, "Trolley sides aur Cab visor par live apply hoga!", "Applies live to trolley sides & cab visor!"),
            fontSize = 10.sp,
            color = TextPrimary
        )
    }

    SectionHeader(tr(lang, "RAJOURI MAFIA DECALS", "RAJOURI MAFIA DECALS"))
    DecalStyle.entries.forEach { decal ->
        val owned = save.unlockedDecals.contains(decal)
        val active = save.selectedDecal == decal
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (active) BajariGold.copy(alpha = 0.18f) else AsphaltElevated)
                .border(1.5.dp, if (active) BajariGold else Color.Transparent, RoundedCornerShape(12.dp))
                .clickable { onSelectDecal(decal) }
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("customizer_decal_${decal.name.lowercase()}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DecalPreviewStrip(decal = decal, modifier = Modifier.width(68.dp).height(34.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tr(lang, decal.titleHi, decal.titleEn), fontFamily = DisplayFont, fontSize = 12.sp, color = TextPrimary)
                val sub = when (decal) {
                    DecalStyle.NONE -> tr(lang, "Saaf factory look", "Clean factory finish")
                    DecalStyle.GOLD_RIBBON -> tr(lang, "Golden highway ribbon", "Classic gold side stripe")
                    DecalStyle.CRIMSON_CHEVRON -> tr(lang, "Laal hazard stripes", "Racing red chevrons")
                    DecalStyle.MOUNTAIN_CROWN -> tr(lang, "Pir Panjal art livery", "Pahadi heritage trim")
                    DecalStyle.RAJOURI_MAFIA_KING -> tr(lang, "Crimson + Gold King crown", "Boss crown + cab banner")
                    DecalStyle.BAJARI_DON_ART -> tr(lang, "Amber V-stripes + Don badge", "Gold & black crusher livery")
                    DecalStyle.MIDNIGHT_VIPER -> tr(lang, "Twin stealth neon fangs", "Neon red & black viper")
                }
                Text(sub, fontSize = 10.sp, color = TextMuted, maxLines = 1)
            }
            PriceStatusLabel(owned = owned, active = active, price = decal.price, money = save.money)
        }
    }
}

@Composable
private fun DecalPreviewStrip(decal: DecalStyle, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF1A1E24))
            .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(7.dp))
    ) {
        val w = size.width
        val h = size.height
        when (decal) {
            DecalStyle.NONE -> {
                drawLine(Color(0xFF3E4550), Offset(6f, h / 2), Offset(w - 6f, h / 2), strokeWidth = 2f)
            }
            DecalStyle.GOLD_RIBBON -> {
                drawRect(Color(0xFFD4AC0D), Offset(0f, h * 0.36f), Size(w, h * 0.22f))
                drawRect(Color(0xFFF7DC6F), Offset(0f, h * 0.64f), Size(w, h * 0.08f))
            }
            DecalStyle.CRIMSON_CHEVRON -> {
                for (i in 0..3) {
                    val x = i * (w * 0.26f)
                    val p = Path().apply {
                        moveTo(x, h)
                        lineTo(x + 12f, 0f)
                        lineTo(x + 22f, 0f)
                        lineTo(x + 10f, h)
                        close()
                    }
                    drawPath(p, color = if (i % 2 == 0) Color(0xFFD63031) else Color(0xFFF5B041))
                }
            }
            DecalStyle.MOUNTAIN_CROWN -> {
                val p = Path().apply {
                    moveTo(0f, h)
                    lineTo(w * 0.26f, h * 0.28f)
                    lineTo(w * 0.48f, h * 0.62f)
                    lineTo(w * 0.72f, h * 0.20f)
                    lineTo(w, h)
                    close()
                }
                drawPath(p, Color(0xFFE67E22))
                drawRect(Color(0xFFF5B041), Offset(0f, h * 0.76f), Size(w, h * 0.14f))
            }
            DecalStyle.RAJOURI_MAFIA_KING -> {
                drawRect(Color(0xFFD63031), Offset(0f, h * 0.14f), Size(w, h * 0.26f))
                drawRect(Color(0xFFF5B041), Offset(0f, h * 0.48f), Size(w, h * 0.16f))
                val crown = Path().apply {
                    moveTo(w * 0.30f, h * 0.90f)
                    lineTo(w * 0.36f, h * 0.56f)
                    lineTo(w * 0.50f, h * 0.76f)
                    lineTo(w * 0.64f, h * 0.56f)
                    lineTo(w * 0.70f, h * 0.90f)
                    close()
                }
                drawPath(crown, Color(0xFFFFD166))
            }
            DecalStyle.BAJARI_DON_ART -> {
                drawRect(Color(0xFF14161A), Offset.Zero, size)
                val v1 = Path().apply {
                    moveTo(0f, h * 0.2f); lineTo(w * 0.5f, h * 0.85f); lineTo(w, h * 0.2f)
                    lineTo(w, h * 0.45f); lineTo(w * 0.5f, h); lineTo(0f, h * 0.45f); close()
                }
                drawPath(v1, Color(0xFFE67E22))
                drawRect(Color(0xFFF5B041), Offset(w * 0.32f, h * 0.14f), Size(w * 0.36f, h * 0.18f))
            }
            DecalStyle.MIDNIGHT_VIPER -> {
                drawRect(Color(0xFF0E1014), Offset.Zero, size)
                drawLine(Color(0xFFFF3838), Offset(0f, h * 0.32f), Offset(w, h * 0.32f), strokeWidth = 5f)
                drawLine(Color(0xFFF5B041), Offset(0f, h * 0.58f), Offset(w * 0.78f, h * 0.58f), strokeWidth = 4f)
                val fang = Path().apply {
                    moveTo(w * 0.74f, h * 0.15f)
                    lineTo(w * 0.96f, h * 0.5f)
                    lineTo(w * 0.74f, h * 0.85f)
                    close()
                }
                drawPath(fang, Color(0xFFFF3838))
            }
        }
    }
}

@Composable
private fun RimsTabContent(
    save: SaveData,
    lang: AppLanguage,
    onSelectRim: (WheelRimStyle) -> Unit
) {
    SectionHeader(tr(lang, "HEAVY-DUTY ALLOY RIMS", "HEAVY-DUTY ALLOY RIMS"))
    WheelRimStyle.entries.forEach { rim ->
        val owned = save.unlockedWheelRims.contains(rim)
        val active = save.selectedWheelRim == rim
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 66.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (active) BajariGold.copy(alpha = 0.18f) else AsphaltElevated)
                .border(1.5.dp, if (active) BajariGold else Color.Transparent, RoundedCornerShape(12.dp))
                .clickable { onSelectRim(rim) }
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("customizer_rim_${rim.name.lowercase()}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WheelRimPreview(rim = rim, modifier = Modifier.size(48.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tr(lang, rim.titleHi, rim.titleEn), fontFamily = DisplayFont, fontSize = 13.sp, color = TextPrimary)
                val finishTag = if (rim.showBeadlock) tr(lang, "Beadlock Ring • 10-Wheel", "Beadlock • Forged") else tr(lang, "Classic OEM Chrome", "OEM Mirror Chrome")
                Text(finishTag, fontSize = 10.sp, color = TextMuted)
                Text(
                    text = "Metal ${(rim.metallic * 100).toInt()}% • Sheen ${((1f - rim.roughness) * 100).toInt()}%",
                    fontSize = 9.sp,
                    color = BajariGold.copy(alpha = 0.85f)
                )
            }
            PriceStatusLabel(owned = owned, active = active, price = rim.price, money = save.money)
        }
    }
}

@Composable
private fun WheelRimPreview(rim: WheelRimStyle, modifier: Modifier = Modifier) {
    val rimColor = Color(0xFF000000 or rim.rimHex.toLong())
    val accentColor = Color(0xFF000000 or rim.accentHex.toLong())
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val outerR = size.minDimension * 0.48f
        val rimR = outerR * 0.68f
        // Tyre rubber
        drawCircle(color = Color(0xFF1A1C20), radius = outerR, center = c)
        drawCircle(color = Color(0xFF282B31), radius = outerR * 0.86f, center = c, style = Stroke(width = 3f))
        // Rim dish
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.35f), rimColor, Color.Black.copy(alpha = 0.65f)),
                center = Offset(c.x - rimR * 0.28f, c.y - rimR * 0.28f),
                radius = rimR * 1.4f
            ),
            radius = rimR,
            center = c
        )
        // Beadlock accent ring & bolts
        if (rim.showBeadlock) {
            drawCircle(color = accentColor, radius = rimR * 0.90f, center = c, style = Stroke(width = 4.5f))
            for (i in 0 until 8) {
                val a = (i * Math.PI * 2.0 / 8.0).toFloat()
                drawCircle(
                    color = Color.White.copy(alpha = 0.72f),
                    radius = 1.6f,
                    center = Offset(c.x + cos(a) * rimR * 0.90f, c.y + sin(a) * rimR * 0.90f)
                )
            }
        }
        // 6 forged spokes
        for (i in 0 until 6) {
            val a = (i * Math.PI * 2.0 / 6.0).toFloat()
            drawLine(
                color = if (rim.showBeadlock) Color.Black.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.35f),
                start = Offset(c.x + cos(a) * rimR * 0.26f, c.y + sin(a) * rimR * 0.26f),
                end = Offset(c.x + cos(a) * rimR * 0.72f, c.y + sin(a) * rimR * 0.72f),
                strokeWidth = 3.2f
            )
        }
        // Heavy center axle hub
        drawCircle(color = accentColor, radius = rimR * 0.28f, center = c)
        drawCircle(color = Color.White.copy(alpha = 0.45f), radius = rimR * 0.12f, center = c)
    }
}

@Composable
private fun ExtrasTabContent(
    save: SaveData,
    lang: AppLanguage,
    onSelectRoofLight: (RoofLightStyle) -> Unit,
    onSelectHornSkin: (HornSkin) -> Unit,
    onSelectHornTune: (HornTune) -> Unit
) {
    SectionHeader(tr(lang, "ROOF LIGHT BARS", "ROOF LIGHT BARS"))
    RoofLightStyle.entries.chunked(2).forEach { rowItems ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            rowItems.forEach { style ->
                val owned = save.unlockedRoofLights.contains(style)
                val active = save.selectedRoofLight == style
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) BajariGold.copy(alpha = 0.2f) else AsphaltElevated)
                        .border(1.5.dp, if (active) BajariGold else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { onSelectRoofLight(style) }
                        .padding(8.dp)
                        .testTag("customizer_roof_${style.name.lowercase()}")
                ) {
                    Text(tr(lang, style.titleHi, style.titleEn), fontFamily = DisplayFont, fontSize = 11.sp, color = TextPrimary, maxLines = 1)
                    PriceStatusLabel(owned = owned, active = active, price = style.price, money = save.money)
                }
            }
            if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
        }
    }

    SectionHeader(tr(lang, "HORN BUTTON SKIN", "HORN BUTTON SKIN"))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        HornSkin.entries.forEach { skin ->
            val owned = save.unlockedHornSkins.contains(skin)
            val active = save.selectedHornSkin == skin
            val swatch = when (skin) {
                HornSkin.BRASS_CLASSIC -> Color(0xFFD99528)
                HornSkin.CHROME_HEAVY -> Color(0xFFB8C4D0)
                HornSkin.MAFIA_GOLD -> Color(0xFFFFCF3F)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) BajariGold.copy(alpha = 0.2f) else AsphaltElevated)
                    .border(1.5.dp, if (active) BajariGold else Color.Transparent, RoundedCornerShape(10.dp))
                    .clickable { onSelectHornSkin(skin) }
                    .padding(6.dp)
                    .testTag("customizer_horn_skin_${skin.name.lowercase()}")
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(tr(lang, skin.titleHi, skin.titleEn), fontFamily = DisplayFont, fontSize = 10.sp, color = TextPrimary, maxLines = 1)
                PriceStatusLabel(owned = owned, active = active, price = skin.price, money = save.money)
            }
        }
    }

    SectionHeader(tr(lang, "AIR HORN TUNES (Tap to Preview)", "AIR HORN TUNES (Tap to Preview)"))
    HornTune.entries.forEach { tune ->
        val owned = save.unlockedHornTunes.contains(tune)
        val active = save.selectedHornTune == tune
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (active) BajariGold.copy(alpha = 0.2f) else AsphaltElevated)
                .border(1.5.dp, if (active) BajariGold else Color.Transparent, RoundedCornerShape(10.dp))
                .clickable { onSelectHornTune(tune) }
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("customizer_horn_tune_${tune.name.lowercase()}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.VolumeUp,
                contentDescription = tune.titleEn,
                tint = if (active) HighwayGo else BajariGold,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = tr(lang, tune.titleHi, tune.titleEn),
                fontFamily = DisplayFont,
                fontSize = 12.sp,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            PriceStatusLabel(owned = owned, active = active, price = tune.price, money = save.money)
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontFamily = DisplayFont,
        fontSize = 11.sp,
        color = BajariGold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun PriceStatusLabel(owned: Boolean, active: Boolean, price: Int, money: Int) {
    val (label, col) = when {
        active -> "EQUIPPED" to HighwayGo
        owned -> "APPLY" to BajariGold
        money >= price -> formatMoney(price) to BajariGold
        else -> formatMoney(price) to MafiaCrimson
    }
    Text(
        text = label,
        fontFamily = DisplayFont,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = col,
        maxLines = 1
    )
}
