package com.example.engine

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.BODY_COLORS
import com.example.game.CameraMode
import com.example.game.DecalStyle
import com.example.game.GameSettings
import com.example.game.GraphicsQuality
import com.example.game.MissionDef
import com.example.game.RoofLightStyle
import com.example.game.ScreenRoute
import com.example.game.TRUCKS
import com.example.game.TruckSpec
import com.example.game.WeatherMode
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

interface EngineCallbacks {
    fun onWorldReady()
    fun onHudTick(
        truck: TruckPhysics,
        police: TrafficAndPoliceManager,
        clockHour: Float,
        fps: Int,
        trafficResult: TrafficPoliceResult,
        physicsEvent: PhysicsStepEvent
    )
}

/**
 * Pure OpenGL ES 2.0 renderer running the Rajouri valley world, truck physics,
 * traffic & police AI, dynamic day/night/fog/rain atmosphere, and 4 camera modes.
 */
class GameRenderer(
    private val context: Context,
    val mapData: MapData,
    private val callbacks: EngineCallbacks
) : GLSurfaceView.Renderer {

    private lateinit var shader: ShaderProgram
    private lateinit var world: WorldBuilder.BuiltWorld
    private lateinit var targetBeacon: GlMesh
    private lateinit var redBeaconMesh: GlMesh
    private lateinit var blueBeaconMesh: GlMesh
    private lateinit var rainMesh: GlMesh
    private lateinit var particleMesh: GlMesh
    private lateinit var headlightBeamMesh: GlMesh
    private lateinit var cabinCluster: CabinClusterRenderer
    private val pbrLib = PbrMaterialLibrary()
    private val signaTextures = SignaTextures()
    private val postProcess = PostProcessPipeline()
    private val mirrorLeft = MirrorRenderTarget(192, 224)
    private val mirrorRight = MirrorRenderTarget(192, 224)
    private val mirrorCenter = MirrorRenderTarget(256, 96)

    private val truckModels = HashMap<String, MeshNode>()
    private lateinit var currentTruckModel: MeshNode
    private var currentTruckSpec: TruckSpec = TRUCKS.first()
    private var currentPaintColor = floatArrayOf(0.12f, 0.44f, 0.77f)
    private var currentAppearance: TruckAppearance? = null

    // Pre-allocated zero-GC particle pool (exhaust smoke, off-road dust, rain spray, bajri gravel dump)
    private val maxParticles = 72
    private val pActive = BooleanArray(maxParticles)
    private val pX = FloatArray(maxParticles)
    private val pY = FloatArray(maxParticles)
    private val pZ = FloatArray(maxParticles)
    private val pVx = FloatArray(maxParticles)
    private val pVy = FloatArray(maxParticles)
    private val pVz = FloatArray(maxParticles)
    private val pLife = FloatArray(maxParticles)
    private val pMaxLife = FloatArray(maxParticles)
    private val pScale = FloatArray(maxParticles)
    private val pKind = IntArray(maxParticles) // 0=smoke, 1=dust, 2=rainSpray, 3=gravel
    private var pCursor = 0
    private var exhaustAccum = 0f
    private var sprayAccum = 0f
    private var gravelAccum = 0f
    private var pSeed = 9187L
    private val smokeCol = floatArrayOf(0.22f, 0.22f, 0.24f)
    private val dustCol = floatArrayOf(0.68f, 0.56f, 0.40f)
    private val sprayCol = floatArrayOf(0.76f, 0.87f, 0.95f)
    private val gravelCol = floatArrayOf(0.56f, 0.53f, 0.48f)

    val truck = TruckPhysics()
    val input = ControlInput()
    lateinit var trafficAndPolice: TrafficAndPoliceManager
        private set

    // Shared matrices (no per-frame GC!)
    private val projMatrix = FloatArray(16)
    private val cabinProjMatrix = FloatArray(16)
    private val mirrorProjSide = FloatArray(16)
    private val mirrorProjCenter = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mirrorView = FloatArray(16)
    private val mirrorVp = FloatArray(16)
    private val lightView = FloatArray(16)
    private val lightProj = FloatArray(16)
    private val lightSpaceVp = FloatArray(16)
    private val planarView = FloatArray(16)
    private val planarVp = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpScratch = FloatArray(16)
    private val identity = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private var surfaceWidth = 1280
    private var surfaceHeight = 720
    private var surfaceAspect = 16f / 9f

    // Active camera world position & look target (used for HDRI Fresnel, specular & planar reflection)
    private var activeCamX = 0f; private var activeCamY = 12f; private var activeCamZ = 0f
    private var activeLookX = 0f; private var activeLookY = 2f; private var activeLookZ = 0f
    private var renderTimeSec = 0f
    private var prevLookYaw = 0f
    private var smoothTurnBlur = 0f

    // Camera state
    @Volatile var cameraMode = CameraMode.CHASE
    @Volatile var lookYawOffset = 0f
    @Volatile var lookPitchOffset = 0f
    @Volatile var wipersManualOn = false
    @Volatile var mirrorsEnabled = true
    private var camX = 0f; private var camY = 12f; private var camZ = 0f
    private var garageOrbitDeg = 28f
    private var wheelDisplayDeg = 0f
    private var wiperPhase = 0f
    private var wiperAngleDeg = 0f
    private var bellAngleDeg = 0f
    private var bellVel = 0f
    private var lastSteerAxis = 0f
    private var cabinTime = 0f

    // Runtime mode & environment
    @Volatile var activeRoute = ScreenRoute.SPLASH
    @Volatile var settings = GameSettings()
    @Volatile var weather = WeatherMode.CLEAR
    @Volatile var clockHour = 10.5f // 0..24
    @Volatile var autoTimeCycle = true
    @Volatile var fastTimeCycle = false
    @Volatile var weatherWetness = 0f // 0=bone dry, 1=monsoon soaked
    private var fogMix = 0f
    private var rainMix = 0f
    private var prevIsNight = false
    @Volatile var targetX: Float? = null
    @Volatile var targetZ: Float? = null
    @Volatile var activeMissionIsOverload = false
    @Volatile var activeMissionIsIllegal = false
    @Volatile var pendingTruckSpec: TruckSpec? = null
    @Volatile var pendingBodyColorHex: Int? = null
    @Volatile var pendingAppearance: TruckAppearance? = null
    @Volatile var selectedRoofLight: RoofLightStyle = RoofLightStyle.NONE
    @Volatile var selectedDecal: DecalStyle = DecalStyle.NONE
    @Volatile var customizerFocus: Int = 0 // 0=Hero 3/4, 1=Side Decal, 2=Wheel Rim Closeup, 3=Cab Front
    @Volatile var studioHourOverride: Float? = null
    private var studioCamX = 0f; private var studioCamY = 4f; private var studioCamZ = 0f
    private var studioLookX = 0f; private var studioLookY = 2f; private var studioLookZ = 0f
    private var studioCamInit = false
    @Volatile var pendingStartMission: MissionDef? = null
    @Volatile var pendingFreeRoam = false
    @Volatile var pendingStartTip = false
    @Volatile var onTipComplete: (() -> Unit)? = null

    private var lastFrameNs = 0L
    private var hudAccum = 0f
    private var fpsAccum = 0f
    private var fpsFrames = 0
    private var lastFps = 60
    private var rainPhase = 0f
    @Volatile private var worldInitialized = false
    @Volatile private var worldBuildStarted = false
    @Volatile private var pendingWorld: WorldBuilder.BuiltWorld? = null
    @Volatile private var released = false
    private var collidersMerged = false
    private var menuCamAngle = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glClearColor(0.055f, 0.051f, 0.047f, 1f)

        shader = ShaderProgram()
        lastFrameNs = System.nanoTime()

        // Kick off CPU-side world generation on a background thread so Frame #1 swaps
        // immediately and never hits Android's 1000ms SurfaceSyncGroup timeout.
        if (!worldInitialized && !worldBuildStarted) {
            worldBuildStarted = true
            val high = settings.graphicsQuality == GraphicsQuality.HIGH
            Thread({
                val built = WorldBuilder.buildWorld(mapData, high)
                if (!released) {
                    pendingWorld = built
                }
            }, "RajouriWorldBuilder").apply {
                isDaemon = true
                start()
            }
        }
    }

    private fun finalizeWorldOnGlThread(built: WorldBuilder.BuiltWorld) {
        if (!collidersMerged) {
            if (mapData.chunks.isEmpty()) mapData.boxColliders.addAll(built.extraBoxColliders)
            if (mapData.chunks.isEmpty()) mapData.treeColliders.addAll(built.extraTreeColliders)
            if (mapData.chunks.isEmpty()) mapData.housePlacements.addAll(built.extraHousePlacements)
            collidersMerged = true
        }
        val glbChunks = WorldBuilder.loadGlbChunks(context, mapData)
        // The exported Rajouri GLB replaces the procedural terrain, roads and props
        world = if (glbChunks.isEmpty()) built else built.copy(
            glbChunks = glbChunks, terrainMeshes = emptyList(), waterMesh = null, roadMesh = null,
            markingMesh = null, bridgeMesh = null, propMesh = null, emissivePropMesh = null,
            metalPropMesh = null, foliageMesh = null, extraBoxColliders = emptyList(),
            extraTreeColliders = emptyList(), extraHousePlacements = emptyList()
        )
        targetBeacon = WorldBuilder.buildTargetBeacon()
        redBeaconMesh = WorldBuilder.buildBeaconBox(0xFF2B2B)
        blueBeaconMesh = WorldBuilder.buildBeaconBox(0x2B7BFF)
        rainMesh = buildRainStreaks()
        particleMesh = WorldBuilder.buildParticleMesh()
        headlightBeamMesh = WorldBuilder.buildHeadlightBeamMesh()
        cabinCluster = CabinClusterRenderer()
        pbrLib.initAll()
        signaTextures.initIfNeeded()
        postProcess.initIfNeeded()

        TRUCKS.forEach { spec ->
            val model = WorldBuilder.buildTruckModel(context, spec)
            if (spec.id == "tata_signa_4825tk") {
                model.findNode("signa_grille_mesh")?.mesh?.textureId = signaTextures.honeycombTex
                model.findNode("signa_brow_tata")?.mesh?.textureId = signaTextures.tataBrowTex
                model.findNode("signa_front_word")?.mesh?.textureId = signaTextures.signaWordTex
                model.findNode("signa_number_plate")?.mesh?.textureId = signaTextures.numberPlateTex
                model.findNode("signa_door_badges")?.mesh?.textureId = signaTextures.doorBadgeTex
                model.findNode("signa_tailgate_tata")?.mesh?.textureId = signaTextures.tataTailgateTex
                model.findNode("cabin_switch_panel")?.mesh?.textureId = signaTextures.switchPanelTex
                model.findNode("cabin_seat_fabric")?.mesh?.textureId = signaTextures.seatFabricTex
                model.findNode("cabin_tunnel_mat")?.mesh?.textureId = signaTextures.tunnelMatTex
            }
            truckModels[spec.id] = model
        }
        currentTruckModel = truckModels[currentTruckSpec.id] ?: truckModels.values.first()

        // Build ambient left-hand traffic cars
        val traffic = ArrayList<TrafficVehicle>()
        val mainRoads = mapData.roads.filter { it.points.size >= 3 }
        if (mainRoads.isNotEmpty()) {
            val count = if (settings.graphicsQuality == GraphicsQuality.LOW) 6 else 12
            for (i in 0 until count) {
                val r = mainRoads[i % mainRoads.size]
                val node = WorldBuilder.buildTrafficCar(context, i)
                val seg = (i * 3) % (r.points.size - 1)
                traffic.add(TrafficVehicle(node, r, seg, 0.3f, if (i % 2 == 0) 1 else -1, 7.5f + (i % 4) * 1.4f))
            }
        }

        // Build police pursuit SUV pool (up to 5)
        val police = ArrayList<PoliceUnit>()
        for (i in 0 until 5) {
            val node = WorldBuilder.buildPoliceSuv(context)
            police.add(PoliceUnit(node, 0f, 0f, 0f, 0f, active = false))
        }
        trafficAndPolice = TrafficAndPoliceManager(mapData, traffic, police)

        // Default spawn
        val sp = mapData.spawns.firstOrNull()
        truck.reset(sp?.x ?: 0f, sp?.z ?: 0f, sp?.yawDeg ?: 0f, currentTruckSpec.baseFuelLiters, currentTruckSpec.baseCapacityTons, 6f)
        camX = truck.x - sin(truck.yawRad) * 20f
        camY = mapData.getSurfaceHeight(truck.x, truck.z) + 10f
        camZ = truck.z - cos(truck.yawRad) * 20f

        worldInitialized = true
        lastFrameNs = System.nanoTime()
        callbacks.onWorldReady()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width.coerceAtLeast(1)
        surfaceHeight = height.coerceAtLeast(1)
        surfaceAspect = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
        val far = settings.viewDistance.coerceIn(550f, 2400f)
        Matrix.perspectiveM(projMatrix, 0, 58f, surfaceAspect, 0.8f, far.coerceAtLeast(3600f))
        Matrix.perspectiveM(cabinProjMatrix, 0, 62f, surfaceAspect, 0.08f, 10f)
        Matrix.perspectiveM(mirrorProjSide, 0, 56f, 192f / 224f, 0.6f, far.coerceAtMost(900f))
        Matrix.perspectiveM(mirrorProjCenter, 0, 48f, 256f / 96f, 0.6f, far.coerceAtMost(900f))
    }

    override fun onDrawFrame(gl: GL10?) {
        if (!worldInitialized) {
            // Always submit a valid cleared frame immediately so SurfaceSyncGroup finishes fast.
            GLES20.glClearColor(0.055f, 0.051f, 0.047f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            val ready = pendingWorld
            if (ready != null && !released) {
                pendingWorld = null
                finalizeWorldOnGlThread(ready)
            }
            return
        }

        // Handle thread-safe requests from UI thread
        pendingTruckSpec?.let { spec ->
            currentTruckSpec = spec
            currentTruckModel = truckModels[spec.id] ?: currentTruckModel
            pendingTruckSpec = null
        }
        pendingBodyColorHex?.let { hex ->
            currentPaintColor = floatArrayOf(
                ((hex shr 16) and 0xFF) / 255f,
                ((hex shr 8) and 0xFF) / 255f,
                (hex and 0xFF) / 255f
            )
            pendingBodyColorHex = null
        }
        pendingAppearance?.let { app ->
            currentAppearance = app
            pendingAppearance = null
        }
        pendingStartMission?.let { m ->
            startMissionInternal(m)
            pendingStartMission = null
        }
        if (pendingFreeRoam) {
            pendingFreeRoam = false
            startFreeRoamInternal()
        }
        if (pendingStartTip) {
            pendingStartTip = false
            truck.startTipping()
        }

        // Delta time with optional FPS limiter sleep
        val now = System.nanoTime()
        val rawDt = ((now - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        if (settings.fpsLimit == 30 && rawDt < 0.030f) {
            val sleepMs = ((0.032f - rawDt) * 1000f).toLong().coerceIn(1L, 28L)
            try { Thread.sleep(sleepMs) } catch (_: InterruptedException) {}
        }
        val fixedNow = System.nanoTime()
        val dt = ((fixedNow - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNs = fixedNow

        fpsAccum += dt
        fpsFrames++
        if (fpsAccum >= 0.5f) {
            lastFps = (fpsFrames / fpsAccum).toInt().coerceIn(1, 120)
            fpsAccum = 0f
            fpsFrames = 0
        }

        val simDt = if (truck.slowMoTimer > 0f && activeRoute == ScreenRoute.PLAYING) dt * 0.35f else dt
        val effectiveHour = if (activeRoute == ScreenRoute.CUSTOMIZER) (studioHourOverride ?: clockHour) else clockHour
        val isNight = effectiveHour < 6f || effectiveHour >= 19.2f

        // Smooth real-time weather wetness, fog density, and rain intensity transitions
        val targetWet = when (weather) {
            WeatherMode.CLEAR -> 0f
            WeatherMode.FOG -> 0.36f
            WeatherMode.RAIN -> 1.0f
        }
        val wetRate = if (targetWet > weatherWetness) 0.42f else 0.24f
        weatherWetness += (targetWet - weatherWetness).coerceIn(-wetRate * dt, wetRate * dt)

        val targetFog = if (weather == WeatherMode.FOG) 1f else if (weather == WeatherMode.RAIN) 0.55f else 0f
        fogMix += (targetFog - fogMix).coerceIn(-dt * 0.85f, dt * 0.85f)

        val targetRain = if (weather == WeatherMode.RAIN) 1f else 0f
        rainMix += (targetRain - rainMix).coerceIn(-dt * 1.15f, dt * 1.15f)

        var tpRes = TrafficPoliceResult()
        var physEv = PhysicsStepEvent()

        if (activeRoute == ScreenRoute.PLAYING) {
            // Dynamic Day/Night progression (auto-cycle, optional 20x timelapse in Free Roam)
            if (autoTimeCycle) {
                val hourRate = if (fastTimeCycle) 0.85f else 0.045f
                clockHour = (clockHour + dt * hourRate) % 24f
            }
            val nowNight = clockHour < 6.2f || clockHour >= 18.6f
            if (nowNight && !prevIsNight) {
                truck.headlightsOn = true
            } else if (!nowNight && prevIsNight && weather == WeatherMode.CLEAR) {
                truck.headlightsOn = false
            }
            prevIsNight = nowNight

            if (truck.isTipping) {
                // Smooth cinematic unload sequence — hold truck steady while bed lifts and dumps bajri!
                truck.speedMs *= 0.85f
                val done = truck.updateTipping(dt)
                updateParticles(dt)
                // Rear-side hero angle so player watches the hydraulic bed tip and gravel spill
                val rad = truck.yawRad + 2.35f
                val tx = truck.x; val ty = truck.y + 2.6f; val tz = truck.z
                activeCamX = tx + sin(rad) * 14f; activeCamY = ty + 4.8f; activeCamZ = tz + cos(rad) * 14f
                activeLookX = tx; activeLookY = ty + 0.5f; activeLookZ = tz
                Matrix.setLookAtM(viewMatrix, 0, activeCamX, activeCamY, activeCamZ, activeLookX, activeLookY, activeLookZ, 0f, 1f, 0f)
                if (done) {
                    onTipComplete?.invoke()
                }
            } else {
                val topSpeed = currentTruckSpec.baseTopSpeedKmh + (engineLevelCache - 1) * 3.5f
                val accel = currentTruckSpec.baseAccel + (engineLevelCache - 1) * 0.45f
                val brake = currentTruckSpec.baseBrake + (brakeLevelCache - 1) * 0.9f
                physEv = truck.step(
                    dt = simDt,
                    input = input,
                    map = mapData,
                    topSpeedKmh = topSpeed,
                    baseAccel = accel,
                    baseBrake = brake,
                    tyreGripLevel = tyreLevelCache,
                    weatherWetness = weatherWetness,
                    isFog = (weather == WeatherMode.FOG),
                    manualGear = false,
                    steerSensitivity = settings.steeringSensitivity
                )
                tpRes = trafficAndPolice.update(
                    simDt, truck, isNight, activeMissionIsOverload, activeMissionIsIllegal, hornActive = input.horn
                )
                updateParticles(simDt)
                updateDrivingCamera(dt)
            }
            hudAccum += dt
            if (hudAccum >= 0.08f) {
                hudAccum = 0f
                callbacks.onHudTick(truck, trafficAndPolice, clockHour, lastFps, tpRes, physEv)
            }
        } else if (activeRoute == ScreenRoute.GARAGE) {
            garageOrbitDeg = (garageOrbitDeg + dt * 18f) % 360f
            val rad = Math.toRadians((garageOrbitDeg + lookYawOffset * 55f).toDouble()).toFloat()
            val d = 14.2f
            val tx = truck.x; val ty = truck.y + 2.3f; val tz = truck.z
            activeCamX = tx + sin(rad) * d; activeCamY = ty + 3.6f; activeCamZ = tz + cos(rad) * d
            activeLookX = tx; activeLookY = ty; activeLookZ = tz
            Matrix.setLookAtM(viewMatrix, 0, activeCamX, activeCamY, activeCamZ, activeLookX, activeLookY, activeLookZ, 0f, 1f, 0f)
        } else if (activeRoute == ScreenRoute.CUSTOMIZER) {
            // Focus-preset interactive showroom camera framing Tata Signa on the open left viewport
            val baseYaw = when (customizerFocus) {
                1 -> 92f // Side profile to inspect trolley decals
                2 -> 64f // Low front-wheel rim closeup
                3 -> 16f // Bold front grille & cab visor
                else -> 42f // Hero 3/4 view
            }
            val dist = when (customizerFocus) {
                1 -> 12.6f
                2 -> 6.8f
                3 -> 9.8f
                else -> 13.8f
            }
            val camHeight = when (customizerFocus) {
                1 -> 2.7f
                2 -> 1.15f
                3 -> 2.8f
                else -> 3.6f
            }
            val targetZOff = when (customizerFocus) {
                1 -> -1.6f
                2 -> 3.2f
                3 -> 3.6f
                else -> 0.4f
            }
            val targetYOff = when (customizerFocus) {
                1 -> 2.35f
                2 -> 0.85f
                3 -> 2.5f
                else -> 2.25f
            }
            val panelShift = when (customizerFocus) {
                2 -> 1.15f
                else -> 2.05f
            }
            val tfx = sin(truck.yawRad); val tfz = cos(truck.yawRad)
            val trx = cos(truck.yawRad); val trz = -sin(truck.yawRad)
            val orbitDeg = baseYaw + Math.toDegrees(lookYawOffset.toDouble()).toFloat()
            val rad = truck.yawRad + Math.toRadians(orbitDeg.toDouble()).toFloat()
            val pitchY = (lookPitchOffset * 3.8f).coerceIn(-0.6f, 4.2f)
            val baseLx = truck.x + tfx * targetZOff
            val baseLy = truck.y + targetYOff
            val baseLz = truck.z + tfz * targetZOff
            val rawCx = baseLx + sin(rad) * dist
            val rawCy = (truck.y + camHeight + pitchY).coerceAtLeast(truck.y + 0.65f)
            val rawCz = baseLz + cos(rad) * dist
            // Shift look/camera along camera's right vector so the truck sits cleanly left of the Compose panel
            val dx = baseLx - rawCx; val dz = baseLz - rawCz
            val dl = hypot(dx, dz).coerceAtLeast(0.01f)
            val camRx = -dz / dl; val camRz = dx / dl
            val wantCx = rawCx + camRx * panelShift
            val wantCz = rawCz + camRz * panelShift
            val wantLx = baseLx + camRx * panelShift
            val wantLz = baseLz + camRz * panelShift
            if (!studioCamInit) {
                studioCamX = wantCx; studioCamY = rawCy; studioCamZ = wantCz
                studioLookX = wantLx; studioLookY = baseLy; studioLookZ = wantLz
                studioCamInit = true
            } else {
                val sl = min(1f, dt * 7.5f)
                studioCamX += (wantCx - studioCamX) * sl
                studioCamY += (rawCy - studioCamY) * sl
                studioCamZ += (wantCz - studioCamZ) * sl
                studioLookX += (wantLx - studioLookX) * sl
                studioLookY += (baseLy - studioLookY) * sl
                studioLookZ += (wantLz - studioLookZ) * sl
            }
            activeCamX = studioCamX; activeCamY = studioCamY; activeCamZ = studioCamZ
            activeLookX = studioLookX; activeLookY = studioLookY; activeLookZ = studioLookZ
            Matrix.setLookAtM(viewMatrix, 0, activeCamX, activeCamY, activeCamZ, activeLookX, activeLookY, activeLookZ, 0f, 1f, 0f)
        } else {
            // Atmospheric cinematic camera over Rajouri valley for Splash / Main Menu / Missions / Settings
            menuCamAngle += dt * 0.06f
            val rad = menuCamAngle
            val tx = truck.x; val ty = truck.y + 2.8f; val tz = truck.z
            activeCamX = tx + sin(rad) * 26f
            activeCamZ = tz + cos(rad) * 26f
            activeCamY = maxOf(ty + 8.5f, mapData.getTerrainHeight(activeCamX, activeCamZ) + 5.5f)
            activeLookX = tx; activeLookY = ty; activeLookZ = tz
            Matrix.setLookAtM(viewMatrix, 0, activeCamX, activeCamY, activeCamZ, activeLookX, activeLookY, activeLookZ, 0f, 1f, 0f)
            if (activeRoute == ScreenRoute.MAIN_MENU || activeRoute == ScreenRoute.SPLASH) {
                trafficAndPolice.update(dt * 0.6f, truck, isNight, false, false)
            }
        }

        if (activeRoute != ScreenRoute.CUSTOMIZER) {
            studioCamInit = false
        }

        // Dynamic sky, fog, sun/moon lighting
        val atm = computeAtmosphere(effectiveHour, if (activeRoute == ScreenRoute.CUSTOMIZER) WeatherMode.CLEAR else weather)
        val inCabin = (activeRoute == ScreenRoute.PLAYING && cameraMode == CameraMode.CABIN && !truck.isTipping)
        if (inCabin) {
            updateCabinAnimations(dt, simDt)
        }

        // Update player truck exterior animations once per frame
        animateTruckWheels(currentTruckModel, truck.wheelSpinDeg, Math.toDegrees(truck.steerAngleRad.toDouble()).toFloat())
        val studioHeadlights = activeRoute == ScreenRoute.CUSTOMIZER && isNight
        currentTruckModel.findNode("headlights")?.overrideEmissive = if (truck.headlightsOn || studioHeadlights) 1.0f else 0.05f
        currentTruckModel.findNode("brakelights")?.overrideEmissive = if (input.brake || input.handbrake) 1.0f else 0.15f

        val lightStyle = selectedRoofLight
        currentTruckModel.findNode("roof_amber")?.visible = (lightStyle == RoofLightStyle.AMBER_CROWN)
        currentTruckModel.findNode("roof_floods")?.visible = (lightStyle == RoofLightStyle.CHROME_FLOODS)
        currentTruckModel.findNode("roof_festive")?.visible = (lightStyle == RoofLightStyle.FESTIVE_LEDS)

        val decalStyle = selectedDecal
        currentTruckModel.findNode("decal_gold")?.visible = (decalStyle == DecalStyle.GOLD_RIBBON)
        currentTruckModel.findNode("decal_chevron")?.visible = (decalStyle == DecalStyle.CRIMSON_CHEVRON)
        currentTruckModel.findNode("decal_mountain")?.visible = (decalStyle == DecalStyle.MOUNTAIN_CROWN)
        currentTruckModel.findNode("decal_rajouri_mafia")?.visible = (decalStyle == DecalStyle.RAJOURI_MAFIA_KING)
        currentTruckModel.findNode("decal_bajari_don")?.visible = (decalStyle == DecalStyle.BAJARI_DON_ART)
        currentTruckModel.findNode("decal_midnight_viper")?.visible = (decalStyle == DecalStyle.MIDNIGHT_VIPER)
        currentTruckModel.findNode("cab_decal_rajouri_mafia")?.visible = !inCabin && (decalStyle == DecalStyle.RAJOURI_MAFIA_KING)
        currentTruckModel.findNode("cab_decal_bajari_don")?.visible = !inCabin && (decalStyle == DecalStyle.BAJARI_DON_ART)
        currentTruckModel.findNode("cab_decal_midnight_viper")?.visible = !inCabin && (decalStyle == DecalStyle.MIDNIGHT_VIPER)

        currentTruckModel.findNode("dump_pivot")?.dynamicRotX = -truck.bedTipAngleDeg
        currentTruckModel.findNode("bajri_load")?.let { loadNode ->
            val pct = (truck.cargoTons / truck.maxCapacityTons.coerceAtLeast(1f)).coerceIn(0f, 1.35f) * (truck.cargoIntegrity / 100f)
            loadNode.visible = pct > 0.02f
            loadNode.dynamicScaleY = pct.coerceIn(0.05f, 1.35f)
        }

        renderTimeSec += dt
        val curYaw = if (activeRoute == ScreenRoute.PLAYING) truck.yawRad + lookYawOffset else menuCamAngle
        val yawDelta = ((curYaw - prevLookYaw) / dt.coerceAtLeast(0.01f)).coerceIn(-2.5f, 2.5f)
        prevLookYaw = curYaw
        smoothTurnBlur += (yawDelta * 0.0045f - smoothTurnBlur) * min(1f, dt * 8f)

        // 1. Real Soft Shadow Silhouette FBO pass (orthographic sun projection -> 9-tap PCF blur in main shader!)
        if (settings.shadowsEnabled) {
            renderSoftShadowMap(atm)
        }

        // 2. Real Planar Reflection FBO pass (mirrors world across road/river plane when wet or near water)
        val needPlanar = settings.planarReflectionsEnabled && postProcess.planarFbo.ready &&
            (weatherWetness > 0.08f || activeRoute == ScreenRoute.GARAGE || activeRoute == ScreenRoute.CUSTOMIZER || mapData.isRawWater(truck.x, truck.z, 35f))
        if (needPlanar) {
            renderPlanarReflection(atm, isNight)
        }

        // 3. Optional real-time OpenGL ES 2.0 Rearview Mirror FBO passes (only in CABIN view!)
        if (inCabin && mirrorsEnabled) {
            renderRearviewMirrors(atm, isNight)
        }

        // 4. Bind Offscreen Scene FBO for Bloom + Motion Blur + ACES Filmic post-processing
        val fboScale = when (settings.graphicsQuality) {
            GraphicsQuality.HIGH -> 1.0f
            GraphicsQuality.MEDIUM -> 0.88f
            GraphicsQuality.LOW -> 0.72f
        }
        val usePost = (settings.bloomEnabled || settings.motionBlurEnabled) &&
            postProcess.ensureSceneTargets(surfaceWidth, surfaceHeight, fboScale) &&
            postProcess.bindSceneFbo()
        if (!usePost) {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
            GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
        }

        GLES20.glClearColor(atm.skyR, atm.skyG, atm.skyB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        currentTruckModel.findNode("cabin_dash")?.visible = false
        currentTruckModel.findNode("cab_trim")?.visible = !inCabin
        currentTruckModel.findNode("cab_glass")?.visible = !inCabin
        currentTruckModel.findNode("chrome_trim")?.visible = !inCabin
        currentTruckModel.findNode("cab")?.visible = !inCabin
        currentTruckModel.findNode("signa_grille_mesh")?.visible = !inCabin
        currentTruckModel.findNode("signa_brow_tata")?.visible = !inCabin
        currentTruckModel.findNode("signa_front_word")?.visible = !inCabin
        currentTruckModel.findNode("signa_number_plate")?.visible = !inCabin
        currentTruckModel.findNode("signa_door_badges")?.visible = !inCabin

        drawWorldScene(vpMatrix, atm, isNight, dt, inMirrorPass = false, usePlanar = needPlanar)

        // 5. Dedicated depth-cleared 3D Interior Cockpit pass (zero near-plane clipping & zero z-fighting!)
        if (inCabin) {
            GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
            Matrix.multiplyMM(vpMatrix, 0, cabinProjMatrix, 0, viewMatrix, 0)

            val dashTex = cabinCluster.updateIfDue(
                dt = dt,
                truck = truck,
                wantedStars = trafficAndPolice.wantedStars,
                handbrakeOn = input.handbrake,
                hornActive = input.horn,
                wipersActive = (wipersManualOn || weather == WeatherMode.RAIN),
                weather = weather,
                isNight = isNight,
                flashPhase = trafficAndPolice.beaconFlashTimer
            )
            currentTruckModel.findNode("cabin_gauges")?.mesh?.textureId = dashTex

            val showMirrors = mirrorsEnabled && mirrorLeft.ready && mirrorRight.ready && mirrorCenter.ready
            currentTruckModel.findNode("mirror_left_glass")?.let {
                it.visible = showMirrors
                if (showMirrors) it.mesh?.textureId = mirrorLeft.textureId
            }
            currentTruckModel.findNode("mirror_right_glass")?.let {
                it.visible = showMirrors
                if (showMirrors) it.mesh?.textureId = mirrorRight.textureId
            }
            currentTruckModel.findNode("mirror_center_glass")?.let {
                it.visible = showMirrors
                if (showMirrors) it.mesh?.textureId = mirrorCenter.textureId
            }

            setTruckModelMatrix()
            currentTruckModel.findNode("cabin_dash")?.let { dash ->
                dash.visible = true
                dash.draw(shader, vpMatrix, modelMatrix, mvpScratch, currentPaintColor, pbrLib, currentAppearance)
            }
        }

        // 6. Final Post-Process Composite: Bloom (bright-pass + Gaussian blur) + Speed/Turn Motion Blur + ACES Tone Mapping
        if (usePost) {
            val speedNorm = if (activeRoute == ScreenRoute.PLAYING && settings.motionBlurEnabled) {
                ((abs(truck.speedMs) * 3.6f - 18f) / 62f).coerceIn(0f, 1f)
            } else 0f
            val radialBlur = speedNorm * 0.011f
            val turnBlurX = if (settings.motionBlurEnabled && activeRoute == ScreenRoute.PLAYING) smoothTurnBlur else 0f
            val bloomStr = if (settings.bloomEnabled) {
                if (isNight) 0.56f else (0.34f + fogMix * 0.14f)
            } else 0f
            val bloomThresh = if (isNight) 0.62f else 0.78f
            val exposure = if (isNight) 1.18f else (1.06f - fogMix * 0.06f)

            postProcess.compositeToScreen(
                surfaceW = surfaceWidth,
                surfaceH = surfaceHeight,
                bloomEnabled = settings.bloomEnabled,
                bloomStrength = bloomStr,
                bloomThreshold = bloomThresh,
                motionBlurDirX = turnBlurX,
                motionBlurDirY = 0f,
                radialBlur = radialBlur,
                exposure = exposure
            )
        }
    }

    private fun cabZForCurrentTruck(): Float = when (currentTruckSpec.id) {
        "tata_signa_4825tk" -> Signa4825Builder.CAB_Z
        "pir_panjal_10w" -> 4.2f
        else -> 3.7f
    }

    private fun renderSoftShadowMap(atm: Atmosphere) {
        val shStrength = (atm.shadowStrength * (1f - fogMix * 0.42f - rainMix * 0.25f)).coerceIn(0.14f, 0.58f)
        // Orthographic light-space camera centered on the player truck
        val dist = 36f
        Matrix.setLookAtM(
            lightView, 0,
            truck.x + atm.lightX * dist, truck.y + atm.lightY * dist, truck.z + atm.lightZ * dist,
            truck.x, truck.y + 0.6f, truck.z,
            0f, 1f, 0f
        )
        Matrix.orthoM(lightProj, 0, -24f, 24f, -24f, 24f, 4f, 90f)
        Matrix.multiplyMM(lightSpaceVp, 0, lightProj, 0, lightView, 0)

        if (!postProcess.beginShadowPass(shStrength)) return
        setTruckModelMatrix()
        postProcess.drawShadowMeshNode(currentTruckModel, lightSpaceVp, modelMatrix, mvpScratch)

        val rangeSq = 36f * 36f
        for (tv in trafficAndPolice.trafficCars) {
            val dx = tv.x - truck.x; val dz = tv.z - truck.z
            if (dx * dx + dz * dz > rangeSq) continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, tv.x, tv.y, tv.z)
            Matrix.rotateM(modelMatrix, 0, tv.yawDeg, 0f, 1f, 0f)
            postProcess.drawShadowMeshNode(tv.node, lightSpaceVp, modelMatrix, mvpScratch)
        }
        for (pu in trafficAndPolice.policeUnits) {
            if (!pu.active) continue
            val dx = pu.x - truck.x; val dz = pu.z - truck.z
            if (dx * dx + dz * dz > rangeSq) continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, pu.x, pu.y, pu.z)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(pu.yawRad.toDouble()).toFloat(), 0f, 1f, 0f)
            postProcess.drawShadowMeshNode(pu.node, lightSpaceVp, modelMatrix, mvpScratch)
        }
        postProcess.endShadowPass()
    }

    private fun renderPlanarReflection(atm: Atmosphere, isNight: Boolean) {
        val planeY = truck.y
        val mCamY = 2f * planeY - activeCamY
        val mLookY = 2f * planeY - activeLookY
        postProcess.planarFbo.bind()
        GLES20.glClearColor(atm.skyR, atm.skyG, atm.skyB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        Matrix.setLookAtM(planarView, 0, activeCamX, mCamY, activeCamZ, activeLookX, mLookY, activeLookZ, 0f, -1f, 0f)
        Matrix.multiplyMM(planarVp, 0, projMatrix, 0, planarView, 0)

        currentTruckModel.findNode("cabin_dash")?.visible = false
        currentTruckModel.findNode("cab")?.visible = true
        currentTruckModel.findNode("cab_trim")?.visible = true
        currentTruckModel.findNode("cab_glass")?.visible = true
        currentTruckModel.findNode("chrome_trim")?.visible = true
        currentTruckModel.findNode("signa_grille_mesh")?.visible = true
        currentTruckModel.findNode("signa_brow_tata")?.visible = true
        currentTruckModel.findNode("signa_front_word")?.visible = true
        currentTruckModel.findNode("signa_number_plate")?.visible = true
        currentTruckModel.findNode("signa_door_badges")?.visible = true

        drawWorldScene(planarVp, atm, isNight, 0f, inMirrorPass = true, usePlanar = false)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
    }

    private fun setTruckModelMatrix() {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, truck.x, truck.y, truck.z)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(truck.yawRad.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(truck.pitchRad.toDouble()).toFloat(), 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(truck.rollRad.toDouble()).toFloat(), 0f, 0f, 1f)
    }

    private fun renderRearviewMirrors(atm: Atmosphere, isNight: Boolean) {
        val fx = sin(truck.yawRad); val fz = cos(truck.yawRad)
        val rx = cos(truck.yawRad); val rz = -sin(truck.yawRad)
        val cabZ = cabZForCurrentTruck()

        // Hide interior cab shell & exterior cab decals/identity quads during mirror passes so rear cargo bed reflects cleanly
        currentTruckModel.findNode("cabin_dash")?.visible = false
        currentTruckModel.findNode("cab")?.visible = false
        currentTruckModel.findNode("cab_trim")?.visible = false
        currentTruckModel.findNode("cab_glass")?.visible = false
        currentTruckModel.findNode("chrome_trim")?.visible = false
        currentTruckModel.findNode("signa_grille_mesh")?.visible = false
        currentTruckModel.findNode("signa_brow_tata")?.visible = false
        currentTruckModel.findNode("signa_front_word")?.visible = false
        currentTruckModel.findNode("signa_number_plate")?.visible = false
        currentTruckModel.findNode("signa_door_badges")?.visible = false
        currentTruckModel.findNode("cab_decal_rajouri_mafia")?.visible = false
        currentTruckModel.findNode("cab_decal_bajari_don")?.visible = false
        currentTruckModel.findNode("cab_decal_midnight_viper")?.visible = false

        fun renderOne(target: MirrorRenderTarget, proj: FloatArray, lx: Float, ly: Float, lz: Float, txLocal: Float, tyLocal: Float, tzLocal: Float) {
            if (!target.begin()) return
            GLES20.glClearColor(atm.skyR, atm.skyG, atm.skyB, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            val ex = truck.x + rx * lx + fx * lz
            val ey = truck.y + ly
            val ez = truck.z + rz * lx + fz * lz
            val tx = truck.x + rx * txLocal + fx * tzLocal
            val ty = truck.y + tyLocal
            val tz = truck.z + rz * txLocal + fz * tzLocal
            Matrix.setLookAtM(mirrorView, 0, ex, ey, ez, tx, ty, tz, 0f, 1f, 0f)
            Matrix.multiplyMM(mirrorVp, 0, proj, 0, mirrorView, 0)
            drawWorldScene(mirrorVp, atm, isNight, 0f, inMirrorPass = true, usePlanar = false)
            target.end(surfaceWidth, surfaceHeight)
        }

        // Right side mirror (driver side, -X): looks back along right flank
        renderOne(mirrorRight, mirrorProjSide, -1.65f, 2.95f, cabZ + 0.55f, -2.55f, 2.40f, cabZ - 26f)
        // Left side mirror (passenger side, +X): looks back along left flank
        renderOne(mirrorLeft, mirrorProjSide, 1.65f, 2.95f, cabZ + 0.55f, 2.55f, 2.40f, cabZ - 26f)
        // Center interior mirror: wide view behind truck above cargo bed
        renderOne(mirrorCenter, mirrorProjCenter, 0f, 3.85f, cabZ - 0.5f, 0f, 2.45f, cabZ - 36f)
    }

    private fun drawWorldScene(
        vp: FloatArray,
        atm: Atmosphere,
        isNight: Boolean,
        dt: Float,
        inMirrorPass: Boolean,
        usePlanar: Boolean
    ) {
        shader.use()
        GLES20.glUniformMatrix4fv(shader.uLightSpaceVp, 1, false, lightSpaceVp, 0)
        GLES20.glUniform3f(shader.uCamPos, activeCamX, activeCamY, activeCamZ)
        GLES20.glUniform3f(shader.uLightDir, atm.lightX, atm.lightY, atm.lightZ)
        GLES20.glUniform3f(shader.uLightColor, atm.sunR, atm.sunG, atm.sunB)
        GLES20.glUniform3f(shader.uSkyColor, atm.ambSkyR, atm.ambSkyG, atm.ambSkyB)
        GLES20.glUniform3f(shader.uGroundColor, atm.ambGndR, atm.ambGndG, atm.ambGndB)
        GLES20.glUniform3f(shader.uFogColor, atm.skyR, atm.skyG, atm.skyB)
        GLES20.glUniform1f(shader.uFogDensity, atm.fogDensity)
        GLES20.glUniform1f(shader.uWetness, if (inMirrorPass) weatherWetness * 0.6f else weatherWetness)
        GLES20.glUniform1f(shader.uTime, renderTimeSec)
        GLES20.glUniform2f(shader.uViewportSize, surfaceWidth.toFloat(), surfaceHeight.toFloat())
        GLES20.glUniform1f(shader.uVolFogStrength, if (settings.volumetricFogEnabled) 1.0f else 0.0f)

        // Bind global PBR environment, Soft Shadow FBO, and Planar Reflection FBO to units 3, 4, 5
        GLES20.glActiveTexture(GLES20.GL_TEXTURE3)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, pbrLib.hdriTexId)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE4)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, postProcess.shadowFbo.texId)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE5)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, postProcess.planarFbo.texId)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)

        val shadowOn = settings.shadowsEnabled && postProcess.shadowFbo.ready && !inMirrorPass
        GLES20.glUniform1f(shader.uShadowEnabled, if (shadowOn) 1f else 0f)
        GLES20.glUniform1f(shader.uPlanarEnabled, if (usePlanar) 1f else 0f)
        GLES20.glUniform1f(shader.uHdriStrength, if (isNight) 0.55f else 0.92f)

        // Headlights uniform for night illumination
        val fwdX = sin(truck.yawRad); val fwdZ = cos(truck.yawRad)
        GLES20.glUniform3f(shader.uHeadlightPos, truck.x + fwdX * 4.9f, truck.y + 1.9f, truck.z + fwdZ * 4.9f)
        GLES20.glUniform3f(shader.uHeadlightDir, fwdX, -0.18f, fwdZ)
        GLES20.glUniform1f(
            shader.uHeadlightStrength,
            when {
                !truck.headlightsOn -> 0f
                isNight -> 1.75f
                else -> (0.20f + fogMix * 0.55f + weatherWetness * 0.35f).coerceAtMost(0.95f)
            }
        )

        // Draw terrain, Pir Panjal peaks, rivers, roads, bridges, metallic/concrete props & foliage with PBR materials
        world.terrainMeshes.forEach { it.draw(shader, vp, identity, mvpScratch, pbrLibrary = pbrLib) }
        world.mountainRockMesh?.draw(shader, vp, identity, mvpScratch, pbrLibrary = pbrLib)
        world.snowPeakMesh?.draw(shader, vp, identity, mvpScratch, pbrLibrary = pbrLib)
        world.waterMesh?.draw(shader, vp, identity, mvpScratch, pbrLibrary = pbrLib)
        world.roadMesh?.draw(shader, vp, identity, mvpScratch, pbrLibrary = pbrLib)
        world.markingMesh?.draw(shader, vp, identity, mvpScratch, pbrLibrary = pbrLib)
        world.bridgeMesh?.draw(shader, vp, identity, mvpScratch, pbrLibrary = pbrLib)
        world.propMesh?.draw(shader, vp, identity, mvpScratch, pbrLibrary = pbrLib)
        world.metalPropMesh?.draw(shader, vp, identity, mvpScratch, pbrLibrary = pbrLib)
        world.foliageMesh?.draw(shader, vp, identity, mvpScratch, pbrLibrary = pbrLib)
        world.emissivePropMesh?.draw(shader, vp, identity, mvpScratch, pbrLibrary = pbrLib)
        world.glbChunks.forEach { it.draw(shader, vp, identity, mvpScratch, pbrLibrary = pbrLib) }

        // Draw flashing checkpost beacons
        val flash = sin(trafficAndPolice.beaconFlashTimer) > 0f
        for (bp in world.checkpostBeacons) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, bp.x, bp.y, bp.z)
            Matrix.rotateM(modelMatrix, 0, bp.yawDeg, 0f, 1f, 0f)
            val mesh = if (flash) redBeaconMesh else blueBeaconMesh
            mesh.draw(shader, vp, modelMatrix, mvpScratch, pbrLibrary = pbrLib)
        }

        // Draw player truck exterior (clearcoat paint, chrome, rubber lugs, steel trolley & custom rims!)
        setTruckModelMatrix()
        currentTruckModel.draw(shader, vp, modelMatrix, mvpScratch, currentPaintColor, pbrLib, currentAppearance)

        // Soft glowing ground headlight beam cones at night / fog / rain
        if (!inMirrorPass && truck.headlightsOn && (isNight || weather != WeatherMode.CLEAR)) {
            headlightBeamMesh.draw(shader, vp, modelMatrix, mvpScratch, overrideAlpha = if (isNight) 0.22f else 0.10f)
        }

        // Draw left-hand traffic
        val farSq = settings.viewDistance * settings.viewDistance
        for (tv in trafficAndPolice.trafficCars) {
            val dx = tv.x - truck.x; val dz = tv.z - truck.z
            if (dx * dx + dz * dz > farSq) continue
            animateTruckWheels(tv.node, tv.wheelSpin, 0f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, tv.x, tv.y, tv.z)
            Matrix.rotateM(modelMatrix, 0, tv.yawDeg, 0f, 1f, 0f)
            tv.node.draw(shader, vp, modelMatrix, mvpScratch, pbrLibrary = pbrLib)
        }

        // Draw police pursuit SUVs
        for (pu in trafficAndPolice.policeUnits) {
            if (!pu.active) continue
            animateTruckWheels(pu.node, pu.wheelSpin, 0f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, pu.x, pu.y, pu.z)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(pu.yawRad.toDouble()).toFloat(), 0f, 1f, 0f)
            pu.node.draw(shader, vp, modelMatrix, mvpScratch, pbrLibrary = pbrLib)
        }

        // Draw glowing golden mission destination beacon
        val tx = targetX; val tz = targetZ
        if (!inMirrorPass && tx != null && tz != null && activeRoute == ScreenRoute.PLAYING) {
            val ty = mapData.getSurfaceHeight(tx, tz)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, tx, ty, tz)
            targetBeacon.draw(shader, vp, modelMatrix, mvpScratch)
        }

        // Rain particles smoothly fade in/out during weather transitions
        if (!inMirrorPass && rainMix > 0.03f && activeRoute == ScreenRoute.PLAYING) {
            rainPhase = (rainPhase + dt * (22f + rainMix * 10f)) % 18f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, truck.x, truck.y + 16f - rainPhase, truck.z)
            rainMesh.draw(shader, vp, modelMatrix, mvpScratch, overrideAlpha = 0.54f * rainMix)
        }

        // Pooled diesel exhaust smoke, off-road dust, rain spray & falling gravel particles
        if (!inMirrorPass && (activeRoute == ScreenRoute.PLAYING || activeRoute == ScreenRoute.GARAGE)) {
            drawParticles(vp)
        }
    }

    private fun updateCabinAnimations(dt: Float, simDt: Float) {
        cabinTime += dt
        val steerTarget = if (input.steerAxis != 0f) {
            input.steerAxis
        } else {
            (if (input.right) 1f else 0f) - (if (input.left) 1f else 0f)
        }
        val targetWheelDeg = steerTarget * 210f
        wheelDisplayDeg += (targetWheelDeg - wheelDisplayDeg) * min(1f, dt * 11f)
        val idleVib = sin(cabinTime * 38f) * (if (truck.throttleLevel > 0.2f) 0.55f else 0.18f)
        currentTruckModel.findNode("cabin_wheel")?.dynamicRotZ = wheelDisplayDeg + idleVib

        // Interactive 3D gear lever tilt according to active R/N/1-5 gear
        val (gx, gz) = when (truck.gear) {
            -1 -> 14f to -14f
            0 -> 0f to 0f
            1 -> 14f to -7f
            2 -> -14f to -14f
            3 -> -14f to 0f
            4 -> -14f to 14f
            else -> 14f to 14f
        }
        currentTruckModel.findNode("cabin_shifter")?.let { sh ->
            val sl = min(1f, dt * 14f)
            sh.dynamicRotX += (gx - sh.dynamicRotX) * sl
            sh.dynamicRotZ += (gz - sh.dynamicRotZ) * sl
        }

        // Spring-damped swaying brass highway bell reacting to steering jerk & offroad bumps
        val steerDelta = (steerTarget - lastSteerAxis) / dt.coerceAtLeast(0.01f)
        lastSteerAxis = steerTarget
        val targetBell = (-steerTarget * 16f - steerDelta * 1.4f).coerceIn(-30f, 30f)
        bellVel += (targetBell - bellAngleDeg) * 18f * dt
        bellVel *= (1f - min(0.95f, dt * 3.8f))
        bellAngleDeg = (bellAngleDeg + bellVel * dt * 8f).coerceIn(-32f, 32f)
        val bumpSwing = if (truck.offroad && abs(truck.speedMs) > 2f) sin(cabinTime * 11f) * 6f else 0f
        currentTruckModel.findNode("cabin_bell")?.dynamicRotZ = bellAngleDeg + bumpSwing

        // Animated twin windshield wipers during rain or manual switch
        val runWipers = (weather == WeatherMode.RAIN || wipersManualOn)
        if (runWipers) {
            wiperPhase += simDt * 4.2f
            val sweep = ((sin(wiperPhase) * 0.5f + 0.5f) * 68f)
            wiperAngleDeg += (sweep - wiperAngleDeg) * min(1f, dt * 16f)
        } else {
            wiperAngleDeg += (0f - wiperAngleDeg) * min(1f, dt * 8f)
        }
        currentTruckModel.findNode("wiper_right")?.dynamicRotZ = wiperAngleDeg
        currentTruckModel.findNode("wiper_left")?.dynamicRotZ = wiperAngleDeg

        // Tipper trolley hydraulic PTO lever tilts back while unloading bajri!
        currentTruckModel.findNode("cabin_pto_lever")?.let { pto ->
            val targetX = if (truck.isTipping) -28f else 0f
            pto.dynamicRotX += (targetX - pto.dynamicRotX) * min(1f, dt * 8f)
        }
    }

    @Volatile var engineLevelCache = 1
    @Volatile var brakeLevelCache = 1
    @Volatile var tyreLevelCache = 1
    @Volatile var fuelLevelCache = 1

    private fun startMissionInternal(m: MissionDef) {
        val startPt = mapData.missionPoints.firstOrNull { it.id == m.startPointId }
        val targetPt = mapData.missionPoints.firstOrNull { it.id == m.targetPointId }
        val spawnX = startPt?.x ?: (mapData.spawns.firstOrNull()?.x ?: 0f)
        val spawnZ = startPt?.z ?: (mapData.spawns.firstOrNull()?.z ?: 0f)
        val yawDeg = if (targetPt != null) {
            Math.toDegrees(kotlin.math.atan2((targetPt.x - spawnX).toDouble(), (targetPt.z - spawnZ).toDouble())).toFloat()
        } else (mapData.spawns.firstOrNull()?.yawDeg ?: 0f)

        val maxFuel = currentTruckSpec.baseFuelLiters + (fuelLevelCache - 1) * 25f
        truck.reset(spawnX, spawnZ, yawDeg, maxFuel, currentTruckSpec.baseCapacityTons, m.cargoTons)
        clockHour = m.startHour
        weather = m.weather
        truck.headlightsOn = (m.startHour < 6.5f || m.startHour >= 18.5f || m.weather != WeatherMode.CLEAR)
        targetX = targetPt?.x
        targetZ = targetPt?.z
        activeMissionIsOverload = m.cargoTons > currentTruckSpec.baseCapacityTons
        activeMissionIsIllegal = m.startWanted > 0 || m.type == com.example.game.MissionType.POLICE_ESCAPE
        trafficAndPolice.reset(m.startWanted)
        lookYawOffset = 0f; lookPitchOffset = 0f
    }

    private fun startFreeRoamInternal() {
        val sp = mapData.spawns.firstOrNull()
        val maxFuel = currentTruckSpec.baseFuelLiters + (fuelLevelCache - 1) * 25f
        truck.reset(sp?.x ?: 0f, sp?.z ?: 0f, sp?.yawDeg ?: 0f, maxFuel, currentTruckSpec.baseCapacityTons, 4f)
        clockHour = 10.5f
        weather = WeatherMode.CLEAR
        targetX = null; targetZ = null
        activeMissionIsOverload = false
        activeMissionIsIllegal = false
        trafficAndPolice.reset(0)
        lookYawOffset = 0f; lookPitchOffset = 0f
    }

    private fun animateTruckWheels(node: MeshNode, spinDeg: Float, steerDeg: Float) {
        node.findNode("wheel_FL")?.let { it.dynamicRotY = steerDeg; it.dynamicRotX = spinDeg }
        node.findNode("wheel_FR")?.let { it.dynamicRotY = steerDeg; it.dynamicRotX = spinDeg }
        // Twin-steer second front axle on Tata Signa 4825.TK steers proportionally (0.68x)
        node.findNode("wheel_FL2")?.let { it.dynamicRotY = steerDeg * 0.68f; it.dynamicRotX = spinDeg }
        node.findNode("wheel_FR2")?.let { it.dynamicRotY = steerDeg * 0.68f; it.dynamicRotX = spinDeg }
        node.findNode("wheel_R1L")?.dynamicRotX = spinDeg
        node.findNode("wheel_R1R")?.dynamicRotX = spinDeg
        node.findNode("wheel_R2L")?.dynamicRotX = spinDeg
        node.findNode("wheel_R2R")?.dynamicRotX = spinDeg
        node.findNode("wheel_R3L")?.dynamicRotX = spinDeg
        node.findNode("wheel_R3R")?.dynamicRotX = spinDeg
    }

    private fun updateDrivingCamera(dt: Float) {
        val totalYaw = truck.yawRad + lookYawOffset
        val fwdX = sin(totalYaw); val fwdZ = cos(totalYaw)
        val tFwdX = sin(truck.yawRad); val tFwdZ = cos(truck.yawRad)
        val lerp = min(1f, dt * 6.5f)

        when (cameraMode) {
            CameraMode.CHASE -> {
                val tx = truck.x - fwdX * 19.5f
                val tz = truck.z - fwdZ * 19.5f
                val ty = maxOf(truck.y + 8.2f + lookPitchOffset * 5f, mapData.getTerrainHeight(tx, tz) + 3.2f)
                camX += (tx - camX) * lerp
                camY += (ty - camY) * lerp
                camZ += (tz - camZ) * lerp
                activeCamX = camX; activeCamY = camY; activeCamZ = camZ
                activeLookX = truck.x + tFwdX * 8f; activeLookY = truck.y + 2.8f; activeLookZ = truck.z + tFwdZ * 8f
                Matrix.setLookAtM(viewMatrix, 0, activeCamX, activeCamY, activeCamZ, activeLookX, activeLookY, activeLookZ, 0f, 1f, 0f)
            }
            CameraMode.CABIN -> {
                val cabZ = cabZForCurrentTruck()
                val rx = cos(truck.yawRad); val rz = -sin(truck.yawRad)
                val localEyeX = if (currentTruckSpec.id == "tata_signa_4825tk") -0.32f else -0.18f
                activeCamX = truck.x + rx * localEyeX + tFwdX * (cabZ - 0.16f)
                activeCamZ = truck.z + rz * localEyeX + tFwdZ * (cabZ - 0.16f)
                activeCamY = truck.y + 3.00f
                activeLookX = activeCamX + fwdX * 22f
                activeLookZ = activeCamZ + fwdZ * 22f
                activeLookY = activeCamY - 1.45f - lookPitchOffset * 7f
                Matrix.setLookAtM(viewMatrix, 0, activeCamX, activeCamY, activeCamZ, activeLookX, activeLookY, activeLookZ, 0f, 1f, 0f)
            }
            CameraMode.BONNET -> {
                val cabZ = cabZForCurrentTruck()
                activeCamX = truck.x + tFwdX * (cabZ + 1.25f)
                activeCamZ = truck.z + tFwdZ * (cabZ + 1.25f)
                activeCamY = truck.y + 2.40f
                activeLookX = activeCamX + fwdX * 26f
                activeLookY = activeCamY - 1.0f - lookPitchOffset * 5f
                activeLookZ = activeCamZ + fwdZ * 26f
                Matrix.setLookAtM(viewMatrix, 0, activeCamX, activeCamY, activeCamZ, activeLookX, activeLookY, activeLookZ, 0f, 1f, 0f)
            }
            CameraMode.TOP -> {
                activeCamX = truck.x - tFwdX * 8f
                activeCamZ = truck.z - tFwdZ * 8f
                activeCamY = truck.y + 42f
                activeLookX = truck.x + tFwdX * 6f; activeLookY = truck.y; activeLookZ = truck.z + tFwdZ * 6f
                Matrix.setLookAtM(viewMatrix, 0, activeCamX, activeCamY, activeCamZ, activeLookX, activeLookY, activeLookZ, 0f, 1f, 0f)
            }
        }
    }

    private data class Atmosphere(
        val skyR: Float, val skyG: Float, val skyB: Float,
        val sunR: Float, val sunG: Float, val sunB: Float,
        val ambSkyR: Float, val ambSkyG: Float, val ambSkyB: Float,
        val ambGndR: Float, val ambGndG: Float, val ambGndB: Float,
        val lightX: Float, val lightY: Float, val lightZ: Float,
        val fogDensity: Float,
        val shadowStrength: Float
    )

    private fun computeAtmosphere(hour: Float, w: WeatherMode): Atmosphere {
        // Real astronomical sun/moon elevation arc across 24 hours (06:00 sunrise -> 12:30 zenith -> 19:00 sunset)
        val sunTheta = ((hour - 6.0f) / 13.0f) * PI.toFloat()
        val isDayArc = hour in 5.4f..19.4f
        val rawSunY = if (isDayArc) sin(sunTheta.coerceIn(0.08f, (PI - 0.08).toFloat())) else 0.42f
        val sunX = if (isDayArc) cos(sunTheta) * 0.92f else -0.45f
        val sunZ = if (isDayArc) 0.36f else 0.62f
        val normLen = kotlin.math.sqrt(sunX * sunX + rawSunY * rawSunY + sunZ * sunZ).coerceAtLeast(0.01f)
        val lightX = sunX / normLen
        val lightY = (rawSunY / normLen).coerceIn(0.18f, 0.96f)
        val lightZ = sunZ / normLen

        val dayFactor = when {
            hour in 7.2f..16.8f -> 1f
            hour in 5.0f..7.2f -> (hour - 5.0f) / 2.2f
            hour in 16.8f..19.4f -> 1f - (hour - 16.8f) / 2.6f
            else -> 0f
        }.coerceIn(0f, 1f)
        val dusk = if (hour in 5.0f..7.8f || hour in 16.4f..19.6f) {
            1f - abs(if (hour < 12f) hour - 6.3f else hour - 18.0f) / 1.55f
        } else 0f
        val duskClamped = dusk.coerceIn(0f, 1f)

        var skyR = 0.045f + 0.54f * dayFactor + 0.30f * duskClamped
        var skyG = 0.068f + 0.68f * dayFactor + 0.09f * duskClamped
        var skyB = 0.14f + 0.72f * dayFactor - 0.14f * duskClamped
        var fogD = 0.12f + (1f - dayFactor) * 0.24f

        // Smoothly cross-blend fog & rain atmospheres using fogMix and rainMix
        val fogSkyR = 0.44f + 0.32f * dayFactor
        val fogSkyG = 0.47f + 0.32f * dayFactor
        val fogSkyB = 0.50f + 0.29f * dayFactor
        skyR += (fogSkyR - skyR) * fogMix * 0.85f
        skyG += (fogSkyG - skyG) * fogMix * 0.85f
        skyB += (fogSkyB - skyB) * fogMix * 0.85f
        fogD += (1.58f - fogD) * fogMix

        skyR *= (1f - rainMix * 0.36f)
        skyG *= (1f - rainMix * 0.32f)
        skyB *= (1f - rainMix * 0.20f)
        if (w == WeatherMode.RAIN && fogD < 0.88f) fogD = 0.88f * rainMix + fogD * (1f - rainMix)

        val sunR = (0.20f + 0.84f * dayFactor + 0.20f * duskClamped) * (1f - rainMix * 0.30f)
        val sunG = (0.24f + 0.72f * dayFactor + 0.04f * duskClamped) * (1f - rainMix * 0.28f)
        val sunB = (0.36f + 0.54f * dayFactor - 0.22f * duskClamped) * (1f - rainMix * 0.18f)

        val shadowStrength = (0.16f + 0.32f * dayFactor * lightY.coerceIn(0.25f, 1f)).coerceIn(0.16f, 0.46f)

        return Atmosphere(
            skyR.coerceIn(0f, 1f), skyG.coerceIn(0f, 1f), skyB.coerceIn(0f, 1f),
            sunR.coerceIn(0f, 1f), sunG.coerceIn(0f, 1f), sunB.coerceIn(0f, 1f),
            0.22f + 0.45f * dayFactor, 0.24f + 0.48f * dayFactor, 0.34f + 0.45f * dayFactor,
            0.10f + 0.22f * dayFactor, 0.11f + 0.24f * dayFactor, 0.12f + 0.16f * dayFactor,
            lightX, lightY, lightZ,
            fogD,
            shadowStrength
        )
    }

    private fun buildRainStreaks(): GlMesh {
        val mb = MeshBuilder()
        var seed = 113L
        fun rnd(): Float { seed = (seed * 16807L) % 2147483647L; return seed.toFloat() / 2147483647f }
        for (i in 0 until 130) {
            val rx = (rnd() - 0.5f) * 56f
            val ry = rnd() * 26f
            val rz = (rnd() - 0.5f) * 56f
            mb.addBeam(rx, ry, rz, rx, ry - 2.6f, rz, 0.06f, 0xAED6F1)
        }
        return mb.build(doubleSided = true, emissive = 0.6f, alpha = 0.52f)
    }

    private fun nextRand(): Float {
        pSeed = (pSeed * 16807L) % 2147483647L
        return pSeed.toFloat() / 2147483647f
    }

    private fun spawnParticle(x: Float, y: Float, z: Float, vx: Float, vy: Float, vz: Float, life: Float, scale: Float, kind: Int) {
        val i = pCursor
        pCursor = (pCursor + 1) % maxParticles
        pActive[i] = true
        pX[i] = x; pY[i] = y; pZ[i] = z
        pVx[i] = vx; pVy[i] = vy; pVz[i] = vz
        pLife[i] = life; pMaxLife[i] = life
        pScale[i] = scale; pKind[i] = kind
    }

    private fun updateParticles(dt: Float) {
        val fwdX = sin(truck.yawRad)
        val fwdZ = cos(truck.yawRad)
        val rightX = cos(truck.yawRad)
        val rightZ = -sin(truck.yawRad)

        // 1. Diesel exhaust smoke puff from vertical exhaust stack (-1.32, 4.35, 2.35)
        val smokeRate = if (truck.throttleLevel > 0.2f) 0.065f else 0.16f
        exhaustAccum += dt
        if (exhaustAccum >= smokeRate && truck.fuelLiters > 0.1f) {
            exhaustAccum = 0f
            val sx = truck.x + rightX * (-1.32f) + fwdX * 2.35f
            val sy = truck.y + 4.35f
            val sz = truck.z + rightZ * (-1.32f) + fwdZ * 2.35f
            val heavy = truck.throttleLevel > 0.25f || truck.cargoTons > truck.maxCapacityTons
            spawnParticle(
                sx, sy, sz,
                vx = (nextRand() - 0.5f) * 0.9f - fwdX * 1.1f,
                vy = if (heavy) 3.4f else 2.0f,
                vz = (nextRand() - 0.5f) * 0.9f - fwdZ * 1.1f,
                life = if (heavy) 1.35f else 0.95f,
                scale = if (heavy) 0.85f else 0.52f,
                kind = 0
            )
        }

        // 2. Off-road dust plumes OR wet rain spray behind rear wheels
        val absSpd = abs(truck.speedMs)
        if (absSpd > 2.4f && (truck.offroad || weather == WeatherMode.RAIN)) {
            sprayAccum += dt
            val interval = (0.14f - absSpd * 0.004f).coerceIn(0.05f, 0.14f)
            if (sprayAccum >= interval) {
                sprayAccum = 0f
                val kind = if (weather == WeatherMode.RAIN && !truck.offroad) 2 else 1
                val side = if (nextRand() < 0.5f) -1.25f else 1.25f
                val wx = truck.x + rightX * side - fwdX * 3.2f
                val wy = truck.y + 0.55f
                val wz = truck.z + rightZ * side - fwdZ * 3.2f
                spawnParticle(
                    wx, wy, wz,
                    vx = (nextRand() - 0.5f) * 1.6f - fwdX * 1.8f,
                    vy = 1.2f + nextRand() * 1.4f,
                    vz = (nextRand() - 0.5f) * 1.6f - fwdZ * 1.8f,
                    life = if (kind == 2) 0.55f else 0.95f,
                    scale = if (kind == 2) 0.72f else 0.95f,
                    kind = kind
                )
            }
        }

        // 3. Falling bajri gravel chunks while hydraulic dump bed tips!
        if (truck.isTipping && truck.bedTipAngleDeg > 20f && truck.cargoTons > 0.1f) {
            gravelAccum += dt
            if (gravelAccum >= 0.045f) {
                gravelAccum = 0f
                val gx = truck.x - fwdX * 4.8f + (nextRand() - 0.5f) * 1.8f
                val gy = truck.y + 2.0f
                val gz = truck.z - fwdZ * 4.8f + (nextRand() - 0.5f) * 1.8f
                spawnParticle(
                    gx, gy, gz,
                    vx = (nextRand() - 0.5f) * 2.0f - fwdX * 2.5f,
                    vy = -1.2f,
                    vz = (nextRand() - 0.5f) * 2.0f - fwdZ * 2.5f,
                    life = 0.85f,
                    scale = 0.58f + nextRand() * 0.35f,
                    kind = 3
                )
            }
        }

        for (i in 0 until maxParticles) {
            if (!pActive[i]) continue
            pLife[i] -= dt
            if (pLife[i] <= 0f) {
                pActive[i] = false
                continue
            }
            pX[i] += pVx[i] * dt
            pY[i] += pVy[i] * dt
            pZ[i] += pVz[i] * dt
            if (pKind[i] == 3) {
                pVy[i] -= 14f * dt // gravity for pouring bajri gravel
            } else {
                pScale[i] += dt * (if (pKind[i] == 0) 0.75f else 0.95f)
            }
        }
    }

    private fun drawParticles(vp: FloatArray) {
        for (i in 0 until maxParticles) {
            if (!pActive[i]) continue
            val t = (pLife[i] / pMaxLife[i]).coerceIn(0f, 1f)
            val col = when (pKind[i]) {
                0 -> smokeCol
                1 -> dustCol
                2 -> sprayCol
                else -> gravelCol
            }
            val alpha = when (pKind[i]) {
                0 -> t * 0.48f
                1 -> t * 0.42f
                2 -> t * 0.46f
                else -> t * 0.92f
            }
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, pX[i], pY[i], pZ[i])
            val sc = pScale[i]
            Matrix.scaleM(modelMatrix, 0, sc, sc, sc)
            particleMesh.draw(shader, vp, modelMatrix, mvpScratch, overrideColor = col, overrideAlpha = alpha)
        }
    }

    fun release() {
        released = true
        pendingWorld = null
        if (worldInitialized) {
            world.release()
            truckModels.values.forEach { it.release() }
            targetBeacon.release()
            redBeaconMesh.release()
            blueBeaconMesh.release()
            rainMesh.release()
            particleMesh.release()
            headlightBeamMesh.release()
            if (::cabinCluster.isInitialized) cabinCluster.release()
            pbrLib.release()
            signaTextures.release()
            postProcess.release()
            mirrorLeft.release()
            mirrorRight.release()
            mirrorCenter.release()
        }
        if (::shader.isInitialized) {
            shader.release()
        }
    }
}
