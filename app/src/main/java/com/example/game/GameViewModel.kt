package com.example.game

import android.app.Application
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.engine.EngineCallbacks
import com.example.engine.GameRenderer
import com.example.engine.MapData
import com.example.engine.PhysicsStepEvent
import com.example.engine.TrafficAndPoliceManager
import com.example.engine.TrafficPoliceResult
import com.example.engine.TruckAppearance
import com.example.engine.TruckPhysics
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

class GameViewModel(application: Application) : AndroidViewModel(application), EngineCallbacks {
    private val saveManager = SaveManager(application)
    val mapData: MapData = MapData.loadFromAssets(application)
    val soundEngine = SoundEngine(application)
    val renderer = GameRenderer(application, mapData, this)

    private val _save = MutableStateFlow(saveManager.load())
    val save: StateFlow<SaveData> = _save.asStateFlow()

    private val _route = MutableStateFlow(ScreenRoute.SPLASH)
    val route: StateFlow<ScreenRoute> = _route.asStateFlow()

    private val _hud = MutableStateFlow(HudState())
    val hud: StateFlow<HudState> = _hud.asStateFlow()

    private val _result = MutableStateFlow<ResultSummary?>(null)
    val result: StateFlow<ResultSummary?> = _result.asStateFlow()

    private val _loadingProgress = MutableStateFlow(0f)
    val loadingProgress: StateFlow<Float> = _loadingProgress.asStateFlow()

    private var activeMission: MissionDef? = null
    private var missionElapsedSec = 0f
    private var finesAccrued = 0
    private var worldReady = false
    private var toastClearTimer = 0f
    private var pendingServiceType: String? = null
    private var lastReportedGear = 1
    private var shiftBlockedPulse = 0
    private var pendingDeliveryMission: MissionDef? = null

    init {
        applySaveToRenderer(_save.value)
        soundEngine.start()
        renderer.onTipComplete = {
            viewModelScope.launch {
                val dm = pendingDeliveryMission ?: return@launch
                pendingDeliveryMission = null
                val lang = _save.value.settings.language
                finishRun(true, false, tr(lang, "Bajri time par pahunch gayi!", "Delivery complete!"), dm)
            }
        }

        // Quick atmospheric splash sequence -> Main Menu
        viewModelScope.launch {
            for (i in 1..20) {
                delay(70)
                _loadingProgress.value = i / 20f
            }
            if (_route.value == ScreenRoute.SPLASH) {
                navigateTo(ScreenRoute.MAIN_MENU)
            }
        }
    }

    private fun hexToRgb(hex: Int): FloatArray = floatArrayOf(
        ((hex shr 16) and 0xFF) / 255f,
        ((hex shr 8) and 0xFF) / 255f,
        (hex and 0xFF) / 255f
    )

    private fun applySaveToRenderer(data: SaveData) {
        renderer.settings = data.settings
        renderer.engineLevelCache = data.engineLevel
        renderer.brakeLevelCache = data.brakeLevel
        renderer.tyreLevelCache = data.tyreLevel
        renderer.fuelLevelCache = data.fuelLevel
        renderer.pendingTruckSpec = data.currentTruck()
        val solidHex = data.currentBodyColor().hex
        renderer.pendingBodyColorHex = solidHex
        val scheme = data.selectedPaintScheme
        val finish = data.selectedPaintFinish
        val rim = data.selectedWheelRim
        val cabHex = if (scheme.useCustomSolid) solidHex else scheme.cabHex
        val bedHex = if (scheme.useCustomSolid) solidHex else scheme.bedHex
        renderer.pendingAppearance = TruckAppearance(
            cabColor = hexToRgb(cabHex),
            bedColor = hexToRgb(bedHex),
            rimColor = hexToRgb(rim.rimHex),
            rimAccentColor = hexToRgb(rim.accentHex),
            paintMetallic = finish.metallic,
            paintRoughness = finish.roughness,
            paintClearcoat = finish.clearcoat,
            paintClearcoatRough = finish.clearcoatRough,
            rimMetallic = rim.metallic,
            rimRoughness = rim.roughness,
            showBeadlock = rim.showBeadlock
        )
        renderer.selectedRoofLight = data.selectedRoofLight
        renderer.selectedDecal = data.selectedDecal
        soundEngine.hornTune = data.selectedHornTune
        soundEngine.sfxVolume = data.settings.sfxVolume
        soundEngine.musicVolume = data.settings.musicVolume
    }

    fun navigateTo(target: ScreenRoute) {
        _route.value = target
        renderer.activeRoute = target
        soundEngine.engineActive = (target == ScreenRoute.PLAYING)
        if (target == ScreenRoute.CUSTOMIZER) {
            renderer.lookYawOffset = 0f
            renderer.lookPitchOffset = 0f
            renderer.customizerFocus = 0
        }
        if (target != ScreenRoute.PLAYING) {
            soundEngine.throttleLoad = 0f
            soundEngine.hornOn = false
            soundEngine.reverseBeepOn = false
            stopHornVibration(withReleaseTick = false)
            _hud.update { it.copy(hornActive = false) }
            soundEngine.sirenOn = false
            soundEngine.isRaining = false
            renderer.input.throttle = false
            renderer.input.brake = false
            renderer.input.left = false
            renderer.input.right = false
            renderer.input.handbrake = false
            renderer.input.horn = false
        }
    }

    fun startFreeRoam() {
        activeMission = null
        pendingDeliveryMission = null
        missionElapsedSec = 0f
        finesAccrued = 0
        viewModelScope.launch {
            navigateTo(ScreenRoute.LOADING)
            _loadingProgress.value = 0.25f
            renderer.pendingFreeRoam = true
            delay(400)
            _loadingProgress.value = 0.7f
            delay(350)
            _loadingProgress.value = 1f
            navigateTo(ScreenRoute.PLAYING)
        }
    }

    fun startMission(mission: MissionDef) {
        activeMission = mission
        pendingDeliveryMission = null
        missionElapsedSec = 0f
        finesAccrued = 0
        viewModelScope.launch {
            navigateTo(ScreenRoute.LOADING)
            _loadingProgress.value = 0.2f
            renderer.pendingStartMission = mission
            delay(450)
            _loadingProgress.value = 0.72f
            delay(400)
            _loadingProgress.value = 1f
            navigateTo(ScreenRoute.PLAYING)
        }
    }

    fun restartCurrentRun() {
        val m = activeMission
        if (m != null) startMission(m) else startFreeRoam()
    }

    fun cycleCamera() {
        val next = when (renderer.cameraMode) {
            CameraMode.CHASE -> CameraMode.CABIN
            CameraMode.CABIN -> CameraMode.BONNET
            CameraMode.BONNET -> CameraMode.TOP
            CameraMode.TOP -> CameraMode.CHASE
        }
        renderer.cameraMode = next
        renderer.lookYawOffset = 0f
        renderer.lookPitchOffset = 0f
        _hud.update { it.copy(cameraMode = next) }
    }

    fun toggleHeadlights() {
        renderer.truck.headlightsOn = !renderer.truck.headlightsOn
        _hud.update { it.copy(headlightsOn = renderer.truck.headlightsOn) }
    }

    fun toggleWipers() {
        renderer.wipersManualOn = !renderer.wipersManualOn
        _hud.update { it.copy(wipersOn = renderer.wipersManualOn) }
    }

    fun toggleMirrors() {
        renderer.mirrorsEnabled = !renderer.mirrorsEnabled
        _hud.update { it.copy(mirrorsEnabled = renderer.mirrorsEnabled) }
    }

    fun recenterCabinView() {
        renderer.lookYawOffset = 0f
        renderer.lookPitchOffset = 0f
    }

    fun shiftManualGear(delta: Int) {
        renderer.input.manualGearShiftDelta = delta
    }

    fun selectGear(targetGear: Int) {
        renderer.input.targetGearRequest = targetGear.coerceIn(-1, 5)
    }

    fun setHorn(on: Boolean) {
        val wasOn = renderer.input.horn
        renderer.input.horn = on
        soundEngine.hornOn = on
        if (on && !wasOn) {
            startHornVibration()
        } else if (!on && wasOn) {
            stopHornVibration(withReleaseTick = true)
        }
        _hud.update { it.copy(hornActive = on) }
    }

    fun handleCheckpostPayFine() {
        val prompt = _hud.value.checkpostPrompt ?: return
        val fine = if (prompt.hasOverload) prompt.fine + 1500 else prompt.fine
        finesAccrued += fine
        val updated = _save.value.copy(money = (_save.value.money - fine).coerceAtLeast(0))
        persistSave(updated)
        renderer.trafficAndPolice.clearCheckpost(prompt.checkpostId)
        renderer.trafficAndPolice.wantedStars = 0
        soundEngine.playChime()
        showToast(tr(updated.settings.language, "Challan bhara: ${formatMoney(fine)}", "Fine paid: ${formatMoney(fine)}"))
        _hud.update { it.copy(checkpostPrompt = null, money = updated.money) }
    }

    fun handleCheckpostRunAway() {
        val prompt = _hud.value.checkpostPrompt ?: return
        renderer.trafficAndPolice.clearCheckpost(prompt.checkpostId)
        renderer.trafficAndPolice.addWanted(if (prompt.hasOverload) 2 else 1)
        showToast(tr(_save.value.settings.language, "Naka tod kar bhaag gaye! Police peeche!", "Broke checkpost! Police pursuing!"))
        _hud.update { it.copy(checkpostPrompt = null) }
    }

    fun handleServiceAction() {
        val sp = _hud.value.servicePrompt ?: return
        val cur = _save.value
        val lang = cur.settings.language
        when (sp.type) {
            "fuel" -> {
                if (cur.money >= sp.cost) {
                    renderer.truck.fuelLiters = renderer.truck.maxFuelLiters
                    persistSave(cur.copy(money = cur.money - sp.cost))
                    soundEngine.playChime()
                    showToast(tr(lang, "Diesel tank full!", "Diesel refilled!"))
                } else showToast(tr(lang, "Paise kam hain!", "Not enough money!"))
            }
            "dhaba" -> {
                if (cur.money >= sp.cost) {
                    renderer.truck.damage = (renderer.truck.damage - 35f).coerceAtLeast(0f)
                    renderer.trafficAndPolice.wantedStars = (renderer.trafficAndPolice.wantedStars - 1).coerceAtLeast(0)
                    persistSave(cur.copy(money = cur.money - sp.cost))
                    soundEngine.playChime()
                    showToast(tr(lang, "Chai-nashta! Thakaan door, garmi kam.", "Refreshment complete! Minor repairs done."))
                } else showToast(tr(lang, "Paise kam hain!", "Not enough money!"))
            }
            "garage" -> {
                if (cur.money >= sp.cost) {
                    renderer.truck.damage = 0f
                    persistSave(cur.copy(money = cur.money - sp.cost))
                    soundEngine.playChime()
                    showToast(tr(lang, "Truck poora repair ho gaya!", "Truck fully repaired!"))
                } else showToast(tr(lang, "Paise kam hain!", "Not enough money!"))
            }
            "crusher" -> {
                renderer.truck.cargoTons = renderer.truck.maxCapacityTons
                renderer.truck.cargoIntegrity = 100f
                soundEngine.playChime()
                showToast(tr(lang, "Bajri load ho gayi! (${renderer.truck.cargoTons.roundToInt()}T)", "Gravel loaded! (${renderer.truck.cargoTons.roundToInt()}T)"))
            }
        }
    }

    fun buyUpgrade(kind: String) {
        val cur = _save.value
        val level = when (kind) {
            "engine" -> cur.engineLevel
            "brake" -> cur.brakeLevel
            "tyre" -> cur.tyreLevel
            "fuel" -> cur.fuelLevel
            else -> 5
        }
        val cost = cur.upgradeCost(level)
        if (level >= 5 || cur.money < cost) return
        val next = when (kind) {
            "engine" -> cur.copy(money = cur.money - cost, engineLevel = level + 1)
            "brake" -> cur.copy(money = cur.money - cost, brakeLevel = level + 1)
            "tyre" -> cur.copy(money = cur.money - cost, tyreLevel = level + 1)
            "fuel" -> cur.copy(money = cur.money - cost, fuelLevel = level + 1)
            else -> cur
        }
        soundEngine.playChime()
        persistSave(next)
    }

    fun selectBodyColor(colorId: Int) {
        val next = _save.value.copy(
            bodyColorId = colorId.coerceIn(0, BODY_COLORS.lastIndex),
            selectedPaintScheme = PaintScheme.SOLID_CUSTOM
        )
        persistSave(next)
    }

    fun selectOrBuyPaintScheme(scheme: PaintScheme) {
        val cur = _save.value
        if (cur.unlockedPaintSchemes.contains(scheme)) {
            persistSave(cur.copy(selectedPaintScheme = scheme))
        } else if (cur.money >= scheme.price) {
            persistSave(
                cur.copy(
                    money = cur.money - scheme.price,
                    unlockedPaintSchemes = cur.unlockedPaintSchemes + scheme,
                    selectedPaintScheme = scheme
                )
            )
            soundEngine.playChime()
        }
    }

    fun selectOrBuyPaintFinish(finish: PaintFinish) {
        val cur = _save.value
        if (cur.unlockedPaintFinishes.contains(finish)) {
            persistSave(cur.copy(selectedPaintFinish = finish))
        } else if (cur.money >= finish.price) {
            persistSave(
                cur.copy(
                    money = cur.money - finish.price,
                    unlockedPaintFinishes = cur.unlockedPaintFinishes + finish,
                    selectedPaintFinish = finish
                )
            )
            soundEngine.playChime()
        }
    }

    fun selectOrBuyWheelRim(rim: WheelRimStyle) {
        val cur = _save.value
        if (cur.unlockedWheelRims.contains(rim)) {
            persistSave(cur.copy(selectedWheelRim = rim))
        } else if (cur.money >= rim.price) {
            persistSave(
                cur.copy(
                    money = cur.money - rim.price,
                    unlockedWheelRims = cur.unlockedWheelRims + rim,
                    selectedWheelRim = rim
                )
            )
            soundEngine.playChime()
        }
    }

    fun setCustomizerFocus(focus: Int) {
        renderer.customizerFocus = focus.coerceIn(0, 3)
        renderer.lookYawOffset = 0f
        renderer.lookPitchOffset = 0f
    }

    fun setStudioLightingHour(hour: Float?) {
        renderer.studioHourOverride = hour
    }

    fun selectOrBuyHornTune(tune: HornTune) {
        val cur = _save.value
        if (cur.unlockedHornTunes.contains(tune)) {
            persistSave(cur.copy(selectedHornTune = tune))
            soundEngine.previewHorn(0.95f)
        } else if (cur.money >= tune.price) {
            persistSave(
                cur.copy(
                    money = cur.money - tune.price,
                    unlockedHornTunes = cur.unlockedHornTunes + tune,
                    selectedHornTune = tune
                )
            )
            soundEngine.playChime()
            soundEngine.previewHorn(1.05f)
        }
    }

    fun selectOrBuyHornSkin(skin: HornSkin) {
        val cur = _save.value
        if (cur.unlockedHornSkins.contains(skin)) {
            persistSave(cur.copy(selectedHornSkin = skin))
        } else if (cur.money >= skin.price) {
            persistSave(
                cur.copy(
                    money = cur.money - skin.price,
                    unlockedHornSkins = cur.unlockedHornSkins + skin,
                    selectedHornSkin = skin
                )
            )
            soundEngine.playChime()
        }
    }

    fun selectOrBuyRoofLight(style: RoofLightStyle) {
        val cur = _save.value
        if (cur.unlockedRoofLights.contains(style)) {
            persistSave(cur.copy(selectedRoofLight = style))
        } else if (cur.money >= style.price) {
            persistSave(
                cur.copy(
                    money = cur.money - style.price,
                    unlockedRoofLights = cur.unlockedRoofLights + style,
                    selectedRoofLight = style
                )
            )
            soundEngine.playChime()
        }
    }

    fun selectOrBuyDecal(style: DecalStyle) {
        val cur = _save.value
        if (cur.unlockedDecals.contains(style)) {
            persistSave(cur.copy(selectedDecal = style))
        } else if (cur.money >= style.price) {
            persistSave(
                cur.copy(
                    money = cur.money - style.price,
                    unlockedDecals = cur.unlockedDecals + style,
                    selectedDecal = style
                )
            )
            soundEngine.playChime()
        }
    }

    fun cycleTimeOfDay() {
        val h = renderer.clockHour
        val next = when {
            h < 15f -> 17.75f // Sunset / Dusk
            h < 19.2f -> 22.5f // Night
            else -> 6.35f // Dawn
        }
        setTimeHour(next)
    }

    fun setTimeHour(hour: Float) {
        val wrapped = ((hour % 24f) + 24f) % 24f
        renderer.clockHour = wrapped
        val nowNight = wrapped < 6.2f || wrapped >= 18.6f
        renderer.truck.headlightsOn = nowNight || renderer.weather != WeatherMode.CLEAR
        val phase = timePhaseLabel(wrapped)
        _hud.update {
            it.copy(
                clockHour = wrapped,
                isNight = nowNight,
                timePhaseLabel = phase,
                headlightsOn = renderer.truck.headlightsOn
            )
        }
    }

    fun cycleWeather() {
        val next = when (renderer.weather) {
            WeatherMode.CLEAR -> WeatherMode.FOG
            WeatherMode.FOG -> WeatherMode.RAIN
            WeatherMode.RAIN -> WeatherMode.CLEAR
        }
        setWeather(next)
    }

    fun setWeather(mode: WeatherMode) {
        renderer.weather = mode
        soundEngine.isRaining = (mode == WeatherMode.RAIN)
        if (mode != WeatherMode.CLEAR) {
            renderer.truck.headlightsOn = true
        }
        val lang = _save.value.settings.language
        val label = when (mode) {
            WeatherMode.CLEAR -> tr(lang, "Mausam: Saaf (Dry Road)", "Weather: Clear (High Grip)")
            WeatherMode.FOG -> tr(lang, "Mausam: Dhund (Fog / Damp)", "Weather: Fog (Damp Road)")
            WeatherMode.RAIN -> tr(lang, "Mausam: Baarish (Slick Road)", "Weather: Rain (Low Grip)")
        }
        showToast(label)
        _hud.update { it.copy(weather = mode, headlightsOn = renderer.truck.headlightsOn) }
    }

    fun toggleAutoTimeCycle() {
        renderer.autoTimeCycle = !renderer.autoTimeCycle
        _hud.update { it.copy(autoTimeCycle = renderer.autoTimeCycle) }
    }

    fun toggleFastTimeCycle() {
        renderer.fastTimeCycle = !renderer.fastTimeCycle
        if (renderer.fastTimeCycle) renderer.autoTimeCycle = true
        _hud.update { it.copy(fastTimeCycle = renderer.fastTimeCycle, autoTimeCycle = renderer.autoTimeCycle) }
    }

    private fun timePhaseLabel(hour: Float): String = when {
        hour in 5.2f..7.5f -> "DAWN"
        hour in 7.5f..16.5f -> "DAY"
        hour in 16.5f..19.2f -> "DUSK"
        else -> "NIGHT"
    }

    fun buyOrSelectTruck(spec: TruckSpec) {
        val cur = _save.value
        if (cur.unlockedTruckIds.contains(spec.id)) {
            persistSave(cur.copy(selectedTruckId = spec.id))
            soundEngine.playChime()
        } else if (cur.money >= spec.price) {
            persistSave(
                cur.copy(
                    money = cur.money - spec.price,
                    unlockedTruckIds = cur.unlockedTruckIds + spec.id,
                    selectedTruckId = spec.id
                )
            )
            soundEngine.playChime()
        }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val next = _save.value.copy(settings = transform(_save.value.settings))
        persistSave(next)
    }

    fun resetSave() {
        val fresh = saveManager.reset()
        _save.value = fresh
        applySaveToRenderer(fresh)
    }

    private fun persistSave(data: SaveData) {
        _save.value = data
        saveManager.save(data)
        applySaveToRenderer(data)
    }

    private fun showToast(msg: String) {
        toastClearTimer = 3.0f
        _hud.update { it.copy(toastMessage = msg) }
    }

    override fun onWorldReady() {
        worldReady = true
    }

    override fun onHudTick(
        truck: TruckPhysics,
        police: TrafficAndPoliceManager,
        clockHour: Float,
        fps: Int,
        trafficResult: TrafficPoliceResult,
        physicsEvent: PhysicsStepEvent
    ) {
        if (_route.value != ScreenRoute.PLAYING) return

        val lang = _save.value.settings.language
        val m = activeMission
        missionElapsedSec += 0.08f
        if (toastClearTimer > 0f) {
            toastClearTimer -= 0.08f
            if (toastClearTimer <= 0f) _hud.update { it.copy(toastMessage = null) }
        }

        // Update SoundPool diesel engine revving, throttle load, horn & SFX feedback
        soundEngine.rpm = truck.rpm
        soundEngine.throttleLoad = if (renderer.input.throttle) 1.0f else if (abs(truck.speedMs) > 0.5f && renderer.input.brake) 0.2f else 0.0f
        soundEngine.reverseBeepOn = (truck.gear == -1 && truck.speedMs < -0.1f && !truck.isTipping)
        soundEngine.sirenOn = police.wantedStars > 0
        soundEngine.isRaining = renderer.weather == WeatherMode.RAIN
        if (physicsEvent.airBrakeHissIntensity > 0.05f) {
            soundEngine.playAirBrakeHiss(physicsEvent.airBrakeHissIntensity)
        }
        if (physicsEvent.hitSolid && physicsEvent.hardCrashIntensity > 0.25f) {
            soundEngine.playCrash(physicsEvent.hardCrashIntensity)
            vibrateLight(physicsEvent.hardCrashIntensity)
        }
        if (truck.gear != lastReportedGear) {
            lastReportedGear = truck.gear
            soundEngine.onGearChanged(truck.gear)
            vibrateGearClick(blocked = false)
        }
        physicsEvent.shiftBlockedMsg?.let { code ->
            shiftBlockedPulse++
            vibrateGearClick(blocked = true)
            val msg = when (code) {
                "UNSAFE_REVERSE" -> tr(lang, "Pehle BRAKE lagao! Chalte hue R gear mana hai.", "Stop first! Unsafe to shift into Reverse.")
                "UNSAFE_FORWARD" -> tr(lang, "Pehle roko! Reverse se seedhe forward gear mana hai.", "Slow down before shifting forward.")
                else -> tr(lang, "Speed zyada hai! Pehle brake lagao phir gear ghattao.", "Too fast for this gear! Brake first.")
            }
            showToast(msg)
        }
        if (trafficResult.collidedWithVehicle) {
            soundEngine.playCrash(0.6f)
            vibrateLight(0.6f)
        }
        if (trafficResult.hornAlertedPolice) {
            showToast(tr(lang, "Horn sun kar naka police alert ho gayi!", "Checkpost police heard your horn!"))
        }
        if (trafficResult.ranCheckpost) {
            showToast(tr(lang, "Checkpost tod diya! +Wanted Star", "Ran checkpost! +Wanted Star"))
        }
        if (trafficResult.escaped) {
            soundEngine.playChime()
            showToast(tr(lang, "Shabaash! Police se bach nikle!", "Escaped the police!"))
        }

        // Check landmark proximity for service prompt
        var servicePrompt: ServicePrompt? = null
        if (truck.speedKmh() < 18f) {
            for (lm in mapData.landmarks) {
                val d = hypot(truck.x - lm.x, truck.z - lm.z)
                if (d < lm.radius) {
                    servicePrompt = when (lm.type) {
                        "fuel" -> ServicePrompt("fuel", tr(lang, "Diesel Bharo", "Refill Diesel"), 650)
                        "dhaba" -> ServicePrompt("dhaba", tr(lang, "Dhaba Break", "Dhaba Stop"), 400)
                        "garage" -> ServicePrompt("garage", tr(lang, "Repair Truck", "Repair Truck"), 900)
                        "crusher" -> ServicePrompt("crusher", tr(lang, "Bajri Load Karo", "Load Gravel"), 0)
                        else -> null
                    }
                    break
                }
            }
        }
        pendingServiceType = servicePrompt?.type

        // Mission target & completion checks
        val targetPt = m?.let { md -> mapData.missionPoints.firstOrNull { it.id == md.targetPointId } }
        val distToTarget = targetPt?.let { hypot(truck.x - it.x, truck.z - it.z).roundToInt() } ?: -1
        val timerLeft = m?.let { (it.timeLimitSec - missionElapsedSec).toInt() } ?: -1

        // Check fail / arrest / win conditions
        if (trafficResult.arrested) {
            finishRun(false, true, tr(lang, "Police ne pakad liya!", "Arrested by police!"), m)
            return
        }
        if (truck.damage >= 100f) {
            finishRun(false, false, tr(lang, "Truck toot gaya!", "Truck totaled!"), m)
            return
        }
        if (truck.fuelLiters <= 0.05f && abs(truck.speedMs) < 0.3f) {
            finishRun(false, false, tr(lang, "Diesel khatam ho gaya!", "Out of diesel!"), m)
            return
        }
        if (m != null && timerLeft <= 0 && pendingDeliveryMission == null) {
            finishRun(false, false, tr(lang, "Waqt khatam ho gaya!", "Time ran out!"), m)
            return
        }
        if (m != null && targetPt != null && distToTarget <= targetPt.radius + 6f && pendingDeliveryMission == null) {
            if (m.type == MissionType.POLICE_ESCAPE && police.wantedStars > 0) {
                showToast(tr(lang, "Pehle police se bacho!", "Lose the police first!"))
            } else {
                // Trigger animated hydraulic dump-bed tipping before showing victory screen!
                pendingDeliveryMission = m
                soundEngine.playAirBrakeHiss(0.95f)
                soundEngine.playChime()
                showToast(tr(lang, "Bajri unload ho rahi hai...", "Unloading gravel..."))
                renderer.pendingStartTip = true
            }
        }

        // Minimap blips
        val blips = ArrayList<MinimapBlip>()
        targetPt?.let { blips.add(MinimapBlip(it.x, it.z, 0)) }
        police.policeUnits.filter { it.active }.forEach { blips.add(MinimapBlip(it.x, it.z, 1)) }
        mapData.checkposts.forEach { blips.add(MinimapBlip(it.x, it.z, 2)) }
        mapData.landmarks.forEach {
            val k = when (it.type) { "fuel" -> 3; "dhaba" -> 4; "garage" -> 5; else -> 0 }
            if (it.type != "crusher") blips.add(MinimapBlip(it.x, it.z, k))
        }

        val hh = clockHour.toInt().coerceIn(0, 23)
        val mm = ((clockHour - hh) * 60f).toInt().coerceIn(0, 59)
        val clockStr = "%02d:%02d".format(hh, mm)
        val isNight = clockHour < 6f || clockHour >= 19.2f

        _hud.value = HudState(
            speedKmh = truck.speedKmh().roundToInt(),
            gearLabel = truck.gearLabel(),
            gearInt = truck.gear,
            rpm = truck.rpm,
            throttleLevel = truck.throttleLevel,
            brakeLevel = truck.brakeLevel,
            airPressureBar = truck.airBrakePressureBar,
            airAppliedBar = truck.airBrakeAppliedBar,
            steeringWheelDeg = Math.toDegrees(truck.steerAngleRad.toDouble()).toFloat(),
            shifting = truck.shiftBlendTimer > 0f,
            shiftBlockedPulse = shiftBlockedPulse,
            fuelPct = (truck.fuelLiters / truck.maxFuelLiters.coerceAtLeast(1f)).coerceIn(0f, 1f),
            damagePct = (truck.damage / 100f).coerceIn(0f, 1f),
            cargoPct = (truck.cargoIntegrity / 100f).coerceIn(0f, 1f),
            cargoTons = truck.cargoTons,
            money = _save.value.money,
            clockText = clockStr,
            clockHour = clockHour,
            timePhaseLabel = timePhaseLabel(clockHour),
            autoTimeCycle = renderer.autoTimeCycle,
            fastTimeCycle = renderer.fastTimeCycle,
            wetnessPct = (renderer.weatherWetness * 100f).roundToInt().coerceIn(0, 100),
            roadGripPct = truck.currentGripPct,
            isNight = isNight,
            weather = renderer.weather,
            wantedStars = police.wantedStars,
            wantedEscaping = police.isEscaping,
            escapeProgress = police.escapeProgress,
            offroad = truck.offroad,
            headlightsOn = truck.headlightsOn,
            handbrakeOn = renderer.input.handbrake,
            hornActive = renderer.input.horn,
            hornSkin = _save.value.selectedHornSkin,
            isFreeRoam = (m == null),
            bedTipping = truck.isTipping,
            wipersOn = renderer.wipersManualOn,
            mirrorsEnabled = renderer.mirrorsEnabled,
            cameraMode = renderer.cameraMode,
            missionTitle = m?.let { tr(lang, it.titleHi, it.titleEn) } ?: tr(lang, "Free Roam", "Free Roam"),
            missionObjective = m?.let { tr(lang, it.descHi, it.descEn) } ?: tr(lang, "Rajouri explore karo • Naka se bacho", "Explore Rajouri • Avoid checkposts"),
            missionTimerSec = timerLeft,
            distanceToTargetM = distToTarget,
            fps = fps,
            playerX = truck.x,
            playerZ = truck.z,
            playerYawRad = truck.yawRad,
            targetX = targetPt?.x,
            targetZ = targetPt?.z,
            blips = blips,
            slowMoActive = truck.slowMoTimer > 0f,
            checkpostPrompt = trafficResult.checkpostPrompt,
            servicePrompt = servicePrompt,
            toastMessage = _hud.value.toastMessage
        )
    }

    private fun finishRun(victory: Boolean, arrested: Boolean, reason: String, m: MissionDef?) {
        val cur = _save.value
        val lang = cur.settings.language
        val baseReward = if (victory) (m?.reward ?: 0) else 0
        val bonus = if (victory && m != null) {
            val left = (m.timeLimitSec - missionElapsedSec).coerceAtLeast(0f).toInt()
            left * 35
        } else 0
        val dmgPenalty = if (victory) (renderer.truck.damage * 20f).roundToInt() else 0
        val arrestPenalty = if (arrested) 2500 else 0
        val totalPenalty = finesAccrued + arrestPenalty
        val net = (baseReward + bonus - dmgPenalty - totalPenalty)
        val newMoney = (cur.money + net).coerceAtLeast(0)

        val newCompleted = if (victory && m != null) cur.completedMissions + m.id else cur.completedMissions
        val newBest = cur.bestTimes.toMutableMap()
        if (victory && m != null) {
            val t = missionElapsedSec.roundToInt()
            val prev = newBest[m.id]
            if (prev == null || t < prev) newBest[m.id] = t
        }
        persistSave(
            cur.copy(
                money = newMoney,
                completedMissions = newCompleted,
                bestTimes = newBest,
                totalEarnings = if (net > 0) cur.totalEarnings + net else cur.totalEarnings
            )
        )
        if (victory) soundEngine.playChime() else soundEngine.playCrash(0.9f)
        _result.value = ResultSummary(
            victory = victory,
            arrested = arrested,
            missionTitle = m?.let { tr(lang, it.titleHi, it.titleEn) } ?: tr(lang, "Free Roam", "Free Roam"),
            reason = reason,
            baseReward = baseReward,
            bonus = bonus,
            finePenalty = totalPenalty,
            damagePenalty = dmgPenalty,
            netEarned = net,
            timeTakenSec = missionElapsedSec.roundToInt(),
            missionId = m?.id
        )
        navigateTo(ScreenRoute.RESULT)
    }

    private fun getVibrator(): Vibrator? {
        return try {
            val app = getApplication<Application>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                app.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                app.getSystemService(Vibrator::class.java)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun startHornVibration() {
        try {
            val vibrator = getVibrator() ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // Initial strong valve thump (32ms @ 255), then continuous resonant air-horn buzz
                val timings = longArrayOf(0L, 32L, 12L, 70L, 18L)
                val amplitudes = intArrayOf(0, 255, 80, 195, 115)
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, 3))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0L, 32L, 12L, 70L, 18L), 3)
            }
        } catch (_: Exception) {}
    }

    private fun stopHornVibration(withReleaseTick: Boolean) {
        try {
            val vibrator = getVibrator() ?: return
            vibrator.cancel()
            if (withReleaseTick && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(14L, 110))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(14L)
                }
            }
        } catch (_: Exception) {}
    }

    private fun vibrateLight(intensity: Float) {
        try {
            val vibrator = getVibrator() ?: return
            val ms = (45 + intensity * 120).toLong().coerceIn(30L, 180L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        } catch (_: Exception) {}
    }

    private fun vibrateGearClick(blocked: Boolean) {
        try {
            val vibrator = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val effect = if (blocked) {
                    VibrationEffect.createWaveform(longArrayOf(0, 38, 45, 52), intArrayOf(0, 210, 0, 255), -1)
                } else {
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                }
                vibrator.vibrate(effect)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (blocked) {
                    VibrationEffect.createWaveform(longArrayOf(0, 35, 45, 45), -1)
                } else {
                    VibrationEffect.createOneShot(22L, 180)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (blocked) 75L else 22L)
            }
        } catch (_: Exception) {}
    }

    override fun onCleared() {
        super.onCleared()
        stopHornVibration(withReleaseTick = false)
        soundEngine.stop()
        renderer.release()
    }
}
