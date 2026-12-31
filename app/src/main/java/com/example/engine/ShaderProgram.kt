package com.example.engine

import android.opengl.GLES20
import android.util.Log

/**
 * Full OpenGL ES 2.0 Physically Based Rendering (PBR) shader featuring:
 * 1. PBR Albedo detail textures
 * 2. Tangent-space Normal Mapping (extension-free world/object tangent frame)
 * 3. HDRI Equirectangular Environment Lighting & IBL reflection
 * 4. 9-Tap PCF Soft Shadow Mapping via light-space orthographic FBO
 * 5. Dual-Lobe Automotive Clearcoat Paint (GGX + Fresnel coat)
 * 6. Roughness Map modulation (metallic/dielectric energy conservation)
 * 7. Planar Reflection sampling on wet asphalt puddles & river water
 * 8. Height-Layered Volumetric Fog with Mie sun forward-scattering
 * 9. Emissive HDR headroom driving the offscreen Bloom post-process pass
 */
class ShaderProgram {
    val programId: Int

    val uMvp: Int
    val uModel: Int
    val uLightSpaceVp: Int
    val uCamPos: Int
    val uLightDir: Int
    val uLightColor: Int
    val uSkyColor: Int
    val uGroundColor: Int
    val uFogColor: Int
    val uFogDensity: Int
    val uColor: Int
    val uUseVertexColor: Int
    val uUseTexture: Int
    val uEmissive: Int
    val uAlpha: Int
    val uWetness: Int
    val uTime: Int
    val uViewportSize: Int
    val uVolFogStrength: Int

    // Headlights
    val uHeadlightPos: Int
    val uHeadlightDir: Int
    val uHeadlightStrength: Int

    // PBR material uniforms
    val uMetallic: Int
    val uRoughness: Int
    val uClearcoat: Int
    val uClearcoatRough: Int
    val uNormalStrength: Int
    val uUvScale: Int
    val uDetailStrength: Int
    val uIsWater: Int

    // Feature toggles
    val uShadowEnabled: Int
    val uPlanarEnabled: Int
    val uHdriStrength: Int

    // Samplers (texture units 0..5, well within GLES 2.0 min 8)
    val uTexture: Int
    val uNormalMap: Int
    val uRoughnessMap: Int
    val uHdriMap: Int
    val uShadowMap: Int
    val uPlanarReflMap: Int

    val aPos: Int
    val aNormal: Int
    val aColor: Int
    val aUv: Int

    init {
        val vs = compile(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram()
        GLES20.glAttachShader(programId, vs)
        GLES20.glAttachShader(programId, fs)
        GLES20.glLinkProgram(programId)
        val linked = IntArray(1)
        GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, linked, 0)
        if (linked[0] == 0) {
            val err = GLES20.glGetProgramInfoLog(programId)
            GLES20.glDeleteProgram(programId)
            throw RuntimeException("Shader link failed: $err")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)

        uMvp = loc("uMvp")
        uModel = loc("uModel")
        uLightSpaceVp = loc("uLightSpaceVp")
        uCamPos = loc("uCamPos")
        uLightDir = loc("uLightDir")
        uLightColor = loc("uLightColor")
        uSkyColor = loc("uSkyColor")
        uGroundColor = loc("uGroundColor")
        uFogColor = loc("uFogColor")
        uFogDensity = loc("uFogDensity")
        uColor = loc("uColor")
        uUseVertexColor = loc("uUseVertexColor")
        uUseTexture = loc("uUseTexture")
        uEmissive = loc("uEmissive")
        uAlpha = loc("uAlpha")
        uWetness = loc("uWetness")
        uTime = loc("uTime")
        uViewportSize = loc("uViewportSize")
        uVolFogStrength = loc("uVolFogStrength")

        uHeadlightPos = loc("uHeadlightPos")
        uHeadlightDir = loc("uHeadlightDir")
        uHeadlightStrength = loc("uHeadlightStrength")

        uMetallic = loc("uMetallic")
        uRoughness = loc("uRoughness")
        uClearcoat = loc("uClearcoat")
        uClearcoatRough = loc("uClearcoatRough")
        uNormalStrength = loc("uNormalStrength")
        uUvScale = loc("uUvScale")
        uDetailStrength = loc("uDetailStrength")
        uIsWater = loc("uIsWater")

        uShadowEnabled = loc("uShadowEnabled")
        uPlanarEnabled = loc("uPlanarEnabled")
        uHdriStrength = loc("uHdriStrength")

        uTexture = loc("uTexture")
        uNormalMap = loc("uNormalMap")
        uRoughnessMap = loc("uRoughnessMap")
        uHdriMap = loc("uHdriMap")
        uShadowMap = loc("uShadowMap")
        uPlanarReflMap = loc("uPlanarReflMap")

        aPos = GLES20.glGetAttribLocation(programId, "aPos")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aColor = GLES20.glGetAttribLocation(programId, "aColor")
        aUv = GLES20.glGetAttribLocation(programId, "aUv")
    }

    private fun loc(name: String): Int = GLES20.glGetUniformLocation(programId, name)

    fun use() {
        GLES20.glUseProgram(programId)
        GLES20.glUniform1i(uTexture, 0)
        GLES20.glUniform1i(uNormalMap, 1)
        GLES20.glUniform1i(uRoughnessMap, 2)
        GLES20.glUniform1i(uHdriMap, 3)
        GLES20.glUniform1i(uShadowMap, 4)
        GLES20.glUniform1i(uPlanarReflMap, 5)
    }

    fun release() {
        GLES20.glDeleteProgram(programId)
    }

    private fun compile(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val err = GLES20.glGetShaderInfoLog(shader)
            Log.e("ShaderProgram", "Compile error: $err")
            GLES20.glDeleteShader(shader)
            throw RuntimeException("Shader compile failed: $err")
        }
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            uniform mat4 uLightSpaceVp;

            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            attribute vec2 aUv;

            varying vec3 vWorldPos;
            varying vec3 vObjPos;
            varying vec3 vWorldNormal;
            varying vec3 vObjNormal;
            varying vec3 vColor;
            varying vec2 vUv;
            varying float vDist;
            varying vec4 vLightSpacePos;

            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vObjPos = aPos;
                vObjNormal = normalize(aNormal);
                vWorldNormal = normalize(mat3(uModel) * aNormal);
                vColor = aColor;
                vUv = aUv;
                vLightSpacePos = uLightSpaceVp * worldPos;
                vec4 clipPos = uMvp * vec4(aPos, 1.0);
                vDist = length(clipPos.xyz);
                gl_Position = clipPos;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;

            const float PI = 3.14159265;

            uniform vec3 uCamPos;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform vec3 uSkyColor;
            uniform vec3 uGroundColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uColor;
            uniform float uUseVertexColor;
            uniform float uUseTexture;
            uniform float uEmissive;
            uniform float uAlpha;
            uniform float uWetness;
            uniform float uTime;
            uniform vec2 uViewportSize;
            uniform float uVolFogStrength;

            uniform vec3 uHeadlightPos;
            uniform vec3 uHeadlightDir;
            uniform float uHeadlightStrength;

            uniform float uMetallic;
            uniform float uRoughness;
            uniform float uClearcoat;
            uniform float uClearcoatRough;
            uniform float uNormalStrength;
            uniform float uUvScale;
            uniform float uDetailStrength;
            uniform float uIsWater;

            uniform float uShadowEnabled;
            uniform float uPlanarEnabled;
            uniform float uHdriStrength;

            uniform sampler2D uTexture;
            uniform sampler2D uNormalMap;
            uniform sampler2D uRoughnessMap;
            uniform sampler2D uHdriMap;
            uniform sampler2D uShadowMap;
            uniform sampler2D uPlanarReflMap;

            varying vec3 vWorldPos;
            varying vec3 vObjPos;
            varying vec3 vWorldNormal;
            varying vec3 vObjNormal;
            varying vec3 vColor;
            varying vec2 vUv;
            varying float vDist;
            varying vec4 vLightSpacePos;

            vec2 computeBoxUv(vec3 p, vec3 n) {
                vec3 an = abs(n);
                if (an.y >= an.x && an.y >= an.z) {
                    return p.xz * uUvScale;
                } else if (an.x >= an.z) {
                    return p.zy * uUvScale;
                }
                return p.xy * uUvScale;
            }

            vec3 fresnelSchlick(float cosTheta, vec3 F0) {
                return F0 + (1.0 - F0) * pow(clamp(1.0 - cosTheta, 0.0001, 1.0), 5.0);
            }

            float distributionGGX(float ndh, float rough) {
                float a = rough * rough;
                float a2 = a * a;
                float denom = (ndh * ndh * (a2 - 1.0) + 1.0);
                return a2 / max(PI * denom * denom, 0.0005);
            }

            vec3 sampleHdri(vec3 dir) {
                float u = atan(dir.z, dir.x) / (2.0 * PI) + 0.5;
                float v = clamp(0.5 - asin(clamp(dir.y, -0.999, 0.999)) / PI, 0.01, 0.99);
                vec3 h = texture2D(uHdriMap, vec2(u, v)).rgb;
                float hemi = clamp(dir.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 tint = mix(uGroundColor * 1.15, uSkyColor * 1.32, hemi);
                return h * tint;
            }

            float sampleSoftShadow(float ndl) {
                if (uShadowEnabled < 0.5 || ndl <= 0.02) return 1.0;
                vec3 ndc = vLightSpacePos.xyz / max(vLightSpacePos.w, 0.0001);
                vec2 uv = ndc.xy * 0.5 + 0.5;
                if (uv.x < 0.02 || uv.x > 0.98 || uv.y < 0.02 || uv.y > 0.98) return 1.0;

                // Soft edge fade near shadow frustum bounds
                float edge = smoothstep(0.02, 0.14, uv.x) * smoothstep(0.02, 0.14, 1.0 - uv.x)
                           * smoothstep(0.02, 0.14, uv.y) * smoothstep(0.02, 0.14, 1.0 - uv.y);

                // 9-tap Gaussian-weighted PCF penumbra blur
                float texel = 0.0038;
                float occ = 0.0;
                occ += texture2D(uShadowMap, uv).r * 0.22;
                occ += texture2D(uShadowMap, uv + vec2(texel, 0.0)).r * 0.12;
                occ += texture2D(uShadowMap, uv - vec2(texel, 0.0)).r * 0.12;
                occ += texture2D(uShadowMap, uv + vec2(0.0, texel)).r * 0.12;
                occ += texture2D(uShadowMap, uv - vec2(0.0, texel)).r * 0.12;
                occ += texture2D(uShadowMap, uv + vec2(texel, texel)).r * 0.075;
                occ += texture2D(uShadowMap, uv + vec2(-texel, texel)).r * 0.075;
                occ += texture2D(uShadowMap, uv + vec2(texel, -texel)).r * 0.075;
                occ += texture2D(uShadowMap, uv + vec2(-texel, -texel)).r * 0.075;
                return 1.0 - clamp(occ, 0.0, 0.62) * edge;
            }

            void main() {
                vec3 baseN = normalize(vWorldNormal);
                vec3 V = normalize(uCamPos - vWorldPos);
                vec3 L = normalize(uLightDir);

                // Triplanar / box-projected seamless UVs for PBR procedural maps
                vec2 pbrUv = (uUseTexture > 0.5) ? vUv : computeBoxUv(vObjPos, vObjNormal);
                if (uIsWater > 0.5) {
                    pbrUv += vec2(uTime * 0.035, uTime * 0.018);
                }

                // 1. PBR Albedo & Detail Map
                vec3 baseCol = mix(uColor, vColor, uUseVertexColor);
                if (uUseTexture > 0.5) {
                    // Explicit bitmap (Live dashboard gauges / FBO mirrors / GLB texture)
                    baseCol *= texture2D(uTexture, vUv).rgb;
                } else {
                    float det = texture2D(uTexture, pbrUv).r;
                    baseCol *= mix(1.0, det, uDetailStrength);
                }

                // 2. Normal Map perturbation using extension-free tangent frame
                vec3 n = baseN;
                if (uUseTexture < 0.5 && uNormalStrength > 0.02) {
                    vec3 upRef = abs(baseN.y) < 0.92 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0);
                    vec3 T = normalize(cross(upRef, baseN));
                    vec3 B = normalize(cross(baseN, T));
                    vec3 mapN = texture2D(uNormalMap, pbrUv).xyz * 2.0 - 1.0;
                    if (uIsWater > 0.5) {
                        vec3 mapN2 = texture2D(uNormalMap, pbrUv * 1.7 - vec2(uTime * 0.025, 0.0)).xyz * 2.0 - 1.0;
                        mapN = normalize(mapN + mapN2);
                    }
                    n = normalize(mix(baseN, normalize(T * mapN.x + B * mapN.y + baseN * mapN.z), clamp(uNormalStrength, 0.0, 1.0)));
                }

                // 3. Wet road / rain sheen mask & Roughness Map
                float upward = clamp(baseN.y, 0.0, 1.0);
                float wetMask = (uUseTexture < 0.5) ? (uWetness * upward * (1.0 - uEmissive) * (1.0 - uClearcoat * 0.65)) : 0.0;
                baseCol *= (1.0 - wetMask * 0.24);

                float texRough = (uUseTexture < 0.5) ? texture2D(uRoughnessMap, pbrUv).r : 1.0;
                float rough = clamp(uRoughness * texRough, 0.04, 1.0);
                rough = mix(rough, 0.14, wetMask * 0.85);
                float metallic = clamp(uMetallic, 0.0, 1.0);

                // 4. Direct Cook-Torrance PBR + Clearcoat Dual-Lobe Specular
                float ndl = max(dot(n, L), 0.0);
                float ndv = max(dot(n, V), 0.02);
                vec3 H = normalize(L + V);
                float ndh = max(dot(n, H), 0.0);
                float vdh = max(dot(V, H), 0.0);

                float shadow = sampleSoftShadow(ndl);

                vec3 F0 = mix(vec3(0.04), baseCol, metallic);
                vec3 F = fresnelSchlick(vdh, F0);
                float D = distributionGGX(ndh, rough);
                float G = (ndv * ndl) / max(ndv * ndl + rough * 0.25, 0.04);
                vec3 specBase = (D * G * F) / max(4.0 * ndv * ndl, 0.05);
                specBase = min(specBase, vec3(3.2)); // avoid fireflies

                // 5. Clearcoat Paint second glossy dielectric specular lobe
                float coatSpec = 0.0;
                float coatFresnel = 0.0;
                if (uClearcoat > 0.02 && uUseTexture < 0.5) {
                    float cRough = clamp(uClearcoatRough, 0.03, 0.5);
                    float Dc = distributionGGX(ndh, cRough);
                    coatFresnel = (0.04 + 0.96 * pow(clamp(1.0 - ndv, 0.0001, 1.0), 5.0)) * uClearcoat;
                    coatSpec = min(Dc * coatFresnel * 0.38, 3.8);
                }

                // Energy-conserving diffuse + shadow
                vec3 kD = (vec3(1.0) - F) * (1.0 - metallic);
                vec3 diffuse = kD * baseCol / PI * (PI * 0.88);
                vec3 directLight = (diffuse + specBase * 0.95 + vec3(coatSpec)) * uLightColor * ndl * shadow;

                // 6. HDRI Environment Lighting (Diffuse Irradiance + Glossy Specular Reflection)
                float hemi = clamp(n.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 ambIr = mix(uGroundColor, uSkyColor, hemi);
                vec3 R = reflect(-V, n);
                vec3 hdriSpec = sampleHdri(R) * uHdriStrength;
                vec3 Fview = fresnelSchlick(ndv, F0);
                float envSmooth = (1.0 - rough * 0.82);
                vec3 iblDiff = baseCol * (1.0 - metallic * 0.65) * ambIr * (0.86 + 0.14 * shadow);
                vec3 iblSpec = hdriSpec * (Fview * envSmooth * 1.15 + coatFresnel * 1.35 + wetMask * 0.42);
                vec3 lit = iblDiff + iblSpec + directLight;

                // 7. Planar Reflection pass on river water & wet puddles/roads
                if (uPlanarEnabled > 0.5 && (uIsWater > 0.5 || wetMask > 0.12)) {
                    vec2 screenUv = gl_FragCoord.xy / max(uViewportSize, vec2(1.0));
                    vec2 ripple = n.xz * (uIsWater > 0.5 ? 0.032 : 0.012);
                    vec2 rUv = clamp(vec2(1.0 - screenUv.x, 1.0 - screenUv.y) + ripple, vec2(0.01), vec2(0.99));
                    vec3 reflCol = texture2D(uPlanarReflMap, rUv).rgb;
                    float fres = 0.08 + 0.82 * pow(clamp(1.0 - ndv, 0.0, 1.0), 3.6);
                    float reflAmt = (uIsWater > 0.5) ? clamp(fres * 0.85, 0.18, 0.78) : clamp(fres * wetMask * 0.58, 0.0, 0.45);
                    lit = mix(lit, reflCol * 1.08, reflAmt);
                }

                // Dynamic truck headlight spotlight cone (extra bright sheen on wet asphalt!)
                if (uHeadlightStrength > 0.01 && uUseTexture < 0.5) {
                    vec3 toFrag = vWorldPos - uHeadlightPos;
                    float dist = length(toFrag);
                    if (dist < 82.0 && dist > 1.0) {
                        vec3 dir = toFrag / dist;
                        float cone = dot(dir, normalize(uHeadlightDir));
                        float spot = smoothstep(0.75, 0.96, cone);
                        float atten = 1.0 - (dist / 82.0);
                        float wetBoost = 1.0 + wetMask * 0.65;
                        vec3 hlTint = vec3(1.0, 0.94, 0.76);
                        lit += baseCol * hlTint * spot * atten * atten * uHeadlightStrength * wetBoost;
                        // Specular glint from headlights hitting wet/clearcoated surfaces
                        float hlSpec = pow(max(dot(reflect(dir, n), V), 0.0), mix(10.0, 48.0, 1.0 - rough));
                        lit += hlTint * hlSpec * spot * atten * uHeadlightStrength * (wetMask * 0.45 + uClearcoat * 0.25);
                    }
                }

                // 9. Emissive HDR boost for glowing lights (DRLs, roof lamps, beacons) -> drives Bloom!
                // Keep explicit textured quads (live gauges & FBO rearview mirrors) sharp without glare blowout.
                if (uEmissive > 0.01) {
                    float emBoost = (uUseTexture > 0.5) ? 0.92 : (1.05 + uEmissive * 0.85);
                    vec3 emCol = baseCol * emBoost;
                    lit = mix(lit, emCol, clamp(uEmissive, 0.0, 1.0));
                }

                // 8. Volumetric Height-Layered Fog + Mie Sun Forward Scattering
                float expDistFog = 1.0 - exp(-uFogDensity * vDist * vDist * 0.000018);
                float heightFactor = exp(-max(vWorldPos.y - 4.0, 0.0) * 0.018);
                float volFog = clamp(expDistFog * (0.68 + 0.52 * heightFactor * uVolFogStrength), 0.0, 1.0);
                // Mie forward scattering glow looking toward sun/moon through valley haze
                float sunAlign = max(dot(-V, L), 0.0001);
                float mieScatter = pow(sunAlign, 6.0) * (0.28 + 0.42 * uFogDensity) * uVolFogStrength * (1.0 - uEmissive * 0.8);
                vec3 fogHue = uFogColor + uLightColor * mieScatter * 0.62;
                vec3 finalCol = mix(lit, fogHue, volFog * (1.0 - uEmissive * 0.72));

                gl_FragColor = vec4(finalCol, uAlpha);
            }
        """
    }
}
