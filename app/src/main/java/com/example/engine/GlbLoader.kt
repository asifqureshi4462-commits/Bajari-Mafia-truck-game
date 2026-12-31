package com.example.engine

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Pure Kotlin glTF 2.0 binary (.glb) loader (no Draco compression).
 * Supports POSITION, NORMAL, TEXCOORD_0, unsigned short/byte/int indices,
 * baseColorFactor, embedded PNG/JPEG textures, and full named node hierarchy
 * (wheel_FL, wheel_FR, wheel_R1L, wheel_R1R, wheel_R2L, wheel_R2R, light_red, light_blue).
 */
object GlbLoader {
    private const val TAG = "GlbLoader"
    private const val GLB_MAGIC = 0x46546C67 // "glTF"
    private const val CHUNK_JSON = 0x4E4F534A
    private const val CHUNK_BIN = 0x004E4942

    fun exists(assets: AssetManager, path: String): Boolean {
        return try {
            assets.open(path).use { true }
        } catch (_: Exception) {
            false
        }
    }

    fun load(assets: AssetManager, path: String): MeshNode? {
        return try {
            val bytes = assets.open(path).use { it.readBytes() }
            parseGlb(bytes, path)
        } catch (e: Exception) {
            Log.d(TAG, "GLB not loaded ($path): ${e.message}")
            null
        }
    }

    private fun parseGlb(bytes: ByteArray, label: String): MeshNode? {
        if (bytes.size < 20) return null
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buf.int
        val version = buf.int
        buf.int // total length
        if (magic != GLB_MAGIC || version != 2) {
            Log.w(TAG, "Unsupported GLB header in $label")
            return null
        }

        var jsonStr: String? = null
        var binOffset = 0
        var binLength = 0

        while (buf.remaining() >= 8) {
            val chunkLen = buf.int
            val chunkType = buf.int
            val start = buf.position()
            if (chunkType == CHUNK_JSON) {
                jsonStr = String(bytes, start, chunkLen, Charsets.UTF_8)
            } else if (chunkType == CHUNK_BIN) {
                binOffset = start
                binLength = chunkLen
            }
            buf.position((start + chunkLen).coerceAtMost(bytes.size))
        }
        if (jsonStr == null) return null

        val rootJson = JSONObject(jsonStr)
        val binSlice = if (binLength > 0) {
            ByteBuffer.wrap(bytes, binOffset, binLength).slice().order(ByteOrder.LITTLE_ENDIAN)
        } else {
            ByteBuffer.allocate(0).order(ByteOrder.LITTLE_ENDIAN)
        }

        val bufferViews = rootJson.optJSONArray("bufferViews") ?: JSONArray()
        val accessors = rootJson.optJSONArray("accessors") ?: JSONArray()
        val materials = rootJson.optJSONArray("materials") ?: JSONArray()
        val textures = rootJson.optJSONArray("textures") ?: JSONArray()
        val images = rootJson.optJSONArray("images") ?: JSONArray()
        val meshes = rootJson.optJSONArray("meshes") ?: JSONArray()
        val nodes = rootJson.optJSONArray("nodes") ?: JSONArray()

        val glTexCache = HashMap<Int, Int>()

        fun getTextureId(texIdx: Int): Int {
            glTexCache[texIdx]?.let { return it }
            if (texIdx < 0 || texIdx >= textures.length()) return 0
            val srcIdx = textures.getJSONObject(texIdx).optInt("source", -1)
            if (srcIdx < 0 || srcIdx >= images.length()) return 0
            val img = images.getJSONObject(srcIdx)
            val bvIdx = img.optInt("bufferView", -1)
            if (bvIdx < 0 || bvIdx >= bufferViews.length()) return 0
            val bv = bufferViews.getJSONObject(bvIdx)
            val off = bv.optInt("byteOffset", 0)
            val len = bv.getInt("byteLength")
            val bmp = BitmapFactory.decodeByteArray(bytes, binOffset + off, len) ?: return 0

            val texIds = IntArray(1)
            GLES20.glGenTextures(1, texIds, 0)
            val tid = texIds[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tid)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            bmp.recycle()
            glTexCache[texIdx] = tid
            return tid
        }

        fun readFloats(accIdx: Int, comps: Int): FloatArray? {
            if (accIdx < 0 || accIdx >= accessors.length()) return null
            val acc = accessors.getJSONObject(accIdx)
            val bvIdx = acc.optInt("bufferView", -1)
            if (bvIdx < 0) return null
            val bv = bufferViews.getJSONObject(bvIdx)
            val count = acc.getInt("count")
            val stride = bv.optInt("byteStride", comps * 4)
            val start = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
            val out = FloatArray(count * comps)
            for (i in 0 until count) {
                val base = start + i * stride
                for (c in 0 until comps) {
                    out[i * comps + c] = binSlice.getFloat(base + c * 4)
                }
            }
            return out
        }

        fun readIndices(accIdx: Int): ShortArray? {
            if (accIdx < 0 || accIdx >= accessors.length()) return null
            val acc = accessors.getJSONObject(accIdx)
            val bvIdx = acc.optInt("bufferView", -1)
            if (bvIdx < 0) return null
            val bv = bufferViews.getJSONObject(bvIdx)
            val count = acc.getInt("count")
            val compType = acc.getInt("componentType")
            val start = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
            val out = ShortArray(count)
            for (i in 0 until count) {
                val v = when (compType) {
                    5121 -> binSlice.get(start + i).toInt() and 0xFF
                    5123 -> binSlice.getShort(start + i * 2).toInt() and 0xFFFF
                    5125 -> binSlice.getInt(start + i * 4)
                    else -> 0
                }
                out[i] = v.coerceIn(0, 65535).toShort()
            }
            return out
        }

        fun computeNormals(pos: FloatArray, indices: ShortArray?): FloatArray {
            val out = FloatArray(pos.size)
            val triCount = (indices?.size ?: (pos.size / 3)) / 3
            for (t in 0 until triCount) {
                val i0 = (indices?.get(t * 3)?.toInt()?.and(0xFFFF) ?: (t * 3)) * 3
                val i1 = (indices?.get(t * 3 + 1)?.toInt()?.and(0xFFFF) ?: (t * 3 + 1)) * 3
                val i2 = (indices?.get(t * 3 + 2)?.toInt()?.and(0xFFFF) ?: (t * 3 + 2)) * 3
                if (i2 + 2 >= pos.size) continue
                val ux = pos[i1] - pos[i0]; val uy = pos[i1 + 1] - pos[i0 + 1]; val uz = pos[i1 + 2] - pos[i0 + 2]
                val vx = pos[i2] - pos[i0]; val vy = pos[i2 + 1] - pos[i0 + 1]; val vz = pos[i2 + 2] - pos[i0 + 2]
                var nx = uy * vz - uz * vy
                var ny = uz * vx - ux * vz
                var nz = ux * vy - uy * vx
                val l = sqrt(nx * nx + ny * ny + nz * nz)
                if (l > 1e-5f) { nx /= l; ny /= l; nz /= l } else { nx = 0f; ny = 1f; nz = 0f }
                for (idx in intArrayOf(i0, i1, i2)) {
                    out[idx] += nx; out[idx + 1] += ny; out[idx + 2] += nz
                }
            }
            var i = 0
            while (i + 2 < out.size) {
                val l = sqrt(out[i] * out[i] + out[i + 1] * out[i + 1] + out[i + 2] * out[i + 2])
                if (l > 1e-5f) { out[i] /= l; out[i + 1] /= l; out[i + 2] /= l } else { out[i + 1] = 1f }
                i += 3
            }
            return out
        }

        fun buildNode(nodeIdx: Int): MeshNode {
            val nObj = nodes.getJSONObject(nodeIdx)
            val name = nObj.optString("name", "node_$nodeIdx")
            val node = MeshNode(name)

            // Apply matrix or TRS
            nObj.optJSONArray("matrix")?.let { m ->
                for (i in 0 until 16) node.localMatrix[i] = m.getDouble(i).toFloat()
            } ?: run {
                val trs = FloatArray(16)
                Matrix.setIdentityM(trs, 0)
                nObj.optJSONArray("translation")?.let { t ->
                    Matrix.translateM(trs, 0, t.getDouble(0).toFloat(), t.getDouble(1).toFloat(), t.getDouble(2).toFloat())
                }
                nObj.optJSONArray("rotation")?.let { q ->
                    val x = q.getDouble(0).toFloat()
                    val y = q.getDouble(1).toFloat()
                    val z = q.getDouble(2).toFloat()
                    val w = q.getDouble(3).toFloat()
                    val rot = FloatArray(16)
                    quatToMatrix(x, y, z, w, rot)
                    val res = FloatArray(16)
                    Matrix.multiplyMM(res, 0, trs, 0, rot, 0)
                    System.arraycopy(res, 0, trs, 0, 16)
                }
                nObj.optJSONArray("scale")?.let { s ->
                    Matrix.scaleM(trs, 0, s.getDouble(0).toFloat(), s.getDouble(1).toFloat(), s.getDouble(2).toFloat())
                }
                System.arraycopy(trs, 0, node.localMatrix, 0, 16)
            }

            val meshIdx = nObj.optInt("mesh", -1)
            if (meshIdx in 0 until meshes.length()) {
                val mObj = meshes.getJSONObject(meshIdx)
                val prims = mObj.optJSONArray("primitives") ?: JSONArray()
                for (p in 0 until prims.length()) {
                    val prim = prims.getJSONObject(p)
                    val attrs = prim.getJSONObject("attributes")
                    val posIdx = attrs.optInt("POSITION", -1)
                    val pos = readFloats(posIdx, 3) ?: continue
                    val idx = if (prim.has("indices")) readIndices(prim.getInt("indices")) else null
                    val norm = readFloats(attrs.optInt("NORMAL", -1), 3) ?: computeNormals(pos, idx)
                    val uv = readFloats(attrs.optInt("TEXCOORD_0", -1), 2)

                    var col = floatArrayOf(0.8f, 0.8f, 0.8f)
                    var texId = 0
                    var emissive = 0f
                    val matIdx = prim.optInt("material", -1)
                    if (matIdx in 0 until materials.length()) {
                        val mat = materials.getJSONObject(matIdx)
                        mat.optJSONObject("pbrMetallicRoughness")?.let { pbr ->
                            pbr.optJSONArray("baseColorFactor")?.let { bc ->
                                col = floatArrayOf(
                                    bc.getDouble(0).toFloat(),
                                    bc.getDouble(1).toFloat(),
                                    bc.getDouble(2).toFloat()
                                )
                            }
                            pbr.optJSONObject("baseColorTexture")?.let { bt ->
                                texId = getTextureId(bt.optInt("index", -1))
                            }
                        }
                        if (mat.has("emissiveFactor")) {
                            emissive = 0.6f
                        }
                    }

                    val mesh = GlMesh(pos, norm, null, uv, idx, col, texId, false, emissive, 1f, false)
                    node.children.add(MeshNode("${name}_p$p", mesh))
                }
            }

            nObj.optJSONArray("children")?.let { ch ->
                for (i in 0 until ch.length()) {
                    node.children.add(buildNode(ch.getInt(i)))
                }
            }
            return node
        }

        val root = MeshNode(label)
        val scenes = rootJson.optJSONArray("scenes")
        val sceneIdx = rootJson.optInt("scene", 0)
        if (scenes != null && sceneIdx in 0 until scenes.length()) {
            val sceneNodes = scenes.getJSONObject(sceneIdx).optJSONArray("nodes") ?: JSONArray()
            for (i in 0 until sceneNodes.length()) {
                root.children.add(buildNode(sceneNodes.getInt(i)))
            }
        }
        Log.i(TAG, "Loaded GLB: $label (${root.children.size} root nodes)")
        return root
    }

    private fun quatToMatrix(x: Float, y: Float, z: Float, w: Float, m: FloatArray) {
        val xx = x * x; val yy = y * y; val zz = z * z
        val xy = x * y; val xz = x * z; val yz = y * z
        val wx = w * x; val wy = w * y; val wz = w * z
        m[0] = 1f - 2f * (yy + zz); m[1] = 2f * (xy + wz); m[2] = 2f * (xz - wy); m[3] = 0f
        m[4] = 2f * (xy - wz); m[5] = 1f - 2f * (xx + zz); m[6] = 2f * (yz + wx); m[7] = 0f
        m[8] = 2f * (xz + wy); m[9] = 2f * (yz - wx); m[10] = 1f - 2f * (xx + yy); m[11] = 0f
        m[12] = 0f; m[13] = 0f; m[14] = 0f; m[15] = 1f
    }
}
