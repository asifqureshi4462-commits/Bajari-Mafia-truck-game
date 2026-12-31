package com.example.engine

import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Material classes for the OpenGL ES 2.0 PBR pipeline.
 * Each material binds real procedural Albedo detail, tangent-space Normal Map,
 * Roughness Map, metallic/clearcoat values, and world-space UV tiling scale.
 */
enum class PbrMaterial(
    val metallic: Float,
    val roughness: Float,
    val clearcoat: Float,
    val clearcoatRough: Float,
    val normalStrength: Float,
    val uvScale: Float,
    val detailStrength: Float,
    val isWater: Float = 0f
) {
    DEFAULT(metallic = 0.0f, roughness = 0.72f, clearcoat = 0.0f, clearcoatRough = 0.35f, normalStrength = 0.25f, uvScale = 0.35f, detailStrength = 0.14f),
    CAR_PAINT(metallic = 0.38f, roughness = 0.24f, clearcoat = 1.0f, clearcoatRough = 0.06f, normalStrength = 0.32f, uvScale = 0.85f, detailStrength = 0.18f),
    TIPPER_STEEL(metallic = 0.52f, roughness = 0.42f, clearcoat = 0.45f, clearcoatRough = 0.16f, normalStrength = 0.65f, uvScale = 0.72f, detailStrength = 0.30f),
    CHROME_METAL(metallic = 0.94f, roughness = 0.10f, clearcoat = 0.70f, clearcoatRough = 0.04f, normalStrength = 0.18f, uvScale = 1.15f, detailStrength = 0.16f),
    RUBBER_TYRE(metallic = 0.02f, roughness = 0.86f, clearcoat = 0.0f, clearcoatRough = 0.50f, normalStrength = 0.95f, uvScale = 1.90f, detailStrength = 0.38f),
    ASPHALT_ROAD(metallic = 0.0f, roughness = 0.78f, clearcoat = 0.0f, clearcoatRough = 0.40f, normalStrength = 0.80f, uvScale = 0.24f, detailStrength = 0.34f),
    GLASS_CAB(metallic = 0.18f, roughness = 0.06f, clearcoat = 1.0f, clearcoatRough = 0.03f, normalStrength = 0.08f, uvScale = 0.50f, detailStrength = 0.08f),
    CABIN_DASH(metallic = 0.05f, roughness = 0.56f, clearcoat = 0.18f, clearcoatRough = 0.28f, normalStrength = 0.55f, uvScale = 2.60f, detailStrength = 0.26f),
    CABIN_FABRIC(metallic = 0.0f, roughness = 0.74f, clearcoat = 0.0f, clearcoatRough = 0.45f, normalStrength = 0.85f, uvScale = 3.20f, detailStrength = 0.34f),
    BAJRI_GRAVEL(metallic = 0.0f, roughness = 0.94f, clearcoat = 0.0f, clearcoatRough = 0.60f, normalStrength = 1.05f, uvScale = 1.10f, detailStrength = 0.45f),
    TERRAIN_GROUND(metallic = 0.0f, roughness = 0.90f, clearcoat = 0.0f, clearcoatRough = 0.55f, normalStrength = 0.55f, uvScale = 0.10f, detailStrength = 0.26f),
    WATER_RIVER(metallic = 0.08f, roughness = 0.08f, clearcoat = 0.90f, clearcoatRough = 0.04f, normalStrength = 0.55f, uvScale = 0.12f, detailStrength = 0.14f, isWater = 1.0f)
}

/**
 * Generates seamless tileable procedural PBR texture maps (Albedo Detail, Normal Map,
 * Roughness Map) and a procedural HDRI equirectangular environment texture on the GL thread.
 */
class PbrMaterialLibrary {
    data class TextureSet(
        val albedoId: Int,
        val normalId: Int,
        val roughnessId: Int
    )

    private val sets = HashMap<PbrMaterial, TextureSet>()
    var hdriTexId: Int = 0
        private set
    var whiteTexId: Int = 0
        private set
    var flatNormalTexId: Int = 0
        private set
    var midRoughTexId: Int = 0
        private set

    fun initAll() {
        if (hdriTexId != 0) return

        // Neutral fallbacks
        whiteTexId = uploadSolid(255, 255, 255)
        flatNormalTexId = uploadSolid(128, 128, 255)
        midRoughTexId = uploadSolid(180, 180, 180)

        // Procedural HDRI equirectangular environment map (sky zenith, cloud wisps, horizon glow, mountain band, ground bounce)
        hdriTexId = buildHdriTexture(256, 128)

        // Build per-material procedural PBR texture triplets
        sets[PbrMaterial.DEFAULT] = buildSet(128, ::sampleDefault)
        sets[PbrMaterial.CAR_PAINT] = buildSet(128, ::sampleCarPaint)
        sets[PbrMaterial.TIPPER_STEEL] = buildSet(128, ::sampleTipperSteel)
        sets[PbrMaterial.CHROME_METAL] = buildSet(128, ::sampleChrome)
        sets[PbrMaterial.RUBBER_TYRE] = buildSet(128, ::sampleTyreTread)
        sets[PbrMaterial.ASPHALT_ROAD] = buildSet(128, ::sampleAsphalt)
        sets[PbrMaterial.GLASS_CAB] = buildSet(64, ::sampleGlass)
        sets[PbrMaterial.CABIN_DASH] = buildSet(128, ::sampleCabinDash)
        sets[PbrMaterial.CABIN_FABRIC] = buildSet(128, ::sampleQuiltedFabric)
        sets[PbrMaterial.BAJRI_GRAVEL] = buildSet(128, ::sampleBajri)
        sets[PbrMaterial.TERRAIN_GROUND] = buildSet(128, ::sampleTerrain)
        sets[PbrMaterial.WATER_RIVER] = buildSet(128, ::sampleWater)
    }

    fun get(mat: PbrMaterial): TextureSet = sets[mat] ?: sets[PbrMaterial.DEFAULT]!!

    fun release() {
        val ids = ArrayList<Int>()
        if (hdriTexId != 0) ids.add(hdriTexId)
        if (whiteTexId != 0) ids.add(whiteTexId)
        if (flatNormalTexId != 0) ids.add(flatNormalTexId)
        if (midRoughTexId != 0) ids.add(midRoughTexId)
        sets.values.forEach {
            ids.add(it.albedoId)
            ids.add(it.normalId)
            ids.add(it.roughnessId)
        }
        if (ids.isNotEmpty()) {
            val arr = ids.toIntArray()
            GLES20.glDeleteTextures(arr.size, arr, 0)
        }
        sets.clear()
        hdriTexId = 0
    }

    private data class PixelSample(val albedo: Float, val height: Float, val roughness: Float)

    private fun buildSet(size: Int, sampler: (Float, Float) -> PixelSample): TextureSet {
        val heights = FloatArray(size * size)
        val albedoPx = IntArray(size * size)
        val roughPx = IntArray(size * size)

        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val s = sampler(u, v)
                val idx = y * size + x
                heights[idx] = s.height.coerceIn(0f, 1f)
                val a = (s.albedo.coerceIn(0.45f, 1.0f) * 255f).toInt()
                albedoPx[idx] = packRgb(a, a, a)
                val r = (s.roughness.coerceIn(0.05f, 1.0f) * 255f).toInt()
                roughPx[idx] = packRgb(r, r, r)
            }
        }

        // Convert height map -> seamless tangent-space Normal Map via Sobel central differences
        val normPx = IntArray(size * size)
        val strength = 4.2f
        for (y in 0 until size) {
            val ym = (y - 1 + size) % size
            val yp = (y + 1) % size
            for (x in 0 until size) {
                val xm = (x - 1 + size) % size
                val xp = (x + 1) % size
                val dx = (heights[y * size + xp] - heights[y * size + xm]) * strength
                val dy = (heights[yp * size + x] - heights[ym * size + x]) * strength
                var nx = -dx
                var ny = -dy
                var nz = 1.0f
                val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
                nx /= len; ny /= len; nz /= len
                normPx[y * size + x] = packRgb(
                    ((nx * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255),
                    ((ny * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255),
                    ((nz * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                )
            }
        }

        return TextureSet(
            albedoId = uploadBitmap(albedoPx, size, size, mipmap = true),
            normalId = uploadBitmap(normPx, size, size, mipmap = true),
            roughnessId = uploadBitmap(roughPx, size, size, mipmap = true)
        )
    }

    private fun buildHdriTexture(w: Int, h: Int): Int {
        val px = IntArray(w * h)
        val sunAz = 0.58f
        val sunEl = 0.34f
        for (y in 0 until h) {
            val v = y.toFloat() / (h - 1) // 0 = zenith, 0.5 = horizon, 1 = nadir
            val el = (0.5f - v) * PI.toFloat()
            val sinEl = sin(el)
            for (x in 0 until w) {
                val u = x.toFloat() / w
                val az = u * 2f * PI.toFloat()

                // Base luminance profile (sky dome, wispy clouds, distant ridge, warm ground bounce)
                val cloudWave = valueNoiseTile(u * 6f, v * 4f, 6) * 0.55f +
                    valueNoiseTile(u * 13f + 0.31f, v * 8f, 13) * 0.30f +
                    valueNoiseTile(u * 24f, v * 16f, 24) * 0.15f
                var r: Float
                var g: Float
                var b: Float
                if (sinEl >= 0f) {
                    val zenith = sinEl.pow(0.55f)
                    val horizonGlow = (1f - sinEl).pow(3.6f)
                    val cloudMask = ((cloudWave - 0.52f) * 2.4f).coerceIn(0f, 1f) * (1f - zenith * 0.45f) * (sinEl * 2.8f).coerceIn(0f, 1f)
                    r = 0.72f + horizonGlow * 0.28f + cloudMask * 0.24f - zenith * 0.14f
                    g = 0.79f + horizonGlow * 0.20f + cloudMask * 0.22f - zenith * 0.08f
                    b = 0.90f + horizonGlow * 0.10f + cloudMask * 0.16f + zenith * 0.06f

                    // Sun soft studio reflection lobe in HDRI
                    val dAz = abs(wrapAngle(az - sunAz))
                    val dEl = abs(el - sunEl)
                    val sunDist = sqrt(dAz * dAz + dEl * dEl)
                    val sunHalo = (1f - (sunDist / 0.55f).coerceIn(0f, 1f)).pow(3.2f) * 0.9f
                    val sunCore = (1f - (sunDist / 0.11f).coerceIn(0f, 1f)).pow(2.0f) * 1.4f
                    r += sunHalo + sunCore
                    g += (sunHalo + sunCore) * 0.95f
                    b += (sunHalo + sunCore) * 0.82f

                    // Subtle mountain horizon band near elevation 0.0..0.11
                    val ridge = 0.03f + 0.06f * valueNoiseTile(u * 18f, 0.2f, 18)
                    if (sinEl < ridge) {
                        val m = 1f - (sinEl / ridge).coerceIn(0f, 1f)
                        r *= (1f - m * 0.48f)
                        g *= (1f - m * 0.44f)
                        b *= (1f - m * 0.36f)
                    }
                } else {
                    // Ground hemisphere bounce (subtle warm asphalt/earth band)
                    val gnd = (-sinEl).pow(0.45f)
                    val speck = 0.88f + valueNoiseTile(u * 10f, v * 10f, 10) * 0.22f
                    r = (0.50f - gnd * 0.22f) * speck
                    g = (0.48f - gnd * 0.21f) * speck
                    b = (0.45f - gnd * 0.18f) * speck
                }
                px[y * w + x] = packRgb(
                    (r.coerceIn(0f, 1f) * 255f).toInt(),
                    (g.coerceIn(0f, 1f) * 255f).toInt(),
                    (b.coerceIn(0f, 1f) * 255f).toInt()
                )
            }
        }
        return uploadBitmap(px, w, h, mipmap = false, clamp = true)
    }

    // ---- Seamless Procedural PBR Material Samplers ----

    private fun sampleDefault(u: Float, v: Float): PixelSample {
        val n = valueNoiseTile(u * 8f, v * 8f, 8)
        return PixelSample(0.88f + n * 0.12f, n * 0.5f, 0.85f + n * 0.15f)
    }

    private fun sampleCarPaint(u: Float, v: Float): PixelSample {
        // Metallic micro-flake + subtle sheet-metal body panel seam
        val flake = hash2((u * 96f).toInt(), (v * 96f).toInt())
        val wave = valueNoiseTile(u * 4f, v * 4f, 4) * 0.16f // gentle orange-peel clearcoat waviness
        val seamU = if (u < 0.018f || u > 0.982f) 1f else 0f
        val seamV = if (v < 0.016f || v > 0.984f) 1f else 0f
        val seam = max(seamU, seamV)
        val albedo = (0.94f + flake * 0.06f) * (1f - seam * 0.26f)
        val height = 0.65f + wave + flake * 0.05f - seam * 0.55f
        val rough = (0.72f + flake * 0.24f) * (1f - seam * 0.1f) + seam * 0.28f
        return PixelSample(albedo, height, rough)
    }

    private fun sampleTipperSteel(u: Float, v: Float): PixelSample {
        // Heavy rock-body vertical steel ribs + weld rivets + dust in crevices
        val ribPhase = (u * 6f) % 1f
        val rib = if (ribPhase in 0.12f..0.28f) 1f else 0f
        val scratch = valueNoiseTile(u * 18f, v * 6f, 18) * 0.5f + valueNoiseTile(u * 32f, v * 12f, 32) * 0.5f
        val dust = valueNoiseTile(u * 5f + 0.2f, v * 5f, 5)
        val edgeWear = abs(ribPhase - 0.20f) < 0.025f
        val albedo = (0.78f + scratch * 0.18f) * (if (rib > 0.5f) 1.06f else 0.94f) - dust * 0.08f
        val height = 0.35f + rib * 0.52f + scratch * 0.12f
        val rough = if (edgeWear) 0.45f else (0.72f + dust * 0.28f - rib * 0.12f)
        return PixelSample(albedo, height, rough)
    }

    private fun sampleChrome(u: Float, v: Float): PixelSample {
        val brush = valueNoiseTile(u * 4f, v * 32f, 32)
        return PixelSample(0.95f + brush * 0.05f, 0.5f + brush * 0.08f, 0.55f + brush * 0.32f)
    }

    private fun sampleTyreTread(u: Float, v: Float): PixelSample {
        // Heavy Indian mining truck chevron lug blocks
        val row = (v * 10f) % 1f
        val colShift = if (u < 0.5f) u else 1f - u
        val lug = if (((row + colShift * 0.45f) % 1f) in 0.16f..0.72f && abs(u - 0.5f) > 0.05f && abs(u - 0.26f) > 0.04f && abs(u - 0.74f) > 0.04f) 1f else 0f
        val grain = valueNoiseTile(u * 24f, v * 24f, 24)
        val albedo = if (lug > 0.5f) 0.90f + grain * 0.08f else 0.56f + grain * 0.08f
        val height = 0.15f + lug * 0.78f + grain * 0.07f
        val rough = if (lug > 0.5f) 0.86f + grain * 0.12f else 0.98f
        return PixelSample(albedo, height, rough)
    }

    private fun sampleAsphalt(u: Float, v: Float): PixelSample {
        // Crushed bitumen aggregate + tiny damp puddle smoothness patches
        val n1 = valueNoiseTile(u * 16f, v * 16f, 16)
        val n2 = hash2((u * 64f).toInt(), (v * 64f).toInt())
        val patch = valueNoiseTile(u * 4f, v * 4f, 4)
        val albedo = 0.74f + n1 * 0.16f + n2 * 0.10f
        val height = n1 * 0.65f + n2 * 0.35f
        val rough = (0.62f + patch * 0.34f + n2 * 0.10f).coerceIn(0.35f, 1.0f)
        return PixelSample(albedo, height, rough)
    }

    private fun sampleGlass(u: Float, v: Float): PixelSample {
        val tint = valueNoiseTile(u * 2f, v * 2f, 2)
        return PixelSample(0.95f + tint * 0.05f, 0.5f + tint * 0.03f, 0.45f + tint * 0.2f)
    }

    private fun sampleCabinDash(u: Float, v: Float): PixelSample {
        // Fine soft-touch automotive leather grain + horizontal molding ridge
        val pebble = valueNoiseTile(u * 28f, v * 28f, 28) * 0.65f + hash2((u * 96f).toInt(), (v * 96f).toInt()) * 0.35f
        val ridge = if (v in 0.48f..0.52f) 0.25f else 0f
        return PixelSample(0.84f + pebble * 0.14f, 0.35f + pebble * 0.45f + ridge, 0.68f + pebble * 0.28f)
    }

    private fun sampleQuiltedFabric(u: Float, v: Float): PixelSample {
        // Classic Indian Tata Signa diamond-quilted brown/charcoal rexine seat & door card
        val a = abs(((u * 8f + v * 8f) % 1f) - 0.5f)
        val b = abs(((u * 8f - v * 8f + 16f) % 1f) - 0.5f)
        val stitch = if (a < 0.055f || b < 0.055f) 1f else 0f
        val puff = min(a, b) * 2.0f
        val grain = valueNoiseTile(u * 22f, v * 22f, 22)
        val albedo = (0.78f + puff * 0.20f) * (1f - stitch * 0.25f)
        val height = (0.18f + puff * 0.72f + grain * 0.10f) * (1f - stitch * 0.65f)
        val rough = 0.76f + stitch * 0.22f - puff * 0.12f
        return PixelSample(albedo, height, rough)
    }

    private fun sampleBajri(u: Float, v: Float): PixelSample {
        val c1 = valueNoiseTile(u * 14f, v * 14f, 14)
        val c2 = valueNoiseTile(u * 28f + 0.4f, v * 28f, 28)
        val grit = hash2((u * 64f).toInt(), (v * 64f).toInt())
        val h = c1 * 0.45f + c2 * 0.35f + grit * 0.20f
        return PixelSample(0.68f + h * 0.32f, h, 0.90f + grit * 0.10f)
    }

    private fun sampleTerrain(u: Float, v: Float): PixelSample {
        val n1 = valueNoiseTile(u * 8f, v * 8f, 8)
        val n2 = valueNoiseTile(u * 20f + 0.17f, v * 20f, 20)
        return PixelSample(0.80f + n1 * 0.14f + n2 * 0.06f, n1 * 0.6f + n2 * 0.4f, 0.85f + n2 * 0.15f)
    }

    private fun sampleWater(u: Float, v: Float): PixelSample {
        val w1 = sin((u * 4f + v * 2f) * 2f * PI.toFloat()) * 0.5f + 0.5f
        val w2 = valueNoiseTile(u * 10f, v * 6f, 10)
        val h = w1 * 0.45f + w2 * 0.55f
        return PixelSample(0.90f + h * 0.10f, h, 0.38f + h * 0.25f)
    }

    // ---- Low-level noise & GL texture upload helpers ----

    private fun wrapAngle(a: Float): Float {
        var r = a
        while (r > PI.toFloat()) r -= 2f * PI.toFloat()
        while (r < -PI.toFloat()) r += 2f * PI.toFloat()
        return r
    }

    private fun hash2(x: Int, y: Int): Float {
        var n = x * 374761393 + y * 668265263
        n = (n xor (n shr 13)) * 1274126177
        n = n xor (n shr 16)
        return (n and 0x7FFFFFFF).toFloat() / 2147483647f
    }

    private fun valueNoiseTile(x: Float, y: Float, period: Int): Float {
        val x0 = kotlin.math.floor(x).toInt()
        val y0 = kotlin.math.floor(y).toInt()
        val fx = x - x0
        val fy = y - y0
        val sx = fx * fx * (3f - 2f * fx)
        val sy = fy * fy * (3f - 2f * fy)

        val ix0 = ((x0 % period) + period) % period
        val ix1 = (ix0 + 1) % period
        val iy0 = ((y0 % period) + period) % period
        val iy1 = (iy0 + 1) % period

        val v00 = hash2(ix0, iy0)
        val v10 = hash2(ix1, iy0)
        val v01 = hash2(ix0, iy1)
        val v11 = hash2(ix1, iy1)

        val i1 = v00 + (v10 - v00) * sx
        val i2 = v01 + (v11 - v01) * sx
        return i1 + (i2 - i1) * sy
    }

    private fun packRgb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    private fun uploadSolid(r: Int, g: Int, b: Int): Int =
        uploadBitmap(intArrayOf(packRgb(r, g, b)), 1, 1, mipmap = false)

    private fun uploadBitmap(pixels: IntArray, w: Int, h: Int, mipmap: Boolean, clamp: Boolean = false): Int {
        val bmp = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val texId = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        val wrap = if (clamp) GLES20.GL_CLAMP_TO_EDGE else GLES20.GL_REPEAT
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        if (mipmap) {
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        } else {
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        bmp.recycle()
        return texId
    }
}
