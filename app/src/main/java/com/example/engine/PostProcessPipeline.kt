package com.example.engine

import android.opengl.GLES20
import android.opengl.Matrix
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Multi-pass OpenGL ES 2.0 post-processing & shadow/reflection manager:
 * - Soft Shadow Silhouette FBO (512x512 RGBA) sampled with 9-tap PCF Gaussian blur in main shader
 * - Planar Reflection FBO (512x288 RGB) mirroring world geometry for wet roads & river water
 * - Offscreen Scene FBO with quarter-res Bloom (bright-pass + separable H/V Gaussian blur)
 * - Final Composite shader with speed/turn Motion Blur + Additive Bloom + ACES Filmic tone mapping
 */
class PostProcessPipeline {

    class FboTarget(val width: Int, val height: Int, val withDepth: Boolean) {
        var fboId = 0
            private set
        var texId = 0
            private set
        private var rboId = 0
        var ready = false
            private set

        fun initIfNeeded(): Boolean {
            if (ready) return true
            val tex = IntArray(1)
            GLES20.glGenTextures(1, tex, 0)
            texId = tex[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA,
                width, height, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null
            )
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

            if (withDepth) {
                val rbo = IntArray(1)
                GLES20.glGenRenderbuffers(1, rbo, 0)
                rboId = rbo[0]
                GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, rboId)
                GLES20.glRenderbufferStorage(GLES20.GL_RENDERBUFFER, GLES20.GL_DEPTH_COMPONENT16, width, height)
            }

            val fbo = IntArray(1)
            GLES20.glGenFramebuffers(1, fbo, 0)
            fboId = fbo[0]
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboId)
            GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, texId, 0)
            if (withDepth) {
                GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_RENDERBUFFER, rboId)
            }
            val ok = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER) == GLES20.GL_FRAMEBUFFER_COMPLETE
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
            GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, 0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            ready = ok
            if (!ready) release()
            return ready
        }

        fun bind() {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboId)
            GLES20.glViewport(0, 0, width, height)
        }

        fun release() {
            if (fboId != 0) { GLES20.glDeleteFramebuffers(1, intArrayOf(fboId), 0); fboId = 0 }
            if (rboId != 0) { GLES20.glDeleteRenderbuffers(1, intArrayOf(rboId), 0); rboId = 0 }
            if (texId != 0) { GLES20.glDeleteTextures(1, intArrayOf(texId), 0); texId = 0 }
            ready = false
        }
    }

    // Shadow silhouette program (writes occlusion into RGBA color buffer for universal GLES 2.0 PCF soft shadows)
    private var shadowProg = 0
    private var shMvp = 0
    private var shAlpha = 0
    var shPos = 0
        private set

    // Bloom extract + separable Gaussian blur programs
    private var brightProg = 0
    private var brTex = 0
    private var brThresh = 0
    private var brPos = 0

    private var blurProg = 0
    private var blTex = 0
    private var blDir = 0
    private var blPos = 0

    // Final composite (Motion Blur + Bloom + ACES Filmic Tone Mapping + Vignette)
    private var compProg = 0
    private var cScene = 0
    private var cBloom = 0
    private var cBloomStr = 0
    private var cBlurVec = 0
    private var cRadialBlur = 0
    private var cExposure = 0
    private var cPos = 0

    private var quadVbo = 0

    var shadowFbo: FboTarget = FboTarget(512, 512, withDepth = false)
        private set
    var planarFbo: FboTarget = FboTarget(448, 252, withDepth = true)
        private set
    private var sceneFbo: FboTarget? = null
    private var bloomA: FboTarget? = null
    private var bloomB: FboTarget? = null
    private var sceneW = 0
    private var sceneH = 0
    private var initialized = false

    fun initIfNeeded(): Boolean {
        if (initialized) return true
        return try {
            shadowProg = link(SHADOW_VS, SHADOW_FS)
            shMvp = GLES20.glGetUniformLocation(shadowProg, "uMvp")
            shAlpha = GLES20.glGetUniformLocation(shadowProg, "uShadowAlpha")
            shPos = GLES20.glGetAttribLocation(shadowProg, "aPos")

            brightProg = link(QUAD_VS, BRIGHT_FS)
            brTex = GLES20.glGetUniformLocation(brightProg, "uTex")
            brThresh = GLES20.glGetUniformLocation(brightProg, "uThreshold")
            brPos = GLES20.glGetAttribLocation(brightProg, "aPos")

            blurProg = link(QUAD_VS, BLUR_FS)
            blTex = GLES20.glGetUniformLocation(blurProg, "uTex")
            blDir = GLES20.glGetUniformLocation(blurProg, "uDirection")
            blPos = GLES20.glGetAttribLocation(blurProg, "aPos")

            compProg = link(QUAD_VS, COMPOSITE_FS)
            cScene = GLES20.glGetUniformLocation(compProg, "uScene")
            cBloom = GLES20.glGetUniformLocation(compProg, "uBloom")
            cBloomStr = GLES20.glGetUniformLocation(compProg, "uBloomStrength")
            cBlurVec = GLES20.glGetUniformLocation(compProg, "uBlurDir")
            cRadialBlur = GLES20.glGetUniformLocation(compProg, "uRadialBlur")
            cExposure = GLES20.glGetUniformLocation(compProg, "uExposure")
            cPos = GLES20.glGetAttribLocation(compProg, "aPos")

            val verts = floatArrayOf(
                -1f, -1f,  1f, -1f,  -1f, 1f,
                 1f, -1f,  1f,  1f,  -1f, 1f
            )
            val fb: FloatBuffer = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
            fb.put(verts).position(0)
            val vbos = IntArray(1)
            GLES20.glGenBuffers(1, vbos, 0)
            quadVbo = vbos[0]
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, quadVbo)
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, verts.size * 4, fb, GLES20.GL_STATIC_DRAW)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

            shadowFbo.initIfNeeded()
            planarFbo.initIfNeeded()
            initialized = true
            true
        } catch (e: Exception) {
            Log.e("PostProcess", "Init failed, falling back to direct render", e)
            false
        }
    }

    fun ensureSceneTargets(surfaceW: Int, surfaceH: Int, scale: Float): Boolean {
        if (!initIfNeeded()) return false
        val w = (surfaceW * scale).toInt().coerceIn(320, 1920)
        val h = (surfaceH * scale).toInt().coerceIn(180, 1080)
        if (sceneFbo == null || w != sceneW || h != sceneH) {
            sceneFbo?.release()
            bloomA?.release()
            bloomB?.release()
            sceneW = w; sceneH = h
            sceneFbo = FboTarget(w, h, withDepth = true)
            val bw = (w / 4).coerceAtLeast(120)
            val bh = (h / 4).coerceAtLeast(72)
            bloomA = FboTarget(bw, bh, withDepth = false)
            bloomB = FboTarget(bw, bh, withDepth = false)
        }
        val okS = sceneFbo?.initIfNeeded() == true
        val okA = bloomA?.initIfNeeded() == true
        val okB = bloomB?.initIfNeeded() == true
        return okS && okA && okB
    }

    fun beginShadowPass(strength: Float): Boolean {
        if (!initIfNeeded() || !shadowFbo.ready) return false
        shadowFbo.bind()
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(shadowProg)
        GLES20.glUniform1f(shAlpha, strength.coerceIn(0.1f, 0.72f))
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        return true
    }

    fun drawShadowMeshNode(node: MeshNode, lightVp: FloatArray, parentWorld: FloatArray, mvpScratch: FloatArray) {
        if (!node.visible) return
        val world = FloatArray(16)
        val tmp = FloatArray(16)
        Matrix.setIdentityM(tmp, 0)
        Matrix.translateM(tmp, 0, node.localOffset[0], node.localOffset[1], node.localOffset[2])
        if (node.dynamicRotY + node.baseRotationY != 0f) Matrix.rotateM(tmp, 0, node.dynamicRotY + node.baseRotationY, 0f, 1f, 0f)
        if (node.dynamicRotX != 0f) Matrix.rotateM(tmp, 0, node.dynamicRotX, 1f, 0f, 0f)
        if (node.dynamicRotZ != 0f) Matrix.rotateM(tmp, 0, node.dynamicRotZ, 0f, 0f, 1f)
        if (node.dynamicScaleY != 1f) Matrix.scaleM(tmp, 0, 1f, node.dynamicScaleY, 1f)
        Matrix.multiplyMM(tmp, 0, tmp, 0, node.localMatrix, 0)
        Matrix.multiplyMM(world, 0, parentWorld, 0, tmp, 0)

        val mesh = node.mesh
        if (mesh != null && mesh.emissive < 0.7f && mesh.alpha > 0.8f && node.name != "cabin_dash") {
            Matrix.multiplyMM(mvpScratch, 0, lightVp, 0, world, 0)
            GLES20.glUniformMatrix4fv(shMvp, 1, false, mvpScratch, 0)
            mesh.drawPositionOnly(shPos)
        }
        if (node.name == "cabin_dash") return
        for (c in node.children) {
            drawShadowMeshNode(c, lightVp, world, mvpScratch)
        }
    }

    fun endShadowPass() {
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
    }

    fun bindSceneFbo(): Boolean {
        val f = sceneFbo ?: return false
        if (!f.ready) return false
        f.bind()
        return true
    }

    fun compositeToScreen(
        surfaceW: Int,
        surfaceH: Int,
        bloomEnabled: Boolean,
        bloomStrength: Float,
        bloomThreshold: Float,
        motionBlurDirX: Float,
        motionBlurDirY: Float,
        radialBlur: Float,
        exposure: Float
    ) {
        val scene = sceneFbo ?: return
        val bA = bloomA ?: return
        val bB = bloomB ?: return

        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)

        if (bloomEnabled && bloomStrength > 0.01f) {
            // 1. Bright-pass extract -> bloomA
            bA.bind()
            GLES20.glUseProgram(brightProg)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, scene.texId)
            GLES20.glUniform1i(brTex, 0)
            GLES20.glUniform1f(brThresh, bloomThreshold)
            drawQuad(brPos)

            // 2. Separable Horizontal Gaussian Blur bloomA -> bloomB
            bB.bind()
            GLES20.glUseProgram(blurProg)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bA.texId)
            GLES20.glUniform1i(blTex, 0)
            GLES20.glUniform2f(blDir, 1.85f / bA.width.toFloat(), 0f)
            drawQuad(blPos)

            // 3. Separable Vertical Gaussian Blur bloomB -> bloomA
            bA.bind()
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bB.texId)
            GLES20.glUniform2f(blDir, 0f, 1.85f / bA.height.toFloat())
            drawQuad(blPos)
        }

        // 4. Final Screen Composite: Motion Blur + Additive Bloom + ACES Filmic Tone Mapping
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glViewport(0, 0, surfaceW, surfaceH)
        GLES20.glUseProgram(compProg)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, scene.texId)
        GLES20.glUniform1i(cScene, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bA.texId)
        GLES20.glUniform1i(cBloom, 1)

        GLES20.glUniform1f(cBloomStr, if (bloomEnabled) bloomStrength else 0f)
        GLES20.glUniform2f(cBlurVec, motionBlurDirX, motionBlurDirY)
        GLES20.glUniform1f(cRadialBlur, radialBlur)
        GLES20.glUniform1f(cExposure, exposure)
        drawQuad(cPos)

        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    }

    private fun drawQuad(posAttr: Int) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, quadVbo)
        GLES20.glEnableVertexAttribArray(posAttr)
        GLES20.glVertexAttribPointer(posAttr, 2, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun link(vsSrc: String, fsSrc: String): Int {
        val vs = compile(GLES20.GL_VERTEX_SHADER, vsSrc)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, fsSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val ok = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, ok, 0)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        if (ok[0] == 0) {
            val err = GLES20.glGetProgramInfoLog(prog)
            GLES20.glDeleteProgram(prog)
            throw RuntimeException("PostProcess link error: $err")
        }
        return prog
    }

    private fun compile(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        val ok = IntArray(1)
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) {
            val err = GLES20.glGetShaderInfoLog(s)
            GLES20.glDeleteShader(s)
            throw RuntimeException("PostProcess compile error: $err")
        }
        return s
    }

    fun release() {
        shadowFbo.release()
        planarFbo.release()
        sceneFbo?.release()
        bloomA?.release()
        bloomB?.release()
        if (quadVbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(quadVbo), 0); quadVbo = 0 }
        if (shadowProg != 0) { GLES20.glDeleteProgram(shadowProg); shadowProg = 0 }
        if (brightProg != 0) { GLES20.glDeleteProgram(brightProg); brightProg = 0 }
        if (blurProg != 0) { GLES20.glDeleteProgram(blurProg); blurProg = 0 }
        if (compProg != 0) { GLES20.glDeleteProgram(compProg); compProg = 0 }
        initialized = false
    }

    companion object {
        private const val SHADOW_VS = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            void main() {
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val SHADOW_FS = """
            precision mediump float;
            uniform float uShadowAlpha;
            void main() {
                gl_FragColor = vec4(uShadowAlpha, 0.0, 0.0, uShadowAlpha);
            }
        """

        private const val QUAD_VS = """
            attribute vec2 aPos;
            varying vec2 vUv;
            void main() {
                vUv = aPos * 0.5 + 0.5;
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
        """

        private const val BRIGHT_FS = """
            precision mediump float;
            uniform sampler2D uTex;
            uniform float uThreshold;
            varying vec2 vUv;
            void main() {
                vec3 c = texture2D(uTex, vUv).rgb;
                float luma = dot(c, vec3(0.2126, 0.7152, 0.0722));
                float soft = smoothstep(uThreshold - 0.14, uThreshold + 0.18, luma);
                gl_FragColor = vec4(c * soft, 1.0);
            }
        """

        private const val BLUR_FS = """
            precision mediump float;
            uniform sampler2D uTex;
            uniform vec2 uDirection;
            varying vec2 vUv;
            void main() {
                vec3 sum = texture2D(uTex, vUv).rgb * 0.227027;
                sum += texture2D(uTex, vUv + uDirection * 1.3846).rgb * 0.316216;
                sum += texture2D(uTex, vUv - uDirection * 1.3846).rgb * 0.316216;
                sum += texture2D(uTex, vUv + uDirection * 3.2307).rgb * 0.070270;
                sum += texture2D(uTex, vUv - uDirection * 3.2307).rgb * 0.070270;
                gl_FragColor = vec4(sum, 1.0);
            }
        """

        private const val COMPOSITE_FS = """
            precision mediump float;
            uniform sampler2D uScene;
            uniform sampler2D uBloom;
            uniform float uBloomStrength;
            uniform vec2 uBlurDir;
            uniform float uRadialBlur;
            uniform float uExposure;
            varying vec2 vUv;

            vec3 acesFilm(vec3 x) {
                float a = 2.51;
                float b = 0.03;
                float c = 2.43;
                float d = 0.59;
                float e = 0.14;
                return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
            }

            void main() {
                vec2 center = vec2(0.5, 0.5);
                vec2 toEdge = vUv - center;
                float edgeDist = length(toEdge);
                vec2 vel = uBlurDir + toEdge * uRadialBlur * smoothstep(0.18, 0.85, edgeDist);
                float mag = length(vel);

                vec3 col;
                if (mag > 0.0005) {
                    // 5-tap velocity + speed-scaled radial motion blur
                    col  = texture2D(uScene, clamp(vUv - vel * 2.0, 0.002, 0.998)).rgb * 0.14;
                    col += texture2D(uScene, clamp(vUv - vel * 1.0, 0.002, 0.998)).rgb * 0.22;
                    col += texture2D(uScene, vUv).rgb * 0.28;
                    col += texture2D(uScene, clamp(vUv + vel * 1.0, 0.002, 0.998)).rgb * 0.22;
                    col += texture2D(uScene, clamp(vUv + vel * 2.0, 0.002, 0.998)).rgb * 0.14;
                } else {
                    col = texture2D(uScene, vUv).rgb;
                }

                // Additive HDR Bloom glow
                vec3 bloom = texture2D(uBloom, vUv).rgb * uBloomStrength;
                col += bloom;

                // Subtle cinema exposure & ACES filmic tone mapping
                col = acesFilm(col * uExposure);

                // Very subtle warm/cool vignette framing the highway vista
                float vig = 1.0 - smoothstep(0.52, 0.98, edgeDist) * 0.18;
                col *= vig;

                gl_FragColor = vec4(col, 1.0);
            }
        """
    }
}
