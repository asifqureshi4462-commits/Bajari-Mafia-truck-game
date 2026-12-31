package com.example.engine

import android.opengl.GLES20
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer

enum class PaintRole {
    NONE,
    CAB,
    BED,
    RIM,
    RIM_ACCENT
}

data class TruckAppearance(
    val cabColor: FloatArray,
    val bedColor: FloatArray,
    val rimColor: FloatArray,
    val rimAccentColor: FloatArray,
    val paintMetallic: Float = 0.36f,
    val paintRoughness: Float = 0.22f,
    val paintClearcoat: Float = 1.0f,
    val paintClearcoatRough: Float = 0.05f,
    val rimMetallic: Float = 0.94f,
    val rimRoughness: Float = 0.10f,
    val showBeadlock: Boolean = false
)

class GlMesh(
    positions: FloatArray,
    normals: FloatArray,
    colors: FloatArray? = null,
    uvs: FloatArray? = null,
    indices: ShortArray? = null,
    val baseColor: FloatArray = floatArrayOf(1f, 1f, 1f),
    var textureId: Int = 0,
    val useVertexColors: Boolean = (colors != null),
    val emissive: Float = 0f,
    val alpha: Float = 1f,
    val doubleSided: Boolean = false,
    var pbrMaterial: PbrMaterial = PbrMaterial.DEFAULT
) {
    val vertexCount: Int = positions.size / 3
    val indexCount: Int = indices?.size ?: 0

    private val posBuffer: FloatBuffer = floatBuf(positions)
    private val normBuffer: FloatBuffer = floatBuf(normals)
    private val colBuffer: FloatBuffer? = colors?.let { floatBuf(it) }
    private val uvBuffer: FloatBuffer? = uvs?.let { floatBuf(it) }
    private val idxBuffer: ShortBuffer? = indices?.let { shortBuf(it) }

    private var posVbo = 0
    private var normVbo = 0
    private var colVbo = 0
    private var uvVbo = 0
    private var idxVbo = 0
    private var uploaded = false

    fun uploadIfNeeded() {
        if (uploaded) return
        uploaded = true
        val ids = IntArray(5)
        GLES20.glGenBuffers(5, ids, 0)

        posVbo = ids[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, posVbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, posBuffer.capacity() * 4, posBuffer, GLES20.GL_STATIC_DRAW)

        normVbo = ids[1]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, normVbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, normBuffer.capacity() * 4, normBuffer, GLES20.GL_STATIC_DRAW)

        if (colBuffer != null) {
            colVbo = ids[2]
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, colVbo)
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, colBuffer.capacity() * 4, colBuffer, GLES20.GL_STATIC_DRAW)
        }
        if (uvBuffer != null) {
            uvVbo = ids[3]
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, uvVbo)
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, uvBuffer.capacity() * 4, uvBuffer, GLES20.GL_STATIC_DRAW)
        }
        if (idxBuffer != null) {
            idxVbo = ids[4]
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, idxVbo)
            GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, idxBuffer.capacity() * 2, idxBuffer, GLES20.GL_STATIC_DRAW)
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun draw(
        shader: ShaderProgram,
        vpMatrix: FloatArray,
        modelMatrix: FloatArray,
        mvpScratch: FloatArray,
        overrideColor: FloatArray? = null,
        overrideEmissive: Float? = null,
        overrideAlpha: Float? = null,
        pbrLibrary: PbrMaterialLibrary? = null,
        overrideMetallic: Float? = null,
        overrideRoughness: Float? = null,
        overrideClearcoat: Float? = null,
        overrideClearcoatRough: Float? = null
    ) {
        uploadIfNeeded()
        Matrix.multiplyMM(mvpScratch, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMvp, 1, false, mvpScratch, 0)
        GLES20.glUniformMatrix4fv(shader.uModel, 1, false, modelMatrix, 0)

        val col = overrideColor ?: baseColor
        val applyVc = overrideColor == null && useVertexColors && colBuffer != null
        GLES20.glUniform3f(shader.uColor, col[0], col[1], col[2])
        GLES20.glUniform1f(shader.uUseVertexColor, if (applyVc) 1f else 0f)
        GLES20.glUniform1f(shader.uEmissive, overrideEmissive ?: emissive)
        GLES20.glUniform1f(shader.uAlpha, overrideAlpha ?: alpha)

        // Upload PBR material properties
        val mat = pbrMaterial
        GLES20.glUniform1f(shader.uMetallic, overrideMetallic ?: mat.metallic)
        GLES20.glUniform1f(shader.uRoughness, overrideRoughness ?: mat.roughness)
        GLES20.glUniform1f(shader.uClearcoat, overrideClearcoat ?: mat.clearcoat)
        GLES20.glUniform1f(shader.uClearcoatRough, overrideClearcoatRough ?: mat.clearcoatRough)
        GLES20.glUniform1f(shader.uNormalStrength, if (pbrLibrary != null) mat.normalStrength else 0f)
        GLES20.glUniform1f(shader.uUvScale, mat.uvScale)
        GLES20.glUniform1f(shader.uDetailStrength, if (pbrLibrary != null) mat.detailStrength else 0f)
        GLES20.glUniform1f(shader.uIsWater, mat.isWater)

        if (textureId != 0 && uvVbo != 0) {
            GLES20.glUniform1f(shader.uUseTexture, 1f)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        } else {
            GLES20.glUniform1f(shader.uUseTexture, 0f)
            if (pbrLibrary != null) {
                val texSet = pbrLibrary.get(mat)
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSet.albedoId)
                GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSet.normalId)
                GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSet.roughnessId)
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            }
        }

        if (doubleSided) GLES20.glDisable(GLES20.GL_CULL_FACE) else GLES20.glEnable(GLES20.GL_CULL_FACE)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, posVbo)
        GLES20.glEnableVertexAttribArray(shader.aPos)
        GLES20.glVertexAttribPointer(shader.aPos, 3, GLES20.GL_FLOAT, false, 0, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, normVbo)
        GLES20.glEnableVertexAttribArray(shader.aNormal)
        GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, 0, 0)

        if (colVbo != 0 && useVertexColors) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, colVbo)
            GLES20.glEnableVertexAttribArray(shader.aColor)
            GLES20.glVertexAttribPointer(shader.aColor, 3, GLES20.GL_FLOAT, false, 0, 0)
        } else {
            GLES20.glDisableVertexAttribArray(shader.aColor)
            GLES20.glVertexAttrib3f(shader.aColor, 1f, 1f, 1f)
        }

        if (uvVbo != 0 && textureId != 0) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, uvVbo)
            GLES20.glEnableVertexAttribArray(shader.aUv)
            GLES20.glVertexAttribPointer(shader.aUv, 2, GLES20.GL_FLOAT, false, 0, 0)
        } else {
            GLES20.glDisableVertexAttribArray(shader.aUv)
            GLES20.glVertexAttrib2f(shader.aUv, 0f, 0f)
        }

        if (idxVbo != 0 && indexCount > 0) {
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, idxVbo)
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        } else {
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
        }

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun drawPositionOnly(posAttr: Int) {
        uploadIfNeeded()
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, posVbo)
        GLES20.glEnableVertexAttribArray(posAttr)
        GLES20.glVertexAttribPointer(posAttr, 3, GLES20.GL_FLOAT, false, 0, 0)
        if (idxVbo != 0 && indexCount > 0) {
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, idxVbo)
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        } else {
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun release() {
        val ids = intArrayOf(posVbo, normVbo, colVbo, uvVbo, idxVbo).filter { it != 0 }.toIntArray()
        if (ids.isNotEmpty()) GLES20.glDeleteBuffers(ids.size, ids, 0)
        uploaded = false
    }

    private fun floatBuf(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(data)
            position(0)
        }

    private fun shortBuf(data: ShortArray): ShortBuffer =
        ByteBuffer.allocateDirect(data.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().apply {
            put(data)
            position(0)
        }
}

class MeshNode(
    val name: String,
    val mesh: GlMesh? = null,
    val localOffset: FloatArray = floatArrayOf(0f, 0f, 0f),
    val baseRotationY: Float = 0f,
    val isBodyPaintable: Boolean = false,
    val paintRole: PaintRole = PaintRole.NONE
) {
    val localMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    val children = mutableListOf<MeshNode>()
    var visible = true
    var dynamicRotX = 0f
    var dynamicRotY = 0f
    var dynamicRotZ = 0f
    var dynamicScaleY = 1f
    var overrideEmissive: Float? = null

    fun draw(
        shader: ShaderProgram,
        vpMatrix: FloatArray,
        parentWorld: FloatArray,
        mvpScratch: FloatArray,
        paintColor: FloatArray? = null,
        pbrLibrary: PbrMaterialLibrary? = null,
        appearance: TruckAppearance? = null
    ) {
        if (!visible) return
        val world = FloatArray(16)
        val tmp = FloatArray(16)
        Matrix.setIdentityM(tmp, 0)
        Matrix.translateM(tmp, 0, localOffset[0], localOffset[1], localOffset[2])
        if (dynamicRotY + baseRotationY != 0f) {
            Matrix.rotateM(tmp, 0, dynamicRotY + baseRotationY, 0f, 1f, 0f)
        }
        if (dynamicRotX != 0f) {
            Matrix.rotateM(tmp, 0, dynamicRotX, 1f, 0f, 0f)
        }
        if (dynamicRotZ != 0f) {
            Matrix.rotateM(tmp, 0, dynamicRotZ, 0f, 0f, 1f)
        }
        if (dynamicScaleY != 1f) {
            Matrix.scaleM(tmp, 0, 1f, dynamicScaleY, 1f)
        }
        Matrix.multiplyMM(tmp, 0, tmp, 0, localMatrix, 0)
        Matrix.multiplyMM(world, 0, parentWorld, 0, tmp, 0)

        var resolvedColor: FloatArray? = if (isBodyPaintable) paintColor else null
        var ovMet: Float? = null
        var ovRough: Float? = null
        var ovCoat: Float? = null
        var ovCoatRough: Float? = null

        if (appearance != null) {
            val effectiveRole = when {
                paintRole != PaintRole.NONE -> paintRole
                isBodyPaintable && name.contains("bed", ignoreCase = true) -> PaintRole.BED
                isBodyPaintable -> PaintRole.CAB
                else -> PaintRole.NONE
            }
            when (effectiveRole) {
                PaintRole.CAB -> {
                    resolvedColor = appearance.cabColor
                    ovMet = appearance.paintMetallic
                    ovRough = appearance.paintRoughness
                    ovCoat = appearance.paintClearcoat
                    ovCoatRough = appearance.paintClearcoatRough
                }
                PaintRole.BED -> {
                    resolvedColor = appearance.bedColor
                    ovMet = appearance.paintMetallic * 0.85f
                    ovRough = (appearance.paintRoughness + 0.14f).coerceIn(0.08f, 0.92f)
                    ovCoat = appearance.paintClearcoat * 0.55f
                    ovCoatRough = (appearance.paintClearcoatRough + 0.08f).coerceIn(0.06f, 0.50f)
                }
                PaintRole.RIM -> {
                    resolvedColor = appearance.rimColor
                    ovMet = appearance.rimMetallic
                    ovRough = appearance.rimRoughness
                }
                PaintRole.RIM_ACCENT -> {
                    resolvedColor = appearance.rimAccentColor
                    ovMet = 0.86f
                    ovRough = 0.18f
                }
                PaintRole.NONE -> Unit
            }
        }

        val skipAccent = appearance != null && paintRole == PaintRole.RIM_ACCENT && !appearance.showBeadlock
        if (!skipAccent) {
            mesh?.draw(
                shader = shader,
                vpMatrix = vpMatrix,
                modelMatrix = world,
                mvpScratch = mvpScratch,
                overrideColor = resolvedColor,
                overrideEmissive = overrideEmissive,
                pbrLibrary = pbrLibrary,
                overrideMetallic = ovMet,
                overrideRoughness = ovRough,
                overrideClearcoat = ovCoat,
                overrideClearcoatRough = ovCoatRough
            )
        }
        for (c in children) {
            c.draw(shader, vpMatrix, world, mvpScratch, paintColor, pbrLibrary, appearance)
        }
    }

    fun findNode(targetName: String): MeshNode? {
        if (name.equals(targetName, ignoreCase = true)) return this
        for (c in children) {
            val found = c.findNode(targetName)
            if (found != null) return found
        }
        return null
    }

    fun release() {
        mesh?.release()
        children.forEach { it.release() }
    }
}

/**
 * Helper to build batched vertex-colored geometry cleanly without GC overhead during gameplay.
 */
class MeshBuilder {
    private val pos = ArrayList<Float>(1024)
    private val norm = ArrayList<Float>(1024)
    private val col = ArrayList<Float>(1024)
    private val uv = ArrayList<Float>(512)
    private var hasUvs = false

    fun addTri(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        r: Float, g: Float, b: Float
    ) {
        val ux = bx - ax; val uy = by - ay; val uz = bz - az
        val vx = cx - ax; val vy = cy - ay; val vz = cz - az
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val l = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz)
        if (l > 1e-5f) { nx /= l; ny /= l; nz /= l } else { nx = 0f; ny = 1f; nz = 0f }

        pos.add(ax); pos.add(ay); pos.add(az)
        pos.add(bx); pos.add(by); pos.add(bz)
        pos.add(cx); pos.add(cy); pos.add(cz)

        repeat(3) {
            norm.add(nx); norm.add(ny); norm.add(nz)
            col.add(r); col.add(g); col.add(b)
        }
    }

    fun addQuad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        r: Float, g: Float, b: Float
    ) {
        addTri(ax, ay, az, bx, by, bz, cx, cy, cz, r, g, b)
        addTri(cx, cy, cz, bx, by, bz, dx, dy, dz, r, g, b)
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, hex: Int, yawRad: Float = 0f) {
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val cs = kotlin.math.cos(yawRad); val sn = kotlin.math.sin(yawRad)

        fun pt(lx: Float, ly: Float, lz: Float): FloatArray = floatArrayOf(
            cx + lx * cs + lz * sn,
            cy + ly,
            cz - lx * sn + lz * cs
        )

        val p000 = pt(-hx, -hy, -hz)
        val p100 = pt(hx, -hy, -hz)
        val p010 = pt(-hx, hy, -hz)
        val p110 = pt(hx, hy, -hz)
        val p001 = pt(-hx, -hy, hz)
        val p101 = pt(hx, -hy, hz)
        val p011 = pt(-hx, hy, hz)
        val p111 = pt(hx, hy, hz)

        fun face(a: FloatArray, bArr: FloatArray, c: FloatArray, d: FloatArray) {
            addQuad(a[0], a[1], a[2], bArr[0], bArr[1], bArr[2], c[0], c[1], c[2], d[0], d[1], d[2], r, g, b)
        }
        // Front (+Z), Back (-Z), Right (+X), Left (-X), Top (+Y), Bottom (-Y)
        face(p011, p001, p111, p101)
        face(p110, p100, p010, p000)
        face(p111, p101, p110, p100)
        face(p010, p000, p011, p001)
        face(p010, p011, p110, p111)
        face(p001, p000, p101, p100)
    }

    fun addCylinder(cx: Float, cy: Float, cz: Float, rBottom: Float, rTop: Float, height: Float, segs: Int, hex: Int, rotateZ90: Boolean = false) {
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        val half = height * 0.5f

        fun p(lx: Float, ly: Float, lz: Float): FloatArray =
            if (rotateZ90) floatArrayOf(cx + ly, cy - lx, cz + lz)
            else floatArrayOf(cx + lx, cy + ly, cz + lz)

        for (i in 0 until segs) {
            val a0 = (i * 2.0 * Math.PI / segs).toFloat()
            val a1 = ((i + 1) * 2.0 * Math.PI / segs).toFloat()
            val c0 = kotlin.math.cos(a0); val s0 = kotlin.math.sin(a0)
            val c1 = kotlin.math.cos(a1); val s1 = kotlin.math.sin(a1)

            val b0 = p(c0 * rBottom, -half, s0 * rBottom)
            val b1 = p(c1 * rBottom, -half, s1 * rBottom)
            val t0 = p(c0 * rTop, half, s0 * rTop)
            val t1 = p(c1 * rTop, half, s1 * rTop)
            addQuad(t0[0], t0[1], t0[2], b0[0], b0[1], b0[2], t1[0], t1[1], t1[2], b1[0], b1[1], b1[2], r, g, b)

            val topC = p(0f, half, 0f)
            addTri(topC[0], topC[1], topC[2], t0[0], t0[1], t0[2], t1[0], t1[1], t1[2], r, g, b)
            val botC = p(0f, -half, 0f)
            addTri(botC[0], botC[1], botC[2], b1[0], b1[1], b1[2], b0[0], b0[1], b0[2], r, g, b)
        }
    }

    fun addBeam(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float, thickness: Float, hex: Int) {
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        val dx = bx - ax; val dy = by - ay; val dz = bz - az
        val len = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
        val hz = kotlin.math.sqrt(dx * dx + dz * dz)
        val t = thickness * 0.5f
        val ux: Float; val uy: Float; val uz: Float
        if (hz > 0.01f) { ux = -dz / hz * t; uy = 0f; uz = dx / hz * t } else { ux = t; uy = 0f; uz = 0f }
        val nx = (dy * uz - dz * uy) / len
        val ny = (dz * ux - dx * uz) / len
        val nz = (dx * uy - dy * ux) / len

        val signs = arrayOf(intArrayOf(1, 1), intArrayOf(-1, 1), intArrayOf(-1, -1), intArrayOf(1, -1))
        for (i in 0 until 4) {
            val s0 = signs[i]; val s1 = signs[(i + 1) % 4]
            val ox0 = ux * s0[0] + nx * s0[1]; val oy0 = uy * s0[0] + ny * s0[1]; val oz0 = uz * s0[0] + nz * s0[1]
            val ox1 = ux * s1[0] + nx * s1[1]; val oy1 = uy * s1[0] + ny * s1[1]; val oz1 = uz * s1[0] + nz * s1[1]
            addQuad(
                ax + ox0, ay + oy0, az + oz0,
                ax + ox1, ay + oy1, az + oz1,
                bx + ox0, by + oy0, bz + oz0,
                bx + ox1, by + oy1, bz + oz1,
                r, g, b
            )
        }
    }

    /**
     * Adds a textured quad facing outward (normal computed from cross product).
     * Useful for live dashboard gauge displays and FBO rearview mirror glass!
     */
    fun addTexturedQuad(
        ax: Float, ay: Float, az: Float, au: Float, av: Float,
        bx: Float, by: Float, bz: Float, bu: Float, bv: Float,
        cx: Float, cy: Float, cz: Float, cu: Float, cv: Float,
        dx: Float, dy: Float, dz: Float, du: Float, dv: Float,
        r: Float = 1f, g: Float = 1f, b: Float = 1f
    ) {
        hasUvs = true
        addTri(ax, ay, az, bx, by, bz, cx, cy, cz, r, g, b)
        uv.add(au); uv.add(av); uv.add(bu); uv.add(bv); uv.add(cu); uv.add(cv)
        addTri(cx, cy, cz, bx, by, bz, dx, dy, dz, r, g, b)
        uv.add(cu); uv.add(cv); uv.add(bu); uv.add(bv); uv.add(du); uv.add(dv)
    }

    /**
     * Adds a smooth 3D steering wheel torus ring centered at (cx, cy, cz) lying in the XY plane.
     */
    fun addTorusRingXY(
        cx: Float, cy: Float, cz: Float,
        majorR: Float, minorR: Float,
        majorSegs: Int, minorSegs: Int,
        hex: Int,
        stripeHex: Int? = null
    ) {
        val br = ((hex shr 16) and 0xFF) / 255f
        val bg = ((hex shr 8) and 0xFF) / 255f
        val bb = (hex and 0xFF) / 255f
        val sr = stripeHex?.let { ((it shr 16) and 0xFF) / 255f } ?: br
        val sg = stripeHex?.let { ((it shr 8) and 0xFF) / 255f } ?: bg
        val sb = stripeHex?.let { (it and 0xFF) / 255f } ?: bb

        fun pt(u: Float, v: Float): FloatArray {
            val cu = kotlin.math.cos(u); val su = kotlin.math.sin(u)
            val cv = kotlin.math.cos(v); val sv = kotlin.math.sin(v)
            val rad = majorR + minorR * cv
            return floatArrayOf(cx + rad * cu, cy + rad * su, cz + minorR * sv)
        }

        for (i in 0 until majorSegs) {
            val u0 = (i * 2.0 * Math.PI / majorSegs).toFloat()
            val u1 = ((i + 1) * 2.0 * Math.PI / majorSegs).toFloat()
            // Top 12-o'clock centering stripe (near +Y, u ≈ PI/2)
            val isTopStripe = stripeHex != null && u0 in 1.40f..1.72f
            val r = if (isTopStripe) sr else br
            val g = if (isTopStripe) sg else bg
            val b = if (isTopStripe) sb else bb

            for (j in 0 until minorSegs) {
                val v0 = (j * 2.0 * Math.PI / minorSegs).toFloat()
                val v1 = ((j + 1) * 2.0 * Math.PI / minorSegs).toFloat()
                val p00 = pt(u0, v0)
                val p10 = pt(u1, v0)
                val p01 = pt(u0, v1)
                val p11 = pt(u1, v1)
                addQuad(
                    p00[0], p00[1], p00[2],
                    p01[0], p01[1], p01[2],
                    p10[0], p10[1], p10[2],
                    p11[0], p11[1], p11[2],
                    r, g, b
                )
            }
        }
    }

    /**
     * Full 3D-rotated box (Rx -> Ry -> Rz) for slanted rock-body ribs, angled windshield glass,
     * sculpted grille cheek wings, and contoured dashboards.
     */
    fun addRotatedBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        hex: Int,
        rxRad: Float = 0f, ryRad: Float = 0f, rzRad: Float = 0f
    ) {
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val cxr = kotlin.math.cos(rxRad); val sxr = kotlin.math.sin(rxRad)
        val cyr = kotlin.math.cos(ryRad); val syr = kotlin.math.sin(ryRad)
        val czr = kotlin.math.cos(rzRad); val szr = kotlin.math.sin(rzRad)

        fun pt(lx: Float, ly: Float, lz: Float): FloatArray {
            // Rotate X
            val y1 = ly * cxr - lz * sxr
            val z1 = ly * sxr + lz * cxr
            // Rotate Y
            val x2 = lx * cyr + z1 * syr
            val z2 = -lx * syr + z1 * cyr
            // Rotate Z
            val x3 = x2 * czr - y1 * szr
            val y3 = x2 * szr + y1 * czr
            return floatArrayOf(cx + x3, cy + y3, cz + z2)
        }

        val p000 = pt(-hx, -hy, -hz); val p100 = pt(hx, -hy, -hz)
        val p010 = pt(-hx, hy, -hz);  val p110 = pt(hx, hy, -hz)
        val p001 = pt(-hx, -hy, hz);  val p101 = pt(hx, -hy, hz)
        val p011 = pt(-hx, hy, hz);   val p111 = pt(hx, hy, hz)

        fun face(a: FloatArray, bArr: FloatArray, c: FloatArray, d: FloatArray) {
            addQuad(a[0], a[1], a[2], bArr[0], bArr[1], bArr[2], c[0], c[1], c[2], d[0], d[1], d[2], r, g, b)
        }
        face(p011, p001, p111, p101)
        face(p110, p100, p010, p000)
        face(p111, p101, p110, p100)
        face(p010, p000, p011, p001)
        face(p010, p011, p110, p111)
        face(p001, p000, p101, p100)
    }

    /**
     * Smooth high-segment commercial truck tire revolved around the X axis with curved sidewalls,
     * shoulder bevels, and subtle rib-tread banding.
     */
    fun addWheelTireX(
        cx: Float, cy: Float, cz: Float,
        outerR: Float, rimR: Float, width: Float,
        majorSegs: Int = 28,
        treadHex: Int = 0x16181C,
        sidewallHex: Int = 0x202328
    ) {
        val hw = width * 0.5f
        val profile = arrayOf(
            floatArrayOf(-hw * 0.88f, rimR),
            floatArrayOf(-hw * 1.00f, rimR + (outerR - rimR) * 0.45f),
            floatArrayOf(-hw * 0.94f, outerR * 0.93f),
            floatArrayOf(-hw * 0.78f, outerR),
            floatArrayOf(-hw * 0.32f, outerR),
            floatArrayOf(-hw * 0.24f, outerR * 0.975f),
            floatArrayOf(-hw * 0.16f, outerR),
            floatArrayOf(hw * 0.16f, outerR),
            floatArrayOf(hw * 0.24f, outerR * 0.975f),
            floatArrayOf(hw * 0.32f, outerR),
            floatArrayOf(hw * 0.78f, outerR),
            floatArrayOf(hw * 0.94f, outerR * 0.93f),
            floatArrayOf(hw * 1.00f, rimR + (outerR - rimR) * 0.45f),
            floatArrayOf(hw * 0.88f, rimR),
            floatArrayOf(-hw * 0.88f, rimR)
        )
        val tr = ((treadHex shr 16) and 0xFF) / 255f
        val tg = ((treadHex shr 8) and 0xFF) / 255f
        val tb = (treadHex and 0xFF) / 255f
        val sr = ((sidewallHex shr 16) and 0xFF) / 255f
        val sg = ((sidewallHex shr 8) and 0xFF) / 255f
        val sb = (sidewallHex and 0xFF) / 255f

        for (i in 0 until majorSegs) {
            val u0 = (i * 2.0 * Math.PI / majorSegs).toFloat()
            val u1 = ((i + 1) * 2.0 * Math.PI / majorSegs).toFloat()
            val s0 = kotlin.math.sin(u0); val c0 = kotlin.math.cos(u0)
            val s1 = kotlin.math.sin(u1); val c1 = kotlin.math.cos(u1)
            for (j in 0 until profile.lastIndex) {
                val p0 = profile[j]; val p1 = profile[j + 1]
                val isTread = j in 3..9
                val rr = if (isTread) tr else sr
                val gg = if (isTread) tg else sg
                val bb = if (isTread) tb else sb
                val ax = cx + p0[0]; val ay = cy + p0[1] * s0; val az = cz + p0[1] * c0
                val bx = cx + p1[0]; val by = cy + p1[1] * s0; val bz = cz + p1[1] * c0
                val cxp = cx + p0[0]; val cyp = cy + p0[1] * s1; val czp = cz + p0[1] * c1
                val dx = cx + p1[0]; val dy = cy + p1[1] * s1; val dz = cz + p1[1] * c1
                addQuad(ax, ay, az, bx, by, bz, cxp, cyp, czp, dx, dy, dz, rr, gg, bb)
            }
        }
    }

    /**
     * Concave deep-dish heavy commercial wheel rim revolved around X axis + 10 sculpted lug bolts!
     */
    fun addDeepDishRimX(
        cx: Float, cy: Float, cz: Float,
        rimR: Float, hubR: Float, width: Float,
        segs: Int = 20,
        hex: Int = 0xFFFFFF,
        lugHex: Int = 0x262B32,
        outwardSign: Float = 1f,
        includeLugs: Boolean = true
    ) {
        val hw = width * 0.5f
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        // Rim barrel lip + deep concave dish profile
        val prof = arrayOf(
            floatArrayOf(-hw * 0.85f * outwardSign, rimR),
            floatArrayOf(hw * 0.96f * outwardSign, rimR),
            floatArrayOf(hw * 0.96f * outwardSign, rimR * 0.88f),
            floatArrayOf(hw * 0.36f * outwardSign, rimR * 0.72f),
            floatArrayOf(hw * 0.36f * outwardSign, hubR),
            floatArrayOf(hw * 0.78f * outwardSign, hubR * 0.92f),
            floatArrayOf(hw * 0.82f * outwardSign, 0.02f)
        )
        for (i in 0 until segs) {
            val u0 = (i * 2.0 * Math.PI / segs).toFloat()
            val u1 = ((i + 1) * 2.0 * Math.PI / segs).toFloat()
            val s0 = kotlin.math.sin(u0); val c0 = kotlin.math.cos(u0)
            val s1 = kotlin.math.sin(u1); val c1 = kotlin.math.cos(u1)
            for (j in 0 until prof.lastIndex) {
                val p0 = prof[j]; val p1 = prof[j + 1]
                val ax = cx + p0[0]; val ay = cy + p0[1] * s0; val az = cz + p0[1] * c0
                val bx = cx + p1[0]; val by = cy + p1[1] * s0; val bz = cz + p1[1] * c0
                val cxp = cx + p0[0]; val cyp = cy + p0[1] * s1; val czp = cz + p0[1] * c1
                val dx = cx + p1[0]; val dy = cy + p1[1] * s1; val dz = cz + p1[1] * c1
                if (outwardSign > 0f) {
                    addQuad(ax, ay, az, bx, by, bz, cxp, cyp, czp, dx, dy, dz, r, g, b)
                } else {
                    addQuad(ax, ay, az, cxp, cyp, czp, bx, by, bz, dx, dy, dz, r, g, b)
                }
            }
        }
        if (includeLugs) {
            addRimHubAndBoltsX(cx, cy, cz, rimR, hubR, width, outwardSign, lugHex, includeHubCap = false)
        }
    }

    /**
     * Non-paintable dark steel axle center hub cap + 10 sculpted lug bolts + hub flange bolts
     * so custom rim finishes (gold, chrome, titanium) preserve crisp dark hardware contrast.
     */
    fun addRimHubAndBoltsX(
        cx: Float, cy: Float, cz: Float,
        rimR: Float, hubR: Float, width: Float,
        outwardSign: Float = 1f,
        lugHex: Int = 0x22262C,
        hubHex: Int = 0x1A1E23,
        includeHubCap: Boolean = true
    ) {
        val hw = width * 0.5f
        val boltR = (rimR * 0.70f + hubR) * 0.50f
        val boltX = cx + hw * 0.44f * outwardSign
        for (i in 0 until 10) {
            val a = (i * 2.0 * Math.PI / 10.0).toFloat()
            addBox(boltX, cy + kotlin.math.sin(a) * boltR, cz + kotlin.math.cos(a) * boltR, 0.068f, 0.044f, 0.044f, lugHex)
        }
        if (includeHubCap) {
            addCylinder(cx + hw * 0.72f * outwardSign, cy, cz, hubR * 0.78f, hubR * 0.68f, 0.09f, 14, hubHex, rotateZ90 = true)
            // 6 small axle grease-cap bolts around center flange
            val capBoltX = cx + hw * 0.88f * outwardSign
            val capBoltR = hubR * 0.48f
            for (i in 0 until 6) {
                val a = (i * 2.0 * Math.PI / 6.0).toFloat()
                addBox(capBoltX, cy + kotlin.math.sin(a) * capBoltR, cz + kotlin.math.cos(a) * capBoltR, 0.032f, 0.024f, 0.024f, 0x4A525E)
            }
        }
    }

    /**
     * Hollow outer beadlock ring lying in the YZ plane (revolved around X) + 8 raised beadlock bolts
     * so the deep-dish concave rim and 10 lug bolts stay fully visible inside.
     */
    fun addBeadlockRingX(
        cx: Float, cy: Float, cz: Float,
        majorR: Float, minorR: Float,
        majorSegs: Int = 24, minorSegs: Int = 8,
        hex: Int = 0xFFFFFF,
        boltCount: Int = 8
    ) {
        val br = ((hex shr 16) and 0xFF) / 255f
        val bg = ((hex shr 8) and 0xFF) / 255f
        val bb = (hex and 0xFF) / 255f
        fun pt(u: Float, v: Float): FloatArray {
            val cu = kotlin.math.cos(u); val su = kotlin.math.sin(u)
            val cv = kotlin.math.cos(v); val sv = kotlin.math.sin(v)
            val rad = majorR + minorR * cv
            return floatArrayOf(cx + minorR * sv, cy + rad * su, cz + rad * cu)
        }
        for (i in 0 until majorSegs) {
            val u0 = (i * 2.0 * Math.PI / majorSegs).toFloat()
            val u1 = ((i + 1) * 2.0 * Math.PI / majorSegs).toFloat()
            for (j in 0 until minorSegs) {
                val v0 = (j * 2.0 * Math.PI / minorSegs).toFloat()
                val v1 = ((j + 1) * 2.0 * Math.PI / minorSegs).toFloat()
                val p00 = pt(u0, v0); val p10 = pt(u1, v0)
                val p01 = pt(u0, v1); val p11 = pt(u1, v1)
                addQuad(p00[0], p00[1], p00[2], p01[0], p01[1], p01[2], p10[0], p10[1], p10[2], p11[0], p11[1], p11[2], br, bg, bb)
            }
        }
        for (i in 0 until boltCount) {
            val a = (i * 2.0 * Math.PI / boltCount).toFloat()
            addBox(cx, cy + kotlin.math.sin(a) * majorR, cz + kotlin.math.cos(a) * majorR, minorR * 2.5f, 0.032f, 0.032f, hex)
        }
    }

    /**
     * Smooth curved wheel-arch flare around the X axis (used over Tata Signa twin-steer front axles).
     */
    fun addRoundedArchX(
        cx: Float, cy: Float, cz: Float,
        innerR: Float, outerR: Float, width: Float,
        startDeg: Float, endDeg: Float, segs: Int,
        hex: Int
    ) {
        val hw = width * 0.5f
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        for (i in 0 until segs) {
            val a0 = Math.toRadians((startDeg + (endDeg - startDeg) * i / segs).toDouble()).toFloat()
            val a1 = Math.toRadians((startDeg + (endDeg - startDeg) * (i + 1) / segs).toDouble()).toFloat()
            val s0 = kotlin.math.sin(a0); val c0 = kotlin.math.cos(a0)
            val s1 = kotlin.math.sin(a1); val c1 = kotlin.math.cos(a1)
            // Outer top arc
            addQuad(cx - hw, cy + outerR * s0, cz + outerR * c0, cx + hw, cy + outerR * s0, cz + outerR * c0,
                cx - hw, cy + outerR * s1, cz + outerR * c1, cx + hw, cy + outerR * s1, cz + outerR * c1, r, g, b)
            // Inner arch underside
            addQuad(cx + hw, cy + innerR * s0, cz + innerR * c0, cx - hw, cy + innerR * s0, cz + innerR * c0,
                cx + hw, cy + innerR * s1, cz + innerR * c1, cx - hw, cy + innerR * s1, cz + innerR * c1, r, g, b)
            // Side lip faces (+X and -X)
            addQuad(cx + hw, cy + innerR * s0, cz + innerR * c0, cx + hw, cy + outerR * s0, cz + outerR * c0,
                cx + hw, cy + innerR * s1, cz + innerR * c1, cx + hw, cy + outerR * s1, cz + outerR * c1, r, g, b)
            addQuad(cx - hw, cy + outerR * s0, cz + outerR * c0, cx - hw, cy + innerR * s0, cz + innerR * c0,
                cx - hw, cy + outerR * s1, cz + outerR * c1, cx - hw, cy + innerR * s1, cz + innerR * c1, r, g, b)
        }
    }

    /**
     * Smooth oval chrome torus ring lying in the XY plane (for the authentic Tata emblem!).
     */
    fun addOvalRingXY(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, tubeR: Float,
        majorSegs: Int = 24, minorSegs: Int = 8,
        hex: Int = 0xE8EEF5
    ) {
        val br = ((hex shr 16) and 0xFF) / 255f
        val bg = ((hex shr 8) and 0xFF) / 255f
        val bb = (hex and 0xFF) / 255f
        fun pt(u: Float, v: Float): FloatArray {
            val cu = kotlin.math.cos(u); val su = kotlin.math.sin(u)
            val cv = kotlin.math.cos(v); val sv = kotlin.math.sin(v)
            val radX = rx + tubeR * cv
            val radY = ry + tubeR * cv
            return floatArrayOf(cx + radX * cu, cy + radY * su, cz + tubeR * sv)
        }
        for (i in 0 until majorSegs) {
            val u0 = (i * 2.0 * Math.PI / majorSegs).toFloat()
            val u1 = ((i + 1) * 2.0 * Math.PI / majorSegs).toFloat()
            for (j in 0 until minorSegs) {
                val v0 = (j * 2.0 * Math.PI / minorSegs).toFloat()
                val v1 = ((j + 1) * 2.0 * Math.PI / minorSegs).toFloat()
                val p00 = pt(u0, v0); val p10 = pt(u1, v0)
                val p01 = pt(u0, v1); val p11 = pt(u1, v1)
                addQuad(p00[0], p00[1], p00[2], p01[0], p01[1], p01[2], p10[0], p10[1], p10[2], p11[0], p11[1], p11[2], br, bg, bb)
            }
        }
    }

    fun isEmpty(): Boolean = pos.isEmpty()

    fun build(
        doubleSided: Boolean = false,
        emissive: Float = 0f,
        alpha: Float = 1f,
        pbrMaterial: PbrMaterial = PbrMaterial.DEFAULT
    ): GlMesh {
        val p = pos.toFloatArray()
        val n = norm.toFloatArray()
        val c = col.toFloatArray()
        val uvs = if (hasUvs) uv.toFloatArray() else null
        return GlMesh(p, n, c, uvs, null, floatArrayOf(1f, 1f, 1f), 0, !hasUvs, emissive, alpha, doubleSided, pbrMaterial)
    }
}
