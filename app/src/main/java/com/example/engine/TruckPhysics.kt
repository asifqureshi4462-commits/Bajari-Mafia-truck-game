package com.example.engine

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.tan

class ControlInput {
    @Volatile var throttle = false
    @Volatile var brake = false
    @Volatile var left = false
    @Volatile var right = false
    @Volatile var steerAxis = 0f // -1 (left) to +1 (right) from steering wheel / tilt
    @Volatile var handbrake = false
    @Volatile var horn = false
    @Volatile var manualGearShiftDelta = 0 // +1 / -1 queued
    @Volatile var targetGearRequest: Int? = null // Direct R(-1), N(0), 1..5 request
}

data class PhysicsStepEvent(
    val hardCrashIntensity: Float = 0f,
    val hitSolid: Boolean = false,
    val shiftBlockedMsg: String? = null,
    val airBrakeHissIntensity: Float = 0f
)

/**
 * Heavy Rajouri dumper truck physics with progressive RACE/BRAKE pressure,
 * realistic R / N / 1-5 gear transmission with clutch transition & high-speed safety lock,
 * cargo weight, rain/mud skid, diesel burn, headlights, and damage.
 */
class TruckPhysics {
    var x = 0f
    var y = 0f
    var z = 0f
    var yawRad = 0f
    var pitchRad = 0f
    var rollRad = 0f

    var speedMs = 0f // signed: +forward, -reverse
    var steerAngleRad = 0f
    var wheelSpinDeg = 0f

    var fuelLiters = 110f
    var maxFuelLiters = 110f
    var damage = 0f // 0..100
    var cargoIntegrity = 100f // 0..100
    var cargoTons = 0f
    var maxCapacityTons = 12f
    var headlightsOn = true
    var offroad = false
    var gear = 1 // -1=R, 0=N, 1..5
    var rpm = 0.2f

    var throttleLevel = 0f // 0..1 smooth accelerator pressure
    var brakeLevel = 0f    // 0..1 smooth air-brake pressure
    var airBrakePressureBar = 8.8f // 0..10 BAR pneumatic reservoir tank pressure
    var airBrakeAppliedBar = 0f  // 0..8 BAR live pressure delivered to brake chambers
    var shiftBlendTimer = 0f // smooth clutch engagement after gear change

    var lateralSlip = 0f
    var slowMoTimer = 0f
    var bedTipAngleDeg = 0f
    var isTipping = false
    var currentGripPct = 90
    private var tipPhaseTimer = 0f
    private var brakeWasHeld = false
    private var handbrakeWasOn = false

    fun reset(spawnX: Float, spawnZ: Float, spawnYawDeg: Float, maxFuel: Float, capacityTons: Float, cargo: Float) {
        x = spawnX
        z = spawnZ
        yawRad = Math.toRadians(spawnYawDeg.toDouble()).toFloat()
        pitchRad = 0f
        rollRad = 0f
        speedMs = 0f
        steerAngleRad = 0f
        wheelSpinDeg = 0f
        maxFuelLiters = maxFuel
        fuelLiters = maxFuel
        damage = 0f
        cargoIntegrity = 100f
        maxCapacityTons = capacityTons
        cargoTons = cargo
        gear = 1
        rpm = 0.20f
        throttleLevel = 0f
        brakeLevel = 0f
        airBrakePressureBar = 8.8f
        airBrakeAppliedBar = 0f
        shiftBlendTimer = 0f
        lateralSlip = 0f
        slowMoTimer = 0f
        bedTipAngleDeg = 0f
        isTipping = false
        tipPhaseTimer = 0f
        brakeWasHeld = false
        handbrakeWasOn = false
    }

    fun startTipping() {
        isTipping = true
        tipPhaseTimer = 0f
    }

    fun updateTipping(dt: Float): Boolean {
        if (!isTipping) return true
        tipPhaseTimer += dt
        when {
            tipPhaseTimer < 1.15f -> {
                val p = (tipPhaseTimer / 1.15f).coerceIn(0f, 1f)
                bedTipAngleDeg = p * 44f
                cargoTons = max(0f, cargoTons - dt * maxCapacityTons * 0.65f)
            }
            tipPhaseTimer < 1.85f -> {
                bedTipAngleDeg = 44f
                cargoTons = 0f
            }
            tipPhaseTimer < 2.35f -> {
                val p = ((tipPhaseTimer - 1.85f) / 0.50f).coerceIn(0f, 1f)
                bedTipAngleDeg = (1f - p) * 44f
            }
            else -> {
                bedTipAngleDeg = 0f
                isTipping = false
                return true
            }
        }
        return false
    }

    /**
     * Validates gear changes for safety at high speed.
     * Returns null when shift succeeded, or a warning message key when blocked.
     */
    fun tryShiftGear(targetGear: Int): String? {
        val clamped = targetGear.coerceIn(-1, 5)
        if (clamped == gear) return null

        val kmhSigned = speedMs * 3.6f
        val kmhAbs = abs(kmhSigned)

        // Neutral is always safe — immediately disconnects engine drive
        if (clamped == 0) {
            gear = 0
            shiftBlendTimer = 0.14f
            return null
        }

        // Prevent shifting into Reverse while rolling forward fast
        if (clamped == -1 && kmhSigned > 9f) {
            return "UNSAFE_REVERSE"
        }

        // Prevent shifting into Forward gears while reversing fast
        if (clamped > 0 && kmhSigned < -9f) {
            return "UNSAFE_FORWARD"
        }

        // Prevent dangerous downshifts at high speed that would blow the gearbox
        val safeDownshiftLimitKmh = when (clamped) {
            1 -> 28f
            2 -> 42f
            3 -> 56f
            4 -> 70f
            else -> 95f
        }
        if (clamped in 1..4 && clamped < gear && kmhAbs > safeDownshiftLimitKmh) {
            return "UNSAFE_DOWNSHIFT"
        }

        gear = clamped
        shiftBlendTimer = 0.24f
        return null
    }

    fun step(
        dt: Float,
        input: ControlInput,
        map: MapData,
        topSpeedKmh: Float,
        baseAccel: Float,
        baseBrake: Float,
        tyreGripLevel: Int,
        weatherWetness: Float,
        isFog: Boolean,
        manualGear: Boolean,
        steerSensitivity: Float
    ): PhysicsStepEvent {
        if (slowMoTimer > 0f) slowMoTimer = max(0f, slowMoTimer - dt)
        if (shiftBlendTimer > 0f) shiftBlendTimer = max(0f, shiftBlendTimer - dt)

        // Check surface
        val onRoad = map.isOnRoad(x, z, 0.6f)
        offroad = !onRoad

        // Detect pneumatic air-brake / handbrake release for realistic "PSSHHH!" hiss
        var airBrakeHiss = 0f
        if (brakeWasHeld && !input.brake && brakeLevel > 0.28f) {
            airBrakeHiss = max(airBrakeHiss, brakeLevel.coerceIn(0.45f, 1.0f))
        }
        if (handbrakeWasOn && !input.handbrake) {
            airBrakeHiss = max(airBrakeHiss, 0.92f)
        }
        brakeWasHeld = input.brake
        handbrakeWasOn = input.handbrake

        // Smooth progressive pedal response for realistic heavy truck feel
        val targetThrottle = if (input.throttle && fuelLiters > 0.05f) 1f else 0f
        val targetBrake = if (input.brake) 1f else 0f
        throttleLevel += (targetThrottle - throttleLevel).coerceIn(-dt * 3.8f, dt * 3.2f)
        brakeLevel += (targetBrake - brakeLevel).coerceIn(-dt * 4.2f, dt * 4.8f)

        // Pneumatic air brake reservoir simulation (0..10 BAR)
        val hasFuelForCompressor = fuelLiters > 0.05f
        val compressorCharge = if (hasFuelForCompressor && airBrakePressureBar < 9.1f) {
            (0.28f + rpm * 0.95f) * dt
        } else 0f
        var airUse = 0f
        if (input.brake) airUse += (0.58f + brakeLevel * 0.42f) * dt
        if (input.horn) airUse += 0.34f * dt
        if (airBrakeHiss > 0.05f) airUse += airBrakeHiss * 0.65f
        val governorBleed = if (airBrakePressureBar > 9.3f) (airBrakePressureBar - 9.3f) * 2.5f * dt else 0f
        airBrakePressureBar = (airBrakePressureBar + compressorCharge - airUse - governorBleed).coerceIn(1.2f, 10.0f)
        val maxDeliverable = (airBrakePressureBar * 0.86f).coerceIn(0f, 8.2f)
        val targetApplied = when {
            input.handbrake -> maxDeliverable * 0.92f
            brakeLevel > 0.02f -> maxDeliverable * brakeLevel
            else -> 0f
        }
        airBrakeAppliedBar += (targetApplied - airBrakeAppliedBar) * min(1f, dt * 11f)

        // Handle direct R/N/1-5 gear button requests first (with safety interlock!)
        var shiftBlocked: String? = null
        val directReq = input.targetGearRequest
        if (directReq != null) {
            input.targetGearRequest = null
            shiftBlocked = tryShiftGear(directReq)
        } else if (input.manualGearShiftDelta != 0) {
            val delta = input.manualGearShiftDelta
            input.manualGearShiftDelta = 0
            shiftBlocked = tryShiftGear((gear + delta).coerceIn(-1, 5))
        }

        // Heavy load ratio & real-time road wetness/traction affect acceleration & braking smoothly
        val wet = weatherWetness.coerceIn(0f, 1f)
        val baseGrip = (0.76f + tyreGripLevel * 0.055f).coerceAtMost(1.0f)
        val wetPenalty = 1f - wet * 0.30f
        val offroadPenalty = if (offroad) (0.74f - wet * 0.14f) else 1.0f
        val fogPenalty = if (isFog && wet < 0.25f) 0.94f else 1.0f
        val surfGrip = (baseGrip * wetPenalty * offroadPenalty * fogPenalty).coerceIn(0.38f, 1.0f)
        currentGripPct = (surfGrip * 100f).toInt().coerceIn(38, 100)

        val overloadFactor = if (cargoTons > maxCapacityTons) 1.35f else 1.0f
        val weightRatio = 1f + (cargoTons / max(1f, maxCapacityTons)) * 0.48f * overloadFactor
        val accelEff = (baseAccel / weightRatio) * (0.86f + surfGrip * 0.14f)
        val brakeEff = (baseBrake / (0.68f + weightRatio * 0.32f)) * (0.64f + surfGrip * 0.36f)
        val roadMaxMs = (topSpeedKmh / 3.6f) * (if (cargoTons > maxCapacityTons) 0.88f else 1f)
        val maxMs = if (onRoad) roadMaxMs else roadMaxMs * (0.46f + tyreGripLevel * 0.04f - wet * 0.08f)
        val hasFuel = fuelLiters > 0.05f

        // Clutch smoothing factor during active gear transition
        val clutchFactor = if (shiftBlendTimer > 0f) 1f - (shiftBlendTimer / 0.24f) * 0.65f else 1f

        // Slope gravity component
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)
        val yFront = map.getSurfaceHeight(x + fwdX * 3.8f, z + fwdZ * 3.8f)
        val yRear = map.getSurfaceHeight(x - fwdX * 3.8f, z - fwdZ * 3.8f)
        val slopeSin = ((yFront - yRear) / 7.6f).coerceIn(-0.45f, 0.45f)
        speedMs -= slopeSin * 4.8f * dt

        // Handbrake force (strongest hold)
        if (input.handbrake) {
            val hbDecel = (brakeEff * 1.35f) * dt
            speedMs -= sign(speedMs) * min(abs(speedMs), hbDecel)
            if (abs(speedMs) < 0.08f) speedMs = 0f
            lateralSlip = (lateralSlip + abs(speedMs) * 0.06f).coerceAtMost(1f)
        } else if (brakeLevel > 0.04f) {
            // Pure realistic braking: slows smoothly and stops completely at 0 km/h
            val bDecel = (brakeEff * (0.35f + brakeLevel * 0.85f)) * dt
            speedMs -= sign(speedMs) * min(abs(speedMs), bDecel)
            if (abs(speedMs) < 0.10f) speedMs = 0f
        } else if (throttleLevel > 0.04f && hasFuel) {
            if (manualGear) {
                when (gear) {
                    -1 -> {
                        // Reverse gear: Race drives truck backward!
                        val revTorque = accelEff * 0.85f * throttleLevel * clutchFactor
                        speedMs -= revTorque * dt
                    }
                    0 -> {
                        // Neutral: engine disconnected from wheels — coasts naturally
                        val drag = if (onRoad) 0.9f else 2.1f
                        speedMs -= sign(speedMs) * min(abs(speedMs), drag * dt)
                    }
                    else -> {
                        val torqueMult = when (gear) {
                            1 -> 1.35f
                            2 -> 1.08f
                            3 -> 0.86f
                            4 -> 0.70f
                            else -> 0.56f
                        }
                        if (speedMs < 0f) {
                            speedMs += brakeEff * 0.9f * throttleLevel * dt
                        } else {
                            speedMs += accelEff * torqueMult * throttleLevel * clutchFactor * dt
                        }
                    }
                }
            } else {
                // Auto mode still respects explicit Reverse / Neutral selection!
                if (gear == -1) {
                    speedMs -= accelEff * 0.8f * throttleLevel * clutchFactor * dt
                } else if (gear == 0) {
                    val drag = if (onRoad) 0.9f else 2.1f
                    speedMs -= sign(speedMs) * min(abs(speedMs), drag * dt)
                } else {
                    if (speedMs < 0f) {
                        speedMs += brakeEff * 0.95f * throttleLevel * dt
                    } else {
                        speedMs += accelEff * throttleLevel * clutchFactor * dt
                    }
                }
            }
        } else {
            // Engine braking / rolling drag
            val drag = if (gear == 0) (if (onRoad) 0.55f else 1.8f) else (if (onRoad) 1.05f else 2.3f)
            speedMs -= sign(speedMs) * min(abs(speedMs), drag * dt)
            if (abs(speedMs) < 0.04f && abs(slopeSin) < 0.03f) speedMs = 0f
        }

        // Gear speed bounds
        val effectiveGearMax = when (gear) {
            -1 -> 6.8f // ~24 km/h reverse max
            0 -> maxMs
            1 -> maxMs * 0.25f
            2 -> maxMs * 0.44f
            3 -> maxMs * 0.64f
            4 -> maxMs * 0.83f
            else -> maxMs
        }

        if (manualGear) {
            when {
                gear == -1 -> {
                    if (speedMs < -effectiveGearMax) speedMs += min(-speedMs - effectiveGearMax, 5f * dt)
                    if (speedMs > 0.1f) speedMs -= min(speedMs, 2.5f * dt)
                }
                gear > 0 -> {
                    if (speedMs > effectiveGearMax) speedMs -= min(speedMs - effectiveGearMax, 4.8f * dt)
                    if (speedMs < -0.1f) speedMs += min(-speedMs, 2.5f * dt)
                }
                else -> {
                    speedMs = speedMs.coerceIn(-maxMs, maxMs)
                }
            }
        } else {
            // In auto mode, shift forward gears automatically when not in N or R
            if (gear != -1 && gear != 0) {
                if (speedMs > maxMs) speedMs -= min(speedMs - maxMs, 5.5f * dt)
                gear = when {
                    speedMs < 4.5f -> 1
                    speedMs < 8.4f -> 2
                    speedMs < 12.2f -> 3
                    speedMs < 16.0f -> 4
                    else -> 5
                }
            } else if (gear == -1 && speedMs < -6.8f) {
                speedMs = -6.8f
            }
        }

        // Realistic RPM curve (Neutral revs freely with Race pedal!)
        val targetRpm = when {
            gear == 0 -> if (hasFuel) 0.16f + throttleLevel * 0.78f else 0f
            !hasFuel -> 0f
            else -> {
                val ratio = (abs(speedMs) / max(1f, effectiveGearMax)).coerceIn(0f, 1.05f)
                (0.18f + ratio * 0.72f + throttleLevel * 0.12f).coerceIn(0.16f, 1.0f)
            }
        }
        rpm += (targetRpm - rpm) * min(1f, dt * 6.5f)

        // Diesel consumption (scales with load + throttle)
        if (hasFuel) {
            val idleBurn = 0.015f
            val loadBurn = (0.085f + abs(speedMs) * 0.008f) * throttleLevel * weightRatio
            fuelLiters = (fuelLiters - (idleBurn + loadBurn) * dt).coerceAtLeast(0f)
        }

        // Steering (buttons OR Tata-style wheel / tilt axis)
        val btnSteer = (if (input.left) 1f else 0f) - (if (input.right) 1f else 0f)
        val rawSteer = if (abs(input.steerAxis) > 0.015f) -input.steerAxis else btnSteer
        val maxSteer = (0.58f * steerSensitivity.coerceIn(0.6f, 1.5f)) / (1f + abs(speedMs) / 15f)
        val targetSteer = rawSteer.coerceIn(-1f, 1f) * maxSteer
        steerAngleRad += (targetSteer - steerAngleRad).coerceIn(-dt * 2.2f, dt * 2.2f)

        // Dynamic skid / lateral slip scaled smoothly by continuous surface grip
        if (abs(speedMs) > 5.5f && abs(steerAngleRad) > 0.14f) {
            lateralSlip = (lateralSlip + (1f - surfGrip) * dt * 2.8f).coerceAtMost(0.9f)
        } else {
            lateralSlip = (lateralSlip - dt * (1.6f + surfGrip * 1.1f)).coerceAtLeast(0f)
        }

        // Bicycle kinematics
        val wheelBase = 6.0f
        val dYaw = (speedMs / wheelBase) * tan(steerAngleRad) * (1f + lateralSlip * 0.25f) * dt
        val nextYaw = yawRad + dYaw
        val nextX = x + sin(nextYaw) * speedMs * dt
        val nextZ = z + cos(nextYaw) * speedMs * dt

        // Multi-point collision check
        val hitNext = collidesTruck(nextX, nextZ, nextYaw, map)
        var event = PhysicsStepEvent(shiftBlockedMsg = shiftBlocked, airBrakeHissIntensity = airBrakeHiss)
        if (hitNext && !collidesTruck(x, z, yawRad, map)) {
            val impact = abs(speedMs)
            if (impact > 4.2f) {
                val dmgAdd = ((impact - 3f) * 2.4f).coerceIn(2f, 28f)
                damage = (damage + dmgAdd).coerceAtMost(100f)
                if (cargoTons > 0f) {
                    cargoIntegrity = (cargoIntegrity - dmgAdd * 1.15f).coerceAtLeast(0f)
                }
                if (impact > 11f) slowMoTimer = 0.45f
                event = PhysicsStepEvent(hardCrashIntensity = (impact / 18f).coerceIn(0.2f, 1f), hitSolid = true, shiftBlockedMsg = shiftBlocked, airBrakeHissIntensity = airBrakeHiss)
            } else {
                event = PhysicsStepEvent(hardCrashIntensity = 0.1f, hitSolid = true, shiftBlockedMsg = shiftBlocked, airBrakeHissIntensity = airBrakeHiss)
            }
            speedMs *= -0.28f
        } else {
            yawRad = nextYaw
            x = nextX
            z = nextZ
        }

        // Terrain height & pitch
        val nf = sin(yawRad); val ng = cos(yawRad)
        val nyFront = map.getSurfaceHeight(x + nf * 4.0f, z + ng * 4.0f)
        val nyRear = map.getSurfaceHeight(x - nf * 4.0f, z - ng * 4.0f)
        val nyLeft = map.getSurfaceHeight(x - ng * 1.3f, z + nf * 1.3f)
        val nyRight = map.getSurfaceHeight(x + ng * 1.3f, z - nf * 1.3f)
        y = (nyFront + nyRear) * 0.5f
        val targetPitch = -atan2(nyFront - nyRear, 8.0f)
        val targetRoll = atan2(nyRight - nyLeft, 2.6f) * 0.7f + (steerAngleRad * speedMs * 0.012f)
        pitchRad += (targetPitch - pitchRad) * min(1f, dt * 8f)
        rollRad += (targetRoll - rollRad) * min(1f, dt * 8f)

        // Spin wheels (radius 0.62m)
        wheelSpinDeg = (wheelSpinDeg + (speedMs / 0.62f) * (180f / Math.PI.toFloat()) * dt) % 360f
        return event
    }

    private fun collidesTruck(cx: Float, cz: Float, yaw: Float, map: MapData): Boolean {
        val sn = sin(yaw); val cs = cos(yaw)
        for (offset in floatArrayOf(4.2f, 0f, -4.0f)) {
            if (map.collidesSolid(cx + sn * offset, cz + cs * offset, 1.55f)) return true
        }
        return false
    }

    fun speedKmh(): Float = abs(speedMs) * 3.6f

    fun gearLabel(): String = when (gear) {
        -1 -> "R"
        0 -> "N"
        else -> gear.toString()
    }
}
