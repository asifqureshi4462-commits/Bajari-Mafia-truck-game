package com.example

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.Display
import android.view.Surface
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.ControlMode
import com.example.game.GameViewModel
import com.example.game.ScreenRoute
import com.example.ui.screens.DrivingHudScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MissionListScreen
import com.example.ui.screens.PauseOverlay
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TruckCustomizerScreen
import com.example.ui.theme.RajouriTheme

class MainActivity : ComponentActivity(), SensorEventListener {
    private val vm: GameViewModel by viewModels()
    private var glView: GLSurfaceView? = null
    private var sensorManager: SensorManager? = null
    private var accelSensor: Sensor? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        setContent {
            RajouriTheme {
                RajouriTruckMafiaApp(
                    vm = vm,
                    onGlCreated = { glView = it },
                    onExit = { finish() }
                )
            }
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onResume() {
        super.onResume()
        glView?.onResume()
        vm.soundEngine.resume()
        accelSensor?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(this)
        glView?.onPause()
        vm.soundEngine.pause()
        if (vm.route.value == ScreenRoute.PLAYING) {
            vm.navigateTo(ScreenRoute.PAUSED)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || vm.route.value != ScreenRoute.PLAYING) return
        if (vm.save.value.settings.controlMode != ControlMode.TILT) return

        // Use DisplayManager safely across API 24-37+ for landscape axis remapping
        val dm = getSystemService(DisplayManager::class.java)
        val rot = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val tiltRaw = when (rot) {
            Surface.ROTATION_90 -> event.values[1]
            Surface.ROTATION_270 -> -event.values[1]
            Surface.ROTATION_180 -> -event.values[0]
            else -> event.values[0]
        }
        val normalized = (tiltRaw / 6.0f).coerceIn(-1f, 1f)
        vm.renderer.input.steerAxis = if (kotlin.math.abs(normalized) < 0.08f) 0f else normalized
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

@Composable
private fun RajouriTruckMafiaApp(
    vm: GameViewModel,
    onGlCreated: (GLSurfaceView) -> Unit,
    onExit: () -> Unit
) {
    val route by vm.route.collectAsStateWithLifecycle()
    val save by vm.save.collectAsStateWithLifecycle()
    val hud by vm.hud.collectAsStateWithLifecycle()
    val result by vm.result.collectAsStateWithLifecycle()
    val loadingProg by vm.loadingProgress.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        // Persistent native OpenGL ES 2.0 3D Viewport
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    preserveEGLContextOnPause = true
                    setRenderer(vm.renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    onGlCreated(this)
                }
            }
        )

        when (route) {
            ScreenRoute.SPLASH -> SplashScreen(progress = loadingProg)
            ScreenRoute.MAIN_MENU -> MainMenuScreen(
                save = save,
                onPlayFreeRoam = { vm.startFreeRoam() },
                onOpenMissions = { vm.navigateTo(ScreenRoute.MISSIONS) },
                onOpenGarage = { vm.navigateTo(ScreenRoute.GARAGE) },
                onOpenSettings = { vm.navigateTo(ScreenRoute.SETTINGS) },
                onExit = onExit
            )
            ScreenRoute.MISSIONS -> MissionListScreen(
                save = save,
                onBack = { vm.navigateTo(ScreenRoute.MAIN_MENU) },
                onStartMission = { vm.startMission(it) },
                onStartFreeRoam = { vm.startFreeRoam() }
            )
            ScreenRoute.GARAGE -> GarageScreen(
                save = save,
                onBack = { vm.navigateTo(ScreenRoute.MAIN_MENU) },
                onBuyUpgrade = { vm.buyUpgrade(it) },
                onSelectColor = { vm.selectBodyColor(it) },
                onBuyOrSelectTruck = { vm.buyOrSelectTruck(it) },
                onSelectHornTune = { vm.selectOrBuyHornTune(it) },
                onSelectHornSkin = { vm.selectOrBuyHornSkin(it) },
                onSelectRoofLight = { vm.selectOrBuyRoofLight(it) },
                onSelectDecal = { vm.selectOrBuyDecal(it) },
                onOpenCustomizer = { vm.navigateTo(ScreenRoute.CUSTOMIZER) }
            )
            ScreenRoute.CUSTOMIZER -> TruckCustomizerScreen(
                save = save,
                onBack = { vm.navigateTo(ScreenRoute.GARAGE) },
                onOrbitDrag = { dx, dy ->
                    vm.renderer.lookYawOffset = (vm.renderer.lookYawOffset - dx * 0.006f)
                    vm.renderer.lookPitchOffset = (vm.renderer.lookPitchOffset + dy * 0.004f).coerceIn(-0.45f, 0.85f)
                },
                onSetCameraFocus = { vm.setCustomizerFocus(it) },
                onSetStudioHour = { vm.setStudioLightingHour(it) },
                onSelectScheme = { vm.selectOrBuyPaintScheme(it) },
                onSelectSolidColor = { vm.selectBodyColor(it) },
                onSelectFinish = { vm.selectOrBuyPaintFinish(it) },
                onSelectDecal = { vm.selectOrBuyDecal(it) },
                onSelectRim = { vm.selectOrBuyWheelRim(it) },
                onSelectRoofLight = { vm.selectOrBuyRoofLight(it) },
                onSelectHornSkin = { vm.selectOrBuyHornSkin(it) },
                onSelectHornTune = { vm.selectOrBuyHornTune(it) }
            )
            ScreenRoute.SETTINGS -> SettingsScreen(
                settings = save.settings,
                onBack = { vm.navigateTo(ScreenRoute.MAIN_MENU) },
                onUpdate = { vm.updateSettings(it) },
                onResetSave = { vm.resetSave() }
            )
            ScreenRoute.LOADING -> LoadingScreen(progress = loadingProg, lang = save.settings.language)
            ScreenRoute.PLAYING -> DrivingHudScreen(
                hud = hud,
                settings = save.settings,
                mapData = vm.mapData,
                input = vm.renderer.input,
                onLookSwipe = { dx, dy ->
                    vm.renderer.lookYawOffset = (vm.renderer.lookYawOffset - dx * 0.005f).coerceIn(-1.6f, 1.6f)
                    vm.renderer.lookPitchOffset = (vm.renderer.lookPitchOffset + dy * 0.003f).coerceIn(-0.45f, 0.55f)
                },
                onPause = { vm.navigateTo(ScreenRoute.PAUSED) },
                onCycleCamera = { vm.cycleCamera() },
                onToggleLights = { vm.toggleHeadlights() },
                onHornChange = { vm.setHorn(it) },
                onGearShift = { vm.shiftManualGear(it) },
                onSelectGear = { vm.selectGear(it) },
                onCheckpostPay = { vm.handleCheckpostPayFine() },
                onCheckpostRun = { vm.handleCheckpostRunAway() },
                onServiceAction = { vm.handleServiceAction() },
                onCycleTime = { vm.cycleTimeOfDay() },
                onSetTimeHour = { vm.setTimeHour(it) },
                onCycleWeather = { vm.cycleWeather() },
                onSetWeather = { vm.setWeather(it) },
                onToggleAutoCycle = { vm.toggleAutoTimeCycle() },
                onToggleFastCycle = { vm.toggleFastTimeCycle() },
                onToggleWipers = { vm.toggleWipers() },
                onToggleMirrors = { vm.toggleMirrors() },
                onRecenterLook = { vm.recenterCabinView() }
            )
            ScreenRoute.PAUSED -> {
                DrivingHudScreen(
                    hud = hud,
                    settings = save.settings,
                    mapData = vm.mapData,
                    input = vm.renderer.input,
                    onLookSwipe = { _, _ -> },
                    onPause = { vm.navigateTo(ScreenRoute.PLAYING) },
                    onCycleCamera = { vm.cycleCamera() },
                    onToggleLights = { vm.toggleHeadlights() },
                    onHornChange = { vm.setHorn(it) },
                    onGearShift = { vm.shiftManualGear(it) },
                    onSelectGear = {},
                    onCheckpostPay = {},
                    onCheckpostRun = {},
                    onServiceAction = {},
                    onCycleTime = {},
                    onSetTimeHour = {},
                    onCycleWeather = {},
                    onSetWeather = {},
                    onToggleAutoCycle = {},
                    onToggleFastCycle = {},
                    onToggleWipers = {},
                    onToggleMirrors = {},
                    onRecenterLook = {}
                )
                PauseOverlay(
                    lang = save.settings.language,
                    onResume = { vm.navigateTo(ScreenRoute.PLAYING) },
                    onRestart = { vm.restartCurrentRun() },
                    onSettings = { vm.navigateTo(ScreenRoute.SETTINGS) },
                    onMainMenu = { vm.navigateTo(ScreenRoute.MAIN_MENU) }
                )
            }
            ScreenRoute.RESULT -> {
                result?.let { res ->
                    ResultScreen(
                        result = res,
                        lang = save.settings.language,
                        onReplay = { vm.restartCurrentRun() },
                        onMissions = { vm.navigateTo(ScreenRoute.MISSIONS) },
                        onGarage = { vm.navigateTo(ScreenRoute.GARAGE) },
                        onMenu = { vm.navigateTo(ScreenRoute.MAIN_MENU) }
                    )
                }
            }
        }
    }
}
