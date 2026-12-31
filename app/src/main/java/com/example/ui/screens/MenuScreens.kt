package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AppLanguage
import com.example.game.MISSIONS
import com.example.game.MissionDef
import com.example.game.ResultSummary
import com.example.game.SaveData
import com.example.game.WeatherMode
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

@Composable
fun SplashScreen(progress: Float) {
    val anim by animateFloatAsState(targetValue = progress.coerceIn(0f, 1f), label = "splashProg")
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0908), Color(0xFF1E130D), Color(0xFF0B0A09))
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Image(
                painter = painterResource(id = R.drawable.bajari_mafia_logo),
                contentDescription = "Rajouri Truck Mafia official logo",
                modifier = Modifier.height(190.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "RAJOURI TRUCK MAFIA",
                fontFamily = DisplayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = BajariGold,
                letterSpacing = 3.sp
            )
            Spacer(modifier = Modifier.height(18.dp))
            LinearProgressIndicator(
                progress = { anim },
                modifier = Modifier.width(260.dp).height(6.dp).clip(RoundedCornerShape(4.dp)),
                color = BajariGold,
                trackColor = AsphaltElevated
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Loading Rajouri Valley Map...", fontSize = 12.sp, color = TextMuted)
        }
    }
}

@Composable
fun LoadingScreen(progress: Float, lang: AppLanguage) {
    val anim by animateFloatAsState(targetValue = progress.coerceIn(0f, 1f), label = "loadProg")
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDark.copy(alpha = 0.94f))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.bajari_mafia_logo),
                contentDescription = "Bajari Mafia logo",
                modifier = Modifier.height(145.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = tr(lang, "RAJOURI HIGHWAY READY HO RAHA HAI...", "PREPARING RAJOURI HIGHWAY..."),
                fontFamily = DisplayFont,
                fontSize = 18.sp,
                color = BajariGold
            )
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { anim },
                modifier = Modifier.width(300.dp).height(7.dp).clip(RoundedCornerShape(4.dp)),
                color = BajariGold,
                trackColor = AsphaltElevated
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = tr(
                    lang,
                    "TIP: At night, switch off headlights near police checkposts to avoid detection!",
                    "TIP: Turn off headlights at night near checkposts to lower police detection!"
                ),
                fontSize = 12.sp,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun MainMenuScreen(
    save: SaveData,
    onPlayFreeRoam: () -> Unit,
    onOpenMissions: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenSettings: () -> Unit,
    onExit: () -> Unit
) {
    val lang = save.settings.language
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xD80D0B0A), Color(0x88120F0D), Color(0x28000000))
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        // Top-right player stats chip
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(10.dp))
                .background(AsphaltSurface.copy(alpha = 0.88f))
                .border(1.dp, BajariGold.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = save.currentTruck().name, fontFamily = DisplayFont, color = TextPrimary, fontSize = 13.sp)
            Text(text = "|", color = TextMuted)
            Text(text = formatMoney(save.money), fontFamily = DisplayFont, color = BajariGold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        // Left navigation stack floating over live 3D Rajouri valley
        Column(
            modifier = Modifier.align(Alignment.CenterStart).width(290.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.bajari_mafia_logo),
                contentDescription = "Rajouri Truck Mafia logo",
                modifier = Modifier.height(106.dp),
                contentScale = ContentScale.Fit
            )
            Text(
                text = "RAJOURI TRUCK MAFIA",
                fontFamily = DisplayFont,
                fontSize = 20.sp,
                color = BajariGold,
                letterSpacing = 1.6.sp
            )

            Spacer(modifier = Modifier.height(2.dp))

            MenuPrimaryButton(
                text = tr(lang, "PLAY  •  FREE ROAM", "PLAY  •  FREE ROAM"),
                icon = Icons.Default.PlayArrow,
                accent = BajariGold,
                testTag = "menu_play_button",
                onClick = onPlayFreeRoam
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MenuSecondaryButton(
                    text = tr(lang, "MISSIONS", "MISSIONS"),
                    icon = Icons.Default.Flag,
                    testTag = "menu_missions_button",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenMissions
                )
                MenuSecondaryButton(
                    text = tr(lang, "GARAGE", "GARAGE"),
                    icon = Icons.Default.Build,
                    testTag = "menu_garage_button",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenGarage
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MenuSecondaryButton(
                    text = tr(lang, "SETTINGS", "SETTINGS"),
                    icon = Icons.Default.Settings,
                    testTag = "menu_settings_button",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSettings
                )
                MenuSecondaryButton(
                    text = tr(lang, "EXIT", "EXIT"),
                    icon = Icons.Default.ExitToApp,
                    testTag = "menu_exit_button",
                    modifier = Modifier.weight(1f),
                    onClick = onExit
                )
            }
        }
    }
}

@Composable
private fun MenuPrimaryButton(text: String, icon: ImageVector, accent: Color, testTag: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = AsphaltDark),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag(testTag)
    ) {
        Icon(icon, contentDescription = text, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun MenuSecondaryButton(text: String, icon: ImageVector, testTag: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.2.dp, BajariGold.copy(alpha = 0.55f)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = AsphaltSurface.copy(alpha = 0.85f), contentColor = TextPrimary),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        modifier = modifier.height(48.dp).testTag(testTag)
    ) {
        Icon(icon, contentDescription = text, modifier = Modifier.size(18.dp), tint = BajariGold)
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = text, fontFamily = DisplayFont, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MissionListScreen(
    save: SaveData,
    onBack: () -> Unit,
    onStartMission: (MissionDef) -> Unit,
    onStartFreeRoam: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = save.settings.language

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDark.copy(alpha = 0.90f))
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("missions_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BajariGold)
            }
            Text(
                text = tr(lang, "BAJARI MISSIONS (10)", "BAJARI MISSIONS (10)"),
                fontFamily = DisplayFont,
                fontSize = 22.sp,
                color = BajariGold
            )
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = onStartFreeRoam,
                colors = ButtonDefaults.buttonColors(containerColor = HighwayGo, contentColor = AsphaltDark),
                modifier = Modifier.height(48.dp).testTag("missions_free_roam_button")
            ) {
                Text(tr(lang, "FREE ROAM", "FREE ROAM"), fontFamily = DisplayFont, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(formatMoney(save.money), fontFamily = DisplayFont, color = TextPrimary, fontSize = 16.sp)
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(MISSIONS, key = { it.id }) { m ->
                val done = save.completedMissions.contains(m.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AsphaltSurface)
                        .border(1.dp, if (done) HighwayGo.copy(alpha = 0.7f) else BajariGold.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .clickable { onStartMission(m) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("mission_card_${m.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (done) HighwayGo.copy(alpha = 0.2f) else BajariGold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (done) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Done", tint = HighwayGo)
                        } else {
                            Text("${m.index}", fontFamily = DisplayFont, fontWeight = FontWeight.Bold, color = BajariGold, fontSize = 17.sp)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(tr(lang, m.titleHi, m.titleEn), fontFamily = DisplayFont, fontSize = 15.sp, color = TextPrimary)
                            if (m.startHour >= 19f || m.startHour < 6f) {
                                Icon(Icons.Default.NightsStay, contentDescription = "Night", tint = BajariGold, modifier = Modifier.size(15.dp))
                            }
                            if (m.weather == WeatherMode.RAIN) {
                                Icon(Icons.Default.WaterDrop, contentDescription = "Rain", tint = Color(0xFF5DADE2), modifier = Modifier.size(15.dp))
                            }
                            if (m.startWanted > 0) {
                                Text("★${m.startWanted}", fontSize = 12.sp, color = MafiaCrimson, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(tr(lang, m.descHi, m.descEn), fontSize = 12.sp, color = TextMuted)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(formatMoney(m.reward), fontFamily = DisplayFont, fontSize = 15.sp, color = BajariGold, fontWeight = FontWeight.Bold)
                        Text("${m.timeLimitSec}s • ${m.cargoTons.toInt()}T", fontSize = 11.sp, color = TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun PauseOverlay(
    lang: AppLanguage,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onSettings: () -> Unit,
    onMainMenu: () -> Unit
) {
    BackHandler(onBack = onResume)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB0B0A09))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = AsphaltSurface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .width(360.dp)
                .border(1.5.dp, BajariGold.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.bajari_mafia_logo),
                    contentDescription = "Bajari Mafia logo",
                    modifier = Modifier.height(78.dp),
                    contentScale = ContentScale.Fit
                )
                Text(tr(lang, "GAME RUKA HUA HAI", "PAUSED"), fontFamily = DisplayFont, fontSize = 20.sp, color = BajariGold)
                MenuPrimaryButton(tr(lang, "CONTINUE", "RESUME"), Icons.Default.PlayArrow, BajariGold, "pause_resume_button", onResume)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MenuSecondaryButton(tr(lang, "RESTART", "RESTART"), Icons.Default.LocalShipping, "pause_restart_button", Modifier.weight(1f), onRestart)
                    MenuSecondaryButton(tr(lang, "SETTINGS", "SETTINGS"), Icons.Default.Settings, "pause_settings_button", Modifier.weight(1f), onSettings)
                }
                OutlinedButton(
                    onClick = onMainMenu,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_menu_button")
                ) {
                    Text(tr(lang, "MAIN MENU", "MAIN MENU"), fontFamily = DisplayFont, color = MafiaCrimson)
                }
            }
        }
    }
}

@Composable
fun ResultScreen(
    result: ResultSummary,
    lang: AppLanguage,
    onReplay: () -> Unit,
    onMissions: () -> Unit,
    onGarage: () -> Unit,
    onMenu: () -> Unit
) {
    BackHandler(onBack = onMenu)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD80A0908))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = AsphaltSurface,
            modifier = Modifier
                .width(440.dp)
                .border(2.dp, if (result.victory) HighwayGo else MafiaCrimson, RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = when {
                        result.victory -> tr(lang, "DELIVERY KAAMYAAB!", "MISSION COMPLETE!")
                        result.arrested -> tr(lang, "GIRAFTAAR!", "BUSTED BY POLICE!")
                        else -> tr(lang, "MISSION FAIL", "MISSION FAILED")
                    },
                    fontFamily = DisplayFont,
                    fontSize = 24.sp,
                    color = if (result.victory) HighwayGo else MafiaCrimson
                )
                Text(text = "${result.missionTitle} • ${result.reason}", fontSize = 13.sp, color = TextMuted)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AsphaltElevated)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatLine(tr(lang, "Base Reward", "Base Reward"), formatMoney(result.baseReward), BajariGold)
                    StatLine(tr(lang, "Time Bonus", "Time Bonus"), "+${formatMoney(result.bonus)}", HighwayGo)
                    StatLine(tr(lang, "Damage Penalty", "Damage Penalty"), "-${formatMoney(result.damagePenalty)}", MafiaCrimson)
                    StatLine(tr(lang, "Challan / Fine", "Challan / Fine"), "-${formatMoney(result.finePenalty)}", MafiaCrimson)
                    Spacer(modifier = Modifier.height(4.dp))
                    StatLine(tr(lang, "Net Kamai", "Net Earned"), formatMoney(result.netEarned), if (result.netEarned >= 0) BajariGold else MafiaCrimson)
                    StatLine(tr(lang, "Time Taken", "Time Taken"), "${result.timeTakenSec}s", TextPrimary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onReplay,
                        colors = ButtonDefaults.buttonColors(containerColor = BajariGold, contentColor = AsphaltDark),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("result_replay_button")
                    ) {
                        Text(tr(lang, "REPLAY", "REPLAY"), fontFamily = DisplayFont, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = onMissions, modifier = Modifier.weight(1f).height(48.dp).testTag("result_missions_button")) {
                        Text(tr(lang, "MISSIONS", "MISSIONS"), fontFamily = DisplayFont)
                    }
                    OutlinedButton(onClick = onGarage, modifier = Modifier.weight(1f).height(48.dp).testTag("result_garage_button")) {
                        Text(tr(lang, "GARAGE", "GARAGE"), fontFamily = DisplayFont)
                    }
                }
                OutlinedButton(onClick = onMenu, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_menu_button")) {
                    Text(tr(lang, "MAIN MENU", "MAIN MENU"), fontFamily = DisplayFont, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = TextMuted)
        Text(value, fontFamily = DisplayFont, fontSize = 14.sp, color = color, fontWeight = FontWeight.Bold)
    }
}
