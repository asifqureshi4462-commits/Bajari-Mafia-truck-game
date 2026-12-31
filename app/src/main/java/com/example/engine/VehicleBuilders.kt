package com.example.engine

import android.content.Context
import kotlin.math.PI

/**
 * High-detail procedural PBR vehicle builders for Rajouri District traffic & J&K Police interceptors.
 * Preserves the exact MeshNode contract expected by GameRenderer & TrafficAndPoliceManager:
 *  - Police SUV: body, glass, headlights, light_red, light_blue, wheel_FL, wheel_FR, wheel_R1L, wheel_R1R
 *  - Traffic:    body, glass, headlights, wheel_FL, wheel_FR, wheel_R1L, wheel_R1R
 */
object VehicleBuilders {

    private fun buildDetailedWheel(
        outerR: Float,
        rimR: Float,
        width: Float,
        rimHex: Int,
        outwardSign: Float,
        tireSegs: Int = 18
    ): GlMesh {
        val wm = MeshBuilder()
        wm.addWheelTireX(
            cx = 0f, cy = 0f, cz = 0f,
            outerR = outerR, rimR = rimR, width = width,
            majorSegs = tireSegs,
            treadHex = 0x16181C,
            sidewallHex = 0x22262C
        )
        wm.addDeepDishRimX(
            cx = 0f, cy = 0f, cz = 0f,
            rimR = rimR * 0.98f, hubR = rimR * 0.36f, width = width * 0.92f,
            segs = 14,
            hex = rimHex,
            outwardSign = outwardSign,
            includeLugs = false
        )
        wm.addRimHubAndBoltsX(
            cx = 0f, cy = 0f, cz = 0f,
            rimR = rimR * 0.98f, hubR = rimR * 0.36f, width = width * 0.92f,
            outwardSign = outwardSign,
            lugHex = 0x20242A,
            hubHex = 0x171A1F,
            includeHubCap = true
        )
        return wm.build(pbrMaterial = PbrMaterial.RUBBER_TYRE)
    }

    private fun addFourWheels(
        root: MeshNode,
        trackHalf: Float,
        wheelY: Float,
        frontZ: Float,
        rearZ: Float,
        outerR: Float,
        rimR: Float,
        width: Float,
        rimHex: Int
    ) {
        val leftMesh = buildDetailedWheel(outerR, rimR, width, rimHex, outwardSign = -1f)
        val rightMesh = buildDetailedWheel(outerR, rimR, width, rimHex, outwardSign = 1f)
        root.children.add(MeshNode("wheel_FL", leftMesh, localOffset = floatArrayOf(-trackHalf, wheelY, frontZ)))
        root.children.add(MeshNode("wheel_FR", rightMesh, localOffset = floatArrayOf(trackHalf, wheelY, frontZ)))
        root.children.add(MeshNode("wheel_R1L", leftMesh, localOffset = floatArrayOf(-trackHalf, wheelY, rearZ)))
        root.children.add(MeshNode("wheel_R1R", rightMesh, localOffset = floatArrayOf(trackHalf, wheelY, rearZ)))
    }

    private fun addSideMirrors(mb: MeshBuilder, halfWidth: Float, y: Float, z: Float, hex: Int) {
        for (side in floatArrayOf(-1f, 1f)) {
            mb.addBox(side * (halfWidth + 0.06f), y, z, 0.14f, 0.07f, 0.08f, 0x1A1E24)
            mb.addBox(side * (halfWidth + 0.15f), y + 0.02f, z - 0.02f, 0.16f, 0.14f, 0.10f, hex)
        }
    }

    private fun addNumberPlate(mb: MeshBuilder, y: Float, z: Float, isCommercial: Boolean) {
        val plateHex = if (isCommercial) 0xF1C40F else 0xF2F4F7
        mb.addBox(0f, y, z, 0.50f, 0.12f, 0.03f, 0x1B1E23)
        mb.addBox(0f, y, z + (if (z > 0f) 0.014f else -0.014f), 0.45f, 0.09f, 0.02f, plateHex)
    }

    /** Flat tailgate-mounted spare wheel facing rearward along -Z. */
    private fun addSpareWheelZ(mb: MeshBuilder, cx: Float, cy: Float, cz: Float, outerR: Float, depth: Float, coverHex: Int, segs: Int = 14) {
        val r = ((coverHex shr 16) and 0xFF) / 255f
        val g = ((coverHex shr 8) and 0xFF) / 255f
        val b = (coverHex and 0xFF) / 255f
        val hd = depth * 0.5f
        val zFront = cz + hd
        val zBack = cz - hd
        for (i in 0 until segs) {
            val a0 = (i * 2.0 * PI / segs).toFloat()
            val a1 = ((i + 1) * 2.0 * PI / segs).toFloat()
            val x0 = cx + kotlin.math.cos(a0) * outerR; val y0 = cy + kotlin.math.sin(a0) * outerR
            val x1 = cx + kotlin.math.cos(a1) * outerR; val y1 = cy + kotlin.math.sin(a1) * outerR
            // Outer tread ring
            mb.addQuad(x0, y0, zFront, x0, y0, zBack, x1, y1, zFront, x1, y1, zBack, r * 0.85f, g * 0.85f, b * 0.85f)
            // Rear face (-Z)
            mb.addTri(cx, cy, zBack, x1, y1, zBack, x0, y0, zBack, r, g, b)
            // Front face (+Z)
            mb.addTri(cx, cy, zFront, x0, y0, zFront, x1, y1, zFront, r, g, b)
        }
    }

    /**
     * J&K Police Scorpio / Bolero-style 4x4 interceptor SUV.
     */
    fun buildPoliceSuv(context: Context): MeshNode {
        GlbLoader.load(context.assets, "models/police_suv.glb")?.let { return it }
        val root = MeshNode("police_suv")

        val body = MeshBuilder()
        val trim = MeshBuilder()
        val glass = MeshBuilder()
        val hl = MeshBuilder()

        val white = 0xF4F6F9
        val navy = 0x173F66
        val crimson = 0xC0392B
        val gold = 0xE2B13C
        val cladding = 0x1D2229
        val darkSteel = 0x262C35
        val chrome = 0xC8D2DC

        // Lower chassis sill & skid plate
        trim.addBox(0f, 0.46f, 0f, 1.72f, 0.22f, 4.35f, cladding)
        trim.addBox(0f, 0.48f, 2.26f, 1.24f, 0.20f, 0.28f, 0x8D97A3) // front skid plate
        // Running board side steps
        for (side in floatArrayOf(-1f, 1f)) {
            trim.addBox(side * 1.00f, 0.46f, -0.05f, 0.20f, 0.08f, 2.35f, 0x2A3038)
            trim.addBox(side * 1.08f, 0.48f, -0.05f, 0.05f, 0.06f, 2.32f, chrome)
        }

        // Main lower SUV body & sculpted hood
        body.addBox(0f, 0.94f, -0.10f, 1.94f, 0.80f, 4.38f, white)
        body.addBox(0f, 1.38f, 1.36f, 1.84f, 0.16f, 1.48f, white) // hood deck
        body.addRotatedBox(0f, 1.47f, 1.26f, 0.68f, 0.08f, 0.72f, cladding, rxRad = 0.06f) // hood scoop

        // Cabin greenhouse pillars & tall SUV roof
        body.addBox(0f, 1.74f, -0.52f, 1.80f, 0.74f, 2.86f, white)
        body.addBox(0f, 2.13f, -0.56f, 1.74f, 0.08f, 2.74f, white)

        // J&K Police navy-blue & crimson livery stripes + hood badge strip
        for (side in floatArrayOf(-1f, 1f)) {
            body.addBox(side * 0.985f, 0.88f, -0.10f, 0.03f, 0.26f, 4.32f, navy)
            body.addBox(side * 0.990f, 1.06f, -0.10f, 0.03f, 0.09f, 4.32f, crimson)
            body.addBox(side * 0.992f, 0.73f, -0.10f, 0.03f, 0.04f, 4.32f, gold)
            // Flared wheel arches
            trim.addRoundedArchX(side * 0.94f, 0.43f, 1.38f, 0.46f, 0.56f, 0.22f, -15f, 195f, 10, cladding)
            trim.addRoundedArchX(side * 0.94f, 0.43f, -1.36f, 0.46f, 0.56f, 0.22f, -15f, 195f, 10, cladding)
        }
        body.addBox(0f, 1.48f, 1.88f, 1.20f, 0.03f, 0.34f, navy)
        body.addBox(0f, 1.49f, 1.88f, 1.22f, 0.02f, 0.09f, crimson)

        // Front bumper + slatted chrome grille + heavy steel bull bar
        trim.addBox(0f, 0.68f, 2.18f, 1.98f, 0.34f, 0.30f, cladding)
        trim.addBox(0f, 1.08f, 2.11f, 1.14f, 0.44f, 0.10f, 0x121519)
        for (gx in floatArrayOf(-0.42f, -0.28f, -0.14f, 0f, 0.14f, 0.28f, 0.42f)) {
            trim.addBox(gx, 1.08f, 2.17f, 0.055f, 0.36f, 0.04f, chrome)
        }
        // Bull bar hoop
        trim.addBeam(-0.62f, 0.58f, 2.38f, -0.58f, 1.22f, 2.34f, 0.06f, darkSteel)
        trim.addBeam(0.62f, 0.58f, 2.38f, 0.58f, 1.22f, 2.34f, 0.06f, darkSteel)
        trim.addBeam(-0.58f, 1.22f, 2.34f, 0.58f, 1.22f, 2.34f, 0.06f, darkSteel)
        trim.addBeam(-0.62f, 0.88f, 2.36f, 0.62f, 0.88f, 2.36f, 0.05f, chrome)

        // Rear bumper + spare wheel on tailgate + vertical tail lamps
        trim.addBox(0f, 0.68f, -2.33f, 1.98f, 0.32f, 0.26f, cladding)
        addSpareWheelZ(trim, 0f, 1.12f, -2.40f, outerR = 0.39f, depth = 0.22f, coverHex = cladding)
        body.addBox(0f, 1.12f, -2.52f, 0.44f, 0.16f, 0.03f, navy)
        trim.addBox(-0.88f, 1.20f, -2.30f, 0.18f, 0.58f, 0.08f, 0xCC2222)
        trim.addBox(0.88f, 1.20f, -2.30f, 0.18f, 0.58f, 0.08f, 0xCC2222)

        // Wraparound tinted cabin glass
        glass.addRotatedBox(0f, 1.72f, 0.90f, 1.62f, 0.62f, 0.06f, 0x162430, rxRad = -0.32f)
        for (side in floatArrayOf(-1f, 1f)) {
            glass.addBox(side * 0.91f, 1.74f, 0.18f, 0.04f, 0.50f, 1.06f, 0x162430)
            glass.addBox(side * 0.91f, 1.74f, -0.96f, 0.04f, 0.50f, 1.02f, 0x162430)
            glass.addBox(side * 0.91f, 1.74f, -1.68f, 0.04f, 0.46f, 0.36f, 0x162430)
        }
        glass.addBox(0f, 1.74f, -1.96f, 1.48f, 0.50f, 0.05f, 0x162430)

        // Side mirrors & roof rails + beacon lightbar frame
        addSideMirrors(trim, 0.96f, 1.46f, 0.78f, white)
        for (side in floatArrayOf(-1f, 1f)) {
            trim.addBeam(side * 0.70f, 2.20f, -1.68f, side * 0.70f, 2.20f, 0.52f, 0.055f, darkSteel)
            trim.addBox(side * 0.70f, 2.16f, -1.52f, 0.08f, 0.08f, 0.12f, darkSteel)
            trim.addBox(side * 0.70f, 2.16f, 0.32f, 0.08f, 0.08f, 0.12f, darkSteel)
        }
        // Lightbar center housing
        trim.addBox(0f, 2.24f, 0.10f, 1.38f, 0.10f, 0.34f, 0x1A1E24)
        trim.addBox(0f, 2.31f, 0.10f, 0.32f, 0.14f, 0.32f, 0xD5DCE3)

        // Number plates
        addNumberPlate(trim, 0.68f, 2.34f, isCommercial = false)
        addNumberPlate(trim, 0.68f, -2.47f, isCommercial = false)

        // Emissive headlamps & fog lights
        hl.addBox(-0.74f, 1.08f, 2.14f, 0.36f, 0.20f, 0.08f, 0xFFF4C2)
        hl.addBox(0.74f, 1.08f, 2.14f, 0.36f, 0.20f, 0.08f, 0xFFF4C2)
        hl.addBox(-0.74f, 0.68f, 2.33f, 0.18f, 0.11f, 0.04f, 0xFFE394)
        hl.addBox(0.74f, 0.68f, 2.33f, 0.18f, 0.11f, 0.04f, 0xFFE394)

        root.children.add(MeshNode("body", body.build(pbrMaterial = PbrMaterial.CAR_PAINT)))
        root.children.add(MeshNode("trim", trim.build(pbrMaterial = PbrMaterial.TIPPER_STEEL)))
        root.children.add(MeshNode("glass", glass.build(pbrMaterial = PbrMaterial.GLASS_CAB)))
        root.children.add(MeshNode("headlights", hl.build(emissive = 0.95f)))

        // Police strobe beacons (exact node names used by TrafficAndPoliceManager)
        val lr = MeshBuilder().apply { addBox(-0.42f, 2.31f, 0.10f, 0.48f, 0.16f, 0.30f, 0xFF2828) }
        val lb = MeshBuilder().apply { addBox(0.42f, 2.31f, 0.10f, 0.48f, 0.16f, 0.30f, 0x267BFF) }
        root.children.add(MeshNode("light_red", lr.build(emissive = 1f)))
        root.children.add(MeshNode("light_blue", lb.build(emissive = 1f)))

        addFourWheels(
            root,
            trackHalf = 0.94f,
            wheelY = 0.43f,
            frontZ = 1.38f,
            rearZ = -1.36f,
            outerR = 0.43f,
            rimR = 0.25f,
            width = 0.29f,
            rimHex = 0xC6CFD9
        )
        return root
    }

    /**
     * Builds 4 distinct authentic Indian / J&K Rajouri traffic vehicles cycling by variant % 4:
     *  0 -> Compact Sedan/Hatchback (Swift/Dzire metallic clearcoat silhouette)
     *  1 -> Pahadi Bolero/Sumo Hill Taxi SUV (roof carrier + luggage + bull bar + spare wheel)
     *  2 -> JKSRTC / Rajouri Tempo Traveller Mini-Bus (high roof + wraparound windows + route board)
     *  3 -> Mini Cargo Pickup (Bolero Pik-Up / Ace with crates, sacks & gravel mound)
     */
    fun buildTrafficCar(context: Context, variant: Int): MeshNode {
        val kind = variant % 4
        if (kind == 0) GlbLoader.load(context.assets, "models/traffic_car.glb")?.let { return it }
        if (kind == 2) GlbLoader.load(context.assets, "models/traffic_van.glb")?.let { return it }
        return when (kind) {
            0 -> buildSedan(variant)
            1 -> buildHillTaxiSuv(variant)
            2 -> buildMiniBus(variant)
            else -> buildMiniPickup(variant)
        }
    }

    private fun buildSedan(variant: Int): MeshNode {
        val palette = intArrayOf(0xC0392B, 0x2471A3, 0xE5E8EC, 0x1E8449, 0xD4AC0D, 0x5D6D7E)
        val col = palette[variant % palette.size]
        val root = MeshNode("traffic_sedan_$variant")
        val body = MeshBuilder()
        val trim = MeshBuilder()
        val glass = MeshBuilder()
        val hl = MeshBuilder()

        val dark = 0x1B2026
        val chrome = 0xC4CED8

        // Lower body, hood, boot & curved roofline
        body.addBox(0f, 0.72f, 0f, 1.78f, 0.62f, 4.18f, col)
        body.addRotatedBox(0f, 1.00f, 1.44f, 1.66f, 0.14f, 1.18f, col, rxRad = 0.10f)
        body.addBox(0f, 1.02f, -1.58f, 1.68f, 0.18f, 0.90f, col)
        body.addBox(0f, 1.32f, -0.18f, 1.54f, 0.50f, 1.98f, col)
        body.addBox(0f, 1.58f, -0.22f, 1.44f, 0.07f, 1.76f, col)

        // Bumpers, wheel arches & front grille
        trim.addBox(0f, 0.48f, 2.04f, 1.80f, 0.28f, 0.26f, dark)
        trim.addBox(0f, 0.48f, -2.04f, 1.80f, 0.28f, 0.26f, dark)
        trim.addBox(0f, 0.74f, 2.11f, 0.88f, 0.24f, 0.06f, 0x121518)
        trim.addBox(0f, 0.84f, 2.14f, 0.84f, 0.04f, 0.03f, chrome)
        for (side in floatArrayOf(-1f, 1f)) {
            trim.addRoundedArchX(side * 0.86f, 0.36f, 1.28f, 0.39f, 0.47f, 0.16f, -15f, 195f, 8, dark)
            trim.addRoundedArchX(side * 0.86f, 0.36f, -1.28f, 0.39f, 0.47f, 0.16f, -15f, 195f, 8, dark)
            // Tail lights
            trim.addBox(side * 0.64f, 0.84f, -2.10f, 0.38f, 0.18f, 0.06f, 0xC02020)
        }
        addSideMirrors(trim, 0.89f, 1.12f, 0.62f, col)
        addNumberPlate(trim, 0.49f, 2.18f, isCommercial = false)
        addNumberPlate(trim, 0.49f, -2.18f, isCommercial = false)

        // Raked windshield, rear glass, side windows
        glass.addRotatedBox(0f, 1.32f, 0.82f, 1.40f, 0.56f, 0.05f, 0x172633, rxRad = -0.52f)
        glass.addRotatedBox(0f, 1.32f, -1.18f, 1.38f, 0.52f, 0.05f, 0x172633, rxRad = 0.52f)
        for (side in floatArrayOf(-1f, 1f)) {
            glass.addBox(side * 0.78f, 1.32f, 0.24f, 0.04f, 0.36f, 0.78f, 0x172633)
            glass.addBox(side * 0.78f, 1.32f, -0.64f, 0.04f, 0.36f, 0.76f, 0x172633)
        }

        // Headlamps
        hl.addBox(-0.62f, 0.82f, 2.10f, 0.36f, 0.17f, 0.06f, 0xFFF3BA)
        hl.addBox(0.62f, 0.82f, 2.10f, 0.36f, 0.17f, 0.06f, 0xFFF3BA)

        root.children.add(MeshNode("body", body.build(pbrMaterial = PbrMaterial.CAR_PAINT)))
        root.children.add(MeshNode("trim", trim.build(pbrMaterial = PbrMaterial.TIPPER_STEEL)))
        root.children.add(MeshNode("glass", glass.build(pbrMaterial = PbrMaterial.GLASS_CAB)))
        root.children.add(MeshNode("headlights", hl.build(emissive = 0.85f)))

        addFourWheels(root, 0.84f, 0.35f, 1.28f, -1.28f, outerR = 0.35f, rimR = 0.21f, width = 0.24f, rimHex = 0xB8C2CC)
        return root
    }

    private fun buildHillTaxiSuv(variant: Int): MeshNode {
        val palette = intArrayOf(0xF0F2F5, 0xD9DDE2, 0xC8A96E, 0x5D6D7E, 0x8C3A2B)
        val col = palette[variant % palette.size]
        val root = MeshNode("traffic_taxi_suv_$variant")
        val body = MeshBuilder()
        val trim = MeshBuilder()
        val glass = MeshBuilder()
        val hl = MeshBuilder()

        val dark = 0x1D2228
        val yellow = 0xF1C40F

        // Boxy J&K hill taxi silhouette (Bolero/Sumo style)
        body.addBox(0f, 0.96f, -0.05f, 1.88f, 0.82f, 4.30f, col)
        body.addBox(0f, 1.38f, 1.32f, 1.80f, 0.14f, 1.36f, col)
        body.addBox(0f, 1.78f, -0.58f, 1.76f, 0.78f, 2.86f, col)
        body.addBox(0f, 2.18f, -0.60f, 1.72f, 0.08f, 2.78f, col)

        // Yellow commercial taxi belt stripe
        for (side in floatArrayOf(-1f, 1f)) {
            body.addBox(side * 0.955f, 0.92f, -0.05f, 0.03f, 0.14f, 4.24f, yellow)
            trim.addRoundedArchX(side * 0.91f, 0.42f, 1.34f, 0.45f, 0.54f, 0.20f, -15f, 195f, 8, dark)
            trim.addRoundedArchX(side * 0.91f, 0.42f, -1.34f, 0.45f, 0.54f, 0.20f, -15f, 195f, 8, dark)
            trim.addBox(side * 0.84f, 1.12f, -2.22f, 0.18f, 0.52f, 0.08f, 0xC02020)
        }

        // Bumpers, grille, bull bar, rear spare tire
        trim.addBox(0f, 0.64f, 2.16f, 1.92f, 0.30f, 0.26f, dark)
        trim.addBox(0f, 0.64f, -2.26f, 1.92f, 0.30f, 0.24f, dark)
        trim.addBox(0f, 1.06f, 2.11f, 1.08f, 0.40f, 0.08f, 0x14171B)
        trim.addBeam(-0.56f, 0.62f, 2.34f, -0.56f, 1.18f, 2.30f, 0.05f, 0x2F3640)
        trim.addBeam(0.56f, 0.62f, 2.34f, 0.56f, 1.18f, 2.30f, 0.05f, 0x2F3640)
        trim.addBeam(-0.56f, 1.18f, 2.30f, 0.56f, 1.18f, 2.30f, 0.05f, 0x2F3640)
        addSpareWheelZ(trim, 0f, 1.12f, -2.34f, outerR = 0.37f, depth = 0.22f, coverHex = 0x1A1E24)

        // Roof luggage carrier rack + tied travel bags/trunks
        trim.addBox(0f, 2.28f, -0.66f, 1.56f, 0.06f, 2.10f, dark)
        for (rx in floatArrayOf(-0.76f, 0.76f)) {
            trim.addBeam(rx, 2.38f, -1.68f, rx, 2.38f, 0.36f, 0.05f, dark)
        }
        trim.addBeam(-0.76f, 2.38f, 0.36f, 0.76f, 2.38f, 0.36f, 0.05f, dark)
        trim.addBeam(-0.76f, 2.38f, -1.68f, 0.76f, 2.38f, -1.68f, 0.05f, dark)
        // Canvas duffel bags & suitcase on roof
        trim.addBox(-0.28f, 2.46f, -0.35f, 0.72f, 0.34f, 0.96f, 0x2E6B8A)
        trim.addBox(0.36f, 2.44f, -0.95f, 0.60f, 0.30f, 0.88f, 0x9C5A34)
        trim.addBox(-0.18f, 2.42f, -1.25f, 0.55f, 0.24f, 0.58f, 0x3D6E43)

        addSideMirrors(trim, 0.94f, 1.44f, 0.74f, dark)
        addNumberPlate(trim, 0.64f, 2.30f, isCommercial = true)
        addNumberPlate(trim, 0.64f, -2.39f, isCommercial = true)

        glass.addRotatedBox(0f, 1.74f, 0.85f, 1.58f, 0.60f, 0.05f, 0x162430, rxRad = -0.26f)
        for (side in floatArrayOf(-1f, 1f)) {
            glass.addBox(side * 0.89f, 1.76f, 0.14f, 0.04f, 0.50f, 0.98f, 0x162430)
            glass.addBox(side * 0.89f, 1.76f, -1.04f, 0.04f, 0.50f, 1.12f, 0x162430)
        }
        glass.addBox(0f, 1.76f, -2.02f, 1.42f, 0.48f, 0.05f, 0x162430)

        hl.addBox(-0.70f, 1.06f, 2.13f, 0.32f, 0.20f, 0.06f, 0xFFF3BA)
        hl.addBox(0.70f, 1.06f, 2.13f, 0.32f, 0.20f, 0.06f, 0xFFF3BA)

        root.children.add(MeshNode("body", body.build(pbrMaterial = PbrMaterial.CAR_PAINT)))
        root.children.add(MeshNode("trim", trim.build(pbrMaterial = PbrMaterial.TIPPER_STEEL)))
        root.children.add(MeshNode("glass", glass.build(pbrMaterial = PbrMaterial.GLASS_CAB)))
        root.children.add(MeshNode("headlights", hl.build(emissive = 0.85f)))

        addFourWheels(root, 0.91f, 0.42f, 1.34f, -1.34f, outerR = 0.42f, rimR = 0.24f, width = 0.28f, rimHex = 0xAEB8C2)
        return root
    }

    private fun buildMiniBus(variant: Int): MeshNode {
        val schemes = arrayOf(
            intArrayOf(0xF4F6F7, 0x1E6BB8, 0xD9453A), // JKSRTC / local white-blue-red
            intArrayOf(0xF7DC6F, 0x1F618D, 0xB03A2E), // Pahadi yellow-blue
            intArrayOf(0xEAEDED, 0x196F3D, 0xE67E22)  // Route green-saffron
        )
        val pal = schemes[(variant / 4) % schemes.size]
        val root = MeshNode("traffic_minibus_$variant")
        val body = MeshBuilder()
        val trim = MeshBuilder()
        val glass = MeshBuilder()
        val hl = MeshBuilder()

        val dark = 0x1C2026

        // Long high-roof passenger Tempo Traveller / Mini-Bus
        body.addBox(0f, 1.38f, 0f, 2.08f, 1.88f, 5.45f, pal[0])
        body.addBox(0f, 2.40f, -0.10f, 1.98f, 0.22f, 5.10f, pal[0])
        body.addRotatedBox(0f, 1.48f, 2.74f, 1.98f, 0.95f, 0.28f, pal[0], rxRad = -0.14f)

        // Livery side stripes
        for (side in floatArrayOf(-1f, 1f)) {
            body.addBox(side * 1.055f, 0.98f, 0f, 0.03f, 0.34f, 5.38f, pal[1])
            body.addBox(side * 1.06f, 0.72f, 0f, 0.03f, 0.14f, 5.38f, pal[2])
            trim.addRoundedArchX(side * 1.00f, 0.44f, 1.62f, 0.46f, 0.56f, 0.20f, -15f, 195f, 8, dark)
            trim.addRoundedArchX(side * 1.00f, 0.44f, -1.62f, 0.46f, 0.56f, 0.20f, -15f, 195f, 8, dark)
            trim.addBox(side * 0.92f, 0.98f, -2.76f, 0.20f, 0.54f, 0.08f, 0xC02020)
        }

        // Front & rear bumpers + grille + destination board
        trim.addBox(0f, 0.58f, 2.78f, 2.12f, 0.34f, 0.28f, dark)
        trim.addBox(0f, 0.58f, -2.76f, 2.12f, 0.34f, 0.26f, dark)
        trim.addBox(0f, 0.96f, 2.78f, 1.18f, 0.34f, 0.08f, 0x111418)
        // Roof route destination sign + luggage rail
        trim.addBox(0f, 2.28f, 2.52f, 1.24f, 0.24f, 0.08f, 0x111418)
        hl.addBox(0f, 2.28f, 2.565f, 1.08f, 0.15f, 0.03f, 0xF5B041)
        trim.addBox(0f, 2.54f, -0.45f, 1.66f, 0.06f, 3.60f, dark)
        trim.addBox(-0.20f, 2.72f, -0.15f, 0.95f, 0.34f, 1.20f, 0x566573)
        trim.addBox(0.32f, 2.70f, -1.25f, 0.78f, 0.30f, 0.95f, 0xA04000)

        addSideMirrors(trim, 1.04f, 1.62f, 2.38f, dark)
        addNumberPlate(trim, 0.56f, 2.93f, isCommercial = true)
        addNumberPlate(trim, 0.56f, -2.90f, isCommercial = true)

        // Wide wraparound bus windows
        glass.addRotatedBox(0f, 1.82f, 2.68f, 1.82f, 0.76f, 0.06f, 0x152330, rxRad = -0.14f)
        for (side in floatArrayOf(-1f, 1f)) {
            for (wz in floatArrayOf(1.62f, 0.42f, -0.78f, -1.88f)) {
                glass.addBox(side * 1.05f, 1.76f, wz, 0.04f, 0.68f, 0.98f, 0x152330)
            }
        }
        glass.addBox(0f, 1.78f, -2.74f, 1.56f, 0.60f, 0.05f, 0x152330)

        hl.addBox(-0.78f, 0.96f, 2.80f, 0.36f, 0.20f, 0.06f, 0xFFF3BA)
        hl.addBox(0.78f, 0.96f, 2.80f, 0.36f, 0.20f, 0.06f, 0xFFF3BA)

        root.children.add(MeshNode("body", body.build(pbrMaterial = PbrMaterial.CAR_PAINT)))
        root.children.add(MeshNode("trim", trim.build(pbrMaterial = PbrMaterial.TIPPER_STEEL)))
        root.children.add(MeshNode("glass", glass.build(pbrMaterial = PbrMaterial.GLASS_CAB)))
        root.children.add(MeshNode("headlights", hl.build(emissive = 0.85f)))

        addFourWheels(root, 0.99f, 0.44f, 1.62f, -1.62f, outerR = 0.44f, rimR = 0.25f, width = 0.29f, rimHex = 0xB8C2CC)
        return root
    }

    private fun buildMiniPickup(variant: Int): MeshNode {
        val cabCols = intArrayOf(0xEAECEE, 0xD35400, 0x2E86C1)
        val col = cabCols[(variant / 4) % cabCols.size]
        val root = MeshNode("traffic_pickup_$variant")
        val body = MeshBuilder()
        val trim = MeshBuilder()
        val glass = MeshBuilder()
        val hl = MeshBuilder()

        val dark = 0x1B1F25
        val steelBed = 0x4E5D6C
        val yellow = 0xF1C40F

        // Chassis frame
        trim.addBox(0f, 0.56f, 0f, 1.38f, 0.24f, 4.45f, dark)
        // Cab front hood + passenger cab
        body.addBox(0f, 1.02f, 1.18f, 1.80f, 0.84f, 1.98f, col)
        body.addBox(0f, 1.68f, 0.72f, 1.72f, 0.78f, 1.32f, col)
        body.addBox(0f, 2.09f, 0.70f, 1.68f, 0.08f, 1.24f, col)

        // Rear steel cargo deck + side rails
        trim.addBox(0f, 0.84f, -1.16f, 1.86f, 0.16f, 2.38f, steelBed)
        trim.addBox(-0.88f, 1.18f, -1.16f, 0.12f, 0.62f, 2.38f, steelBed)
        trim.addBox(0.88f, 1.18f, -1.16f, 0.12f, 0.62f, 2.38f, steelBed)
        trim.addBox(0f, 1.18f, -2.30f, 1.86f, 0.62f, 0.12f, steelBed)
        // Protective headboard rack behind cab
        trim.addBeam(-0.82f, 1.48f, -0.02f, -0.82f, 2.16f, -0.02f, 0.06f, yellow)
        trim.addBeam(0.82f, 1.48f, -0.02f, 0.82f, 2.16f, -0.02f, 0.06f, yellow)
        trim.addBeam(-0.82f, 2.16f, -0.02f, 0.82f, 2.16f, -0.02f, 0.06f, yellow)
        trim.addBeam(-0.82f, 1.84f, -0.02f, 0.82f, 1.84f, -0.02f, 0.045f, yellow)

        // Cargo inside deck (wooden crates & cement sacks)
        trim.addBox(-0.34f, 1.24f, -0.78f, 0.82f, 0.66f, 0.90f, 0xA67C52)
        trim.addBox(0.40f, 1.18f, -1.38f, 0.72f, 0.54f, 0.98f, 0x8F8A80)
        trim.addBox(-0.30f, 1.16f, -1.68f, 0.76f, 0.50f, 0.66f, 0xB89B72)
        trim.addBox(0.32f, 1.46f, -0.72f, 0.58f, 0.28f, 0.74f, 0xD5CFC4)

        // Bumper, grille, arches, mudflaps, yellow commercial accents
        trim.addBox(0f, 0.66f, 2.20f, 1.86f, 0.30f, 0.26f, dark)
        trim.addBox(0f, 0.68f, 2.32f, 1.18f, 0.08f, 0.04f, yellow)
        trim.addBox(0f, 1.04f, 2.18f, 1.02f, 0.34f, 0.06f, 0x121518)
        for (side in floatArrayOf(-1f, 1f)) {
            trim.addRoundedArchX(side * 0.87f, 0.40f, 1.32f, 0.43f, 0.51f, 0.18f, -15f, 195f, 8, dark)
            trim.addBox(side * 0.76f, 0.44f, -1.96f, 0.36f, 0.42f, 0.05f, dark)
            trim.addBox(side * 0.78f, 0.92f, -2.38f, 0.24f, 0.18f, 0.05f, 0xC02020)
        }
        addSideMirrors(trim, 0.90f, 1.44f, 1.12f, dark)
        addNumberPlate(trim, 0.64f, 2.35f, isCommercial = true)
        addNumberPlate(trim, 0.66f, -2.39f, isCommercial = true)

        glass.addRotatedBox(0f, 1.66f, 1.38f, 1.54f, 0.56f, 0.05f, 0x162430, rxRad = -0.22f)
        for (side in floatArrayOf(-1f, 1f)) {
            glass.addBox(side * 0.86f, 1.68f, 0.80f, 0.04f, 0.48f, 0.92f, 0x162430)
        }

        hl.addBox(-0.68f, 1.04f, 2.20f, 0.32f, 0.20f, 0.06f, 0xFFF3BA)
        hl.addBox(0.68f, 1.04f, 2.20f, 0.32f, 0.20f, 0.06f, 0xFFF3BA)

        root.children.add(MeshNode("body", body.build(pbrMaterial = PbrMaterial.CAR_PAINT)))
        root.children.add(MeshNode("trim", trim.build(pbrMaterial = PbrMaterial.TIPPER_STEEL)))
        root.children.add(MeshNode("glass", glass.build(pbrMaterial = PbrMaterial.GLASS_CAB)))
        root.children.add(MeshNode("headlights", hl.build(emissive = 0.85f)))

        addFourWheels(root, 0.88f, 0.40f, 1.32f, -1.28f, outerR = 0.40f, rimR = 0.22f, width = 0.27f, rimHex = 0xAEB6BF)
        return root
    }
}
