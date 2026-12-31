package com.example.game

enum class ScreenRoute {
    SPLASH,
    MAIN_MENU,
    MISSIONS,
    GARAGE,
    CUSTOMIZER,
    SETTINGS,
    LOADING,
    PLAYING,
    PAUSED,
    RESULT
}

enum class ControlMode {
    BUTTONS,
    WHEEL,
    TILT
}

enum class CameraMode {
    CHASE,
    CABIN,
    BONNET,
    TOP
}

enum class GraphicsQuality {
    LOW,
    MEDIUM,
    HIGH
}

enum class WeatherMode {
    CLEAR,
    FOG,
    RAIN
}

enum class AppLanguage {
    HINGLISH,
    ENGLISH
}

enum class MissionType {
    TIMED_DELIVERY,
    NIGHT_RUN,
    OVERLOAD_RISK,
    POLICE_ESCAPE,
    FRAGILE_LOAD,
    FREE_ROAM
}

data class TruckSpec(
    val id: String,
    val name: String,
    val nameHi: String,
    val price: Int,
    val baseTopSpeedKmh: Float,
    val baseAccel: Float,
    val baseBrake: Float,
    val baseCapacityTons: Float,
    val baseFuelLiters: Float,
    val glbFile: String
)

val TRUCKS = listOf(
    TruckSpec(
        id = "tata_signa_4825tk",
        name = "Tata Signa 4825.TK",
        nameHi = "Tata Signa 4825.TK",
        price = 0,
        baseTopSpeedKmh = 76f,
        baseAccel = 4.4f,
        baseBrake = 10.8f,
        baseCapacityTons = 28f,
        baseFuelLiters = 190f,
        glbFile = "models/tata_signa_4825tk.glb"
    ),
    TruckSpec(
        id = "rajouri_6w",
        name = "Pahadi Dumper 6W",
        nameHi = "Pahadi Dumper 6W",
        price = 0,
        baseTopSpeedKmh = 68f,
        baseAccel = 3.2f,
        baseBrake = 8.5f,
        baseCapacityTons = 12f,
        baseFuelLiters = 110f,
        glbFile = "models/truck_dumper.glb"
    ),
    TruckSpec(
        id = "pir_panjal_10w",
        name = "Pir Panjal Hauler 10W",
        nameHi = "Pir Panjal Hauler 10W",
        price = 45000,
        baseTopSpeedKmh = 74f,
        baseAccel = 4.1f,
        baseBrake = 10.2f,
        baseCapacityTons = 20f,
        baseFuelLiters = 160f,
        glbFile = "models/truck_beast.glb"
    )
)

data class BodyColorOption(val id: Int, val name: String, val hex: Int)

val BODY_COLORS = listOf(
    BodyColorOption(0, "Bajari Blue", 0x1F6FC4),
    BodyColorOption(1, "Highway Saffron", 0xE67E22),
    BodyColorOption(2, "Mafia Crimson", 0xC0392B),
    BodyColorOption(3, "Valley Green", 0x1E8449),
    BodyColorOption(4, "Rajouri Gold", 0xD4AC0D),
    BodyColorOption(5, "Obsidian Steel", 0x34495E),
    BodyColorOption(6, "Pearl White", 0xE8EEF4),
    BodyColorOption(7, "Midnight Black", 0x181B20)
)

enum class PaintScheme(
    val titleHi: String,
    val titleEn: String,
    val price: Int,
    val useCustomSolid: Boolean,
    val cabHex: Int,
    val bedHex: Int
) {
    SIGNA_OEM_WHITE_BLUE("Signa White/Blue", "Signa OEM W/B", 0, false, 0xF2F5F8, 0x1693D4),
    SOLID_CUSTOM("Solid Color", "Solid Color", 0, true, 0x1F6FC4, 0x1F6FC4),
    DUAL_GOLD_BLACK("Gold & Black", "Gold & Black", 1800, false, 0x1C2026, 0xD4AC0D),
    HIGHWAY_FIRE("Mafia Fire", "Highway Fire", 2400, false, 0xB82520, 0xE67E22),
    RAJOURI_ROYAL("Rajouri Royal", "Royal Navy", 2800, false, 0x152B4F, 0xF1C40F),
    FOREST_KING("Pir Panjal", "Forest Gold", 2200, false, 0x195A36, 0xC88A2E),
    ARMY_STEALTH("Olive Tactical", "Tactical Olive", 2500, false, 0x4E5A3E, 0x2F353C),
    PEARL_BLUE("Snow & Blue", "Pearl & Blue", 2000, false, 0xE8EEF4, 0x1F6FC4)
}

enum class PaintFinish(
    val titleHi: String,
    val titleEn: String,
    val price: Int,
    val clearcoat: Float,
    val clearcoatRough: Float,
    val roughness: Float,
    val metallic: Float
) {
    GLOSS_CLEARCOAT("Clearcoat Gloss", "Gloss Coat", 0, 1.0f, 0.05f, 0.22f, 0.36f),
    METALLIC_SATIN("Metallic Satin", "Metallic Satin", 1400, 0.55f, 0.20f, 0.34f, 0.68f),
    MATTE_STEALTH("Stealth Matte", "Stealth Matte", 1600, 0.08f, 0.42f, 0.72f, 0.20f)
}

enum class WheelRimStyle(
    val titleHi: String,
    val titleEn: String,
    val price: Int,
    val rimHex: Int,
    val accentHex: Int,
    val metallic: Float,
    val roughness: Float,
    val showBeadlock: Boolean
) {
    CHROME_CLASSIC("Chrome Steel", "Chrome Steel", 0, 0xC6CED6, 0x252A30, 0.94f, 0.10f, false),
    MATTE_BEADLOCK("Black Beadlock", "Black Beadlock", 1800, 0x1D2127, 0xD4AC0D, 0.45f, 0.56f, true),
    MAFIA_GOLD_FORGED("Mafia Gold", "Gold Forged", 3200, 0xD9A426, 0x1A1D22, 0.92f, 0.16f, true),
    CRIMSON_SPORT_LIP("Crimson Alloy", "Crimson Alloy", 2600, 0x262B32, 0xD63031, 0.80f, 0.22f, true),
    BRUSHED_TITANIUM("Titanium Heavy", "Titanium HD", 2200, 0x7E8C9B, 0xF5F7FA, 0.88f, 0.24f, true)
}

enum class HornTune(val titleHi: String, val titleEn: String, val price: Int) {
    CLASSIC_TRIPLE("Classic 3-Pipe", "Classic 3-Pipe", 0),
    HIGHWAY_CHORD("Rajouri Melody", "Highway Melody", 1800),
    DUAL_BASS("Sher Bass", "Deep Bass", 2500),
    SHARIF_FANFARE("Pahadi Fanfare", "Mountain Fanfare", 3500)
}

enum class HornSkin(val titleHi: String, val titleEn: String, val price: Int) {
    BRASS_CLASSIC("Brass", "Brass", 0),
    CHROME_HEAVY("Chrome", "Chrome", 1600),
    MAFIA_GOLD("Royal Gold", "Royal Gold", 3000)
}

enum class RoofLightStyle(val titleHi: String, val titleEn: String, val price: Int) {
    NONE("Standard", "Standard", 0),
    AMBER_CROWN("Amber Bar", "Amber Bar", 2200),
    CHROME_FLOODS("Highway Floods", "Roof Floods", 3800),
    FESTIVE_LEDS("Mafia Glow", "Crown Glow", 5000)
}

enum class DecalStyle(val titleHi: String, val titleEn: String, val price: Int) {
    NONE("Clean", "Clean", 0),
    GOLD_RIBBON("Gold Trim", "Gold Trim", 1500),
    CRIMSON_CHEVRON("Red Stripes", "Red Stripes", 2200),
    MOUNTAIN_CROWN("Pir Panjal Art", "Valley Livery", 3200),
    RAJOURI_MAFIA_KING("Rajouri Mafia", "Rajouri Mafia", 3800),
    BAJARI_DON_ART("Bajari Don", "Bajari Don", 3400),
    MIDNIGHT_VIPER("Mafia Viper", "Stealth Viper", 4200)
}

data class MissionDef(
    val id: String,
    val index: Int,
    val titleEn: String,
    val titleHi: String,
    val descEn: String,
    val descHi: String,
    val type: MissionType,
    val startPointId: String,
    val targetPointId: String,
    val reward: Int,
    val timeLimitSec: Int,
    val cargoTons: Float,
    val startHour: Float,
    val weather: WeatherMode,
    val startWanted: Int,
    val difficulty: Int
)

val MISSIONS = listOf(
    MissionDef("m1", 1, "First Bajri Load", "Pehli Bajri Trip", "Deliver gravel from the river crusher to Rajouri Chowk.", "River crusher se Rajouri Chowk tak bajri pahunchao.", MissionType.TIMED_DELIVERY, "crusher", "rajouri_chowk", 5000, 110, 8f, 10.5f, WeatherMode.CLEAR, 0, 1),
    MissionDef("m2", 2, "Bridge Supply Run", "Pul Ki Supply", "Bring fresh bajri across the bend to the bridge site.", "Nadi mod se pul construction site tak bajri lao.", MissionType.TIMED_DELIVERY, "rajouri_chowk", "bridge_site", 6500, 115, 10f, 13.5f, WeatherMode.CLEAR, 0, 1),
    MissionDef("m3", 3, "Highway Fog Run", "Dhund Mein Supply", "Visibility is low in Rajouri fog. Deliver carefully.", "Gehri dhund mein samhal kar depot tak maal pahunchao.", MissionType.FRAGILE_LOAD, "crusher", "petrol_yard", 8000, 135, 10f, 7.0f, WeatherMode.FOG, 0, 2),
    MissionDef("m4", 4, "Midnight Bajri", "Raat Ka Khel", "Night run! Turn headlights off near nakas to stay unseen.", "Raat ko delivery! Naka ke paas light band karke bacho.", MissionType.NIGHT_RUN, "rajouri_chowk", "pahad_basti", 11000, 130, 12f, 22.5f, WeatherMode.CLEAR, 0, 2),
    MissionDef("m5", 5, "Overload Express", "Overload Risk", "Heavy 16-ton load! Slow braking on slopes. Huge payout.", "16 ton bhaari bajri! Brake dheere lagte hain, inaam bada.", MissionType.OVERLOAD_RISK, "crusher", "north_bypass", 14500, 145, 16f, 16.0f, WeatherMode.CLEAR, 1, 3),
    MissionDef("m6", 6, "Monsoon Slide", "Baarish Ka Khatra", "Heavy rain makes roads slick. Keep gravel intact!", "Baarish mein sadak phislan bhari hai, aaram se chalao!", MissionType.FRAGILE_LOAD, "bridge_site", "border_yard", 16000, 160, 11f, 17.5f, WeatherMode.RAIN, 0, 3),
    MissionDef("m7", 7, "Naka Breakout", "Naka Se Faraar", "Police spotted your illegal load! Lose them on dirt tracks.", "Police peeche lag gayi hai! Kachche raste se nikal bhaago.", MissionType.POLICE_ESCAPE, "petrol_yard", "dirt_4", 18500, 135, 12f, 19.0f, WeatherMode.FOG, 2, 4),
    MissionDef("m8", 8, "Stormy Night Haul", "Toofani Raat", "Rainy night run through two police checkposts.", "Baarish bhari raat aur do police nakas ko paar karo.", MissionType.NIGHT_RUN, "crusher", "old_market", 22000, 170, 14f, 23.5f, WeatherMode.RAIN, 1, 4),
    MissionDef("m9", 9, "Kingpin Overload", "Bajari Kingpin", "Massive 19-ton haul under 3-star police chase!", "19 ton maal aur 3-star police chase — himmat hai toh chalao!", MissionType.OVERLOAD_RISK, "rajouri_chowk", "border_yard", 28000, 165, 19f, 20.5f, WeatherMode.FOG, 3, 5),
    MissionDef("m10", 10, "Rajouri Mafia Finale", "Rajouri Mafia Boss", "Survive the ultimate night storm blockade run!", "Aakhiri jung! Toofani raat mein blockade tod kar bhaago.", MissionType.POLICE_ESCAPE, "crusher", "old_market", 40000, 190, 18f, 0.5f, WeatherMode.RAIN, 4, 5)
)

data class ControlLayout(
    val scale: Float = 1.0f,
    val opacity: Float = 0.85f,
    val steeringOffsetX: Float = 0f,
    val steeringOffsetY: Float = 0f,
    val pedalsOffsetX: Float = 0f,
    val pedalsOffsetY: Float = 0f
)

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val viewDistance: Float = 1200f,
    val shadowsEnabled: Boolean = true,
    val bloomEnabled: Boolean = true,
    val motionBlurEnabled: Boolean = true,
    val planarReflectionsEnabled: Boolean = true,
    val volumetricFogEnabled: Boolean = true,
    val fpsLimit: Int = 60,
    val showFps: Boolean = true,
    val musicVolume: Float = 0.5f,
    val sfxVolume: Float = 0.85f,
    val steeringSensitivity: Float = 1.0f,
    val controlMode: ControlMode = ControlMode.WHEEL,
    val manualGear: Boolean = true,
    val language: AppLanguage = AppLanguage.HINGLISH,
    val controlLayout: ControlLayout = ControlLayout()
)

data class SaveData(
    val money: Int = 12000,
    val selectedTruckId: String = "tata_signa_4825tk",
    val unlockedTruckIds: Set<String> = setOf("tata_signa_4825tk", "rajouri_6w"),
    val engineLevel: Int = 1,
    val brakeLevel: Int = 1,
    val tyreLevel: Int = 1,
    val fuelLevel: Int = 1,
    val bodyColorId: Int = 0,
    val selectedPaintScheme: PaintScheme = PaintScheme.SIGNA_OEM_WHITE_BLUE,
    val unlockedPaintSchemes: Set<PaintScheme> = setOf(PaintScheme.SIGNA_OEM_WHITE_BLUE, PaintScheme.SOLID_CUSTOM, PaintScheme.DUAL_GOLD_BLACK),
    val selectedPaintFinish: PaintFinish = PaintFinish.GLOSS_CLEARCOAT,
    val unlockedPaintFinishes: Set<PaintFinish> = setOf(PaintFinish.GLOSS_CLEARCOAT),
    val selectedWheelRim: WheelRimStyle = WheelRimStyle.CHROME_CLASSIC,
    val unlockedWheelRims: Set<WheelRimStyle> = setOf(WheelRimStyle.CHROME_CLASSIC),
    val selectedHornTune: HornTune = HornTune.CLASSIC_TRIPLE,
    val unlockedHornTunes: Set<HornTune> = setOf(HornTune.CLASSIC_TRIPLE),
    val selectedHornSkin: HornSkin = HornSkin.BRASS_CLASSIC,
    val unlockedHornSkins: Set<HornSkin> = setOf(HornSkin.BRASS_CLASSIC),
    val selectedRoofLight: RoofLightStyle = RoofLightStyle.NONE,
    val unlockedRoofLights: Set<RoofLightStyle> = setOf(RoofLightStyle.NONE),
    val selectedDecal: DecalStyle = DecalStyle.NONE,
    val unlockedDecals: Set<DecalStyle> = setOf(DecalStyle.NONE),
    val completedMissions: Set<String> = emptySet(),
    val bestTimes: Map<String, Int> = emptyMap(),
    val totalEarnings: Int = 0,
    val settings: GameSettings = GameSettings()
) {
    fun currentTruck(): TruckSpec = TRUCKS.firstOrNull { it.id == selectedTruckId } ?: TRUCKS.first()
    fun currentBodyColor(): BodyColorOption = BODY_COLORS.firstOrNull { it.id == bodyColorId } ?: BODY_COLORS.first()
    fun upgradeCost(level: Int): Int = when (level) {
        1 -> 4500
        2 -> 9000
        3 -> 16000
        4 -> 26000
        else -> 0
    }
}

data class MinimapBlip(val x: Float, val z: Float, val kind: Int) // 0=target, 1=police, 2=checkpost, 3=fuel, 4=dhaba, 5=garage

data class CheckpostPrompt(
    val checkpostId: String,
    val name: String,
    val fine: Int,
    val hasOverload: Boolean
)

data class ServicePrompt(
    val type: String, // "fuel", "dhaba", "garage", "crusher"
    val label: String,
    val cost: Int
)

data class ResultSummary(
    val victory: Boolean,
    val arrested: Boolean,
    val missionTitle: String,
    val reason: String,
    val baseReward: Int,
    val bonus: Int,
    val finePenalty: Int,
    val damagePenalty: Int,
    val netEarned: Int,
    val timeTakenSec: Int,
    val missionId: String?
)

data class HudState(
    val speedKmh: Int = 0,
    val gearLabel: String = "1",
    val gearInt: Int = 1,
    val rpm: Float = 0.2f,
    val throttleLevel: Float = 0f,
    val brakeLevel: Float = 0f,
    val airPressureBar: Float = 8.8f,
    val airAppliedBar: Float = 0f,
    val steeringWheelDeg: Float = 0f,
    val shifting: Boolean = false,
    val shiftBlockedPulse: Int = 0,
    val fuelPct: Float = 1f,
    val damagePct: Float = 0f,
    val cargoPct: Float = 0f,
    val cargoTons: Float = 0f,
    val money: Int = 12000,
    val clockText: String = "10:30",
    val clockHour: Float = 10.5f,
    val timePhaseLabel: String = "DAY",
    val autoTimeCycle: Boolean = true,
    val fastTimeCycle: Boolean = false,
    val wetnessPct: Int = 0,
    val roadGripPct: Int = 90,
    val isNight: Boolean = false,
    val weather: WeatherMode = WeatherMode.CLEAR,
    val wantedStars: Int = 0,
    val wantedEscaping: Boolean = false,
    val escapeProgress: Float = 0f,
    val offroad: Boolean = false,
    val headlightsOn: Boolean = true,
    val handbrakeOn: Boolean = false,
    val hornActive: Boolean = false,
    val hornSkin: HornSkin = HornSkin.BRASS_CLASSIC,
    val isFreeRoam: Boolean = true,
    val bedTipping: Boolean = false,
    val wipersOn: Boolean = false,
    val mirrorsEnabled: Boolean = true,
    val cameraMode: CameraMode = CameraMode.CHASE,
    val missionTitle: String = "Free Roam",
    val missionObjective: String = "Rajouri explore karo",
    val missionTimerSec: Int = -1,
    val distanceToTargetM: Int = -1,
    val fps: Int = 60,
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerYawRad: Float = 0f,
    val targetX: Float? = null,
    val targetZ: Float? = null,
    val blips: List<MinimapBlip> = emptyList(),
    val slowMoActive: Boolean = false,
    val checkpostPrompt: CheckpostPrompt? = null,
    val servicePrompt: ServicePrompt? = null,
    val toastMessage: String? = null
)

fun tr(lang: AppLanguage, hi: String, en: String): String =
    if (lang == AppLanguage.HINGLISH) hi else en

fun formatMoney(amount: Int): String = "₹%,d".format(amount)
