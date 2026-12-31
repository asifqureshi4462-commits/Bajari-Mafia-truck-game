package com.example.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-detail procedural 3D builder for the authentic Tata Signa 4825.TK (10x4 16-Wheeler Tipper).
 * Exterior: Signature U-shield front face, recessed honeycomb grille, 3D chrome oval Tata emblem,
 * angled cowl louvers, modular steel bumper with multi-reflector headlamps, SIGNA 4825.TK plate,
 * curved twin-steer wheel arches, 9-rib slanted sky-blue rock-body trolley, red reflective tailgate
 * frame with TATA badge, and deep-dish 16-wheeler tires with 10 lug bolts each.
 * Interior: Authentic two-tone taupe/charcoal wrap-around Signa dashboard, 4 round AC vents,
 * rotary climate dials + rocker bank + red parking brake knob, woven crimson/taupe high-back seats,
 * rubber quilted engine tunnel, pleated gear lever boot, iconic 4-spoke/V-spoke Tata steering wheel,
 * rear sleeper bunk, quarter-glass doors, grab handles, sun visors, and passenger water bottle.
 */
object Signa4825Builder {

    const val CAB_Z = 4.55f
    const val BED_LEN = 8.15f
    const val BED_Z = -1.35f

    private const val D2R = (PI / 180.0).toFloat()

    fun build(): MeshNode {
        val root = MeshNode("tata_signa_4825tk")

        // 1. Heavy-Duty 10x4 Ladder Chassis, Axles, Leaf Springs, Tanks, Spare Tyre & Rear Bumper
        val chMb = MeshBuilder()
        // Twin main C-channel rails
        chMb.addBox(-0.46f, 1.06f, 0.05f, 0.18f, 0.34f, 11.7f, 0x1B1E22)
        chMb.addBox(0.46f, 1.06f, 0.05f, 0.18f, 0.34f, 11.7f, 0x1B1E22)
        // Crossmembers & axle tubes
        for (cz in floatArrayOf(4.65f, 2.85f, 1.25f, -0.95f, -2.45f, -3.95f, -5.45f)) {
            chMb.addBox(0f, 0.94f, cz, 1.88f, 0.16f, 0.22f, 0x22262C)
        }
        // Front twin-steer axle beams + leaf spring stacks + tie rods (visible under bumper!)
        for (az in floatArrayOf(4.65f, 2.85f)) {
            chMb.addBox(0f, 0.62f, az, 2.18f, 0.13f, 0.14f, 0x171A1E)
            chMb.addBox(0f, 0.56f, az - 0.14f, 2.02f, 0.05f, 0.05f, 0x262B32) // tie rod
            for (side in floatArrayOf(-1f, 1f)) {
                chMb.addBox(side * 0.58f, 0.78f, az, 0.10f, 0.14f, 1.15f, 0x20242A) // leaf spring pack
                chMb.addCylinder(side * 0.72f, 0.90f, az - 0.12f, 0.045f, 0.045f, 0.48f, 8, 0x3A414A) // damper
            }
        }
        // Rear tri-axle differential housings & axle tubes
        for (dz in floatArrayOf(-0.95f, -2.45f, -3.95f)) {
            chMb.addCylinder(0f, 0.64f, dz, 0.34f, 0.34f, 0.46f, 12, 0x171A1F, rotateZ90 = true)
            chMb.addBox(0f, 0.64f, dz, 2.16f, 0.16f, 0.18f, 0x23272D)
            for (side in floatArrayOf(-1f, 1f)) {
                chMb.addBox(side * 0.56f, 0.84f, dz, 0.12f, 0.16f, 1.24f, 0x1E2228)
            }
        }
        // Heavy Matte-Charcoal Modular Steel Signa Bumper (exact stepped shape!)
        chMb.addBox(0f, 1.26f, CAB_Z + 1.38f, 2.74f, 0.44f, 0.40f, 0x24282E)
        chMb.addRotatedBox(-1.26f, 1.26f, CAB_Z + 1.31f, 0.30f, 0.44f, 0.34f, 0x24282E, ryRad = -18f * D2R)
        chMb.addRotatedBox(1.26f, 1.26f, CAB_Z + 1.31f, 0.30f, 0.44f, 0.34f, 0x24282E, ryRad = 18f * D2R)
        // Lower recessed center bumper chin & skid guard
        chMb.addBox(0f, 0.96f, CAB_Z + 1.30f, 2.14f, 0.18f, 0.38f, 0x1D2025)
        chMb.addBox(0f, 0.82f, CAB_Z + 1.22f, 1.56f, 0.12f, 0.46f, 0x333840)
        // Twin front heavy tow shackles & bolts
        for (side in floatArrayOf(-1f, 1f)) {
            chMb.addBox(side * 0.58f, 1.04f, CAB_Z + 1.56f, 0.10f, 0.22f, 0.12f, 0x2E343D)
            chMb.addCylinder(side * 0.58f, 0.96f, CAB_Z + 1.58f, 0.04f, 0.04f, 0.14f, 8, 0x4E5662, rotateZ90 = true)
            // Recessed headlight bezel surround
            chMb.addBox(side * 0.98f, 1.26f, CAB_Z + 1.55f, 0.56f, 0.26f, 0.10f, 0x14171B)
            // Corner bumper footstep notch
            chMb.addBox(side * 1.28f, 1.08f, CAB_Z + 1.48f, 0.16f, 0.08f, 0.18f, 0x1A1D22)
        }
        // Smooth Curved Flared Matte-Charcoal Wheel Arches over BOTH front twin-steer axles!
        for (side in floatArrayOf(-1f, 1f)) {
            chMb.addRoundedArchX(side * 1.22f, 0.62f, 4.65f, 0.68f, 0.83f, 0.48f, 0f, 178f, 16, 0x1F2329)
            chMb.addRoundedArchX(side * 1.22f, 0.62f, 2.85f, 0.68f, 0.83f, 0.48f, 0f, 178f, 16, 0x1F2329)
            // Vertical arch skirt bridging between axles 1 & 2 (exact Signa side silhouette!)
            chMb.addBox(side * 1.24f, 1.24f, 3.75f, 0.34f, 0.34f, 0.48f, 0x1F2329)
            // Twin boarding stepwell ladder treads behind front wheel
            chMb.addBox(side * 1.32f, 1.02f, CAB_Z + 0.15f, 0.22f, 0.06f, 0.72f, 0x2A3038)
            chMb.addBox(side * 1.32f, 1.38f, CAB_Z + 0.15f, 0.22f, 0.06f, 0.72f, 0x2A3038)
            // Front mudflaps behind axles 1 & 2
            chMb.addBox(side * 1.20f, 0.60f, 3.88f, 0.46f, 0.62f, 0.05f, 0x111316)
            chMb.addBox(side * 1.20f, 0.60f, 2.08f, 0.46f, 0.62f, 0.05f, 0x111316)
            // Rear triple-axle mudguards & wide heavy rubber mudflaps
            chMb.addBox(side * 1.18f, 1.32f, -2.45f, 0.76f, 0.10f, 4.92f, 0x191C21)
            chMb.addBox(side * 1.18f, 0.76f, -4.92f, 0.72f, 0.86f, 0.06f, 0x101215)
        }
        // Hydraulic telescopic hoist base cylinder (visible behind cab)
        chMb.addCylinder(0f, 2.15f, CAB_Z - 1.36f, 0.20f, 0.16f, 2.05f, 12, 0x2B3038)
        // Side chassis equipment: Fuel tank, DEF/AdBlue tank, battery box, air brake cylinders, spare wheel!
        chMb.addBox(-1.02f, 0.96f, 0.85f, 0.66f, 0.56f, 1.56f, 0x22262C) // diesel tank
        chMb.addBox(1.02f, 0.94f, 1.18f, 0.58f, 0.54f, 0.88f, 0x23272D) // battery/air box
        chMb.addBox(1.02f, 0.90f, 0.35f, 0.44f, 0.44f, 0.48f, 0x2C5C96) // AdBlue tank
        chMb.addCylinder(0.84f, 0.82f, 1.85f, 0.17f, 0.17f, 0.86f, 10, 0x22262C, rotateZ90 = false)
        chMb.addCylinder(-0.84f, 0.82f, 1.85f, 0.17f, 0.17f, 0.86f, 10, 0x22262C, rotateZ90 = false)
        // Horizontal spare tire tucked neatly between axles 2 & 3 (just like photo!)
        chMb.addWheelTireX(1.02f, 1.00f, 0.85f, 0.52f, 0.28f, 0.32f, 16, 0x16181C, 0x202328)
        // Rear light mounting brackets & protective steel cages
        for (side in floatArrayOf(-1f, 1f)) {
            chMb.addBox(side * 0.96f, 1.02f, -5.12f, 0.62f, 0.28f, 0.16f, 0x1B1E23)
        }
        chMb.addBox(0f, 0.92f, -5.32f, 2.28f, 0.22f, 0.14f, 0x1B1E23) // rear crossbeam
        root.children.add(MeshNode("chassis", chMb.build(pbrMaterial = PbrMaterial.TIPPER_STEEL)))

        // 2. Sculpted Chrome Accents (Iconic 3D Oval Tata Emblem, Grille Accent Bar, Exhaust, Straps)
        val crMb = MeshBuilder()
        // Iconic 3D Chrome Oval Tata Ring right inside the upper honeycomb grille!
        crMb.addOvalRingXY(0f, 2.02f, CAB_Z + 1.32f, rx = 0.155f, ry = 0.112f, tubeR = 0.022f, majorSegs = 24, minorSegs = 8, hex = 0xEBF1F6)
        // Inner sculpted curved 'T' emblem bars inside oval
        crMb.addBox(0f, 1.98f, CAB_Z + 1.325f, 0.036f, 0.15f, 0.025f, 0xF2F6FA)
        crMb.addRotatedBox(-0.07f, 2.04f, CAB_Z + 1.325f, 0.14f, 0.032f, 0.024f, 0xF2F6FA, rzRad = -14f * D2R)
        crMb.addRotatedBox(0.07f, 2.04f, CAB_Z + 1.325f, 0.14f, 0.032f, 0.024f, 0xF2F6FA, rzRad = 14f * D2R)
        // Subtle horizontal chrome smile line immediately above honeycomb mesh
        crMb.addBox(0f, 2.18f, CAB_Z + 1.29f, 1.96f, 0.035f, 0.04f, 0xD2DAE2)
        // Fuel tank stainless steel straps
        crMb.addBox(-1.02f, 0.96f, 0.42f, 0.69f, 0.59f, 0.06f, 0xD4DCE4)
        crMb.addBox(-1.02f, 0.96f, 1.28f, 0.69f, 0.59f, 0.06f, 0xD4DCE4)
        // Telescopic hydraulic ram upper chrome stage
        crMb.addCylinder(0f, 2.95f, CAB_Z - 1.36f, 0.12f, 0.105f, 1.25f, 12, 0xEDF2F7)
        // Headlamp chrome reflector bezels
        for (side in floatArrayOf(-1f, 1f)) {
            crMb.addBox(side * 0.98f, 1.26f, CAB_Z + 1.56f, 0.50f, 0.21f, 0.03f, 0xC8D2DC)
        }
        // Bumper corner fog-light / reflector recess trims & dark oval medallion backing behind Tata emblem
        for (side in floatArrayOf(-1f, 1f)) {
            crMb.addBox(side * 1.18f, 1.00f, CAB_Z + 1.56f, 0.14f, 0.06f, 0.03f, 0xB8C2CC)
        }
        // Exhaust stack behind cab + perforated shield + hinged rain-cap flap
        crMb.addCylinder(-1.38f, 2.75f, CAB_Z - 1.06f, 0.10f, 0.10f, 2.85f, 10, 0x4A525C)
        crMb.addCylinder(-1.38f, 3.25f, CAB_Z - 1.06f, 0.125f, 0.125f, 1.30f, 10, 0x9BA6B2)
        crMb.addRotatedBox(-1.38f, 4.19f, CAB_Z - 1.05f, 0.22f, 0.025f, 0.22f, 0xB8C2CC, rxRad = -26f * D2R)
        root.children.add(MeshNode("chrome_trim", crMb.build(pbrMaterial = PbrMaterial.CHROME_METAL)))

        // 3. EXACT Sculpted Tata Signa 4825.TK Cab (`PaintRole.CAB`, Pearl White Clearcoat by default!)
        val cabMb = MeshBuilder()
        // Main lower cab body volume & sleeper cabin box
        cabMb.addBox(0f, 2.10f, CAB_Z + 0.02f, 2.66f, 1.18f, 2.38f, 0xFFFFFF)
        // Upper greenhouse slightly tapered & raked for authentic European/Signa cab stance
        cabMb.addBox(0f, 3.16f, CAB_Z - 0.14f, 2.58f, 1.08f, 2.12f, 0xFFFFFF)
        // Rounded/beveled front forehead roof header sloping back into roof
        cabMb.addRotatedBox(0f, 3.68f, CAB_Z + 0.84f, 2.50f, 0.24f, 0.38f, 0xFFFFFF, rxRad = -24f * D2R)
        cabMb.addBox(0f, 3.74f, CAB_Z - 0.12f, 2.48f, 0.22f, 1.98f, 0xFFFFFF)
        // ICONIC Signa Front U-Shield / Boomerang Face Mask!
        // Sculpted protruding upper grille brow bar framing the TATA wordmark
        cabMb.addRotatedBox(0f, 2.38f, CAB_Z + 1.24f, 2.32f, 0.34f, 0.16f, 0xFFFFFF, rxRad = -6f * D2R)
        cabMb.addBox(0f, 2.18f, CAB_Z + 1.21f, 2.38f, 0.32f, 0.14f, 0xFFFFFF)
        // Signature angled curved left & right U-shield cheek wings sloping inward around the honeycomb grille
        for (side in floatArrayOf(-1f, 1f)) {
            cabMb.addRotatedBox(side * 1.18f, 1.98f, CAB_Z + 1.25f, 0.34f, 0.94f, 0.18f, 0xFFFFFF, ryRad = -side * 12f * D2R)
            cabMb.addRotatedBox(side * 1.02f, 1.62f, CAB_Z + 1.23f, 0.44f, 0.34f, 0.18f, 0xFFFFFF, rzRad = side * 26f * D2R)
            // Lower cab cheek aero flare under doors
            cabMb.addBox(side * 1.33f, 1.64f, CAB_Z + 0.82f, 0.10f, 0.34f, 0.72f, 0xFFFFFF)
            // Subtle door horizontal character crease
            cabMb.addBox(side * 1.34f, 2.26f, CAB_Z + 0.10f, 0.04f, 0.06f, 2.02f, 0xFFFFFF)
            cabMb.addBox(side * 1.34f, 1.88f, CAB_Z + 0.10f, 0.04f, 0.05f, 1.96f, 0xFFFFFF)
            // Vertical A-pillar slightly raked back
            cabMb.addRotatedBox(side * 1.26f, 3.10f, CAB_Z + 1.01f, 0.16f, 1.02f, 0.18f, 0xFFFFFF, rxRad = -10f * D2R)
        }
        // Lower white chin skirt right under the honeycomb grille above the charcoal bumper
        cabMb.addBox(0f, 1.54f, CAB_Z + 1.22f, 2.28f, 0.18f, 0.18f, 0xFFFFFF)
        // Side aero deflector lips behind cab rear corners
        cabMb.addBox(-1.33f, 2.86f, CAB_Z - 1.12f, 0.10f, 1.82f, 0.30f, 0xFFFFFF)
        cabMb.addBox(1.33f, 2.86f, CAB_Z - 1.12f, 0.10f, 1.82f, 0.30f, 0xFFFFFF)
        root.children.add(MeshNode("cab", cabMb.build(pbrMaterial = PbrMaterial.CAR_PAINT), isBodyPaintable = true, paintRole = PaintRole.CAB))

        // Exterior Matte-Black Trim: Dual-arm mirrors, overhead kerb mirror, wipers, cowl vent, door handles, snorkel!
        val trimMb = MeshBuilder()
        // Recessed upper cowl air-intake louver slats right under windshield (exact Signa detail!)
        trimMb.addBox(-0.34f, 2.58f, CAB_Z + 1.21f, 0.42f, 0.14f, 0.04f, 0x1A1E24)
        for (i in 0..3) {
            trimMb.addBox(-0.34f, 2.53f + i * 0.032f, CAB_Z + 1.235f, 0.38f, 0.012f, 0.02f, 0x454D58)
        }
        // Black rubber windshield perimeter gasket
        trimMb.addRotatedBox(0f, 3.55f, CAB_Z + 1.00f, 2.48f, 0.08f, 0.08f, 0x15181C, rxRad = -10f * D2R)
        trimMb.addBox(0f, 2.66f, CAB_Z + 1.15f, 2.48f, 0.08f, 0.08f, 0x15181C)
        // Twin exterior windshield wipers resting on windshield base
        trimMb.addBeam(-0.56f, 2.66f, CAB_Z + 1.19f, -0.02f, 2.86f, CAB_Z + 1.17f, 0.032f, 0x101216)
        trimMb.addBeam(0.24f, 2.66f, CAB_Z + 1.19f, 0.78f, 2.88f, CAB_Z + 1.17f, 0.032f, 0x101216)
        // Signature Signa heavy dual-arm stacked side mirrors (tall main + lower wide-angle)
        for (side in floatArrayOf(-1f, 1f)) {
            trimMb.addBeam(side * 1.32f, 3.44f, CAB_Z + 0.76f, side * 1.66f, 3.44f, CAB_Z + 0.84f, 0.036f, 0x1A1D22)
            trimMb.addBeam(side * 1.32f, 2.62f, CAB_Z + 0.76f, side * 1.66f, 2.62f, CAB_Z + 0.84f, 0.036f, 0x1A1D22)
            trimMb.addBeam(side * 1.66f, 2.62f, CAB_Z + 0.84f, side * 1.66f, 3.44f, CAB_Z + 0.84f, 0.036f, 0x1A1D22)
            trimMb.addBox(side * 1.68f, 3.10f, CAB_Z + 0.80f, 0.14f, 0.56f, 0.22f, 0x181B20) // upper main mirror
            trimMb.addBox(side * 1.68f, 2.68f, CAB_Z + 0.80f, 0.13f, 0.24f, 0.18f, 0x181B20) // lower wide-angle
            // Side door handles & amber fender indicator
            trimMb.addBox(side * 1.35f, 2.18f, CAB_Z - 0.18f, 0.05f, 0.08f, 0.20f, 0x15181C)
            // Vertical quarter-window & sleeper-window black pillar dividers
            trimMb.addBox(side * 1.30f, 3.10f, CAB_Z + 0.72f, 0.07f, 0.84f, 0.06f, 0x181B20) // quarter glass bar
            trimMb.addBox(side * 1.30f, 3.10f, CAB_Z - 0.18f, 0.07f, 0.88f, 0.18f, 0x181B20) // B-pillar
            // Vertical side grab rail behind rear cab door
            trimMb.addBeam(side * 1.35f, 2.24f, CAB_Z - 0.96f, side * 1.35f, 3.18f, CAB_Z - 0.96f, 0.032f, 0x1A1D22)
        }
        // Overhead passenger-side front kerb blind-spot mirror boom (EXACT Signa photo detail!)
        trimMb.addBeam(0.76f, 3.68f, CAB_Z + 0.96f, 0.88f, 3.80f, CAB_Z + 1.36f, 0.04f, 0x1A1D22)
        trimMb.addRotatedBox(0.88f, 3.74f, CAB_Z + 1.40f, 0.36f, 0.14f, 0.16f, 0x16191E, rxRad = 22f * D2R)
        // Passenger-side vertical black snorkel air-intake stack behind cab
        trimMb.addBox(1.36f, 2.75f, CAB_Z - 1.16f, 0.22f, 1.56f, 0.26f, 0x1A1D22)
        trimMb.addBox(1.36f, 3.55f, CAB_Z - 1.16f, 0.28f, 0.14f, 0.32f, 0x14171B)
        // Dark sculpted oval medallion plate behind the 3D chrome Tata emblem so it pops off honeycomb grille
        trimMb.addRotatedBox(0f, 2.02f, CAB_Z + 1.305f, 0.29f, 0.20f, 0.028f, 0x12151A)
        // Smoked top windshield sun-tint visor band & twin washer nozzles
        trimMb.addRotatedBox(0f, 3.45f, CAB_Z + 1.035f, 2.34f, 0.14f, 0.025f, 0x101820, rxRad = -10f * D2R)
        trimMb.addBox(-0.42f, 2.63f, CAB_Z + 1.215f, 0.04f, 0.025f, 0.03f, 0x101216)
        trimMb.addBox(0.42f, 2.63f, CAB_Z + 1.215f, 0.04f, 0.025f, 0.03f, 0x101216)
        // Coiled red/yellow/black hydraulic & pneumatic brake hoses behind cab
        trimMb.addBeam(-0.34f, 1.35f, CAB_Z - 1.28f, -0.34f, 2.25f, CAB_Z - 1.28f, 0.032f, 0xC0392B)
        trimMb.addBeam(-0.22f, 1.35f, CAB_Z - 1.28f, -0.22f, 2.25f, CAB_Z - 1.28f, 0.032f, 0xD4AC0D)
        trimMb.addBeam(0.28f, 1.35f, CAB_Z - 1.32f, 0.28f, 2.35f, CAB_Z - 1.32f, 0.038f, 0x171A1F)
        root.children.add(MeshNode("cab_trim", trimMb.build(pbrMaterial = PbrMaterial.CABIN_DASH)))

        // 4. Exterior Textured Identity Quads (`SignaTextures` bound in GameRenderer!)
        // Recessed dark honeycomb smiley grille mesh
        val grMb = MeshBuilder()
        grMb.addTexturedQuad(
            -0.96f, 2.18f, CAB_Z + 1.295f, 0f, 0f,
            -0.84f, 1.66f, CAB_Z + 1.285f, 0.08f, 1f,
            0.96f, 2.18f, CAB_Z + 1.295f, 1f, 0f,
            0.84f, 1.66f, CAB_Z + 1.285f, 0.92f, 1f
        )
        root.children.add(MeshNode("signa_grille_mesh", grMb.build(doubleSided = true, emissive = 0.05f)))

        // Center TATA wordmark on upper front brow (looking from +Z toward -Z: +X is viewer's LEFT)
        val tbMb = MeshBuilder()
        tbMb.addTexturedQuad(
            0.22f, 2.46f, CAB_Z + 1.335f, 0f, 0f,
            0.22f, 2.34f, CAB_Z + 1.335f, 0f, 1f,
            -0.22f, 2.46f, CAB_Z + 1.335f, 1f, 0f,
            -0.22f, 2.34f, CAB_Z + 1.335f, 1f, 1f
        )
        root.children.add(MeshNode("signa_brow_tata", tbMb.build(doubleSided = true, emissive = 0.06f)))

        // SIGNA wordmark with red slash on driver-side cowl (viewer's RIGHT when looking at front)
        val swMb = MeshBuilder()
        swMb.addTexturedQuad(
            -0.52f, 2.60f, CAB_Z + 1.28f, 0f, 0f,
            -0.52f, 2.51f, CAB_Z + 1.28f, 0f, 1f,
            -0.92f, 2.60f, CAB_Z + 1.28f, 1f, 0f,
            -0.92f, 2.51f, CAB_Z + 1.28f, 1f, 1f
        )
        root.children.add(MeshNode("signa_front_word", swMb.build(doubleSided = true, emissive = 0.08f)))

        // Official White Front Bumper Plate: SIGNA 4825.TK
        val npMb = MeshBuilder()
        npMb.addTexturedQuad(
            0.30f, 1.38f, CAB_Z + 1.595f, 0f, 0f,
            0.30f, 1.13f, CAB_Z + 1.595f, 0f, 1f,
            -0.30f, 1.38f, CAB_Z + 1.595f, 1f, 0f,
            -0.30f, 1.13f, CAB_Z + 1.595f, 1f, 1f
        )
        root.children.add(MeshNode("signa_number_plate", npMb.build(doubleSided = true, emissive = 0.14f)))

        // Side door 4825.TK badges (both sides, left-to-right from exterior view)
        val dbMb = MeshBuilder()
        dbMb.addTexturedQuad(
            -1.35f, 2.12f, CAB_Z + 0.14f, 0f, 0f,
            -1.35f, 1.98f, CAB_Z + 0.14f, 0f, 1f,
            -1.35f, 2.12f, CAB_Z + 0.56f, 1f, 0f,
            -1.35f, 1.98f, CAB_Z + 0.56f, 1f, 1f
        )
        dbMb.addTexturedQuad(
            1.35f, 2.12f, CAB_Z + 0.56f, 0f, 0f,
            1.35f, 1.98f, CAB_Z + 0.56f, 0f, 1f,
            1.35f, 2.12f, CAB_Z + 0.14f, 1f, 0f,
            1.35f, 1.98f, CAB_Z + 0.14f, 1f, 1f
        )
        root.children.add(MeshNode("signa_door_badges", dbMb.build(doubleSided = true, emissive = 0.08f)))

        // 5. Reflective Laminated Windshield + Iconic 3-Pane Side Windows (`GLASS_CAB` PBR)
        val glMb = MeshBuilder()
        // Slightly raked panoramic windshield
        glMb.addRotatedBox(0f, 3.10f, CAB_Z + 1.07f, 2.38f, 0.90f, 0.06f, 0x182C3C, rxRad = -10f * D2R)
        // Side front door + vertical quarter pane + rear sleeper bunk side glass
        for (side in floatArrayOf(-1f, 1f)) {
            glMb.addBox(side * 1.295f, 3.10f, CAB_Z + 0.28f, 0.05f, 0.80f, 1.16f, 0x162938)
            glMb.addBox(side * 1.295f, 3.12f, CAB_Z - 0.62f, 0.05f, 0.72f, 0.62f, 0x142432)
        }
        // Rear sleeper cab window
        glMb.addBox(0f, 3.12f, CAB_Z - 1.21f, 1.56f, 0.56f, 0.05f, 0x152534)
        root.children.add(MeshNode("cab_glass", glMb.build(pbrMaterial = PbrMaterial.GLASS_CAB)))

        // 6. Multi-Reflector Rectangular Headlamps + Amber Turn Indicators + Roof Markers
        val hlMb = MeshBuilder()
        for (side in floatArrayOf(-1f, 1f)) {
            // Main warm-white halogen/projector headlamp
            hlMb.addBox(side * 0.90f, 1.26f, CAB_Z + 1.585f, 0.30f, 0.16f, 0.04f, 0xFFF5CC)
            // Outer amber indicator lens
            hlMb.addBox(side * 1.13f, 1.26f, CAB_Z + 1.585f, 0.13f, 0.16f, 0.04f, 0xFFA21A)
            // Fender amber side marker light
            hlMb.addBox(side * 1.44f, 1.38f, CAB_Z + 0.25f, 0.04f, 0.07f, 0.14f, 0xFFA21A)
            // Top cab forehead marker lights
            hlMb.addBox(side * 0.96f, 3.74f, CAB_Z + 0.86f, 0.14f, 0.06f, 0.08f, 0xFFF7D6)
        }
        root.children.add(MeshNode("headlights", hlMb.build(emissive = 1.0f)))

        // Rear multi-chamber tail lights inside bumper cages (red brake + amber turn + white reverse)
        val tlMb = MeshBuilder()
        for (side in floatArrayOf(-1f, 1f)) {
            tlMb.addBox(side * 1.08f, 1.02f, -5.21f, 0.18f, 0.16f, 0.04f, 0xFF2828)
            tlMb.addBox(side * 0.90f, 1.02f, -5.21f, 0.14f, 0.16f, 0.04f, 0xFF9F1C)
            tlMb.addBox(side * 0.75f, 1.02f, -5.21f, 0.11f, 0.16f, 0.04f, 0xF0F6FA)
        }
        root.children.add(MeshNode("brakelights", tlMb.build(emissive = 0.26f)))

        // Garage customizable roof light bars
        val amberMb = MeshBuilder()
        amberMb.addBox(0f, 3.92f, CAB_Z + 0.42f, 2.24f, 0.14f, 0.20f, 0x2B2F36)
        for (lx in floatArrayOf(-0.88f, -0.44f, 0f, 0.44f, 0.88f)) {
            amberMb.addBox(lx, 4.06f, CAB_Z + 0.44f, 0.24f, 0.18f, 0.18f, 0xFF9F1C)
        }
        root.children.add(MeshNode("roof_amber", amberMb.build(emissive = 1.0f)).apply { visible = false })

        val floodMb = MeshBuilder()
        floodMb.addBox(0f, 3.96f, CAB_Z + 0.46f, 2.38f, 0.12f, 0.14f, 0xD0DAE5)
        for (lx in floatArrayOf(-0.92f, -0.32f, 0.32f, 0.92f)) {
            floodMb.addCylinder(lx, 4.14f, CAB_Z + 0.56f, 0.17f, 0.17f, 0.24f, 10, 0xFFFBE6)
        }
        root.children.add(MeshNode("roof_floods", floodMb.build(emissive = 1.0f)).apply { visible = false })

        val festiveMb = MeshBuilder()
        festiveMb.addBox(0f, 3.92f, CAB_Z + 0.35f, 2.54f, 0.18f, 0.26f, 0x2A1A14)
        for ((idx, lx) in floatArrayOf(-1.05f, -0.63f, -0.21f, 0.21f, 0.63f, 1.05f).withIndex()) {
            festiveMb.addBox(lx, 4.10f, CAB_Z + 0.46f, 0.22f, 0.22f, 0.18f, if (idx % 2 == 0) 0xF1C40F else 0xE74C3C)
        }
        root.children.add(MeshNode("roof_festive", festiveMb.build(emissive = 1.0f)).apply { visible = false })

        // Exterior Cab Stripes for Rajouri Mafia Decals (hidden in CABIN view!)
        val cabMafiaMb = MeshBuilder()
        for (side in floatArrayOf(-1f, 1f)) {
            cabMafiaMb.addBox(side * 1.35f, 2.30f, CAB_Z + 0.02f, 0.04f, 0.14f, 2.15f, 0xF1C40F)
            cabMafiaMb.addBox(side * 1.35f, 2.14f, CAB_Z + 0.02f, 0.04f, 0.10f, 2.05f, 0xD63031)
        }
        cabMafiaMb.addBox(0f, 3.74f, CAB_Z + 0.96f, 1.15f, 0.10f, 0.04f, 0xF1C40F)
        cabMafiaMb.addBox(0f, 3.84f, CAB_Z + 0.96f, 0.20f, 0.16f, 0.04f, 0xD63031)
        root.children.add(MeshNode("cab_decal_rajouri_mafia", cabMafiaMb.build(emissive = 0.25f)).apply { visible = false })

        val cabViperMb = MeshBuilder()
        cabViperMb.addBox(-0.36f, 2.28f, CAB_Z + 1.33f, 0.14f, 0.44f, 0.04f, 0xFF9F1C)
        cabViperMb.addBox(0.36f, 2.28f, CAB_Z + 1.33f, 0.14f, 0.44f, 0.04f, 0xFF9F1C)
        for (side in floatArrayOf(-1f, 1f)) {
            cabViperMb.addBox(side * 1.35f, 1.94f, CAB_Z - 0.10f, 0.04f, 0.14f, 1.95f, 0xFF9F1C)
        }
        root.children.add(MeshNode("cab_decal_midnight_viper", cabViperMb.build(emissive = 0.35f)).apply { visible = false })

        val cabDonMb = MeshBuilder()
        for (side in floatArrayOf(-1f, 1f)) {
            cabDonMb.addBox(side * 1.35f, 2.30f, CAB_Z + 0.02f, 0.04f, 0.12f, 2.08f, 0xE67E22)
            cabDonMb.addBox(side * 1.35f, 2.14f, CAB_Z + 0.02f, 0.04f, 0.10f, 2.08f, 0x2ECC71)
        }
        cabDonMb.addBox(0f, 3.74f, CAB_Z + 0.96f, 1.45f, 0.09f, 0.04f, 0xE67E22)
        root.children.add(MeshNode("cab_decal_bajari_don", cabDonMb.build(emissive = 0.25f)).apply { visible = false })

        // 7. EXACT Sky-Blue Slanted-Rib Rock-Body Tipper Trolley (`dump_pivot`, `PaintRole.BED`)
        val hingeZ = BED_Z - BED_LEN * 0.44f
        val relZ = BED_Z - hingeZ
        val dumpPivot = MeshNode("dump_pivot", localOffset = floatArrayOf(0f, 1.46f, hingeZ))

        val bedMb = MeshBuilder()
        // Reinforced floor & thick angled rock-body sidewalls
        bedMb.addBox(0f, 0.16f, relZ, 2.74f, 0.32f, BED_LEN, 0x1693D4)
        bedMb.addBox(-1.28f, 1.24f, relZ, 0.18f, 2.12f, BED_LEN, 0x1693D4)
        bedMb.addBox(1.28f, 1.24f, relZ, 0.18f, 2.12f, BED_LEN, 0x1693D4)
        // Heavy front bulkhead & overhanging angled rock-guard canopy over cab
        bedMb.addBox(0f, 1.30f, relZ + BED_LEN * 0.5f - 0.12f, 2.74f, 2.24f, 0.24f, 0x1693D4)
        bedMb.addRotatedBox(0f, 2.48f, relZ + BED_LEN * 0.5f + 0.34f, 2.76f, 0.18f, 1.18f, 0x1693D4, rxRad = -8f * D2R)
        // Heavy top box-girder rails & flared lower rub rails
        for (side in floatArrayOf(-1f, 1f)) {
            bedMb.addBox(side * 1.39f, 2.28f, relZ, 0.18f, 0.18f, BED_LEN + 0.12f, 0x127BB3)
            bedMb.addBox(side * 1.41f, 0.28f, relZ, 0.22f, 0.24f, BED_LEN + 0.12f, 0x127BB3)
            // 9 BOLD SLANTED box-section rock-body vertical ribs matching photo exactly!
            for (ri in 0..8) {
                val rz = relZ - BED_LEN * 0.44f + ri * (BED_LEN * 0.88f / 8f)
                bedMb.addRotatedBox(side * 1.40f, 1.28f, rz, 0.15f, 1.98f, 0.26f, 0x168AC7, rxRad = 0.22f)
            }
            // Front cheek gusset wing triangle connecting canopy to side wall
            bedMb.addRotatedBox(side * 1.38f, 2.24f, relZ + BED_LEN * 0.5f + 0.08f, 0.14f, 0.46f, 0.62f, 0x168AC7, rxRad = 0.45f)
        }
        // Tall Rear Hinged Tailgate (recessed slightly inside heavy box frame!)
        bedMb.addBox(0f, 1.22f, relZ - BED_LEN * 0.5f + 0.14f, 2.66f, 2.08f, 0.18f, 0x1693D4)
        bedMb.addBox(-1.32f, 1.22f, relZ - BED_LEN * 0.5f + 0.04f, 0.16f, 2.22f, 0.22f, 0x127BB3)
        bedMb.addBox(1.32f, 1.22f, relZ - BED_LEN * 0.5f + 0.04f, 0.16f, 2.22f, 0.22f, 0x127BB3)
        bedMb.addBox(0f, 2.30f, relZ - BED_LEN * 0.5f + 0.04f, 2.82f, 0.16f, 0.24f, 0x127BB3)
        bedMb.addBox(0f, 0.18f, relZ - BED_LEN * 0.5f + 0.04f, 2.82f, 0.18f, 0.24f, 0x127BB3)
        // Top hinge knuckles + bottom pneumatic locking pins
        for (hx in floatArrayOf(-1.26f, 1.26f)) {
            bedMb.addCylinder(hx, 2.40f, relZ - BED_LEN * 0.5f + 0.02f, 0.11f, 0.11f, 0.22f, 10, 0x106D9E, rotateZ90 = true)
            bedMb.addBox(hx * 0.58f, 0.09f, relZ - BED_LEN * 0.5f - 0.05f, 0.18f, 0.14f, 0.14f, 0x106D9E)
        }
        dumpPivot.children.add(MeshNode("cargo_bed", bedMb.build(pbrMaterial = PbrMaterial.TIPPER_STEEL), isBodyPaintable = true, paintRole = PaintRole.BED))

        // Iconic Reflective Safety Trim: YELLOW side skirt tape + RED tailgate U-border + L-corner chevrons!
        val refMb = MeshBuilder()
        for (side in floatArrayOf(-1f, 1f)) {
            // Full-length amber-yellow lower reflective strip
            refMb.addBox(side * 1.525f, 0.30f, relZ, 0.03f, 0.09f, BED_LEN - 0.12f, 0xF5B700)
            // Red end markers along lower skirt
            refMb.addBox(side * 1.53f, 0.30f, relZ - BED_LEN * 0.42f, 0.03f, 0.09f, 0.26f, 0xE52B2B)
            // Upper rear yellow L-corner tape
            refMb.addBox(side * 1.52f, 2.16f, relZ - BED_LEN * 0.45f, 0.03f, 0.07f, 0.34f, 0xF5B700)
            refMb.addBox(side * 1.52f, 2.00f, relZ - BED_LEN * 0.47f, 0.03f, 0.32f, 0.07f, 0xF5B700)
        }
        // Bright RED reflective U-frame tape bordering the rear tailgate (EXACT photo detail!)
        val tgZ = relZ - BED_LEN * 0.5f - 0.08f
        refMb.addBox(-1.32f, 1.24f, tgZ, 0.08f, 2.16f, 0.03f, 0xE52B2B)
        refMb.addBox(1.32f, 1.24f, tgZ, 0.08f, 2.16f, 0.03f, 0xE52B2B)
        refMb.addBox(0f, 0.19f, tgZ, 2.66f, 0.08f, 0.03f, 0xE52B2B)
        refMb.addBox(0f, 2.30f, tgZ, 2.66f, 0.08f, 0.03f, 0xE52B2B)
        dumpPivot.children.add(MeshNode("bed_accents", refMb.build(emissive = 0.22f, pbrMaterial = PbrMaterial.CHROME_METAL)))

        // Crisp Textured white TATA Stencil Logo centered on Rear Tailgate & front side cheeks!
        val tgLogoMb = MeshBuilder()
        tgLogoMb.addTexturedQuad(
            0.48f, 1.48f, tgZ - 0.015f, 0f, 0f,
            0.48f, 1.12f, tgZ - 0.015f, 0f, 1f,
            -0.48f, 1.48f, tgZ - 0.015f, 1f, 0f,
            -0.48f, 1.12f, tgZ - 0.015f, 1f, 1f
        )
        // Small crisp TATA stencil on front upper cheek of rock-body trolley
        val chkZ = relZ + BED_LEN * 0.44f
        tgLogoMb.addTexturedQuad(
            -1.50f, 2.12f, chkZ - 0.18f, 0f, 0f,
            -1.50f, 1.96f, chkZ - 0.18f, 0f, 1f,
            -1.50f, 2.12f, chkZ + 0.28f, 1f, 0f,
            -1.50f, 1.96f, chkZ + 0.28f, 1f, 1f
        )
        tgLogoMb.addTexturedQuad(
            1.50f, 2.12f, chkZ + 0.28f, 0f, 0f,
            1.50f, 1.96f, chkZ + 0.28f, 0f, 1f,
            1.50f, 2.12f, chkZ - 0.18f, 1f, 0f,
            1.50f, 1.96f, chkZ - 0.18f, 1f, 1f
        )
        dumpPivot.children.add(MeshNode("signa_tailgate_tata", tgLogoMb.build(doubleSided = true, emissive = 0.08f)))

        // Customizable Garage Truck Art Decals matched to Signa 4825.TK trolley
        val goldMb = MeshBuilder()
        goldMb.addBox(-1.51f, 1.66f, relZ, 0.04f, 0.24f, BED_LEN - 0.2f, 0xF1C40F)
        goldMb.addBox(1.51f, 1.66f, relZ, 0.04f, 0.24f, BED_LEN - 0.2f, 0xF1C40F)
        goldMb.addBox(0f, 0.80f, tgZ - 0.02f, 2.40f, 0.22f, 0.04f, 0xF1C40F)
        dumpPivot.children.add(MeshNode("decal_gold", goldMb.build(emissive = 0.22f)).apply { visible = false })

        val chevMb = MeshBuilder()
        var cz = relZ - BED_LEN * 0.4f
        var toggle = false
        while (cz < relZ + BED_LEN * 0.42f) {
            val col = if (toggle) 0xE74C3C else 0xF8F9F9
            chevMb.addBox(-1.51f, 1.24f, cz, 0.04f, 0.92f, 0.56f, col)
            chevMb.addBox(1.51f, 1.24f, cz, 0.04f, 0.92f, 0.56f, col)
            toggle = !toggle
            cz += 0.74f
        }
        chevMb.addBox(0f, 0.78f, tgZ - 0.02f, 2.44f, 0.28f, 0.04f, 0xE74C3C)
        dumpPivot.children.add(MeshNode("decal_chevron", chevMb.build(emissive = 0.14f)).apply { visible = false })

        val mtnMb = MeshBuilder()
        for (side in floatArrayOf(-1f, 1f)) {
            mtnMb.addBox(side * 1.51f, 1.60f, relZ, 0.04f, 0.28f, BED_LEN - 0.2f, 0xE67E22)
            mtnMb.addBox(side * 1.51f, 1.22f, relZ, 0.04f, 0.30f, BED_LEN - 0.2f, 0xF1C40F)
            mtnMb.addBox(side * 1.51f, 0.84f, relZ, 0.04f, 0.28f, BED_LEN - 0.2f, 0x1E8449)
        }
        dumpPivot.children.add(MeshNode("decal_mountain", mtnMb.build(emissive = 0.22f)).apply { visible = false })

        val rmMb = MeshBuilder()
        for (side in floatArrayOf(-1f, 1f)) {
            rmMb.addBox(side * 1.51f, 1.72f, relZ, 0.045f, 0.26f, BED_LEN - 0.15f, 0xD63031)
            rmMb.addBox(side * 1.51f, 1.28f, relZ, 0.045f, 0.22f, BED_LEN - 0.15f, 0xF1C40F)
            rmMb.addBox(side * 1.51f, 0.84f, relZ, 0.045f, 0.18f, BED_LEN - 0.35f, 0x16191D)
            rmMb.addBox(side * 1.52f, 1.48f, relZ, 0.045f, 0.44f, 0.88f, 0xF1C40F)
            rmMb.addBox(side * 1.53f, 1.48f, relZ, 0.045f, 0.24f, 0.48f, 0xD63031)
        }
        rmMb.addBox(0f, 0.72f, tgZ - 0.02f, 2.40f, 0.36f, 0.04f, 0xD63031)
        rmMb.addBox(0f, 0.72f, tgZ - 0.035f, 1.60f, 0.22f, 0.03f, 0xF1C40F)
        dumpPivot.children.add(MeshNode("decal_rajouri_mafia", rmMb.build(emissive = 0.28f)).apply { visible = false })

        val bdMb = MeshBuilder()
        for (side in floatArrayOf(-1f, 1f)) {
            bdMb.addBox(side * 1.51f, 1.66f, relZ, 0.045f, 0.24f, BED_LEN - 0.15f, 0xE67E22)
            bdMb.addBox(side * 1.51f, 1.22f, relZ, 0.045f, 0.28f, BED_LEN - 0.15f, 0x27AE60)
            bdMb.addBox(side * 1.51f, 0.80f, relZ, 0.045f, 0.22f, BED_LEN - 0.15f, 0xF1C40F)
            for (dz in floatArrayOf(-2.4f, 0f, 2.4f)) {
                bdMb.addBox(side * 1.53f, 1.22f, relZ + dz, 0.04f, 0.34f, 0.48f, 0xF1C40F)
            }
        }
        dumpPivot.children.add(MeshNode("decal_bajari_don", bdMb.build(emissive = 0.25f)).apply { visible = false })

        val mvMb = MeshBuilder()
        for (side in floatArrayOf(-1f, 1f)) {
            mvMb.addBox(side * 1.51f, 1.78f, relZ, 0.045f, 0.14f, BED_LEN - 0.12f, 0xFF9F1C)
            mvMb.addBox(side * 1.51f, 0.70f, relZ, 0.045f, 0.14f, BED_LEN - 0.12f, 0xFF9F1C)
            for (sz in floatArrayOf(-2.6f, -1.7f, -0.8f, 0.1f)) {
                mvMb.addBox(side * 1.52f, 1.24f, relZ + sz, 0.045f, 0.84f, 0.26f, 0xFF9F1C)
            }
        }
        dumpPivot.children.add(MeshNode("decal_midnight_viper", mvMb.build(emissive = 0.36f)).apply { visible = false })

        // Realistic Mounded Bajri Gravel Load Heap
        val bajriMb = MeshBuilder()
        bajriMb.addBox(0f, 0.58f, 0f, 2.38f, 1.16f, BED_LEN - 0.55f, 0x8F8A80)
        bajriMb.addBox(0f, 1.32f, 0.15f, 1.92f, 0.42f, BED_LEN - 1.35f, 0x999287)
        bajriMb.addBox(0f, 1.62f, 0.05f, 1.24f, 0.32f, BED_LEN - 2.65f, 0xA0988C)
        dumpPivot.children.add(
            MeshNode(
                "bajri_load",
                bajriMb.build(pbrMaterial = PbrMaterial.BAJRI_GRAVEL),
                localOffset = floatArrayOf(0f, 0.28f, relZ)
            )
        )
        root.children.add(dumpPivot)

        // 8. High-Segment Sculpted 16-Wheeler Torus Tires & Deep-Dish 10-Lug Rims!
        val singleTyreMb = MeshBuilder()
        singleTyreMb.addWheelTireX(0f, 0f, 0f, outerR = 0.62f, rimR = 0.34f, width = 0.42f, majorSegs = 28)
        val singleTyreMesh = singleTyreMb.build(pbrMaterial = PbrMaterial.RUBBER_TYRE)

        val singleRimL = MeshBuilder().apply {
            addDeepDishRimX(0f, 0f, 0f, rimR = 0.35f, hubR = 0.145f, width = 0.38f, segs = 20, hex = 0xFFFFFF, outwardSign = -1f, includeLugs = false)
        }.build(pbrMaterial = PbrMaterial.CHROME_METAL)
        val singleRimR = MeshBuilder().apply {
            addDeepDishRimX(0f, 0f, 0f, rimR = 0.35f, hubR = 0.145f, width = 0.38f, segs = 20, hex = 0xFFFFFF, outwardSign = 1f, includeLugs = false)
        }.build(pbrMaterial = PbrMaterial.CHROME_METAL)

        // Separate non-paintable dark gunmetal lug bolts + center hub cap (stays crisp on gold/chrome/titanium rims!)
        val singleBoltsL = MeshBuilder().apply {
            addRimHubAndBoltsX(0f, 0f, 0f, rimR = 0.35f, hubR = 0.145f, width = 0.38f, outwardSign = -1f)
        }.build(pbrMaterial = PbrMaterial.TIPPER_STEEL)
        val singleBoltsR = MeshBuilder().apply {
            addRimHubAndBoltsX(0f, 0f, 0f, rimR = 0.35f, hubR = 0.145f, width = 0.38f, outwardSign = 1f)
        }.build(pbrMaterial = PbrMaterial.TIPPER_STEEL)

        // True hollow outer beadlock ring + 8 raised beadlock studs (no longer hides deep-dish concave rim!)
        val singleAccentL = MeshBuilder().apply {
            addBeadlockRingX(-0.18f, 0f, 0f, majorR = 0.335f, minorR = 0.020f, majorSegs = 24, minorSegs = 8, hex = 0xFFFFFF, boltCount = 8)
        }.build(pbrMaterial = PbrMaterial.CHROME_METAL)
        val singleAccentR = MeshBuilder().apply {
            addBeadlockRingX(0.18f, 0f, 0f, majorR = 0.335f, minorR = 0.020f, majorSegs = 24, minorSegs = 8, hex = 0xFFFFFF, boltCount = 8)
        }.build(pbrMaterial = PbrMaterial.CHROME_METAL)

        val dualTyreMb = MeshBuilder()
        dualTyreMb.addWheelTireX(-0.22f, 0f, 0f, outerR = 0.62f, rimR = 0.34f, width = 0.32f, majorSegs = 24)
        dualTyreMb.addWheelTireX(0.22f, 0f, 0f, outerR = 0.62f, rimR = 0.34f, width = 0.32f, majorSegs = 24)
        val dualTyreMesh = dualTyreMb.build(pbrMaterial = PbrMaterial.RUBBER_TYRE)

        val dualRimL = MeshBuilder().apply {
            addDeepDishRimX(-0.22f, 0f, 0f, rimR = 0.345f, hubR = 0.16f, width = 0.32f, segs = 18, hex = 0xFFFFFF, outwardSign = -1f, includeLugs = false)
            addCylinder(0.18f, 0f, 0f, 0.34f, 0.34f, 0.30f, 16, 0xFFFFFF, rotateZ90 = true)
        }.build(pbrMaterial = PbrMaterial.CHROME_METAL)
        val dualRimR = MeshBuilder().apply {
            addDeepDishRimX(0.22f, 0f, 0f, rimR = 0.345f, hubR = 0.16f, width = 0.32f, segs = 18, hex = 0xFFFFFF, outwardSign = 1f, includeLugs = false)
            addCylinder(-0.18f, 0f, 0f, 0.34f, 0.34f, 0.30f, 16, 0xFFFFFF, rotateZ90 = true)
        }.build(pbrMaterial = PbrMaterial.CHROME_METAL)

        val dualBoltsL = MeshBuilder().apply {
            addRimHubAndBoltsX(-0.22f, 0f, 0f, rimR = 0.345f, hubR = 0.16f, width = 0.32f, outwardSign = -1f)
        }.build(pbrMaterial = PbrMaterial.TIPPER_STEEL)
        val dualBoltsR = MeshBuilder().apply {
            addRimHubAndBoltsX(0.22f, 0f, 0f, rimR = 0.345f, hubR = 0.16f, width = 0.32f, outwardSign = 1f)
        }.build(pbrMaterial = PbrMaterial.TIPPER_STEEL)

        val dualAccentL = MeshBuilder().apply {
            addBeadlockRingX(-0.37f, 0f, 0f, majorR = 0.330f, minorR = 0.018f, majorSegs = 22, minorSegs = 8, hex = 0xFFFFFF, boltCount = 8)
        }.build(pbrMaterial = PbrMaterial.CHROME_METAL)
        val dualAccentR = MeshBuilder().apply {
            addBeadlockRingX(0.37f, 0f, 0f, majorR = 0.330f, minorR = 0.018f, majorSegs = 22, minorSegs = 8, hex = 0xFFFFFF, boltCount = 8)
        }.build(pbrMaterial = PbrMaterial.CHROME_METAL)

        fun makeWheelNode(name: String, offset: FloatArray, dual: Boolean, isLeftSide: Boolean): MeshNode {
            val wn = MeshNode(name, localOffset = offset)
            wn.children.add(MeshNode("${name}_tyre", if (dual) dualTyreMesh else singleTyreMesh))
            val rim = when {
                dual && isLeftSide -> dualRimL
                dual -> dualRimR
                isLeftSide -> singleRimL
                else -> singleRimR
            }
            val bolts = when {
                dual && isLeftSide -> dualBoltsL
                dual -> dualBoltsR
                isLeftSide -> singleBoltsL
                else -> singleBoltsR
            }
            val acc = when {
                dual && isLeftSide -> dualAccentL
                dual -> dualAccentR
                isLeftSide -> singleAccentL
                else -> singleAccentR
            }
            wn.children.add(MeshNode("${name}_rim", rim, paintRole = PaintRole.RIM))
            wn.children.add(MeshNode("${name}_hub_bolts", bolts))
            wn.children.add(MeshNode("${name}_beadlock", acc, paintRole = PaintRole.RIM_ACCENT))
            return wn
        }

        val wheelConfigs = listOf(
            Triple("wheel_FL", floatArrayOf(-1.20f, 0.62f, 4.65f), false to true),
            Triple("wheel_FR", floatArrayOf(1.20f, 0.62f, 4.65f), false to false),
            Triple("wheel_FL2", floatArrayOf(-1.20f, 0.62f, 2.85f), false to true),
            Triple("wheel_FR2", floatArrayOf(1.20f, 0.62f, 2.85f), false to false),
            Triple("wheel_R1L", floatArrayOf(-1.14f, 0.62f, -0.95f), true to true),
            Triple("wheel_R1R", floatArrayOf(1.14f, 0.62f, -0.95f), true to false),
            Triple("wheel_R2L", floatArrayOf(-1.14f, 0.62f, -2.45f), true to true),
            Triple("wheel_R2R", floatArrayOf(1.14f, 0.62f, -2.45f), true to false),
            Triple("wheel_R3L", floatArrayOf(-1.14f, 0.62f, -3.95f), true to true),
            Triple("wheel_R3R", floatArrayOf(1.14f, 0.62f, -3.95f), true to false)
        )
        for ((wName, off, flags) in wheelConfigs) {
            root.children.add(makeWheelNode(wName, off, dual = flags.first, isLeftSide = flags.second))
        }

        // 9. Authentic RHD Tata Signa 4825.TK Interior Cabin
        root.children.add(buildSignaInterior())
        return root
    }

    private fun buildSignaInterior(): MeshNode {
        val cabinRoot = MeshNode("cabin_dash").apply { visible = false }

        // A. Warm Two-Tone Taupe/Beige Lower Curved Wrap-Around Signa Dashboard (matches photos EXACTLY!)
        val taupeMb = MeshBuilder()
        // Sweeping curved lower dashboard belly (passenger side +X to driver side -X)
        taupeMb.addBox(0.92f, 2.34f, CAB_Z + 0.86f, 0.90f, 0.44f, 0.46f, 0x9C8978) // far-left passenger shelf
        taupeMb.addRotatedBox(0.32f, 2.36f, CAB_Z + 0.72f, 0.64f, 0.50f, 0.52f, 0xA89582, ryRad = -14f * D2R) // curved center pod
        taupeMb.addBox(-0.24f, 2.40f, CAB_Z + 0.76f, 0.56f, 0.52f, 0.46f, 0xA89582) // switch console surround
        taupeMb.addBox(-0.78f, 2.42f, CAB_Z + 0.84f, 0.76f, 0.52f, 0.46f, 0xA89582) // driver binnacle lower wrap
        // Rounded lower passenger dashboard chin curve
        taupeMb.addRotatedBox(0.55f, 2.12f, CAB_Z + 0.76f, 1.10f, 0.14f, 0.34f, 0x8C7968, rxRad = 18f * D2R)
        // Curved beige overhead sun visors (left + right!)
        taupeMb.addRotatedBox(0.68f, 3.56f, CAB_Z + 0.92f, 0.82f, 0.04f, 0.24f, 0xB8ACA0, rxRad = 18f * D2R)
        taupeMb.addRotatedBox(-0.68f, 3.56f, CAB_Z + 0.92f, 0.82f, 0.04f, 0.24f, 0xB8ACA0, rxRad = 18f * D2R)
        // Warm beige A-pillar lower trim & roof headliner shell
        taupeMb.addBox(0f, 3.68f, CAB_Z + 0.20f, 2.66f, 0.12f, 2.20f, 0xC4BCB2)
        // Interior rear cab wall around sleeper bunk window
        taupeMb.addBox(0f, 2.52f, CAB_Z - 1.14f, 2.62f, 0.72f, 0.10f, 0x9C8D7E)
        taupeMb.addBox(-1.02f, 3.16f, CAB_Z - 1.14f, 0.60f, 0.74f, 0.10f, 0x9C8D7E)
        taupeMb.addBox(1.02f, 3.16f, CAB_Z - 1.14f, 0.60f, 0.74f, 0.10f, 0x9C8D7E)
        // Side sculpted taupe door trim panels
        taupeMb.addBox(-1.32f, 2.34f, CAB_Z + 0.20f, 0.10f, 0.56f, 1.56f, 0x8F7E6E)
        taupeMb.addBox(1.26f, 2.34f, CAB_Z + 0.20f, 0.10f, 0.56f, 1.56f, 0x8F7E6E)
        // Sculpted High-Back Signa Seat Bolsters (passenger full seat + driver lower/side visible edge)
        for (sx in floatArrayOf(0.76f, -0.44f)) {
            val isPass = sx > 0f
            val sz = if (isPass) CAB_Z - 0.05f else CAB_Z - 0.18f
            // Seat base cushions & curved thigh bolsters
            taupeMb.addBox(sx, 2.12f, sz + 0.04f, 0.52f, 0.14f, 0.50f, 0x9A8B7E)
            taupeMb.addBox(sx - 0.22f, 2.18f, sz + 0.04f, 0.12f, 0.14f, 0.48f, 0x8E7F72)
            taupeMb.addBox(sx + 0.22f, 2.18f, sz + 0.04f, 0.12f, 0.14f, 0.48f, 0x8E7F72)
            // High-back sweeping Signa seat shell & curved integrated headrest arch!
            if (isPass) {
                taupeMb.addRotatedBox(sx - 0.20f, 2.66f, sz - 0.20f, 0.14f, 0.92f, 0.14f, 0x96877A, rxRad = -8f * D2R)
                taupeMb.addRotatedBox(sx + 0.20f, 2.66f, sz - 0.20f, 0.14f, 0.92f, 0.14f, 0x96877A, rxRad = -8f * D2R)
                taupeMb.addBox(sx, 3.12f, sz - 0.26f, 0.36f, 0.18f, 0.12f, 0x8F8074)
                taupeMb.addBox(sx, 2.52f, sz - 0.21f, 0.38f, 0.62f, 0.11f, 0x8E7F72)
            }
        }
        cabinRoot.children.add(MeshNode("cabin_taupe_trim", taupeMb.build(emissive = 0.24f, pbrMaterial = PbrMaterial.CABIN_DASH)))

        // B. Dark Charcoal Upper Dashboard Pad, Center AC Pod, Grab Handles, Console Bezel, Sleeper Bunk & Floor
        val dashMb = MeshBuilder()
        // Sweeping dark-charcoal padded upper dashboard brow
        dashMb.addBox(0f, 2.62f, CAB_Z + 0.90f, 2.68f, 0.11f, 0.56f, 0x1D2025)
        dashMb.addRotatedBox(0.32f, 2.64f, CAB_Z + 0.72f, 0.68f, 0.09f, 0.42f, 0x1A1D22, ryRad = -14f * D2R)
        // Left-center recessed dark charcoal rounded AC vent pod (holds 2 round rotary vents!)
        dashMb.addRotatedBox(0.32f, 2.48f, CAB_Z + 0.56f, 0.58f, 0.22f, 0.14f, 0x16191E, ryRad = -14f * D2R)
        // 4 Sculpted Round Louver AC Vents across exact Signa positions!
        for ((vx, vz) in arrayOf(0.96f to 0.64f, 0.46f to 0.51f, 0.18f to 0.48f, -0.02f to 0.54f, -0.92f to 0.64f)) {
            dashMb.addCylinder(vx, 2.49f, CAB_Z + vz, 0.068f, 0.062f, 0.05f, 14, 0x0E1014)
            dashMb.addBox(vx, 2.49f, CAB_Z + vz - 0.026f, 0.10f, 0.012f, 0.01f, 0x48505C)
            dashMb.addBox(vx, 2.49f, CAB_Z + vz - 0.026f, 0.012f, 0.10f, 0.01f, 0x48505C)
        }
        // Passenger recessed dark storage cubby + tiny green water bottle! (exact photo charm!)
        dashMb.addBox(0.76f, 2.44f, CAB_Z + 0.63f, 0.34f, 0.16f, 0.10f, 0x14171C)
        // Driver Instrument Binnacle Hood
        dashMb.addBox(-0.44f, 2.86f, CAB_Z + 0.86f, 0.62f, 0.06f, 0.28f, 0x171A1F)
        dashMb.addBox(-0.15f, 2.74f, CAB_Z + 0.86f, 0.05f, 0.26f, 0.24f, 0x1B1E24)
        dashMb.addBox(-0.73f, 2.74f, CAB_Z + 0.86f, 0.05f, 0.26f, 0.24f, 0x1B1E24)
        dashMb.addBox(-0.44f, 2.61f, CAB_Z + 0.86f, 0.62f, 0.04f, 0.24f, 0x1B1E24)
        // Iconic Bright RED Octagonal Trailer / Parking Brake Knob positioned next to steering wheel (exact photo layout!)
        dashMb.addCylinder(-0.31f, 2.38f, CAB_Z + 0.495f, 0.032f, 0.038f, 0.05f, 8, 0xD62828, rotateZ90 = false)
        // 3D Floor Pedals under steering column: ribbed aluminum Accelerator, rubber Brake & Clutch (exact Signa photo!)
        dashMb.addRotatedBox(-0.62f, 2.08f, CAB_Z + 0.78f, 0.068f, 0.19f, 0.025f, 0x9AA4B0, rxRad = 24f * D2R) // accelerator
        for (ri in -2..2) {
            dashMb.addRotatedBox(-0.62f, 2.08f + ri * 0.028f, CAB_Z + 0.768f, 0.058f, 0.010f, 0.012f, 0x3A414A, rxRad = 24f * D2R)
        }
        dashMb.addRotatedBox(-0.46f, 2.12f, CAB_Z + 0.74f, 0.088f, 0.088f, 0.028f, 0x16191D, rxRad = 20f * D2R) // brake
        dashMb.addRotatedBox(-0.31f, 2.12f, CAB_Z + 0.74f, 0.078f, 0.082f, 0.028f, 0x16191D, rxRad = 20f * D2R) // clutch
        dashMb.addBeam(-0.46f, 2.15f, CAB_Z + 0.75f, -0.46f, 2.38f, CAB_Z + 0.80f, 0.018f, 0x262B32)
        dashMb.addBeam(-0.31f, 2.15f, CAB_Z + 0.75f, -0.31f, 2.38f, CAB_Z + 0.80f, 0.018f, 0x262B32)
        // Steering column shroud + twin black stalks (indicator + wiper/retarder)
        dashMb.addRotatedBox(-0.44f, 2.54f, CAB_Z + 0.72f, 0.13f, 0.12f, 0.28f, 0x181B20, rxRad = -24f * D2R)
        dashMb.addBeam(-0.50f, 2.56f, CAB_Z + 0.68f, -0.68f, 2.59f, CAB_Z + 0.66f, 0.022f, 0x111317)
        dashMb.addBeam(-0.38f, 2.56f, CAB_Z + 0.68f, -0.20f, 2.59f, CAB_Z + 0.66f, 0.022f, 0x111317)
        // Heavy curved black steel A-pillar grab handles (left & right!)
        dashMb.addBeam(-1.20f, 2.62f, CAB_Z + 0.96f, -1.16f, 3.24f, CAB_Z + 0.94f, 0.034f, 0x14171B)
        dashMb.addBeam(1.16f, 2.62f, CAB_Z + 0.96f, 1.12f, 3.24f, CAB_Z + 0.94f, 0.034f, 0x14171B)
        // Window frames, A-pillars, quarter-glass dividers & manual window crank handles
        dashMb.addBox(-1.30f, 3.04f, CAB_Z + 1.00f, 0.13f, 1.44f, 0.16f, 0x1B1F25)
        dashMb.addBox(1.24f, 3.04f, CAB_Z + 1.00f, 0.13f, 1.44f, 0.16f, 0x1B1F25)
        dashMb.addBox(-1.30f, 3.04f, CAB_Z + 0.72f, 0.06f, 0.86f, 0.05f, 0x14171B)
        dashMb.addBox(1.24f, 3.04f, CAB_Z + 0.72f, 0.06f, 0.86f, 0.05f, 0x14171B)
        // Door armrest handles + window crank levers
        for (side in floatArrayOf(-1f, 1f)) {
            dashMb.addBox(side * 1.24f, 2.40f, CAB_Z + 0.28f, 0.10f, 0.08f, 0.42f, 0x191C21)
            dashMb.addBeam(side * 1.25f, 2.30f, CAB_Z + 0.48f, side * 1.25f, 2.22f, CAB_Z + 0.56f, 0.025f, 0x14171B)
        }
        // Overhead windshield header, sunvisor hinge clips, dome reading lamp & rear sleeper bunk dark charcoal mattress
        dashMb.addBox(0f, 3.60f, CAB_Z + 0.98f, 2.66f, 0.12f, 0.20f, 0x20242B)
        dashMb.addBox(-0.36f, 3.59f, CAB_Z + 0.94f, 0.06f, 0.045f, 0.05f, 0x16191D)
        dashMb.addBox(0.36f, 3.59f, CAB_Z + 0.94f, 0.06f, 0.045f, 0.05f, 0x16191D)
        dashMb.addBox(0f, 3.62f, CAB_Z + 0.52f, 0.22f, 0.035f, 0.11f, 0xEAE4D6) // dome lamp lens
        dashMb.addBox(0f, 2.18f, CAB_Z - 0.78f, 2.44f, 0.18f, 0.68f, 0x1C1F24)
        // Rear sleeper cabin window rubber gasket + twin round wall speaker grilles (exact photo!)
        dashMb.addBox(0f, 3.42f, CAB_Z - 1.13f, 1.56f, 0.055f, 0.05f, 0x15181C)
        dashMb.addBox(0f, 2.86f, CAB_Z - 1.13f, 1.56f, 0.055f, 0.05f, 0x15181C)
        dashMb.addCylinder(-0.92f, 3.16f, CAB_Z - 1.09f, 0.115f, 0.115f, 0.04f, 14, 0x181B20)
        dashMb.addCylinder(0.92f, 3.16f, CAB_Z - 1.09f, 0.115f, 0.115f, 0.04f, 14, 0x181B20)
        // Visible sloped white cab hood edge peeking just under windshield glass
        dashMb.addBox(0f, 2.36f, CAB_Z + 1.54f, 2.52f, 0.12f, 0.88f, 0xDCE3E9)
        // Side & center live-mirror FBO housings
        dashMb.addBox(-1.12f, 3.02f, CAB_Z + 0.98f, 0.29f, 0.40f, 0.05f, 0x16191D)
        dashMb.addBeam(-1.26f, 3.16f, CAB_Z + 1.00f, -1.12f, 3.16f, CAB_Z + 0.98f, 0.026f, 0x22262C)
        dashMb.addBeam(-1.26f, 2.86f, CAB_Z + 1.00f, -1.12f, 2.86f, CAB_Z + 0.98f, 0.026f, 0x22262C)
        dashMb.addBox(0.96f, 3.02f, CAB_Z + 0.98f, 0.29f, 0.40f, 0.05f, 0x16191D)
        dashMb.addBeam(1.22f, 3.16f, CAB_Z + 1.00f, 0.96f, 3.16f, CAB_Z + 0.98f, 0.026f, 0x22262C)
        dashMb.addBeam(1.22f, 2.86f, CAB_Z + 1.00f, 0.96f, 2.86f, CAB_Z + 0.98f, 0.026f, 0x22262C)
        dashMb.addBeam(-0.08f, 3.55f, CAB_Z + 0.94f, -0.08f, 3.40f, CAB_Z + 0.90f, 0.026f, 0x1A1E24)
        dashMb.addBox(-0.08f, 3.36f, CAB_Z + 0.89f, 0.44f, 0.16f, 0.045f, 0x16191D)
        cabinRoot.children.add(MeshNode("cabin_shell", dashMb.build(emissive = 0.20f, pbrMaterial = PbrMaterial.CABIN_DASH)))

        // Cute tiny mineral water bottle tucked in passenger cubby (EXACT interior reference detail!)
        val btMb = MeshBuilder()
        btMb.addCylinder(0.76f, 2.43f, CAB_Z + 0.60f, 0.042f, 0.042f, 0.16f, 10, 0x9BD4D6)
        btMb.addCylinder(0.76f, 2.52f, CAB_Z + 0.60f, 0.018f, 0.018f, 0.03f, 8, 0x27AE60)
        cabinRoot.children.add(MeshNode("cabin_bottle", btMb.build(emissive = 0.18f, pbrMaterial = PbrMaterial.GLASS_CAB)))

        // C. Textured Center Console Switch Panel (3 Rotary AC Dials + 2x5 Rocker Bank + Radio Deck!)
        val swMb = MeshBuilder()
        swMb.addTexturedQuad(
            -0.02f, 2.60f, CAB_Z + 0.515f, 0f, 0f,
            -0.02f, 2.24f, CAB_Z + 0.515f, 0f, 1f,
            -0.36f, 2.60f, CAB_Z + 0.515f, 1f, 0f,
            -0.36f, 2.24f, CAB_Z + 0.515f, 1f, 1f
        )
        cabinRoot.children.add(MeshNode("cabin_switch_panel", swMb.build(doubleSided = true, emissive = 0.45f)))

        // D. Woven Terracotta-Crimson Geometric Seat Fabric Inserts (`seatFabricTex`!)
        val sfMb = MeshBuilder()
        // Passenger seat cushion & backrest insert
        sfMb.addTexturedQuad(
            0.94f, 2.205f, CAB_Z + 0.20f, 0f, 0f,
            0.94f, 2.205f, CAB_Z - 0.18f, 0f, 1f,
            0.58f, 2.205f, CAB_Z + 0.20f, 1f, 0f,
            0.58f, 2.205f, CAB_Z - 0.18f, 1f, 1f
        )
        sfMb.addTexturedQuad(
            0.92f, 2.92f, CAB_Z - 0.19f, 0f, 0f,
            0.92f, 2.24f, CAB_Z - 0.14f, 0f, 1f,
            0.60f, 2.92f, CAB_Z - 0.19f, 1f, 0f,
            0.60f, 2.24f, CAB_Z - 0.14f, 1f, 1f
        )
        // Driver seat front cushion insert edge
        sfMb.addTexturedQuad(
            -0.26f, 2.205f, CAB_Z + 0.08f, 0f, 0f,
            -0.26f, 2.205f, CAB_Z - 0.28f, 0f, 1f,
            -0.62f, 2.205f, CAB_Z + 0.08f, 1f, 0f,
            -0.62f, 2.205f, CAB_Z - 0.28f, 1f, 1f
        )
        cabinRoot.children.add(MeshNode("cabin_seat_fabric", sfMb.build(doubleSided = true, emissive = 0.28f)))

        // E. Diamond-Pattern Rubber Quilted Center Engine-Tunnel Doghouse (`tunnelMatTex`)
        val tnMb = MeshBuilder()
        tnMb.addTexturedQuad(
            0.46f, 2.18f, CAB_Z + 0.72f, 0f, 0f,
            0.46f, 2.18f, CAB_Z - 0.42f, 0f, 2f,
            -0.16f, 2.18f, CAB_Z + 0.72f, 1f, 0f,
            -0.16f, 2.18f, CAB_Z - 0.42f, 1f, 2f
        )
        cabinRoot.children.add(MeshNode("cabin_tunnel_mat", tnMb.build(doubleSided = true, emissive = 0.16f)))

        // F. Live Dynamic 512x256 Digital Dashboard Gauge Cluster (`cabin_gauges`)
        val gMb = MeshBuilder()
        val gx = -0.44f; val gy = 2.74f; val gz = CAB_Z + 0.815f
        val ghw = 0.25f; val ghh = 0.12f
        gMb.addTexturedQuad(
            gx + ghw, gy + ghh, gz, 0f, 0f,
            gx + ghw, gy - ghh, gz, 0f, 1f,
            gx - ghw, gy + ghh, gz, 1f, 0f,
            gx - ghw, gy - ghh, gz, 1f, 1f
        )
        cabinRoot.children.add(MeshNode("cabin_gauges", gMb.build(doubleSided = true, emissive = 1.0f)))

        // G. Live FBO Rearview Mirror Glass Quads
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
        cabinRoot.children.add(mirrorGlassNode("mirror_right_glass", -1.12f, 3.02f, CAB_Z + 0.95f, 0.25f, 0.36f))
        cabinRoot.children.add(mirrorGlassNode("mirror_left_glass", 0.96f, 3.02f, CAB_Z + 0.95f, 0.25f, 0.36f))
        cabinRoot.children.add(mirrorGlassNode("mirror_center_glass", -0.08f, 3.36f, CAB_Z + 0.862f, 0.40f, 0.125f))

        // H. Iconic High-Segment 4-Spoke / V-Spoke Tata Signa Steering Wheel (`cabin_wheel`)!
        val wheelMount = MeshNode("cabin_wheel_mount", localOffset = floatArrayOf(-0.44f, 2.57f, CAB_Z + 0.56f)).apply {
            dynamicRotX = -24f
        }
        val wMb = MeshBuilder()
        // Smooth 36x14 textured black rubber/leather round steering rim
        wMb.addTorusRingXY(0f, 0f, 0f, majorR = 0.215f, minorR = 0.024f, majorSegs = 36, minorSegs = 14, hex = 0x15181C)
        // Twin horizontal sculpted gloss-black side spokes + metallic silver lower border trim
        wMb.addRotatedBox(-0.125f, 0.005f, -0.006f, 0.155f, 0.056f, 0.026f, 0x12151A, rzRad = -4f * D2R)
        wMb.addRotatedBox(0.125f, 0.005f, -0.006f, 0.155f, 0.056f, 0.026f, 0x12151A, rzRad = 4f * D2R)
        wMb.addBox(-0.135f, 0.008f, -0.021f, 0.068f, 0.036f, 0.012f, 0x20252C) // left switch pod
        wMb.addBox(0.135f, 0.008f, -0.021f, 0.068f, 0.036f, 0.012f, 0x20252C)  // right switch pod
        // Iconic brushed metallic-silver twin U-shaped lower V-spokes curving cleanly to bottom rim!
        wMb.addBeam(-0.115f, -0.022f, -0.008f, -0.068f, -0.198f, -0.006f, 0.032f, 0x8F9BA8)
        wMb.addBeam(0.115f, -0.022f, -0.008f, 0.068f, -0.198f, -0.006f, 0.032f, 0x8F9BA8)
        wMb.addBeam(-0.072f, -0.196f, -0.006f, 0.072f, -0.196f, -0.006f, 0.028f, 0x7A8694)
        wMb.addBox(0f, -0.196f, -0.018f, 0.082f, 0.018f, 0.008f, 0xDCE4ED) // lower SIGNA chrome badge plate
        // Sculpted central matte-leather airbag horn boss
        wMb.addBox(0f, -0.008f, -0.012f, 0.148f, 0.112f, 0.044f, 0x1C2026)
        wMb.addRotatedBox(0f, 0.048f, -0.010f, 0.128f, 0.024f, 0.038f, 0x232830, rxRad = 18f * D2R)
        // Shiny 3D Chrome Oval Tata Emblem + inner curved 'T' in center of steering boss!
        wMb.addOvalRingXY(0f, -0.006f, -0.037f, rx = 0.038f, ry = 0.025f, tubeR = 0.0045f, majorSegs = 20, minorSegs = 8, hex = 0xE6EDF5)
        wMb.addBox(0f, -0.012f, -0.038f, 0.007f, 0.032f, 0.006f, 0xF2F6FA)
        wMb.addRotatedBox(-0.015f, 0.001f, -0.038f, 0.030f, 0.006f, 0.006f, 0xF2F6FA, rzRad = -14f * D2R)
        wMb.addRotatedBox(0.015f, 0.001f, -0.038f, 0.030f, 0.006f, 0.006f, 0xF2F6FA, rzRad = 14f * D2R)
        wheelMount.children.add(MeshNode("cabin_wheel", wMb.build(emissive = 0.16f, pbrMaterial = PbrMaterial.CABIN_DASH)))
        cabinRoot.children.add(wheelMount)

        // I. Tall Multi-Ring Pleated Rubber Shift Boot & Animated Gear Lever (`cabin_shifter`)
        val shifterNode = MeshNode("cabin_shifter", localOffset = floatArrayOf(0.08f, 2.20f, CAB_Z + 0.56f))
        val shMb = MeshBuilder()
        // Multi-ring ribbed rubber boot
        shMb.addCylinder(0f, 0.03f, 0f, 0.075f, 0.060f, 0.04f, 12, 0x16191E)
        shMb.addCylinder(0f, 0.07f, 0f, 0.056f, 0.044f, 0.04f, 12, 0x1E2228)
        shMb.addCylinder(0f, 0.11f, 0f, 0.040f, 0.028f, 0.04f, 12, 0x16191E)
        shMb.addBeam(0f, 0.12f, 0f, 0f, 0.36f, 0f, 0.018f, 0x262B32)
        shMb.addCylinder(0f, 0.38f, 0f, 0.028f, 0.034f, 0.052f, 12, 0x1E2228)
        shMb.addCylinder(0f, 0.41f, 0f, 0.024f, 0.024f, 0.01f, 12, 0xDCE4ED)
        shifterNode.children.add(MeshNode("cabin_shifter_mesh", shMb.build(emissive = 0.18f, pbrMaterial = PbrMaterial.CHROME_METAL)))
        cabinRoot.children.add(shifterNode)

        // Dedicated Tipper Trolley Hydraulic PTO Control Lever (`cabin_pto_lever`)
        val ptoNode = MeshNode("cabin_pto_lever", localOffset = floatArrayOf(0.24f, 2.20f, CAB_Z + 0.54f))
        val ptoMb = MeshBuilder()
        ptoMb.addBox(0f, 0.03f, 0f, 0.075f, 0.05f, 0.11f, 0x161A20)
        ptoMb.addBeam(0f, 0.05f, 0f, 0f, 0.22f, 0f, 0.014f, 0xA8B4C0)
        ptoMb.addBox(0f, 0.24f, 0f, 0.048f, 0.036f, 0.068f, 0xF1C40F)
        ptoNode.children.add(MeshNode("cabin_pto_mesh", ptoMb.build(emissive = 0.26f, pbrMaterial = PbrMaterial.CHROME_METAL)))
        cabinRoot.children.add(ptoNode)

        // Swaying Brass Highway Bell
        val bellPivot = MeshNode("cabin_bell", localOffset = floatArrayOf(0.18f, 3.44f, CAB_Z + 0.90f))
        val bMb = MeshBuilder()
        bMb.addBeam(0f, 0f, 0f, 0f, -0.14f, 0f, 0.012f, 0xF39C12)
        bMb.addCylinder(0f, -0.18f, 0f, 0.055f, 0.022f, 0.09f, 8, 0xD4AC0D)
        bMb.addCylinder(0f, -0.23f, 0f, 0.014f, 0.014f, 0.03f, 6, 0xE74C3C)
        bellPivot.children.add(MeshNode("cabin_bell_mesh", bMb.build(emissive = 0.28f, pbrMaterial = PbrMaterial.CHROME_METAL)))
        cabinRoot.children.add(bellPivot)

        // Twin Animated Interior Windshield Wipers
        fun buildWiperNode(name: String, px: Float): MeshNode {
            val pivot = MeshNode(name, localOffset = floatArrayOf(px, 2.60f, CAB_Z + 1.055f))
            val wm = MeshBuilder()
            wm.addBeam(0f, 0f, 0f, 0.02f, 0.58f, 0f, 0.020f, 0x111317)
            wm.addBox(0.02f, 0.44f, -0.008f, 0.032f, 0.44f, 0.018f, 0x0A0B0E)
            pivot.children.add(MeshNode("${name}_arm", wm.build()))
            return pivot
        }
        cabinRoot.children.add(buildWiperNode("wiper_right", -0.62f))
        cabinRoot.children.add(buildWiperNode("wiper_left", 0.36f))

        return cabinRoot
    }
}
