package com.example.engine

import com.example.game.CheckpostPrompt
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

class TrafficVehicle(
    val node: MeshNode,
    val road: PolylineRoad,
    var segIdx: Int,
    var segT: Float,
    var dir: Int, // +1 or -1
    var speedMs: Float,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var yawDeg: Float = 0f,
    var wheelSpin: Float = 0f,
    var lateralYield: Float = 0f
)

class PoliceUnit(
    val node: MeshNode,
    var x: Float,
    var y: Float,
    var z: Float,
    var yawRad: Float,
    var speedMs: Float = 0f,
    var active: Boolean = true,
    var wheelSpin: Float = 0f
)

data class TrafficPoliceResult(
    val collidedWithVehicle: Boolean = false,
    val impactSpeed: Float = 0f,
    val checkpostPrompt: CheckpostPrompt? = null,
    val ranCheckpost: Boolean = false,
    val arrested: Boolean = false,
    val escaped: Boolean = false,
    val hornAlertedPolice: Boolean = false,
    val trafficYielded: Boolean = false
)

/**
 * Handles ambient left-hand Rajouri traffic, police checkposts (document check & challans),
 * 1 to 5 wanted stars, night headlight stealth detection, pursuit SUVs, and dirt-track escapes.
 */
class TrafficAndPoliceManager(
    private val map: MapData,
    val trafficCars: MutableList<TrafficVehicle>,
    val policeUnits: MutableList<PoliceUnit>
) {
    var wantedStars = 0
    var wantedTimer = 0f
    var escapeProgress = 0f
    var isEscaping = false
    var arrestTimer = 0f
    var beaconFlashTimer = 0f

    private val clearedCheckposts = HashSet<String>()
    private var lastPromptId: String? = null
    private var spawnCooldown = 0f
    private var hornAlertCooldown = 0f

    fun reset(initialWanted: Int) {
        wantedStars = initialWanted.coerceIn(0, 5)
        wantedTimer = if (wantedStars > 0) 20f else 0f
        escapeProgress = 0f
        isEscaping = false
        arrestTimer = 0f
        hornAlertCooldown = 0f
        clearedCheckposts.clear()
        lastPromptId = null
        trafficCars.forEach { it.lateralYield = 0f }
        policeUnits.forEach { it.active = false }
        if (wantedStars > 0) {
            ensurePoliceCount()
        }
    }

    fun clearCheckpost(id: String) {
        clearedCheckposts.add(id)
        lastPromptId = null
    }

    fun addWanted(stars: Int) {
        wantedStars = (wantedStars + stars).coerceIn(0, 5)
        escapeProgress = 0f
        isEscaping = false
        ensurePoliceCount()
    }

    fun update(
        dt: Float,
        truck: TruckPhysics,
        isNight: Boolean,
        playerHasOverload: Boolean,
        playerHasIllegalMission: Boolean,
        hornActive: Boolean = false
    ): TrafficPoliceResult {
        beaconFlashTimer += dt * 7f
        if (hornAlertCooldown > 0f) hornAlertCooldown = (hornAlertCooldown - dt).coerceAtLeast(0f)
        var hitVeh = false
        var hitSpeed = 0f
        var trafficYielded = false
        var hornAlertedPolice = false

        // 1. Update left-hand traffic vehicles along real Rajouri road polylines
        for (tv in trafficCars) {
            val pts = tv.road.points
            if (pts.size < 2) continue
            val i0 = tv.segIdx.coerceIn(0, pts.size - 2)
            val a = pts[i0]; val b = pts[i0 + 1]
            val dx = b.x - a.x; val dz = b.z - a.z
            val segLen = hypot(dx, dz).coerceAtLeast(1f)
            val ux = dx / segLen; val uz = dz / segLen

            val distHint = hypot(tv.x - truck.x, tv.z - truck.z)
            val shouldYield = hornActive && distHint < 58f
            val targetYield = if (shouldYield) 2.35f else 0f
            tv.lateralYield += (targetYield - tv.lateralYield) * min(1f, dt * 3.8f)
            if (shouldYield) trafficYielded = true

            val effSpeed = if (shouldYield) tv.speedMs * 0.65f else tv.speedMs
            tv.segT += (effSpeed * tv.dir * dt) / segLen
            if (tv.segT > 1f) {
                if (tv.segIdx + 1 < pts.size - 1) {
                    tv.segIdx++; tv.segT = 0f
                } else {
                    tv.dir = -1; tv.segT = 1f
                }
            } else if (tv.segT < 0f) {
                if (tv.segIdx - 1 >= 0) {
                    tv.segIdx--; tv.segT = 1f
                } else {
                    tv.dir = 1; tv.segT = 0f
                }
            }

            val cx = a.x + dx * tv.segT
            val cz = a.z + dz * tv.segT
            // India left-hand traffic offset + extra pull-over when player blows air horn
            val laneOffset = (if (tv.road.width >= 12f) 4.2f else 1.9f) + tv.lateralYield
            val fwdX = ux * tv.dir
            val fwdZ = uz * tv.dir
            val leftX = fwdZ
            val leftZ = -fwdX
            tv.x = cx + leftX * laneOffset
            tv.z = cz + leftZ * laneOffset
            tv.y = map.getSurfaceHeight(tv.x, tv.z)
            tv.yawDeg = Math.toDegrees(atan2(fwdX, fwdZ).toDouble()).toFloat()
            tv.wheelSpin = (tv.wheelSpin + effSpeed * 160f * dt) % 360f

            // Simple collision with player truck
            val dToPlayer = hypot(tv.x - truck.x, tv.z - truck.z)
            if (dToPlayer < 4.2f) {
                hitVeh = true
                hitSpeed = maxOf(hitSpeed, abs(truck.speedMs) + tv.speedMs * 0.5f)
                val pushX = (truck.x - tv.x) / dToPlayer.coerceAtLeast(0.5f)
                val pushZ = (truck.z - tv.z) / dToPlayer.coerceAtLeast(0.5f)
                truck.x += pushX * 0.6f
                truck.z += pushZ * 0.6f
                truck.speedMs *= -0.3f
                truck.damage = (truck.damage + 6f).coerceAtMost(100f)
                if (abs(truck.speedMs) > 6f) {
                    addWanted(1)
                }
            }
        }

        // 2. Police Checkposts (Document check / Challan / Run-through)
        var prompt: CheckpostPrompt? = null
        var ranCp = false
        for (cp in map.checkposts) {
            if (clearedCheckposts.contains(cp.id)) continue
            val d = hypot(truck.x - cp.x, truck.z - cp.z)
            if (d < 22f) {
                if (truck.speedKmh() < 16f && (wantedStars == 0 || d < 14f)) {
                    prompt = CheckpostPrompt(cp.id, cp.name, cp.fine, playerHasOverload)
                    lastPromptId = cp.id
                } else if (d < 10f && truck.speedKmh() > 26f) {
                    // Smashed through checkpost!
                    clearedCheckposts.add(cp.id)
                    ranCp = true
                    addWanted(if (playerHasOverload) 2 else 1)
                    truck.damage = (truck.damage + 8f).coerceAtMost(100f)
                }
            } else if (lastPromptId == cp.id && d > 28f && truck.speedKmh() > 18f) {
                // Ran away from active document check
                clearedCheckposts.add(cp.id)
                lastPromptId = null
                if (playerHasOverload || playerHasIllegalMission) {
                    ranCp = true
                    addWanted(1)
                }
            } else if (hornActive && d < 38f && hornAlertCooldown <= 0f && (playerHasOverload || playerHasIllegalMission)) {
                // Loud air horn right next to a checkpost attracts police attention!
                hornAlertedPolice = true
                hornAlertCooldown = 6f
                addWanted(1)
            }
        }

        // 3. Police Chase & Escape AI
        var escaped = false
        var arrested = false
        val baseDetect = when {
            isNight && !truck.headlightsOn -> 55f
            isNight -> 115f
            else -> 130f
        }
        val detectionRange = if (hornActive) baseDetect + 42f else baseDetect

        if (wantedStars > 0) {
            spawnCooldown -= dt
            if (spawnCooldown <= 0f) {
                spawnCooldown = 3.5f
                ensurePoliceCount(truck)
            }

            var anySpotting = false
            var closestPolice = Float.MAX_VALUE
            val flashRed = sin(beaconFlashTimer) > 0f

            for (pu in policeUnits) {
                if (!pu.active) continue
                val dx = truck.x - pu.x
                val dz = truck.z - pu.z
                val dist = hypot(dx, dz).coerceAtLeast(0.1f)
                closestPolice = min(closestPolice, dist)

                if (dist < detectionRange) anySpotting = true

                // Police beacon node toggle
                pu.node.findNode("light_red")?.overrideEmissive = if (flashRed) 1.0f else 0.1f
                pu.node.findNode("light_blue")?.overrideEmissive = if (!flashRed) 1.0f else 0.1f

                // Chase steering
                val targetYaw = atan2(dx, dz)
                val diff = wrapAngle(targetYaw - pu.yawRad)
                pu.yawRad += diff.coerceIn(-dt * 2.2f, dt * 2.2f)
                val chaseSpeed = (12.5f + wantedStars * 1.4f).coerceAtMost(21f)
                pu.speedMs += (chaseSpeed - pu.speedMs) * min(1f, dt * 2.5f)
                // Slower on dirt tracks so player can escape off-road!
                val offMult = if (!map.isOnRoad(pu.x, pu.z, 1.0f)) 0.62f else 1f
                val nx = pu.x + sin(pu.yawRad) * pu.speedMs * offMult * dt
                val nz = pu.z + cos(pu.yawRad) * pu.speedMs * offMult * dt
                if (!map.collidesSolid(nx, nz, 1.2f)) {
                    pu.x = nx; pu.z = nz
                } else {
                    pu.yawRad += 0.9f * dt
                }
                pu.y = map.getSurfaceHeight(pu.x, pu.z)
                pu.wheelSpin = (pu.wheelSpin + pu.speedMs * 180f * dt) % 360f

                // Contact with player
                if (dist < 4.5f) {
                    hitVeh = true
                    hitSpeed = maxOf(hitSpeed, 8f)
                    truck.damage = (truck.damage + 12f * dt).coerceAtMost(100f)
                    if (truck.speedKmh() < 12f) {
                        arrestTimer += dt
                    }
                }
            }

            if (closestPolice < 9f && truck.speedKmh() < 12f) {
                arrestTimer += dt * 0.9f
            } else {
                arrestTimer = (arrestTimer - dt * 0.6f).coerceAtLeast(0f)
            }

            if (arrestTimer >= 3.2f) {
                arrested = true
            }

            // Escape logic: out of sight OR hiding deep on dirt tracks
            val hiddenOnDirt = !map.isOnMainHighway(truck.x, truck.z) && closestPolice > 65f
            if (!anySpotting || hiddenOnDirt) {
                isEscaping = true
                escapeProgress += dt / (10f + wantedStars * 2f)
                if (escapeProgress >= 1f) {
                    wantedStars = 0
                    escapeProgress = 0f
                    isEscaping = false
                    escaped = true
                    policeUnits.forEach { it.active = false }
                }
            } else {
                isEscaping = false
                escapeProgress = (escapeProgress - dt * 0.12f).coerceAtLeast(0f)
            }
        }

        return TrafficPoliceResult(
            collidedWithVehicle = hitVeh,
            impactSpeed = hitSpeed,
            checkpostPrompt = prompt,
            ranCheckpost = ranCp,
            arrested = arrested,
            escaped = escaped,
            hornAlertedPolice = hornAlertedPolice,
            trafficYielded = trafficYielded
        )
    }

    private fun ensurePoliceCount(truck: TruckPhysics? = null) {
        val desired = wantedStars.coerceIn(0, policeUnits.size)
        for (i in 0 until desired) {
            val pu = policeUnits[i]
            if (!pu.active) {
                val baseX = truck?.x ?: (map.spawns.firstOrNull()?.x ?: 0f)
                val baseZ = truck?.z ?: (map.spawns.firstOrNull()?.z ?: 0f)
                val angle = (i * 1.4f + (truck?.yawRad ?: 0f) + PI.toFloat())
                pu.x = baseX + sin(angle) * 95f
                pu.z = baseZ + cos(angle) * 95f
                pu.y = map.getSurfaceHeight(pu.x, pu.z)
                pu.yawRad = atan2(baseX - pu.x, baseZ - pu.z)
                pu.active = true
                pu.speedMs = 6f
            }
        }
        for (i in desired until policeUnits.size) {
            policeUnits[i].active = false
        }
    }

    private fun wrapAngle(rad: Float): Float {
        var a = rad
        while (a > PI) a -= (2.0 * PI).toFloat()
        while (a < -PI) a += (2.0 * PI).toFloat()
        return a
    }
}
