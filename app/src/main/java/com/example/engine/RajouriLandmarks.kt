package com.example.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Authentic Jammu & Kashmir — Rajouri District environment, architecture, highway furniture,
 * steel truss arch bridges, Pir Panjal snow-capped mountain range, and district landmarks.
 */
object RajouriLandmarks {

    /**
     * Multi-layered snow-capped Pir Panjal Himalayan range surrounding the ±1600m Rajouri valley.
     * Lower rock skirts blend into the valley terrain; high ridges wear crisp matte snow catching
     * HDRI golden/dusk light above the height-layered volumetric fog.
     */
    fun addPirPanjalMountainRing(snowMb: MeshBuilder, rockMb: MeshBuilder) {
        val segs = 64
        val innerR = 1520f
        val midR = 1880f
        val outerR = 2320f
        val baseY = -12f

        fun peakHeight(angle: Float, phase: Float, minH: Float, maxH: Float): Float {
            val w1 = 0.5f + 0.5f * sin(angle * 7f + phase)
            val w2 = 0.5f + 0.5f * sin(angle * 13f - phase * 1.3f)
            val w3 = 0.5f + 0.5f * cos(angle * 21f + phase * 0.7f)
            // Dramatic taller northern/western Pir Panjal backdrop
            val northBoost = (0.5f - 0.5f * sin(angle)).coerceIn(0f, 1f) * 140f
            return minH + (maxH - minH) * (w1 * 0.52f + w2 * 0.30f + w3 * 0.18f) + northBoost
        }

        fun rgb(hex: Int): FloatArray = floatArrayOf(
            ((hex shr 16) and 0xFF) / 255f,
            ((hex shr 8) and 0xFF) / 255f,
            (hex and 0xFF) / 255f
        )

        val slateDark = rgb(0x464F59)
        val slateMid = rgb(0x636E7A)
        val alpineGreen = rgb(0x3F5541)
        val snowBright = rgb(0xF1F5F9)
        val snowShadow = rgb(0xCFD9E4)

        for (i in 0 until segs) {
            val a0 = (i * 2.0 * PI / segs).toFloat()
            val a1 = ((i + 1) * 2.0 * PI / segs).toFloat()
            val aMid = (a0 + a1) * 0.5f

            val h0 = peakHeight(a0, 0.4f, 180f, 360f)
            val h1 = peakHeight(a1, 0.4f, 180f, 360f)
            val hPeak = peakHeight(aMid, 1.1f, 290f, 520f)
            val hSnow0 = h0 * 0.68f
            val hSnow1 = h1 * 0.68f
            val rPeak = midR + sin(aMid * 9f) * 90f

            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val cm = cos(aMid); val sm = sin(aMid)

            val ix0 = c0 * innerR; val iz0 = s0 * innerR
            val ix1 = c1 * innerR; val iz1 = s1 * innerR
            val mx0 = c0 * (innerR + 210f); val mz0 = s0 * (innerR + 210f)
            val mx1 = c1 * (innerR + 210f); val mz1 = s1 * (innerR + 210f)
            val px = cm * rPeak; val pz = sm * rPeak
            val ox0 = c0 * outerR; val oz0 = s0 * outerR
            val ox1 = c1 * outerR; val oz1 = s1 * outerR

            // Lower foothill forest/alpine slope
            rockMb.addQuad(
                ix0, baseY, iz0, ix1, baseY, iz1,
                mx0, hSnow0 * 0.55f, mz0, mx1, hSnow1 * 0.55f, mz1,
                alpineGreen[0], alpineGreen[1], alpineGreen[2]
            )
            // Steep rocky cliff band
            rockMb.addQuad(
                mx0, hSnow0 * 0.55f, mz0, mx1, hSnow1 * 0.55f, mz1,
                mx0, hSnow0, mz0, mx1, hSnow1, mz1,
                if (i % 2 == 0) slateDark[0] else slateMid[0],
                if (i % 2 == 0) slateDark[1] else slateMid[1],
                if (i % 2 == 0) slateDark[2] else slateMid[2]
            )
            // Snow-capped Pir Panjal pyramid facets
            snowMb.addTri(
                mx0, hSnow0, mz0, mx1, hSnow1, mz1, px, hPeak, pz,
                snowBright[0], snowBright[1], snowBright[2]
            )
            snowMb.addTri(
                mx1, hSnow1, mz1, ox1, baseY + 60f, oz1, px, hPeak, pz,
                snowShadow[0], snowShadow[1], snowShadow[2]
            )
            snowMb.addTri(
                ox1, baseY + 60f, oz1, ox0, baseY + 60f, oz0, px, hPeak, pz,
                snowShadow[0], snowShadow[1], snowShadow[2]
            )
            snowMb.addTri(
                ox0, baseY + 60f, oz0, mx0, hSnow0, mz0, px, hPeak, pz,
                snowBright[0], snowBright[1], snowBright[2]
            )
        }
    }

    /**
     * Multi-tier Himalayan Deodar cedar pine or valley broadleaf tree.
     */
    fun addDeodarTree(foliageMb: MeshBuilder, x: Float, y: Float, z: Float, h: Float, isPine: Boolean, shadeIdx: Int) {
        if (isPine) {
            val baseCol = when (shadeIdx % 3) {
                0 -> 0x26542B
                1 -> 0x2F6632
                else -> 0x3A7437
            }
            foliageMb.addCylinder(x, y + h * 0.25f, z, 0.42f, 0.26f, h * 0.52f, 6, 0x523925)
            foliageMb.addCylinder(x, y + h * 0.44f, z, h * 0.34f, h * 0.08f, h * 0.34f, 7, baseCol)
            foliageMb.addCylinder(x, y + h * 0.64f, z, h * 0.27f, h * 0.06f, h * 0.30f, 7, lerpHex(baseCol, 0x4E8F40, 0.22f))
            foliageMb.addCylinder(x, y + h * 0.82f, z, h * 0.20f, h * 0.04f, h * 0.26f, 6, lerpHex(baseCol, 0x5EA347, 0.42f))
            foliageMb.addCylinder(x, y + h * 0.96f, z, h * 0.12f, 0.02f, h * 0.20f, 6, lerpHex(baseCol, 0x73B854, 0.55f))
        } else {
            // Valley Chinar / Walnut broadleaf silhouette
            val leaf = if (shadeIdx % 2 == 0) 0x487A35 else 0x5E8538
            foliageMb.addCylinder(x, y + h * 0.26f, z, 0.50f, 0.32f, h * 0.54f, 6, 0x5B422E)
            foliageMb.addCylinder(x, y + h * 0.62f, z, h * 0.30f, h * 0.28f, h * 0.36f, 7, leaf)
            foliageMb.addCylinder(x + h * 0.14f, y + h * 0.72f, z - h * 0.08f, h * 0.19f, h * 0.14f, h * 0.24f, 6, lerpHex(leaf, 0x7AA643, 0.3f))
            foliageMb.addCylinder(x - h * 0.12f, y + h * 0.68f, z + h * 0.10f, h * 0.18f, h * 0.12f, h * 0.22f, 6, lerpHex(leaf, 0x3D6A2E, 0.25f))
        }
    }

    /**
     * Authentic J&K Rajouri multi-story hillside house / bazaar shop with stone plinth,
     * ground-floor shutter & awning, wooden balcony, glowing windows, corrugated sloped gable roof,
     * and rooftop black water tank.
     */
    fun addKashmirHouse(
        propMb: MeshBuilder,
        metalMb: MeshBuilder,
        emissiveMb: MeshBuilder,
        x: Float,
        y: Float,
        z: Float,
        yaw: Float,
        paletteIdx: Int
    ) {
        val wallPalettes = arrayOf(
            intArrayOf(0xECE6DA, 0xD3B88C, 0x8F2D27), // cream + sandstone + crimson tin
            intArrayOf(0xE1E6E9, 0x566573, 0x1F5E4B), // whitewash + slate + pine-green tin
            intArrayOf(0xD8CBB8, 0xB8936A, 0x2B4D70), // warm ochre + cedar + navy tin
            intArrayOf(0xC2D1C2, 0xE6E4DC, 0x7E4627), // sage + plaster + rust tin
            intArrayOf(0xE5C199, 0xD46A38, 0x2C3E50)  // terracotta + peach + charcoal tin
        )
        val pal = wallPalettes[paletteIdx % wallPalettes.size]
        val cs = cos(yaw); val sn = sin(yaw)
        fun localX(lx: Float, lz: Float) = x + lx * cs + lz * sn
        fun localZ(lx: Float, lz: Float) = z - lx * sn + lz * cs

        // Stone foundation plinth (prevents floating on steep hillside slopes)
        propMb.addBox(x, y + 0.1f, z, 9.6f, 2.2f, 7.6f, 0x6E6A63, yaw)
        // Ground-floor shop / living story
        propMb.addBox(x, y + 2.6f, z, 9.2f, 3.6f, 7.0f, pal[0], yaw)
        // Upper story
        propMb.addBox(x, y + 5.8f, z, 9.4f, 3.0f, 7.2f, pal[1], yaw)

        // Ground-floor bazaar shutter & colored sloped cloth/tin awning
        val shopFrontX = localX(0f, 3.62f); val shopFrontZ = localZ(0f, 3.62f)
        metalMb.addBox(shopFrontX, y + 2.25f, shopFrontZ, 4.4f, 2.4f, 0.18f, 0x5D6770, yaw)
        metalMb.addBox(localX(0f, 4.35f), y + 3.65f, localZ(0f, 4.35f), 5.6f, 0.14f, 1.55f, if (paletteIdx % 2 == 0) 0xC0392B else 0x1F618D, yaw)

        // Upper-story wooden balcony deck + railing
        propMb.addBox(localX(0f, 4.05f), y + 4.38f, localZ(0f, 4.05f), 6.4f, 0.22f, 1.15f, 0x5A3F2B, yaw)
        propMb.addBox(localX(0f, 4.55f), y + 4.95f, localZ(0f, 4.55f), 6.4f, 0.12f, 0.14f, 0x3D2A1C, yaw)
        for (bx in floatArrayOf(-3.0f, -1.5f, 0f, 1.5f, 3.0f)) {
            propMb.addBox(localX(bx, 4.55f), y + 4.66f, localZ(bx, 4.55f), 0.12f, 0.56f, 0.12f, 0x3D2A1C, yaw)
        }

        // Pitched corrugated gable tin roof (2 angled slabs meeting at a crisp ridge)
        val ridgeY = y + 8.65f
        val roofHex = pal[2]
        val eaveOffset = 2.25f
        // Front slope
        metalMb.addRotatedBox(
            localX(0f, eaveOffset), y + 7.98f, localZ(0f, eaveOffset),
            10.2f, 0.18f, 4.65f,
            roofHex, rxRad = 0.36f, ryRad = yaw
        )
        // Rear slope
        metalMb.addRotatedBox(
            localX(0f, -eaveOffset), y + 7.98f, localZ(0f, -eaveOffset),
            10.2f, 0.18f, 4.65f,
            roofHex, rxRad = -0.36f, ryRad = yaw
        )
        // Roof ridge cap
        metalMb.addBox(x, ridgeY + 0.18f, z, 10.35f, 0.22f, 0.42f, 0xCFD5DC, yaw)
        // Rooftop Sintex black water tank & chimney
        metalMb.addCylinder(localX(2.6f, -1.8f), y + 8.55f, localZ(2.6f, -1.8f), 0.72f, 0.72f, 1.35f, 10, 0x1A1E24)
        propMb.addBox(localX(-2.8f, -1.5f), y + 8.6f, localZ(-2.8f, -1.5f), 0.9f, 1.9f, 0.9f, 0x6E6A63, yaw)

        // Warm glowing front & side windows
        for (wx in floatArrayOf(-2.4f, 0f, 2.4f)) {
            emissiveMb.addBox(localX(wx, 3.68f), y + 5.75f, localZ(wx, 3.68f), 1.35f, 1.15f, 0.14f, 0xF7D78E, yaw)
        }
        emissiveMb.addBox(localX(4.78f, 0f), y + 5.75f, localZ(4.78f, 0f), 0.14f, 1.10f, 1.4f, 0xF7D78E, yaw)
        emissiveMb.addBox(localX(-4.78f, 0f), y + 5.75f, localZ(-4.78f, 0f), 0.14f, 1.10f, 1.4f, 0xF7D78E, yaw)
    }

    /**
     * Steel truss arch bridge span with curved twin overhead arch ribs, hangers,
     * concrete pier caps & painted yellow/black wing-wall abutments.
     */
    fun addSteelTrussBridge(bridgeMb: MeshBuilder, span: BridgeSpan, map: MapData) {
        val h = span.width * 0.5f + 2.3f
        val pts = span.points
        val total = span.totalLength.coerceAtLeast(1f)
        val archRise = (total * 0.18f).coerceIn(5.5f, 14f)

        for (i in 1 until pts.size) {
            val a = pts[i - 1]; val b = pts[i]
            val seg = hypot(b.x - a.x, b.z - a.z).coerceAtLeast(0.1f)
            val nx = -(b.z - a.z) / seg
            val nz = (b.x - a.x) / seg
            val ya = span.heights[i - 1] + 1.2f
            val yb = span.heights[i] + 1.2f

            val u0 = (span.lengths[i - 1] / total).coerceIn(0f, 1f)
            val u1 = (span.lengths[i] / total).coerceIn(0f, 1f)
            val archA = sin(u0 * PI.toFloat()) * archRise
            val archB = sin(u1 * PI.toFloat()) * archRise

            for (side in floatArrayOf(-1f, 1f)) {
                val ox = nx * side * h; val oz = nz * side * h
                // Concrete deck curb + steel guardrail
                bridgeMb.addBeam(a.x + ox, ya + 0.4f, a.z + oz, b.x + ox, yb + 0.4f, b.z + oz, 0.9f, 0x8D9297)
                bridgeMb.addBeam(a.x + ox, ya + 1.85f, a.z + oz, b.x + ox, yb + 1.85f, b.z + oz, 0.28f, 0xF1C40F)
                // Overhead curved steel arch chord
                bridgeMb.addBeam(a.x + ox, ya + 1.9f + archA, a.z + oz, b.x + ox, yb + 1.9f + archB, b.z + oz, 0.55f, 0xC0392B)
                // Vertical steel hangers
                if (i % 2 == 0) {
                    bridgeMb.addBeam(a.x + ox, ya + 0.4f, a.z + oz, a.x + ox, ya + 1.9f + archA, a.z + oz, 0.22f, 0xD5DCE3)
                }
            }
            // Overhead lateral wind bracing between the two arches
            if (i % 3 == 0 && archA > 3.2f) {
                bridgeMb.addBeam(
                    a.x - nx * h, ya + 1.9f + archA, a.z - nz * h,
                    a.x + nx * h, ya + 1.9f + archA, a.z + nz * h,
                    0.34f, 0xDCE1E6
                )
            }
            // Bridge piers extending down into the riverbed
            if (i % 6 == 0) {
                val gY = map.getTerrainHeight(a.x, a.z) - 2.5f
                bridgeMb.addBeam(a.x, gY, a.z, a.x, ya - 0.1f, a.z, 2.4f, 0x6E6C66)
                bridgeMb.addBeam(a.x - nx * h, ya - 0.1f, a.z - nz * h, a.x + nx * h, ya - 0.1f, a.z + nz * h, 1.5f, 0x7A7872)
            }
        }
    }

    /**
     * NH144A overhead highway gantry arch spanning the road cleanly (high clearance for tipper trucks!).
     */
    fun addHighwayGantry(metalMb: MeshBuilder, emissiveMb: MeshBuilder, x: Float, y: Float, z: Float, width: Float, yawDeg: Float, accentHex: Int) {
        val yaw = Math.toRadians(yawDeg.toDouble()).toFloat()
        val rx = cos(yaw); val rz = -sin(yaw)
        val hw = width * 0.5f + 1.8f
        val topH = 10.6f
        val lx = x - rx * hw; val lz = z - rz * hw
        val rpx = x + rx * hw; val rpz = z + rz * hw

        // Twin steel truss columns
        metalMb.addBox(lx, y + topH * 0.5f, lz, 0.85f, topH, 0.85f, 0x95A0AA, yaw)
        metalMb.addBox(rpx, y + topH * 0.5f, rpz, 0.85f, topH, 0.85f, 0x95A0AA, yaw)
        // Concrete & hazard striped column bases
        metalMb.addBox(lx, y + 1.0f, lz, 1.35f, 2.0f, 1.35f, 0xF1C40F, yaw)
        metalMb.addBox(rpx, y + 1.0f, rpz, 1.35f, 2.0f, 1.35f, 0xF1C40F, yaw)
        // Overhead steel truss span
        metalMb.addBeam(lx, y + topH - 0.4f, lz, rpx, y + topH - 0.4f, rpz, 0.55f, 0xB8C2CC)
        metalMb.addBeam(lx, y + topH + 1.1f, lz, rpx, y + topH + 1.1f, rpz, 0.55f, 0xB8C2CC)
        // NH144A green directional signboard
        metalMb.addBox(x, y + topH + 0.35f, z, width * 0.72f, 2.25f, 0.38f, accentHex, yaw)
        metalMb.addBox(x, y + topH + 0.35f, z, width * 0.74f, 2.40f, 0.22f, 0xEAECEE, yaw)
        // Glowing sign edge lights
        emissiveMb.addBox(x, y + topH + 1.58f, z, width * 0.60f, 0.26f, 0.36f, 0xFFF2B2, yaw)
    }

    /**
     * Riverbank granite boulders & pebbles scattered along Manawar Tawi water margins.
     */
    fun addRiverBoulders(foliageMb: MeshBuilder, map: MapData, rnd: () -> Float) {
        val boulderHexes = intArrayOf(0x6D6E6A, 0x807F79, 0x5B5E5E, 0x918C82)
        for (rv in map.rivers) {
            val pts = rv.points
            val hw = rv.width * 0.5f
            for (i in 1 until pts.size) {
                val a = pts[i - 1]; val b = pts[i]
                val seg = hypot(b.x - a.x, b.z - a.z).coerceAtLeast(1f)
                val nx = -(b.z - a.z) / seg; val nz = (b.x - a.x) / seg
                val count = max(1, (seg / 28f).toInt())
                for (c in 0 until count) {
                    val t = rnd()
                    val side = if (rnd() < 0.5f) -1f else 1f
                    val dist = hw * (0.75f + rnd() * 0.85f)
                    val bx = a.x + (b.x - a.x) * t + nx * side * dist
                    val bz = a.z + (b.z - a.z) * t + nz * side * dist
                    if (map.isOnRoad(bx, bz, 5f)) continue
                    val by = map.getTerrainHeight(bx, bz)
                    val s = 1.2f + rnd() * 2.4f
                    foliageMb.addCylinder(bx, by + s * 0.28f, bz, s * 1.15f, s * 0.65f, s * 0.9f, 6, boulderHexes[(c + i) % boulderHexes.size])
                }
            }
        }
    }

    /**
     * Upgraded Rajouri district landmarks: River Crusher, Diesel Pump, Pahadi Dhaba, Ustad Garage.
     */
    fun addRajouriLandmark(
        propMb: MeshBuilder,
        metalMb: MeshBuilder,
        emissiveMb: MeshBuilder,
        lm: MapLandmark,
        y: Float
    ) {
        val yaw = Math.toRadians(lm.yawDeg.toDouble()).toFloat()
        val cs = cos(yaw); val sn = sin(yaw)
        fun lx(dx: Float, dz: Float) = lm.x + dx * cs + dz * sn
        fun lz(dx: Float, dz: Float) = lm.z - dx * sn + dz * cs

        when (lm.type) {
            "crusher" -> {
                // Dual aggregate bajri/stone mounds
                propMb.addCylinder(lx(-2.5f, 0f), y + 3.2f, lz(-2.5f, 0f), 8.2f, 1.4f, 6.8f, 10, 0x8F8A80)
                propMb.addCylinder(lx(-9.5f, 3.2f), y + 2.4f, lz(-9.5f, 3.2f), 5.6f, 0.9f, 5.2f, 9, 0x7A7770)
                // Steel hopper silo tower + legs
                metalMb.addBox(lx(6.5f, 0f), y + 7.2f, lz(6.5f, 0f), 6.2f, 5.0f, 5.2f, 0x4E5B66, yaw)
                for (dx in floatArrayOf(4.0f, 9.0f)) for (dz in floatArrayOf(-2.1f, 2.1f)) {
                    metalMb.addBox(lx(dx, dz), y + 2.5f, lz(dx, dz), 0.55f, 5.0f, 0.55f, 0xF1C40F, yaw)
                }
                // Angled truss conveyor belt
                metalMb.addBeam(lx(-2.0f, 0f), y + 6.4f, lz(-2.0f, 0f), lx(6.5f, 0f), y + 9.8f, lz(6.5f, 0f), 1.35f, 0xC8901C)
                metalMb.addBeam(lx(-2.0f, 0f), y + 5.8f, lz(-2.0f, 0f), lx(6.5f, 0f), y + 9.5f, lz(6.5f, 0f), 1.10f, 0x2C3E50)
                // Control cabin
                propMb.addBox(lx(8.5f, -6.0f), y + 2.1f, lz(8.5f, -6.0f), 4.6f, 4.2f, 3.8f, 0xDCE1E6, yaw)
                emissiveMb.addBox(lx(6.5f, 0f), y + 10.6f, lz(6.5f, 0f), 4.8f, 1.2f, 0.5f, 0xF5B041, yaw)
                emissiveMb.addBox(lx(8.5f, -4.0f), y + 2.6f, lz(8.5f, -4.0f), 2.8f, 1.1f, 0.2f, 0xFFF2B2, yaw)
            }
            "fuel" -> {
                // Concrete forecourt pad
                propMb.addBox(lm.x, y + 0.15f, lm.z, 17f, 0.3f, 12f, 0x7A7E82, yaw)
                // Bright illuminated Indian highway diesel canopy
                metalMb.addBox(lm.x, y + 6.0f, lm.z, 15.2f, 1.0f, 9.8f, 0xE67E22, yaw)
                metalMb.addBox(lm.x, y + 6.6f, lm.z, 15.6f, 0.32f, 10.2f, 0x1F618D, yaw)
                for (dx in floatArrayOf(-5.6f, 5.6f)) for (dz in floatArrayOf(-3.4f, 3.4f)) {
                    metalMb.addBox(lx(dx, dz), y + 2.9f, lz(dx, dz), 0.7f, 5.8f, 0.7f, 0xE5E8EC, yaw)
                }
                // Dual dispenser islands
                for (dx in floatArrayOf(-2.4f, 2.4f)) {
                    propMb.addBox(lx(dx, 0f), y + 0.45f, lz(dx, 0f), 2.4f, 0.6f, 5.6f, 0xBFC6CC, yaw)
                    metalMb.addBox(lx(dx, 0f), y + 1.65f, lz(dx, 0f), 1.3f, 2.0f, 1.6f, 0xC0392B, yaw)
                    emissiveMb.addBox(lx(dx, 0f), y + 2.15f, lz(dx, 0f), 1.35f, 0.5f, 1.1f, 0xAED6F1, yaw)
                }
                // Price totem pylon
                metalMb.addBox(lx(9.2f, 3.5f), y + 4.4f, lz(9.2f, 3.5f), 1.8f, 8.8f, 0.6f, 0x1B4F72, yaw)
                emissiveMb.addBox(lx(9.2f, 3.5f), y + 7.2f, lz(9.2f, 3.5f), 1.9f, 2.0f, 0.7f, 0xF7DC6F, yaw)
                emissiveMb.addBox(lm.x, y + 6.0f, lm.z, 12.2f, 0.45f, 8.2f, 0xFFF3B0, yaw)
            }
            "dhaba" -> {
                // Pahadi Highway Dhaba with pitched tin roof, porch canopy & wooden benches
                propMb.addBox(lm.x, y + 2.3f, lm.z, 12.0f, 4.6f, 7.6f, 0xD35400, yaw)
                metalMb.addRotatedBox(lx(0f, 1.9f), y + 5.3f, lz(0f, 1.9f), 13.4f, 0.22f, 5.0f, 0x1F618D, rxRad = 0.28f, ryRad = yaw)
                metalMb.addRotatedBox(lx(0f, -1.9f), y + 5.3f, lz(0f, -1.9f), 13.4f, 0.22f, 5.0f, 0x1F618D, rxRad = -0.28f, ryRad = yaw)
                // Front shade awning & poles
                metalMb.addBox(lx(0f, 5.4f), y + 3.4f, lz(0f, 5.4f), 11.4f, 0.16f, 3.4f, 0xC0392B, yaw)
                for (dx in floatArrayOf(-5.2f, 0f, 5.2f)) {
                    metalMb.addBox(lx(dx, 6.8f), y + 1.7f, lz(dx, 6.8f), 0.22f, 3.4f, 0.22f, 0xEAECEE, yaw)
                }
                // Charpai / outdoor dhaba seating benches
                for (dx in floatArrayOf(-3.2f, 3.2f)) {
                    propMb.addBox(lx(dx, 5.6f), y + 0.65f, lz(dx, 5.6f), 2.4f, 0.2f, 1.2f, 0x7A502F, yaw)
                    propMb.addBox(lx(dx, 6.7f), y + 0.45f, lz(dx, 6.7f), 2.4f, 0.2f, 0.5f, 0x623F24, yaw)
                }
                // Glowing dhaba neon fascia
                emissiveMb.addBox(lx(0f, 3.9f), y + 4.35f, lz(0f, 3.9f), 8.6f, 0.95f, 0.35f, 0x58D68D, yaw)
            }
            "garage" -> {
                // Ustad Truck Garage bay with open-looking dark bay recess, steel roof & yellow fascia
                propMb.addBox(lm.x, y + 3.5f, lm.z, 14.5f, 7.0f, 10.2f, 0x34495E, yaw)
                propMb.addBox(lx(0f, 5.12f), y + 2.5f, lz(0f, 5.12f), 8.2f, 5.0f, 0.22f, 0x151B22, yaw)
                metalMb.addBox(lm.x, y + 7.25f, lm.z, 15.6f, 0.65f, 11.2f, 0xF1C40F, yaw)
                // Stacked spare heavy truck tires outside workshop
                for (stackY in floatArrayOf(0.45f, 0.95f, 1.45f)) {
                    propMb.addCylinder(lx(-8.4f, 3.5f), y + stackY, lz(-8.4f, 3.5f), 0.72f, 0.72f, 0.44f, 10, 0x1A1E24)
                }
                // Steel service ramp beams
                metalMb.addBox(lx(8.6f, 2.0f), y + 0.55f, lz(8.6f, 2.0f), 1.4f, 0.9f, 5.8f, 0xC0392B, yaw)
                emissiveMb.addBox(lx(0f, 5.25f), y + 6.1f, lz(0f, 5.25f), 9.6f, 0.95f, 0.35f, 0xF9E79F, yaw)
            }
        }
    }

    /**
     * Enhanced Police Checkpost Naka with steel overhead canopy, striped boom barrier,
     * guard booth & yellow-black safety drums.
     */
    fun addCheckpostNaka(
        propMb: MeshBuilder,
        metalMb: MeshBuilder,
        emissiveMb: MeshBuilder,
        cp: MapCheckpost,
        y: Float
    ): WorldBuilder.BeaconPair {
        val yaw = Math.toRadians(cp.yawDeg.toDouble()).toFloat()
        val rx = cos(yaw); val rz = -sin(yaw)
        val bx = cp.x + rx * (cp.width * 0.5f + 2.4f)
        val bz = cp.z + rz * (cp.width * 0.5f + 2.4f)

        // Guard booth
        propMb.addBox(bx, y + 1.8f, bz, 3.6f, 3.6f, 3.6f, 0xEAECEE, yaw)
        metalMb.addBox(bx, y + 3.8f, bz, 4.2f, 0.45f, 4.2f, 0x1B4F72, yaw)
        propMb.addBox(bx, y + 0.9f, bz, 3.72f, 0.35f, 3.72f, 0xC0392B, yaw)
        emissiveMb.addBox(bx, y + 2.3f, bz, 3.70f, 0.8f, 1.4f, 0xFFF2B2, yaw)

        // Striped red-white overhead steel arch gate across checkpost lane
        val lx = cp.x - rx * (cp.width * 0.5f + 1.2f)
        val lz = cp.z - rz * (cp.width * 0.5f + 1.2f)
        metalMb.addBox(lx, y + 3.8f, lz, 0.65f, 7.6f, 0.65f, 0xE74C3C, yaw)
        metalMb.addBox(bx - rx * 1.4f, y + 3.8f, bz - rz * 1.4f, 0.65f, 7.6f, 0.65f, 0xE74C3C, yaw)
        metalMb.addBeam(lx, y + 7.4f, lz, bx - rx * 1.4f, y + 7.4f, bz - rz * 1.4f, 0.65f, 0xEAECEE)
        metalMb.addBeam(lx, y + 8.0f, lz, bx - rx * 1.4f, y + 8.0f, bz - rz * 1.4f, 0.45f, 0x1B4F72)

        // Barrier boom arm & yellow-black safety drums
        metalMb.addBeam(
            cp.x - rx * (cp.width * 0.44f), y + 1.32f, cp.z - rz * (cp.width * 0.44f),
            cp.x + rx * (cp.width * 0.40f), y + 1.32f, cp.z + rz * (cp.width * 0.40f),
            0.34f, 0xE74C3C
        )
        propMb.addCylinder(lx + rx * 0.8f, y + 0.65f, lz + rz * 0.8f, 0.55f, 0.55f, 1.3f, 8, 0xF4D03F)
        propMb.addCylinder(bx - rx * 2.2f, y + 0.65f, bz - rz * 2.2f, 0.55f, 0.55f, 1.3f, 8, 0xF4D03F)

        return WorldBuilder.BeaconPair(bx, y + 4.45f, bz, cp.yawDeg)
    }

    /**
     * Iconic Rajouri District landmarks:
     *  - Rajouri Town Mosque (whitewashed hall, green dome, twin slender minarets)
     *  - Hillside Shrine / Temple Spire (stepped white-saffron shikhara with golden kalash)
     * Placed on guaranteed road-free, river-free spots visible from the central NH144A corridor.
     */
    fun addDistrictIconicLandmarks(
        propMb: MeshBuilder,
        metalMb: MeshBuilder,
        emissiveMb: MeshBuilder,
        map: MapData,
        markUsed: (Float, Float) -> Unit,
        extraBoxColliders: MutableList<BoxCollider>
    ) {
        // 1. Rajouri Town Mosque — find a clear spot slightly east/west of Chowk Checkpost (321, 671)
        val mosqueCandidates = listOf(
            Vec2(375f, 645f), Vec2(268f, 695f), Vec2(385f, 705f), Vec2(255f, 635f), Vec2(410f, 610f)
        )
        mosqueCandidates.firstOrNull { !map.isOnRoad(it.x, it.z, 18f) && !map.isRawWater(it.x, it.z, 12f) }?.let { pos ->
            val y = map.getTerrainHeight(pos.x, pos.z)
            // Raised marble courtyard & prayer hall
            propMb.addBox(pos.x, y + 0.8f, pos.z, 22f, 2.8f, 18f, 0xDDDAD2)
            propMb.addBox(pos.x, y + 4.8f, pos.z, 16.5f, 6.2f, 13.5f, 0xF4F6F7)
            // Decorative emerald arch frieze
            propMb.addBox(pos.x, y + 7.9f, pos.z, 17.2f, 0.7f, 14.2f, 0x1E8449)
            // Central onion dome
            propMb.addCylinder(pos.x, y + 8.6f, pos.z, 4.9f, 4.9f, 1.4f, 16, 0xEAECEE)
            metalMb.addCylinder(pos.x, y + 10.6f, pos.z, 4.6f, 3.6f, 2.8f, 16, 0x196F3D)
            metalMb.addCylinder(pos.x, y + 12.8f, pos.z, 3.6f, 1.2f, 2.0f, 16, 0x1E8449)
            metalMb.addCylinder(pos.x, y + 14.6f, pos.z, 0.35f, 0.12f, 1.8f, 8, 0xF1C40F)
            // Twin minarets with glowing lantern balconies
            for (side in floatArrayOf(-8.2f, 8.2f)) {
                val mx = pos.x + side; val mz = pos.z + 6.4f
                propMb.addCylinder(mx, y + 10.2f, mz, 1.25f, 0.92f, 16.8f, 12, 0xF4F6F7)
                metalMb.addCylinder(mx, y + 14.8f, mz, 1.55f, 1.55f, 0.45f, 12, 0x1E8449)
                metalMb.addCylinder(mx, y + 19.8f, mz, 0.98f, 0.18f, 2.6f, 12, 0x196F3D)
                emissiveMb.addCylinder(mx, y + 18.2f, mz, 0.75f, 0.75f, 0.9f, 10, 0xFFE8A3)
            }
            markUsed(pos.x, pos.z)
            extraBoxColliders.add(BoxCollider(pos.x, pos.z, 19f, 16f, 10f, 0f, "mosque"))
        }

        // 2. Hillside Temple / Shrine Spire — clear spot near Upper Highway (360, 520)
        val templeCandidates = listOf(
            Vec2(365f, 520f), Vec2(215f, 540f), Vec2(345f, 470f), Vec2(205f, 495f), Vec2(465f, 940f)
        )
        templeCandidates.firstOrNull { !map.isOnRoad(it.x, it.z, 16f) && !map.isRawWater(it.x, it.z, 12f) }?.let { pos ->
            val y = map.getTerrainHeight(pos.x, pos.z)
            // Stepped stone platform
            propMb.addBox(pos.x, y + 0.9f, pos.z, 16f, 2.8f, 16f, 0xCBC2B5)
            propMb.addBox(pos.x, y + 4.4f, pos.z, 9.4f, 4.8f, 9.4f, 0xF5EFE6)
            // Terracotta & saffron stepped Shikhara spire
            propMb.addCylinder(pos.x, y + 7.6f, pos.z, 4.4f, 3.2f, 2.4f, 8, 0xD35400)
            propMb.addCylinder(pos.x, y + 9.8f, pos.z, 3.2f, 2.1f, 2.2f, 8, 0xE67E22)
            propMb.addCylinder(pos.x, y + 11.9f, pos.z, 2.1f, 1.0f, 2.2f, 8, 0xF39C12)
            propMb.addCylinder(pos.x, y + 13.7f, pos.z, 1.0f, 0.25f, 1.8f, 8, 0xF4F6F7)
            metalMb.addCylinder(pos.x, y + 15.2f, pos.z, 0.45f, 0.08f, 1.6f, 8, 0xF1C40F)
            emissiveMb.addBox(pos.x, y + 4.2f, pos.z + 4.8f, 2.2f, 2.6f, 0.2f, 0xFFD980)
            markUsed(pos.x, pos.z)
            extraBoxColliders.add(BoxCollider(pos.x, pos.z, 14f, 14f, 10f, 0f, "temple"))
        }
    }

    private fun lerpHex(c0: Int, c1: Int, t: Float): Int {
        val r0 = (c0 shr 16) and 0xFF; val g0 = (c0 shr 8) and 0xFF; val b0 = c0 and 0xFF
        val r1 = (c1 shr 16) and 0xFF; val g1 = (c1 shr 8) and 0xFF; val b1 = c1 and 0xFF
        val r = (r0 + (r1 - r0) * t).toInt().coerceIn(0, 255)
        val g = (g0 + (g1 - g0) * t).toInt().coerceIn(0, 255)
        val b = (b0 + (b1 - b0) * t).toInt().coerceIn(0, 255)
        return (r shl 16) or (g shl 8) or b
    }
}
