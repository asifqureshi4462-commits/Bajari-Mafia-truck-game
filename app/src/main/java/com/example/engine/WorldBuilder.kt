package com.example.engine

import android.content.Context
import android.opengl.Matrix
import com.example.game.TruckSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates batched OpenGL ES 2.0 world geometry from MapData (terrain, river, roads,
 * bridges, town buildings, pine trees, landmarks, checkposts, boulders) AND creates
 * procedural vehicle rigs matching the exact GLB asset contract.
 */
object WorldBuilder {

    data class BuiltWorld(
        val terrainMeshes: List<GlMesh>,
        val waterMesh: GlMesh?,
        val roadMesh: GlMesh?,
        val markingMesh: GlMesh?,
        val bridgeMesh: GlMesh?,
        val propMesh: GlMesh?,
        val emissivePropMesh: GlMesh?,
        val metalPropMesh: GlMesh? = null,
        val foliageMesh: GlMesh? = null,
        val mountainRockMesh: GlMesh? = null,
        val snowPeakMesh: GlMesh? = null,
        val checkpostBeacons: List<BeaconPair>,
        val glbChunks: List<MeshNode>,
        val shadowQuad: GlMesh,
        val extraBoxColliders: List<BoxCollider> = emptyList(),
        val extraTreeColliders: List<Vec2> = emptyList(),
        val extraHousePlacements: List<FloatArray> = emptyList()
    ) {
        fun release() {
            terrainMeshes.forEach { it.release() }
            waterMesh?.release()
            roadMesh?.release()
            markingMesh?.release()
            bridgeMesh?.release()
            propMesh?.release()
            emissivePropMesh?.release()
            metalPropMesh?.release()
            foliageMesh?.release()
            mountainRockMesh?.release()
            snowPeakMesh?.release()
            glbChunks.forEach { it.release() }
            shadowQuad.release()
        }
    }

    data class BeaconPair(val x: Float, val y: Float, val z: Float, val yawDeg: Float)

    /**
     * Builds all procedural world geometry purely on CPU memory (no OpenGL calls),
     * safe to execute on a background thread so frame #1 renders immediately.
     */
    fun buildWorld(map: MapData, highDetail: Boolean): BuiltWorld {
        val terrainMeshes = ArrayList<GlMesh>()
        val gridSegs = if (highDetail) 72 else 56
        val worldSize = 3200f
        val half = worldSize * 0.5f
        val step = worldSize / gridSegs

        // Split terrain into 2x2 chunks so indices stay clean & culling works well
        val chunkCells = gridSegs / 2
        for (cz in 0 until 2) {
            for (cx in 0 until 2) {
                val tb = MeshBuilder()
                val startX = cx * chunkCells
                val startZ = cz * chunkCells
                for (iz in startZ until startZ + chunkCells) {
                    for (ix in startX until startX + chunkCells) {
                        val x0 = -half + ix * step
                        val z0 = -half + iz * step
                        val x1 = x0 + step
                        val z1 = z0 + step

                        val y00 = map.getTerrainHeight(x0, z0)
                        val y10 = map.getTerrainHeight(x1, z0)
                        val y01 = map.getTerrainHeight(x0, z1)
                        val y11 = map.getTerrainHeight(x1, z1)

                        val mx = (x0 + x1) * 0.5f
                        val mz = (z0 + z1) * 0.5f
                        val my = (y00 + y10 + y01 + y11) * 0.25f

                        val slope = max(abs(y10 - y00), abs(y01 - y00)) / step
                        val hex = when {
                            map.isRawWater(mx, mz, 0f) -> 0x35687D
                            map.isRawWater(mx, mz, 14f) -> 0x8F8A7C // sandy riverbank shingle
                            my > 188f -> lerpColor(0x9BA3AB, 0xE6ECF2, ((my - 188f) / 48f).coerceIn(0f, 1f)) // alpine snow dusting
                            slope > 0.34f -> lerpColor(0x6D6E68, 0x857B6C, ((my - 20f) / 140f).coerceIn(0f, 1f)) // rocky cliff strata
                            map.isWood(mx, mz) -> 0x3D6231
                            else -> lerpColor(0x668447, 0x998766, (my / 195f).coerceIn(0f, 1f))
                        }
                        val r = ((hex shr 16) and 0xFF) / 255f
                        val g = ((hex shr 8) and 0xFF) / 255f
                        val b = (hex and 0xFF) / 255f
                        tb.addQuad(x0, y00, z0, x0, y01, z1, x1, y10, z0, x1, y11, z1, r, g, b)
                    }
                }
                terrainMeshes.add(tb.build(doubleSided = false, pbrMaterial = PbrMaterial.TERRAIN_GROUND))
            }
        }

        // Rivers ribbon mesh
        val waterMb = MeshBuilder()
        for (rv in map.rivers) {
            val pts = rv.points
            val hw = rv.width * 0.5f
            for (i in 1 until pts.size) {
                val a = pts[i - 1]; val b = pts[i]
                val segLen = hypot(b.x - a.x, b.z - a.z).coerceAtLeast(0.1f)
                val nx = -(b.z - a.z) / segLen * hw
                val nz = (b.x - a.x) / segLen * hw
                val steps = max(1, (segLen / 18f).toInt())
                for (s in 0 until steps) {
                    val t0 = s.toFloat() / steps
                    val t1 = (s + 1).toFloat() / steps
                    val ax = a.x + (b.x - a.x) * t0; val az = a.z + (b.z - a.z) * t0
                    val bx = a.x + (b.x - a.x) * t1; val bz = a.z + (b.z - a.z) * t1
                    waterMb.addQuad(
                        ax + nx, map.getTerrainHeight(ax + nx, az + nz) + 0.85f, az + nz,
                        ax - nx, map.getTerrainHeight(ax - nx, az - nz) + 0.85f, az - nz,
                        bx + nx, map.getTerrainHeight(bx + nx, bz + nz) + 0.85f, bz + nz,
                        bx - nx, map.getTerrainHeight(bx - nx, bz - nz) + 0.85f, bz - nz,
                        0.20f, 0.50f, 0.64f
                    )
                }
            }
        }

        // Roads & lane markings & street lamps & PBR architectural batches
        val roadMb = MeshBuilder()
        val markMb = MeshBuilder()
        val propMb = MeshBuilder()
        val metalPropMb = MeshBuilder()
        val foliageMb = MeshBuilder()
        val mountainRockMb = MeshBuilder()
        val snowPeakMb = MeshBuilder()
        val emissiveMb = MeshBuilder()

        // Towering snow-capped Pir Panjal Himalayan range framing the Rajouri valley
        RajouriLandmarks.addPirPanjalMountainRing(snowPeakMb, mountainRockMb)

        for (r in map.roads) {
            val hw = r.width * 0.5f
            val isHighway = r.width >= 12f
            val pts = r.points
            var distAcc = 0f
            var nextLamp = 25f
            var lampSide = 1f

            for (i in 1 until pts.size) {
                val a = pts[i - 1]; val b = pts[i]
                val segLen = hypot(b.x - a.x, b.z - a.z).coerceAtLeast(0.1f)
                val nx = -(b.z - a.z) / segLen
                val nz = (b.x - a.x) / segLen
                val sub = max(1, (segLen / 10f).toInt())

                for (s in 0 until sub) {
                    val t0 = s.toFloat() / sub
                    val t1 = (s + 1).toFloat() / sub
                    val x0 = a.x + (b.x - a.x) * t0; val z0 = a.z + (b.z - a.z) * t0
                    val x1 = a.x + (b.x - a.x) * t1; val z1 = a.z + (b.z - a.z) * t1
                    val y0 = map.getSurfaceHeight(x0, z0)
                    val y1 = map.getSurfaceHeight(x1, z1)

                    // Asphalt deck
                    roadMb.addQuad(
                        x0 - nx * hw, y0, z0 - nz * hw,
                        x0 + nx * hw, y0, z0 + nz * hw,
                        x1 - nx * hw, y1, z1 - nz * hw,
                        x1 + nx * hw, y1, z1 + nz * hw,
                        0.26f, 0.27f, 0.29f
                    )
                    // Shoulder dirt / footpath
                    val shW = if (isHighway) 2.2f else 1.4f
                    val sr = if (isHighway) 0.62f else 0.64f
                    val sg = if (isHighway) 0.63f else 0.56f
                    val sb = if (isHighway) 0.64f else 0.45f
                    for (side in floatArrayOf(-1f, 1f)) {
                        val o0 = side * hw
                        val o1 = side * (hw + shW)
                        roadMb.addQuad(
                            x0 + nx * o0, y0 - 0.1f, z0 + nz * o0,
                            x0 + nx * o1, y0 - 0.12f, z0 + nz * o1,
                            x1 + nx * o0, y1 - 0.1f, z1 + nz * o0,
                            x1 + nx * o1, y1 - 0.12f, z1 + nz * o1,
                            sr, sg, sb
                        )
                    }

                    // Markings
                    val dash = (distAcc % 14f) < 7f
                    if (isHighway) {
                        // Raised median strip
                        markMb.addQuad(
                            x0 - nx * 0.5f, y0 + 0.25f, z0 - nz * 0.5f,
                            x0 + nx * 0.5f, y0 + 0.25f, z0 + nz * 0.5f,
                            x1 - nx * 0.5f, y1 + 0.25f, z1 - nz * 0.5f,
                            x1 + nx * 0.5f, y1 + 0.25f, z1 + nz * 0.5f,
                            0.30f, 0.50f, 0.22f
                        )
                        // Yellow edge stripes
                        for (side in floatArrayOf(-1f, 1f)) {
                            val e = side * (hw - 0.55f)
                            markMb.addQuad(
                                x0 + nx * (e - 0.14f), y0 + 0.08f, z0 + nz * (e - 0.14f),
                                x0 + nx * (e + 0.14f), y0 + 0.08f, z0 + nz * (e + 0.14f),
                                x1 + nx * (e - 0.14f), y1 + 0.08f, z1 + nz * (e - 0.14f),
                                x1 + nx * (e + 0.14f), y1 + 0.08f, z1 + nz * (e + 0.14f),
                                0.92f, 0.72f, 0.16f
                            )
                            if (dash) {
                                val m = side * hw * 0.5f
                                markMb.addQuad(
                                    x0 + nx * (m - 0.12f), y0 + 0.08f, z0 + nz * (m - 0.12f),
                                    x0 + nx * (m + 0.12f), y0 + 0.08f, z0 + nz * (m + 0.12f),
                                    x1 + nx * (m - 0.12f), y1 + 0.08f, z1 + nz * (m - 0.12f),
                                    x1 + nx * (m + 0.12f), y1 + 0.08f, z1 + nz * (m + 0.12f),
                                    0.95f, 0.95f, 0.95f
                                )
                            }
                        }
                    } else if (dash) {
                        markMb.addQuad(
                            x0 - nx * 0.14f, y0 + 0.08f, z0 - nz * 0.14f,
                            x0 + nx * 0.14f, y0 + 0.08f, z0 + nz * 0.14f,
                            x1 - nx * 0.14f, y1 + 0.08f, z1 - nz * 0.14f,
                            x1 + nx * 0.14f, y1 + 0.08f, z1 + nz * 0.14f,
                            0.94f, 0.94f, 0.94f
                        )
                    }

                    distAcc += segLen / sub
                    if (isHighway && distAcc >= nextLamp) {
                        val idxInt = (nextLamp / 55f).toInt()
                        nextLamp += 55f
                        lampSide = -lampSide
                        val lx = x1 + nx * lampSide * (hw + 2.4f)
                        val lz = z1 + nz * lampSide * (hw + 2.4f)
                        val ly = map.getSurfaceHeight(lx, lz)
                        // Curved gooseneck highway streetlamp mast
                        val armTipX = lx - nx * lampSide * 2.4f
                        val armTipZ = lz - nz * lampSide * 2.4f
                        metalPropMb.addBox(lx, ly + 3.4f, lz, 0.24f, 6.8f, 0.24f, 0x626C75)
                        metalPropMb.addBeam(lx, ly + 6.6f, lz, armTipX, ly + 7.2f, armTipZ, 0.16f, 0x7A8590)
                        emissiveMb.addBox(armTipX, ly + 7.1f, armTipZ, 0.9f, 0.28f, 0.55f, 0xFFE9A8)

                        // Every 4th lamp interval, place a yellow kilometer milestone
                        if (idxInt % 4 == 0) {
                            val mx = x1 - nx * lampSide * (hw + 1.85f)
                            val mz = z1 - nz * lampSide * (hw + 1.85f)
                            val my = map.getSurfaceHeight(mx, mz)
                            propMb.addBox(mx, my + 0.55f, mz, 0.55f, 1.1f, 0.35f, 0xF4F6F7)
                            propMb.addBox(mx, my + 1.05f, mz, 0.58f, 0.38f, 0.38f, 0xF1C40F)
                        }
                    }

                    // Painted hill-road concrete parapet blocks / crash barriers on NH144A shoulders
                    if (isHighway && (distAcc % 18f) < 2.2f && !map.isOnBridge(x1, z1)) {
                        val bCol = if (((distAcc / 18f).toInt() % 2) == 0) 0xF1C40F else 0x1E2328
                        for (side in floatArrayOf(-1f, 1f)) {
                            val px = x1 + nx * side * (hw + 1.95f)
                            val pz = z1 + nz * side * (hw + 1.95f)
                            val py = map.getSurfaceHeight(px, pz)
                            propMb.addBox(px, py + 0.42f, pz, 0.42f, 0.84f, 1.6f, bCol, kotlin.math.atan2(b.x - a.x, b.z - a.z))
                        }
                    }
                }
            }
        }

        // NH144A overhead highway gantry arches framing South Naka, Chowk & North approaches
        map.checkposts.forEachIndexed { idx, cp ->
            val yaw = Math.toRadians(cp.yawDeg.toDouble()).toFloat()
            val fx = sin(yaw); val fz = cos(yaw)
            val gx = cp.x + fx * 28f
            val gz = cp.z + fz * 28f
            if (!map.isRawWater(gx, gz, 6f)) {
                val gy = map.getSurfaceHeight(gx, gz) - 0.1f
                val accent = if (idx == 0) 0x145A32 else if (idx == 1) 0x1B4F72 else 0x1E8449
                RajouriLandmarks.addHighwayGantry(metalPropMb, emissiveMb, gx, gy, gz, 16f, cp.yawDeg, accent)
            }
        }

        // Steel truss arch bridges over river crossings
        val bridgeMb = MeshBuilder()
        for (span in map.bridges) {
            RajouriLandmarks.addSteelTrussBridge(bridgeMb, span, map)
        }

        // Deterministic Rajouri hillside houses & pine trees
        var seed = 42L
        fun rnd(): Float {
            seed = (seed * 16807L) % 2147483647L
            return seed.toFloat() / 2147483647f
        }

        val cellSize = 20f
        val usedGrid = HashMap<Long, ArrayList<Vec2>>()
        val extraBoxColliders = ArrayList<BoxCollider>()
        val extraTreeColliders = ArrayList<Vec2>()
        val extraHousePlacements = ArrayList<FloatArray>()

        fun usedKey(cx: Int, cz: Int): Long = (cx.toLong() shl 32) or (cz.toLong() and 0xffffffffL)

        fun markUsed(x: Float, z: Float) {
            val k = usedKey(kotlin.math.floor(x / cellSize).toInt(), kotlin.math.floor(z / cellSize).toInt())
            usedGrid.getOrPut(k) { ArrayList() }.add(Vec2(x, z))
        }

        fun isClearForProp(x: Float, z: Float, roadClear: Float, spotClear: Float): Boolean {
            if (abs(x) > 1350f || abs(z) > 1350f) return false
            if (map.isOnRoad(x, z, roadClear)) return false
            if (map.isRawWater(x, z, 6f)) return false
            for (lm in map.landmarks) if (hypot(lm.x - x, lm.z - z) < lm.radius + 14f) return false
            for (cp in map.checkposts) if (hypot(cp.x - x, cp.z - z) < 28f) return false
            val cx = kotlin.math.floor(x / cellSize).toInt()
            val cz = kotlin.math.floor(z / cellSize).toInt()
            for (dx in -1..1) {
                for (dz in -1..1) {
                    val bucket = usedGrid[usedKey(cx + dx, cz + dz)] ?: continue
                    for (u in bucket) {
                        if (abs(u.x - x) < spotClear && abs(u.z - z) < spotClear && hypot(u.x - x, u.z - z) < spotClear) {
                            return false
                        }
                    }
                }
            }
            return true
        }

        val housePalettes = arrayOf(
            intArrayOf(0xEEEAE1, 0xC98D1D, 0x3D4148),
            intArrayOf(0xE2E6E9, 0x45494F, 0x996633),
            intArrayOf(0xA6B597, 0xC6C8BF, 0x704B2D),
            intArrayOf(0x69B1B8, 0xBDB6A9, 0x8A5A2E),
            intArrayOf(0xB85230, 0xE2A04A, 0x6E3B22)
        )

        fun addHouse(x: Float, z: Float, yaw: Float, paletteIdx: Int) {
            val y = map.getTerrainHeight(x, z)
            RajouriLandmarks.addKashmirHouse(propMb, metalPropMb, emissiveMb, x, y, z, yaw, paletteIdx)
            extraBoxColliders.add(BoxCollider(x, z, 9.5f, 7.5f, 8.2f, yaw, "house"))
            extraHousePlacements.add(floatArrayOf(x, z, yaw, paletteIdx.toFloat()))
            markUsed(x, z)
        }

        // First place buildings from original map.json footprints
        for (idx in map.boxColliders.indices) {
            val b = map.boxColliders[idx]
            if (b.tag == "building" && !map.isOnRoad(b.x, b.z, 6f)) {
                val y = map.getTerrainHeight(b.x, b.z)
                val pal = housePalettes[idx % housePalettes.size]
                propMb.addBox(b.x, y + 2.8f, b.z, b.w, 6.2f, b.d, pal[0], b.yaw)
                propMb.addBox(b.x, y + 6.1f, b.z, b.w + 0.8f, 0.5f, b.d + 0.8f, pal[2], b.yaw)
                markUsed(b.x, b.z)
            }
        }

        // Roadside Rajouri houses
        val maxHouses = if (highDetail) 120 else 75
        var houseCount = 0
        for (r in map.roads) {
            val pts = r.points
            for (i in 1 until pts.size) {
                if (houseCount >= maxHouses) break
                val a = pts[i - 1]; val b = pts[i]
                val seg = hypot(b.x - a.x, b.z - a.z).coerceAtLeast(1f)
                val nx = -(b.z - a.z) / seg; val nz = (b.x - a.x) / seg
                val stepH = if (highDetail) 34f else 48f
                var s = 12f
                while (s < seg && houseCount < maxHouses) {
                    val t = s / seg
                    val bx = a.x + (b.x - a.x) * t; val bz = a.z + (b.z - a.z) * t
                    val side = if (rnd() < 0.5f) -1f else 1f
                    val off = r.width * 0.5f + 13f + rnd() * 5f
                    val hx = bx + nx * side * off; val hz = bz + nz * side * off
                    if (isClearForProp(hx, hz, 8.5f, 18f)) {
                        addHouse(hx, hz, kotlin.math.atan2(-nx * side, -nz * side), houseCount)
                        houseCount++
                    }
                    s += stepH
                }
            }
        }

        // Iconic Rajouri Town Mosque & Hillside Shrine spire
        RajouriLandmarks.addDistrictIconicLandmarks(propMb, metalPropMb, emissiveMb, map, ::markUsed, extraBoxColliders)

        // Manawar Tawi riverbank boulders
        RajouriLandmarks.addRiverBoulders(foliageMb, map, ::rnd)

        // Multi-tier Himalayan Deodar cedar pines & valley Chinar/walnut trees
        val maxTrees = if (highDetail) 310 else 200
        var treeCount = 0
        for (attempt in 0 until 2000) {
            if (treeCount >= maxTrees) break
            val x = (rnd() * 2500f) - 1250f
            val z = (rnd() * 2500f) - 1250f
            val inWood = map.isWood(x, z)
            if (!inWood && rnd() > 0.25f) continue
            if (!isClearForProp(x, z, 5.2f, 11f)) continue
            val y = map.getTerrainHeight(x, z)
            val h = 8.2f + rnd() * 7.8f
            val isPine = inWood || y > 35f || rnd() < 0.72f
            RajouriLandmarks.addDeodarTree(foliageMb, x, y, z, h, isPine, treeCount)
            extraTreeColliders.add(Vec2(x, z))
            markUsed(x, z)
            treeCount++
        }

        // Upgraded Landmarks: River Crusher, Diesel Pump, Pahadi Dhaba, Ustad Garage
        for (lm in map.landmarks) {
            val y = map.getSurfaceHeight(lm.x, lm.z) - 1.1f
            RajouriLandmarks.addRajouriLandmark(propMb, metalPropMb, emissiveMb, lm, y)
        }

        // Police checkpost nakas with steel overhead gate & beacon positions
        val beaconPairs = ArrayList<BeaconPair>()
        for (cp in map.checkposts) {
            val y = map.getSurfaceHeight(cp.x, cp.z)
            beaconPairs.add(RajouriLandmarks.addCheckpostNaka(propMb, metalPropMb, emissiveMb, cp, y))
        }

        // Ground shadow decal quad
        val sq = MeshBuilder()
        sq.addQuad(-1.9f, 0.08f, -5.8f, -1.9f, 0.08f, 5.8f, 1.9f, 0.08f, -5.8f, 1.9f, 0.08f, 5.8f, 0f, 0f, 0f)

        return BuiltWorld(
            terrainMeshes = terrainMeshes,
            waterMesh = if (!waterMb.isEmpty()) waterMb.build(doubleSided = true, alpha = 0.90f, pbrMaterial = PbrMaterial.WATER_RIVER) else null,
            roadMesh = if (!roadMb.isEmpty()) roadMb.build(doubleSided = true, pbrMaterial = PbrMaterial.ASPHALT_ROAD) else null,
            markingMesh = if (!markMb.isEmpty()) markMb.build(doubleSided = true, pbrMaterial = PbrMaterial.DEFAULT) else null,
            bridgeMesh = if (!bridgeMb.isEmpty()) bridgeMb.build(doubleSided = false, pbrMaterial = PbrMaterial.TIPPER_STEEL) else null,
            propMesh = if (!propMb.isEmpty()) propMb.build(doubleSided = false, pbrMaterial = PbrMaterial.DEFAULT) else null,
            emissivePropMesh = if (!emissiveMb.isEmpty()) emissiveMb.build(doubleSided = false, emissive = 0.95f) else null,
            metalPropMesh = if (!metalPropMb.isEmpty()) metalPropMb.build(doubleSided = false, pbrMaterial = PbrMaterial.TIPPER_STEEL) else null,
            foliageMesh = if (!foliageMb.isEmpty()) foliageMb.build(doubleSided = false, pbrMaterial = PbrMaterial.TERRAIN_GROUND) else null,
            mountainRockMesh = if (!mountainRockMb.isEmpty()) mountainRockMb.build(doubleSided = true, pbrMaterial = PbrMaterial.BAJRI_GRAVEL) else null,
            snowPeakMesh = if (!snowPeakMb.isEmpty()) snowPeakMb.build(doubleSided = true, pbrMaterial = PbrMaterial.DEFAULT) else null,
            checkpostBeacons = beaconPairs,
            glbChunks = emptyList(),
            shadowQuad = sq.build(doubleSided = true, alpha = 0.38f),
            extraBoxColliders = extraBoxColliders,
            extraTreeColliders = extraTreeColliders,
            extraHousePlacements = extraHousePlacements
        )
    }

    /**
     * Loads external GLB map chunks referenced in map.json on the GL thread
     * so embedded PNG textures upload cleanly with an active EGL context.
     */
    fun loadGlbChunks(context: Context, map: MapData): List<MeshNode> {
        if (map.chunks.isEmpty()) return emptyList()
        val glbChunks = ArrayList<MeshNode>()
        for (c in map.chunks) {
            GlbLoader.load(context.assets, c.file)?.let { node ->
                node.localOffset[0] = c.x
                node.localOffset[1] = c.y
                node.localOffset[2] = c.z
                glbChunks.add(node)
            }
        }
        return glbChunks
    }

    /**
     * Loads GLB truck if Claude dropped one in assets/models/, otherwise builds
     * a crisp colored procedural dumper truck following the exact node contract.
     */
    fun buildTruckModel(context: Context, spec: TruckSpec): MeshNode {
        GlbLoader.load(context.assets, spec.glbFile)?.let { return it }

        if (spec.id == "tata_signa_4825tk") {
            return Signa4825Builder.build()
        }

        val isBeast = spec.id == "pir_panjal_10w"
        val root = MeshNode(spec.id)

        // Chassis & bumper
        val chMb = MeshBuilder()
        val length = if (isBeast) 11.4f else 9.8f
        chMb.addBox(0f, 1.05f, 0f, 1.65f, 0.48f, length, 0x22252A)
        chMb.addBox(0f, 1.25f, length * 0.5f + 0.08f, 2.75f, 0.65f, 0.35f, 0x33373D)
        chMb.addBox(0f, 1.15f, -length * 0.5f - 0.08f, 2.55f, 0.35f, 0.2f, 0xD23B30)
        // Rear mudguards
        chMb.addBox(-1.15f, 1.12f, -2.5f, 0.55f, 0.14f, 3.8f, 0x1E2024)
        chMb.addBox(1.15f, 1.12f, -2.5f, 0.55f, 0.14f, 3.8f, 0x1E2024)
        // Fuel tank & exhaust stack
        chMb.addBox(1.05f, 0.92f, 1.2f, 0.55f, 0.55f, 1.5f, 0x4E565E)
        chMb.addCylinder(-1.32f, 2.85f, 2.35f, 0.11f, 0.11f, 2.8f, 6, 0x99A3A4)
        root.children.add(MeshNode("chassis", chMb.build()))

        // Cab (paintable)
        val cabZ = if (isBeast) 4.2f else 3.7f
        val cabMb = MeshBuilder()
        cabMb.addBox(0f, 2.45f, cabZ, 2.65f, 2.25f, 2.3f, 0xF2F3F4)
        // Highway crown visor bar
        cabMb.addBox(0f, 3.68f, cabZ + 0.45f, 2.7f, 0.32f, 1.2f, 0xD4AC0D)
        root.children.add(MeshNode("cab", cabMb.build(pbrMaterial = PbrMaterial.CAR_PAINT), isBodyPaintable = true))

        // Glass & grille (fixed)
        val glMb = MeshBuilder()
        glMb.addBox(0f, 2.85f, cabZ + 1.16f, 2.32f, 0.92f, 0.08f, 0x1F3647)
        glMb.addBox(-1.33f, 2.85f, cabZ + 0.15f, 0.06f, 0.84f, 1.35f, 0x1F3647)
        glMb.addBox(1.33f, 2.85f, cabZ + 0.15f, 0.06f, 0.84f, 1.35f, 0x1F3647)
        glMb.addBox(0f, 1.92f, cabZ + 1.17f, 1.75f, 0.72f, 0.08f, 0x22262B)
        // Side mirrors
        glMb.addBox(-1.58f, 2.75f, cabZ + 0.75f, 0.18f, 0.55f, 0.2f, 0x1C1E21)
        glMb.addBox(1.58f, 2.75f, cabZ + 0.75f, 0.18f, 0.55f, 0.2f, 0x1C1E21)
        root.children.add(MeshNode("cab_trim", glMb.build()))

        // Headlights (toggle emissive dynamically!)
        val hlMb = MeshBuilder()
        hlMb.addBox(-0.92f, 1.42f, cabZ + 1.26f, 0.48f, 0.24f, 0.08f, 0xFFF3B0)
        hlMb.addBox(0.92f, 1.42f, cabZ + 1.26f, 0.48f, 0.24f, 0.08f, 0xFFF3B0)
        root.children.add(MeshNode("headlights", hlMb.build(emissive = 1f)))

        // Brake tail lights
        val tlMb = MeshBuilder()
        tlMb.addBox(-0.92f, 1.22f, -length * 0.5f - 0.16f, 0.42f, 0.22f, 0.06f, 0xFF2E2E)
        tlMb.addBox(0.92f, 1.22f, -length * 0.5f - 0.16f, 0.42f, 0.22f, 0.06f, 0xFF2E2E)
        root.children.add(MeshNode("brakelights", tlMb.build(emissive = 0.2f)))

        // Customizable fictional roof light bars (visibility toggled by Garage selection)
        val amberMb = MeshBuilder()
        amberMb.addBox(0f, 3.88f, cabZ + 0.55f, 2.15f, 0.14f, 0.2f, 0x33373D)
        for (lx in floatArrayOf(-0.85f, -0.42f, 0f, 0.42f, 0.85f)) {
            amberMb.addBox(lx, 4.02f, cabZ + 0.58f, 0.22f, 0.18f, 0.18f, 0xFF9F1C)
        }
        root.children.add(MeshNode("roof_amber", amberMb.build(emissive = 0.95f)).apply { visible = false })

        val floodMb = MeshBuilder()
        floodMb.addBox(0f, 3.92f, cabZ + 0.62f, 2.35f, 0.12f, 0.14f, 0xB8C2CC)
        for (lx in floatArrayOf(-0.9f, -0.3f, 0.3f, 0.9f)) {
            floodMb.addCylinder(lx, 4.10f, cabZ + 0.72f, 0.16f, 0.16f, 0.24f, 8, 0xFFFBE0)
        }
        root.children.add(MeshNode("roof_floods", floodMb.build(emissive = 1.0f)).apply { visible = false })

        val festiveMb = MeshBuilder()
        festiveMb.addBox(0f, 3.88f, cabZ + 0.45f, 2.58f, 0.18f, 0.26f, 0x2A1A14)
        for ((idx, lx) in floatArrayOf(-1.05f, -0.63f, -0.21f, 0.21f, 0.63f, 1.05f).withIndex()) {
            val c = if (idx % 2 == 0) 0xF1C40F else 0xE74C3C
            festiveMb.addBox(lx, 4.06f, cabZ + 0.56f, 0.22f, 0.22f, 0.18f, c)
        }
        root.children.add(MeshNode("roof_festive", festiveMb.build(emissive = 1.0f)).apply { visible = false })

        // Detailed RHD 3D Truck Cabin Interior (Indian highway dumper — shown ONLY in CABIN view!)
        val cabinRoot = MeshNode("cabin_dash").apply { visible = false }
        val dashMb = MeshBuilder()

        // Lower & upper sculpted matte-charcoal dashboard across windshield base
        dashMb.addBox(0f, 2.24f, cabZ + 0.92f, 2.66f, 0.56f, 0.62f, 0x181B20)
        dashMb.addBox(0f, 2.53f, cabZ + 1.00f, 2.66f, 0.08f, 0.44f, 0x22262D)
        // Hooded glare shield over the driver's instrument binnacle (right side = -X)
        dashMb.addBox(-0.34f, 2.86f, cabZ + 0.90f, 0.56f, 0.05f, 0.24f, 0x14171B)
        dashMb.addBox(-0.08f, 2.74f, cabZ + 0.90f, 0.04f, 0.26f, 0.22f, 0x1A1D22)
        dashMb.addBox(-0.60f, 2.74f, cabZ + 0.90f, 0.04f, 0.26f, 0.22f, 0x1A1D22)
        dashMb.addBox(-0.34f, 2.62f, cabZ + 0.90f, 0.56f, 0.04f, 0.22f, 0x1A1D22)

        // Center console radio/switch panel with AC vents & glowing rocker switches
        dashMb.addBox(0.18f, 2.48f, cabZ + 0.72f, 0.42f, 0.34f, 0.14f, 0x14171C)
        dashMb.addBox(0.18f, 2.55f, cabZ + 0.64f, 0.28f, 0.09f, 0.03f, 0x202D3A) // radio bezel
        dashMb.addBox(0.08f, 2.41f, cabZ + 0.64f, 0.045f, 0.045f, 0.03f, 0xE74C3C) // hazard switch
        dashMb.addBox(0.15f, 2.41f, cabZ + 0.64f, 0.045f, 0.045f, 0.03f, 0xF39C12) // amber light switch
        dashMb.addBox(0.22f, 2.41f, cabZ + 0.64f, 0.045f, 0.045f, 0.03f, 0x3498DB) // headlamp switch
        dashMb.addBox(0.29f, 2.41f, cabZ + 0.64f, 0.045f, 0.045f, 0.03f, 0x2ECC71) // auxiliary switch
        // Twin brushed-silver AC vents flanking center panel
        dashMb.addBox(-0.01f, 2.58f, cabZ + 0.66f, 0.09f, 0.08f, 0.04f, 0x4A535E)
        dashMb.addBox(0.37f, 2.58f, cabZ + 0.66f, 0.09f, 0.08f, 0.04f, 0x4A535E)
        // Passenger side glovebox trim & chrome grab handle
        dashMb.addBox(0.76f, 2.46f, cabZ + 0.72f, 0.52f, 0.22f, 0.05f, 0x20242A)
        dashMb.addBeam(0.58f, 2.60f, cabZ + 0.68f, 0.94f, 2.60f, cabZ + 0.68f, 0.032f, 0xB8C2CC)
        // Subtle fictional Rajouri King gold dash plaque
        dashMb.addBox(0.76f, 2.56f, cabZ + 0.68f, 0.24f, 0.045f, 0.02f, 0xD4AC0D)

        // Interior A-pillars, door upper sills, cab roof headliner & lower cowl
        dashMb.addBox(-1.32f, 2.98f, cabZ + 1.06f, 0.14f, 1.54f, 0.18f, 0x1F2329)
        dashMb.addBox(1.26f, 2.98f, cabZ + 1.06f, 0.14f, 1.54f, 0.18f, 0x1F2329)
        dashMb.addBox(0f, 3.66f, cabZ + 0.60f, 2.74f, 0.14f, 1.25f, 0x23272E)
        dashMb.addBox(0f, 3.55f, cabZ + 1.02f, 2.66f, 0.16f, 0.22f, 0x1C2026)
        // Side interior door frames (lower edge for framing left & right view)
        dashMb.addBox(-1.36f, 2.38f, cabZ + 0.42f, 0.12f, 0.52f, 1.35f, 0x1B1F24)
        dashMb.addBox(1.30f, 2.38f, cabZ + 0.42f, 0.12f, 0.52f, 1.35f, 0x1B1F24)
        // Marigold & crimson highway bunting across top windshield bar (fictional Indian truck art)
        for (gx in floatArrayOf(-0.92f, -0.68f, -0.44f, -0.20f, 0.04f, 0.28f, 0.52f, 0.76f)) {
            val col = if (abs(gx - 0.04f) < 0.05f) 0xE74C3C else if ((gx * 10).toInt() % 2 == 0) 0xF39C12 else 0xF1C40F
            dashMb.addBox(gx, 3.45f, cabZ + 0.96f, 0.11f, 0.065f, 0.065f, col)
        }
        // Subtle painted front bonnet nose visible out the bottom of the windshield
        dashMb.addBox(0f, 2.36f, cabZ + 1.48f, 2.48f, 0.14f, 0.85f, 0x2A2F36)

        // Rearview Mirror Housings & Steel Mounting Arms (Left, Right, and Center Interior)
        // Right side mirror (driver side, -X)
        dashMb.addBox(-1.12f, 3.00f, cabZ + 1.03f, 0.29f, 0.40f, 0.055f, 0x181B20)
        dashMb.addBox(-1.12f, 3.00f, cabZ + 1.015f, 0.27f, 0.38f, 0.02f, 0x9AA4B0) // chrome rim
        dashMb.addBeam(-1.30f, 3.16f, cabZ + 1.05f, -1.12f, 3.16f, cabZ + 1.03f, 0.028f, 0x252A30)
        dashMb.addBeam(-1.30f, 2.84f, cabZ + 1.05f, -1.12f, 2.84f, cabZ + 1.03f, 0.028f, 0x252A30)
        // Left side mirror (passenger side, +X)
        dashMb.addBox(0.96f, 3.00f, cabZ + 1.03f, 0.29f, 0.40f, 0.055f, 0x181B20)
        dashMb.addBox(0.96f, 3.00f, cabZ + 1.015f, 0.27f, 0.38f, 0.02f, 0x9AA4B0)
        dashMb.addBeam(1.24f, 3.16f, cabZ + 1.05f, 0.96f, 3.16f, cabZ + 1.03f, 0.028f, 0x252A30)
        dashMb.addBeam(1.24f, 2.84f, cabZ + 1.05f, 0.96f, 2.84f, cabZ + 1.03f, 0.028f, 0x252A30)
        // Center interior rearview mirror housing & stalk
        dashMb.addBeam(-0.10f, 3.55f, cabZ + 0.98f, -0.10f, 3.40f, cabZ + 0.93f, 0.028f, 0x1F242A)
        dashMb.addBox(-0.10f, 3.36f, cabZ + 0.92f, 0.44f, 0.16f, 0.045f, 0x181B20)
        dashMb.addBox(-0.10f, 3.36f, cabZ + 0.905f, 0.42f, 0.14f, 0.016f, 0x9AA4B0)

        // Steering column shroud connecting dashboard to rotating 3D steering wheel
        dashMb.addCylinder(-0.34f, 2.58f, cabZ + 0.78f, 0.075f, 0.065f, 0.24f, 10, 0x1C2026)
        cabinRoot.children.add(MeshNode("cabin_shell", dashMb.build(doubleSided = false, emissive = 0.22f)))

        // Live Dynamic Dashboard Gauge Screen (512x256 texture updated by CabinClusterRenderer)
        val gMb = MeshBuilder()
        val gx = -0.34f; val gy = 2.74f; val gz = cabZ + 0.855f
        val ghw = 0.23f; val ghh = 0.115f
        gMb.addTexturedQuad(
            gx + ghw, gy + ghh, gz, 0f, 0f,
            gx + ghw, gy - ghh, gz, 0f, 1f,
            gx - ghw, gy + ghh, gz, 1f, 0f,
            gx - ghw, gy - ghh, gz, 1f, 1f
        )
        cabinRoot.children.add(MeshNode("cabin_gauges", gMb.build(doubleSided = true, emissive = 0.95f)))

        // Live FBO Rearview Mirror Glass Quads (horizontally mirrored UVs: u=1 on left, u=0 on right!)
        fun mirrorGlassNode(name: String, cx: Float, cy: Float, cz: Float, w: Float, h: Float): MeshNode {
            val mb = MeshBuilder()
            val hw = w * 0.5f; val hh = h * 0.5f
            mb.addTexturedQuad(
                cx + hw, cy + hh, cz, 1f, 1f,
                cx + hw, cy - hh, cz, 1f, 0f,
                cx - hw, cy + hh, cz, 0f, 1f,
                cx - hw, cy - hh, cz, 0f, 0f
            )
            return MeshNode(name, mb.build(doubleSided = true, emissive = 1.0f))
        }
        cabinRoot.children.add(mirrorGlassNode("mirror_right_glass", -1.12f, 3.00f, cabZ + 1.00f, 0.25f, 0.36f))
        cabinRoot.children.add(mirrorGlassNode("mirror_left_glass", 0.96f, 3.00f, cabZ + 1.00f, 0.25f, 0.36f))
        cabinRoot.children.add(mirrorGlassNode("mirror_center_glass", -0.10f, 3.36f, cabZ + 0.892f, 0.40f, 0.125f))

        // Functional 3D Steering Wheel (mounted tilted -26° toward driver, rotates on Z axis!)
        val wheelMount = MeshNode("cabin_wheel_mount", localOffset = floatArrayOf(-0.34f, 2.57f, cabZ + 0.61f)).apply {
            dynamicRotX = -26f
        }
        val wMb = MeshBuilder()
        // Outer textured black rubber torus rim with silver 12-o'clock TDC centering stripe
        wMb.addTorusRingXY(0f, 0f, 0f, majorR = 0.205f, minorR = 0.022f, majorSegs = 28, minorSegs = 10, hex = 0x171A1F, stripeHex = 0xE5EBF0)
        // Brushed metallic-silver twin lower U-spokes & side spokes
        wMb.addBeam(-0.19f, -0.005f, 0f, -0.055f, -0.005f, 0f, 0.036f, 0x8F99A6)
        wMb.addBeam(0.19f, -0.005f, 0f, 0.055f, -0.005f, 0f, 0.036f, 0x8F99A6)
        wMb.addBeam(-0.10f, -0.035f, 0f, -0.06f, -0.195f, 0f, 0.030f, 0xA8B2BE)
        wMb.addBeam(0.10f, -0.035f, 0f, 0.06f, -0.195f, 0f, 0.030f, 0xA8B2BE)
        wMb.addBox(0f, -0.185f, -0.005f, 0.07f, 0.018f, 0.02f, 0xC0392B) // crimson bottom rim accent
        // Glossy switch pods flanking hub
        wMb.addBox(-0.125f, 0.002f, -0.008f, 0.085f, 0.044f, 0.026f, 0x0E1115)
        wMb.addBox(0.125f, 0.002f, -0.008f, 0.085f, 0.044f, 0.026f, 0x0E1115)
        // Center textured airbag horn pad + chrome oval fictional emblem ring
        wMb.addBox(0f, -0.012f, -0.012f, 0.145f, 0.105f, 0.042f, 0x20242B)
        wMb.addBox(0f, -0.010f, -0.036f, 0.068f, 0.042f, 0.010f, 0xD5DDE6) // chrome oval plate
        wMb.addBox(0f, -0.010f, -0.041f, 0.052f, 0.028f, 0.006f, 0x161A20) // dark inner crest
        wMb.addBox(0f, -0.002f, -0.044f, 0.034f, 0.008f, 0.006f, 0xF5F8FA) // crest arch bar
        wheelMount.children.add(MeshNode("cabin_wheel", wMb.build(doubleSided = false, emissive = 0.12f)))
        cabinRoot.children.add(wheelMount)

        // Interactive 3D Physical Gear Lever (tilts dynamically with R/N/1-5!)
        val shifterNode = MeshNode("cabin_shifter", localOffset = floatArrayOf(0.09f, 2.28f, cabZ + 0.62f))
        val shMb = MeshBuilder()
        shMb.addCylinder(0f, 0.02f, 0f, 0.055f, 0.025f, 0.08f, 8, 0x181B20) // rubber boot
        shMb.addBeam(0f, 0.05f, 0f, 0f, 0.28f, 0f, 0.018f, 0xC8D0D8) // chrome stalk
        shMb.addCylinder(0f, 0.30f, 0f, 0.026f, 0.032f, 0.052f, 10, 0xC0392B) // crimson gear knob
        shMb.addCylinder(0f, 0.33f, 0f, 0.022f, 0.022f, 0.01f, 10, 0xF1C40F) // gold cap
        shifterNode.children.add(MeshNode("cabin_shifter_mesh", shMb.build(emissive = 0.18f)))
        cabinRoot.children.add(shifterNode)

        // Hanging Marigold & Brass Highway Bell (sways dynamically with steering G-force!)
        val bellPivot = MeshNode("cabin_bell", localOffset = floatArrayOf(0.18f, 3.44f, cabZ + 0.94f))
        val bMb = MeshBuilder()
        bMb.addBeam(0f, 0f, 0f, 0f, -0.14f, 0f, 0.012f, 0xF39C12)
        bMb.addCylinder(0f, -0.18f, 0f, 0.055f, 0.022f, 0.09f, 8, 0xD4AC0D)
        bMb.addCylinder(0f, -0.23f, 0f, 0.014f, 0.014f, 0.03f, 6, 0xE74C3C)
        bellPivot.children.add(MeshNode("cabin_bell_mesh", bMb.build(emissive = 0.25f)))
        cabinRoot.children.add(bellPivot)

        // Animated Twin Windshield Wipers (pivot smoothly in RAIN or manual toggle!)
        fun buildWiperNode(name: String, px: Float): MeshNode {
            val pivot = MeshNode(name, localOffset = floatArrayOf(px, 2.54f, cabZ + 1.075f))
            val wm = MeshBuilder()
            wm.addBeam(0f, 0f, 0f, 0.02f, 0.56f, 0f, 0.020f, 0x111317)
            wm.addBox(0.02f, 0.42f, -0.008f, 0.032f, 0.42f, 0.018f, 0x0A0B0E)
            pivot.children.add(MeshNode("${name}_arm", wm.build()))
            return pivot
        }
        cabinRoot.children.add(buildWiperNode("wiper_right", -0.62f))
        cabinRoot.children.add(buildWiperNode("wiper_left", 0.36f))

        root.children.add(cabinRoot)

        // Dump body / cargo bed nested inside hinged `dump_pivot` for real hydraulic tipping!
        val bedLen = if (isBeast) 8.0f else 6.8f
        val bedZ = if (isBeast) -1.5f else -1.35f
        val hingeZ = bedZ - bedLen * 0.44f
        val relZ = bedZ - hingeZ
        val dumpPivot = MeshNode("dump_pivot", localOffset = floatArrayOf(0f, 1.55f, hingeZ))

        val bedMb = MeshBuilder()
        bedMb.addBox(0f, 0.10f, relZ, 2.68f, 0.28f, bedLen, 0x1F6FC4)
        bedMb.addBox(-1.26f, 1.07f, relZ, 0.18f, 1.85f, bedLen, 0x1F6FC4)
        bedMb.addBox(1.26f, 1.07f, relZ, 0.18f, 1.85f, bedLen, 0x1F6FC4)
        bedMb.addBox(0f, 1.07f, relZ + bedLen * 0.5f - 0.1f, 2.68f, 1.85f, 0.2f, 0x1F6FC4)
        bedMb.addBox(0f, 1.07f, relZ - bedLen * 0.5f + 0.1f, 2.68f, 1.85f, 0.2f, 0x1F6FC4)
        // Side ribs
        var rz = relZ - bedLen * 0.42f
        while (rz < relZ + bedLen * 0.45f) {
            bedMb.addBox(-1.38f, 1.07f, rz, 0.08f, 1.72f, 0.16f, 0x165394)
            bedMb.addBox(1.38f, 1.07f, rz, 0.08f, 1.72f, 0.16f, 0x165394)
            rz += 1.15f
        }
        dumpPivot.children.add(MeshNode("cargo_bed", bedMb.build(pbrMaterial = PbrMaterial.TIPPER_STEEL), isBodyPaintable = true))

        // Customizable fictional truck-art stickers / side stripe liveries (tilt with bed!)
        val goldMb = MeshBuilder()
        goldMb.addBox(-1.42f, 1.50f, relZ, 0.04f, 0.24f, bedLen - 0.2f, 0xF1C40F)
        goldMb.addBox(1.42f, 1.50f, relZ, 0.04f, 0.24f, bedLen - 0.2f, 0xF1C40F)
        goldMb.addBox(-1.42f, 0.65f, relZ, 0.04f, 0.14f, bedLen - 0.2f, 0xFFF3B0)
        goldMb.addBox(1.42f, 0.65f, relZ, 0.04f, 0.14f, bedLen - 0.2f, 0xFFF3B0)
        goldMb.addBox(0f, 1.15f, relZ - bedLen * 0.5f - 0.02f, 2.4f, 0.26f, 0.05f, 0xF1C40F)
        dumpPivot.children.add(MeshNode("decal_gold", goldMb.build(emissive = 0.2f)).apply { visible = false })

        val chevMb = MeshBuilder()
        var cz = relZ - bedLen * 0.4f
        var toggle = false
        while (cz < relZ + bedLen * 0.42f) {
            val col = if (toggle) 0xE74C3C else 0xF8F9F9
            chevMb.addBox(-1.42f, 1.07f, cz, 0.04f, 0.92f, 0.56f, col)
            chevMb.addBox(1.42f, 1.07f, cz, 0.04f, 0.92f, 0.56f, col)
            toggle = !toggle
            cz += 0.72f
        }
        chevMb.addBox(0f, 0.75f, relZ - bedLen * 0.5f - 0.02f, 2.5f, 0.35f, 0.05f, 0xE74C3C)
        dumpPivot.children.add(MeshNode("decal_chevron", chevMb.build(emissive = 0.1f)).apply { visible = false })

        val mtnMb = MeshBuilder()
        mtnMb.addBox(-1.42f, 1.48f, relZ, 0.04f, 0.30f, bedLen - 0.15f, 0xE67E22)
        mtnMb.addBox(-1.42f, 1.12f, relZ, 0.04f, 0.32f, bedLen - 0.15f, 0xF1C40F)
        mtnMb.addBox(-1.42f, 0.76f, relZ, 0.04f, 0.30f, bedLen - 0.15f, 0x1E8449)
        mtnMb.addBox(1.42f, 1.48f, relZ, 0.04f, 0.30f, bedLen - 0.15f, 0xE67E22)
        mtnMb.addBox(1.42f, 1.12f, relZ, 0.04f, 0.32f, bedLen - 0.15f, 0xF1C40F)
        mtnMb.addBox(1.42f, 0.76f, relZ, 0.04f, 0.30f, bedLen - 0.15f, 0x1E8449)
        mtnMb.addBox(0f, 1.38f, relZ - bedLen * 0.5f - 0.02f, 2.4f, 0.25f, 0.05f, 0xE67E22)
        mtnMb.addBox(0f, 1.04f, relZ - bedLen * 0.5f - 0.02f, 2.4f, 0.25f, 0.05f, 0xF1C40F)
        mtnMb.addBox(0f, 0.70f, relZ - bedLen * 0.5f - 0.02f, 2.4f, 0.25f, 0.05f, 0x1E8449)
        dumpPivot.children.add(MeshNode("decal_mountain", mtnMb.build(emissive = 0.2f)).apply { visible = false })

        // Bajri gravel load (scales Y from 0 to 1.0, tilts inside dump_pivot!)
        val bajriMb = MeshBuilder()
        bajriMb.addBox(0f, 0.65f, 0f, 2.3f, 1.3f, bedLen - 0.5f, 0x8F8A80)
        dumpPivot.children.add(MeshNode("bajri_load", bajriMb.build(pbrMaterial = PbrMaterial.BAJRI_GRAVEL), localOffset = floatArrayOf(0f, 0.20f, relZ)))

        root.children.add(dumpPivot)

        // Wheels matching exact Asset Contract node names
        fun makeWheelMesh(): GlMesh {
            val wm = MeshBuilder()
            wm.addCylinder(0f, 0f, 0f, 0.62f, 0.62f, 0.48f, 12, 0x161719, rotateZ90 = true)
            wm.addCylinder(0f, 0f, 0f, 0.34f, 0.34f, 0.52f, 8, 0xB8BEC4, rotateZ90 = true)
            wm.addBox(0f, 0.25f, 0f, 0.54f, 0.12f, 0.12f, 0x33373D)
            return wm.build()
        }

        val wMesh = makeWheelMesh()
        val wheelPositions = listOf(
            "wheel_FL" to floatArrayOf(-1.18f, 0.62f, cabZ - 0.15f),
            "wheel_FR" to floatArrayOf(1.18f, 0.62f, cabZ - 0.15f),
            "wheel_R1L" to floatArrayOf(-1.18f, 0.62f, -1.75f),
            "wheel_R1R" to floatArrayOf(1.18f, 0.62f, -1.75f),
            "wheel_R2L" to floatArrayOf(-1.18f, 0.62f, -3.35f),
            "wheel_R2R" to floatArrayOf(1.18f, 0.62f, -3.35f)
        )
        wheelPositions.forEach { (wName, off) ->
            root.children.add(MeshNode(wName, wMesh, localOffset = off))
        }
        return root
    }

    fun buildPoliceSuv(context: Context): MeshNode = VehicleBuilders.buildPoliceSuv(context)

    fun buildTrafficCar(context: Context, variant: Int): MeshNode = VehicleBuilders.buildTrafficCar(context, variant)

    fun buildTargetBeacon(): GlMesh {
        val mb = MeshBuilder()
        mb.addCylinder(0f, 12f, 0f, 2.6f, 2.6f, 24f, 12, 0xF5B041)
        return mb.build(doubleSided = true, emissive = 1.0f, alpha = 0.38f)
    }

    fun buildBeaconBox(hex: Int): GlMesh {
        val mb = MeshBuilder()
        mb.addBox(0f, 0f, 0f, 0.85f, 0.55f, 0.85f, hex)
        return mb.build(emissive = 1.0f)
    }

    fun buildParticleMesh(): GlMesh {
        // Build unit cube with colors = null so uColor tints each pooled particle cleanly
        val s = 0.42f
        val pos = floatArrayOf(
            // Front
            -s,-s, s,  s,-s, s,  s, s, s,  -s,-s, s,  s, s, s, -s, s, s,
            // Back
             s,-s,-s, -s,-s,-s, -s, s,-s,   s,-s,-s, -s, s,-s,  s, s,-s,
            // Left
            -s,-s,-s, -s,-s, s, -s, s, s,  -s,-s,-s, -s, s, s, -s, s,-s,
            // Right
             s,-s, s,  s,-s,-s,  s, s,-s,   s,-s, s,  s, s,-s,  s, s, s,
            // Top
            -s, s, s,  s, s, s,  s, s,-s,  -s, s, s,  s, s,-s, -s, s,-s,
            // Bottom
            -s,-s,-s,  s,-s,-s,  s,-s, s,  -s,-s,-s,  s,-s, s, -s,-s, s
        )
        val norm = floatArrayOf(
            0f,0f,1f, 0f,0f,1f, 0f,0f,1f, 0f,0f,1f, 0f,0f,1f, 0f,0f,1f,
            0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,
            -1f,0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,0f,0f,
            1f,0f,0f, 1f,0f,0f, 1f,0f,0f, 1f,0f,0f, 1f,0f,0f, 1f,0f,0f,
            0f,1f,0f, 0f,1f,0f, 0f,1f,0f, 0f,1f,0f, 0f,1f,0f, 0f,1f,0f,
            0f,-1f,0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,0f
        )
        return GlMesh(pos, norm, colors = null, baseColor = floatArrayOf(0.5f, 0.5f, 0.5f), useVertexColors = false, emissive = 0.25f, alpha = 0.72f, doubleSided = false)
    }

    fun buildHeadlightBeamMesh(): GlMesh {
        val mb = MeshBuilder()
        // Twin soft translucent golden light cones stretching ahead on night roads
        mb.addQuad(-1.15f, 0.35f, 5.1f, -0.65f, 0.35f, 5.1f, -5.8f, 0.18f, 28f, -0.35f, 0.18f, 28f, 1.0f, 0.94f, 0.72f)
        mb.addQuad(0.65f, 0.35f, 5.1f, 1.15f, 0.35f, 5.1f, 0.35f, 0.18f, 28f, 5.8f, 0.18f, 28f, 1.0f, 0.94f, 0.72f)
        return mb.build(doubleSided = true, emissive = 1.0f, alpha = 0.16f)
    }

    private fun lerpColor(c0: Int, c1: Int, t: Float): Int {
        val r0 = (c0 shr 16) and 0xFF; val g0 = (c0 shr 8) and 0xFF; val b0 = c0 and 0xFF
        val r1 = (c1 shr 16) and 0xFF; val g1 = (c1 shr 8) and 0xFF; val b1 = c1 and 0xFF
        val r = (r0 + (r1 - r0) * t).toInt().coerceIn(0, 255)
        val g = (g0 + (g1 - g0) * t).toInt().coerceIn(0, 255)
        val b = (b0 + (b1 - b0) * t).toInt().coerceIn(0, 255)
        return (r shl 16) or (g shl 8) or b
    }
}
