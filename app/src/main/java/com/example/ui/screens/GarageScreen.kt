package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BODY_COLORS
import com.example.game.DecalStyle
import com.example.game.HornSkin
import com.example.game.HornTune
import com.example.game.RoofLightStyle
import com.example.game.SaveData
import com.example.game.TRUCKS
import com.example.game.TruckSpec
import com.example.game.formatMoney
import com.example.game.tr
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.BajariGold
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.HighwayGo
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun GarageScreen(
    save: SaveData,
    onBack: () -> Unit,
    onBuyUpgrade: (String) -> Unit,
    onSelectColor: (Int) -> Unit,
    onBuyOrSelectTruck: (TruckSpec) -> Unit,
    onSelectHornTune: (HornTune) -> Unit,
    onSelectHornSkin: (HornSkin) -> Unit,
    onSelectRoofLight: (RoofLightStyle) -> Unit,
    onSelectDecal: (DecalStyle) -> Unit,
    onOpenCustomizer: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = save.settings.language

    // Right side leaves clear live 3D view of the rotating truck on the left!
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, Color(0x400E0D0C), Color(0xE80E0D0C), Color(0xF50E0D0C))
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Top header bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("garage_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BajariGold)
            }
            Text(
                text = tr(lang, "USTAD GARAGE", "GARAGE"),
                fontFamily = DisplayFont,
                fontSize = 22.sp,
                color = BajariGold
            )
        }

        // Right control panel
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = AsphaltSurface.copy(alpha = 0.94f),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(340.dp)
                .border(1.dp, BajariGold.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(save.currentTruck().name, fontFamily = DisplayFont, fontSize = 16.sp, color = TextPrimary)
                    Text(formatMoney(save.money), fontFamily = DisplayFont, fontSize = 16.sp, color = BajariGold, fontWeight = FontWeight.Bold)
                }

                // Launch full 3D Tata Signa Paint, Decals & Rims Customization Studio
                Button(
                    onClick = onOpenCustomizer,
                    colors = ButtonDefaults.buttonColors(containerColor = BajariGold, contentColor = AsphaltDark),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("garage_open_customizer_button")
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr(lang, "PAINT, DECALS & RIMS STUDIO", "CUSTOMIZE 3D STUDIO"),
                        fontFamily = DisplayFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Truck selector (3 trucks: Tata Signa 4825.TK, Pahadi Dumper 6W, Pir Panjal Hauler 10W)
                Text(tr(lang, "TRUCK CHUNO", "TRUCKS"), fontFamily = DisplayFont, fontSize = 12.sp, color = TextMuted)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    TRUCKS.forEach { truck ->
                        val owned = save.unlockedTruckIds.contains(truck.id)
                        val selected = save.selectedTruckId == truck.id
                        val shortLabel = when (truck.id) {
                            "tata_signa_4825tk" -> "Signa 4825.TK"
                            else -> truck.name.substringBefore(" ")
                        }
                        Column(
                            modifier = Modifier
                                .width(118.dp)
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) BajariGold.copy(alpha = 0.22f) else AsphaltElevated)
                                .border(1.5.dp, if (selected) BajariGold else Color.Transparent, RoundedCornerShape(10.dp))
                                .clickable { onBuyOrSelectTruck(truck) }
                                .padding(8.dp)
                                .testTag("garage_truck_${truck.id}")
                        ) {
                            Text(shortLabel, fontFamily = DisplayFont, fontSize = 12.sp, color = TextPrimary, maxLines = 1)
                            Text("${truck.baseCapacityTons.toInt()}T • ${truck.baseTopSpeedKmh.toInt()}km/h", fontSize = 10.sp, color = TextMuted)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = when {
                                    selected -> tr(lang, "CHALU HAI", "EQUIPPED")
                                    owned -> tr(lang, "USE KARO", "SELECT")
                                    else -> formatMoney(truck.price)
                                },
                                fontFamily = DisplayFont,
                                fontSize = 10.sp,
                                color = if (selected) HighwayGo else BajariGold
                            )
                        }
                    }
                }

                // Body color picker
                Text(tr(lang, "BODY COLOUR", "BODY COLOUR"), fontFamily = DisplayFont, fontSize = 12.sp, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    BODY_COLORS.forEach { opt ->
                        val active = save.bodyColorId == opt.id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF000000 or opt.hex.toLong()))
                                .border(2.5.dp, if (active) Color.White else Color.Transparent, CircleShape)
                                .clickable { onSelectColor(opt.id) }
                                .testTag("garage_color_${opt.id}")
                        ) {
                            if (active) Icon(Icons.Default.Check, contentDescription = opt.name, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // Air Horn Tunes (tap previews horn!)
                Text(tr(lang, "AIR HORN TUNE (Tap to Preview)", "AIR HORN TUNE (Tap to Preview)"), fontFamily = DisplayFont, fontSize = 12.sp, color = TextMuted)
                CustomOptionGrid(
                    items = HornTune.entries.map { tune ->
                        CustomOptionItem(
                            id = tune.name.lowercase(),
                            title = tr(lang, tune.titleHi, tune.titleEn),
                            owned = save.unlockedHornTunes.contains(tune),
                            active = save.selectedHornTune == tune,
                            price = tune.price,
                            showAudioIcon = true,
                            onClick = { onSelectHornTune(tune) }
                        )
                    },
                    activeLabel = tr(lang, "ACTIVE", "ACTIVE"),
                    useLabel = tr(lang, "USE", "USE"),
                    tagPrefix = "garage_horn_tune"
                )

                // Horn Button Skin
                Text(tr(lang, "HORN BUTTON SKIN", "HORN BUTTON SKIN"), fontFamily = DisplayFont, fontSize = 12.sp, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    HornSkin.entries.forEach { skin ->
                        val owned = save.unlockedHornSkins.contains(skin)
                        val active = save.selectedHornSkin == skin
                        val swatchColor = when (skin) {
                            HornSkin.BRASS_CLASSIC -> Color(0xFFD99528)
                            HornSkin.CHROME_HEAVY -> Color(0xFFB8C4D0)
                            HornSkin.MAFIA_GOLD -> Color(0xFFFFCF3F)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) BajariGold.copy(alpha = 0.22f) else AsphaltElevated)
                                .border(1.5.dp, if (active) BajariGold else Color.Transparent, RoundedCornerShape(10.dp))
                                .clickable { onSelectHornSkin(skin) }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("garage_horn_skin_${skin.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(tr(lang, skin.titleHi, skin.titleEn), fontFamily = DisplayFont, fontSize = 10.sp, color = TextPrimary, maxLines = 1)
                            Text(
                                text = when {
                                    active -> "ACTIVE"
                                    owned -> "USE"
                                    else -> formatMoney(skin.price)
                                },
                                fontFamily = DisplayFont,
                                fontSize = 9.sp,
                                color = if (active) HighwayGo else BajariGold
                            )
                        }
                    }
                }

                // Roof Lights (live 3D preview on truck)
                Text(tr(lang, "ROOF LIGHTS", "ROOF LIGHTS"), fontFamily = DisplayFont, fontSize = 12.sp, color = TextMuted)
                CustomOptionGrid(
                    items = RoofLightStyle.entries.map { style ->
                        CustomOptionItem(
                            id = style.name.lowercase(),
                            title = tr(lang, style.titleHi, style.titleEn),
                            owned = save.unlockedRoofLights.contains(style),
                            active = save.selectedRoofLight == style,
                            price = style.price,
                            onClick = { onSelectRoofLight(style) }
                        )
                    },
                    activeLabel = tr(lang, "ACTIVE", "ACTIVE"),
                    useLabel = tr(lang, "USE", "USE"),
                    tagPrefix = "garage_roof_light"
                )

                // Truck Art / Stickers (live 3D preview on truck)
                Text(tr(lang, "TRUCK ART / STICKERS", "TRUCK ART / DECALS"), fontFamily = DisplayFont, fontSize = 12.sp, color = TextMuted)
                CustomOptionGrid(
                    items = DecalStyle.entries.map { decal ->
                        CustomOptionItem(
                            id = decal.name.lowercase(),
                            title = tr(lang, decal.titleHi, decal.titleEn),
                            owned = save.unlockedDecals.contains(decal),
                            active = save.selectedDecal == decal,
                            price = decal.price,
                            onClick = { onSelectDecal(decal) }
                        )
                    },
                    activeLabel = tr(lang, "ACTIVE", "ACTIVE"),
                    useLabel = tr(lang, "USE", "USE"),
                    tagPrefix = "garage_decal"
                )

                // Upgrades: Engine, Brakes, Tyres, Fuel Tank
                Text(tr(lang, "UPGRADES", "UPGRADES"), fontFamily = DisplayFont, fontSize = 12.sp, color = TextMuted)
                UpgradeRow(tr(lang, "Engine Power", "Engine"), save.engineLevel, save.upgradeCost(save.engineLevel), save.money, "engine", onBuyUpgrade)
                UpgradeRow(tr(lang, "Brakes", "Brakes"), save.brakeLevel, save.upgradeCost(save.brakeLevel), save.money, "brake", onBuyUpgrade)
                UpgradeRow(tr(lang, "Tyre Grip", "Tyres"), save.tyreLevel, save.upgradeCost(save.tyreLevel), save.money, "tyre", onBuyUpgrade)
                UpgradeRow(tr(lang, "Diesel Tank", "Fuel Tank"), save.fuelLevel, save.upgradeCost(save.fuelLevel), save.money, "fuel", onBuyUpgrade)
            }
        }
    }
}

private data class CustomOptionItem(
    val id: String,
    val title: String,
    val owned: Boolean,
    val active: Boolean,
    val price: Int,
    val showAudioIcon: Boolean = false,
    val onClick: () -> Unit
)

@Composable
private fun CustomOptionGrid(
    items: List<CustomOptionItem>,
    activeLabel: String,
    useLabel: String,
    tagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        items.chunked(2).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                rowItems.forEach { item ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (item.active) BajariGold.copy(alpha = 0.22f) else AsphaltElevated)
                            .border(1.5.dp, if (item.active) BajariGold else Color.Transparent, RoundedCornerShape(10.dp))
                            .clickable(onClick = item.onClick)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("${tagPrefix}_${item.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontFamily = DisplayFont, fontSize = 11.sp, color = TextPrimary, maxLines = 1)
                            Text(
                                text = when {
                                    item.active -> activeLabel
                                    item.owned -> useLabel
                                    else -> formatMoney(item.price)
                                },
                                fontFamily = DisplayFont,
                                fontSize = 10.sp,
                                color = if (item.active) HighwayGo else BajariGold
                            )
                        }
                        if (item.showAudioIcon) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = item.title,
                                tint = if (item.active) HighwayGo else BajariGold.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun UpgradeRow(
    label: String,
    level: Int,
    cost: Int,
    money: Int,
    kind: String,
    onBuy: (String) -> Unit
) {
    val maxed = level >= 5
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(AsphaltElevated)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("$label  (Lv $level/5)", fontFamily = DisplayFont, fontSize = 13.sp, color = TextPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { level / 5f },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                color = BajariGold,
                trackColor = AsphaltDark
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Button(
            onClick = { onBuy(kind) },
            enabled = !maxed && money >= cost,
            colors = ButtonDefaults.buttonColors(containerColor = BajariGold, contentColor = AsphaltDark),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.height(48.dp).testTag("upgrade_${kind}_button")
        ) {
            Text(if (maxed) "MAX" else formatMoney(cost), fontFamily = DisplayFont, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}
