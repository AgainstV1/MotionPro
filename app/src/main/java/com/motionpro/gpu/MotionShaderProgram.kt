package com.motionpro.gpu

import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLUtils

/**
 * MotionPro GLSL ES 2.0 shader program matching EditPro's grading & 3D directional lighting,
 * extended with real-time AE Motion FX passes: Whip Blur, Radial Zoom Blur, RGB Split,
 * Digital Glitch Slice, and Flash Bloom.
 */
class MotionShaderProgram {

    val programId: Int
    val aPosition: Int
    val aTexCoord: Int
    val aNormal: Int
    val uMvpMatrix: Int
    val uTexture: Int
    val uBrightness: Int
    val uContrast: Int
    val uSaturation: Int
    val uTemperature: Int
    val uVignette: Int
    val uOpacity: Int
    val uUseLighting: Int
    val uUseFlatColor: Int
    val uFlatColor: Int
    val uWhipBlur: Int
    val uZoomBlur: Int
    val uRgbSplit: Int
    val uGlitch: Int
    val uFlashBloom: Int
    val uTime: Int

    init {
        val vs = compile(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val status = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            val info = GLES20.glGetProgramInfoLog(prog)
            GLES20.glDeleteProgram(prog)
            GLES20.glDeleteShader(vs)
            GLES20.glDeleteShader(fs)
            error("GLSL link failed: $info")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        programId = prog

        aPosition = GLES20.glGetAttribLocation(prog, "aPosition")
        aTexCoord = GLES20.glGetAttribLocation(prog, "aTexCoord")
        aNormal = GLES20.glGetAttribLocation(prog, "aNormal")
        uMvpMatrix = GLES20.glGetUniformLocation(prog, "uMvpMatrix")
        uTexture = GLES20.glGetUniformLocation(prog, "uTexture")
        uBrightness = GLES20.glGetUniformLocation(prog, "uBrightness")
        uContrast = GLES20.glGetUniformLocation(prog, "uContrast")
        uSaturation = GLES20.glGetUniformLocation(prog, "uSaturation")
        uTemperature = GLES20.glGetUniformLocation(prog, "uTemperature")
        uVignette = GLES20.glGetUniformLocation(prog, "uVignette")
        uOpacity = GLES20.glGetUniformLocation(prog, "uOpacity")
        uUseLighting = GLES20.glGetUniformLocation(prog, "uUseLighting")
        uUseFlatColor = GLES20.glGetUniformLocation(prog, "uUseFlatColor")
        uFlatColor = GLES20.glGetUniformLocation(prog, "uFlatColor")
        uWhipBlur = GLES20.glGetUniformLocation(prog, "uWhipBlur")
        uZoomBlur = GLES20.glGetUniformLocation(prog, "uZoomBlur")
        uRgbSplit = GLES20.glGetUniformLocation(prog, "uRgbSplit")
        uGlitch = GLES20.glGetUniformLocation(prog, "uGlitch")
        uFlashBloom = GLES20.glGetUniformLocation(prog, "uFlashBloom")
        uTime = GLES20.glGetUniformLocation(prog, "uTime")
    }

    fun use() { GLES20.glUseProgram(programId) }

    fun applyUniforms(u: GpuMath.RenderUniforms) {
        GLES20.glUniform1f(uBrightness, u.brightness)
        GLES20.glUniform1f(uContrast, u.contrast)
        GLES20.glUniform1f(uSaturation, u.saturation)
        GLES20.glUniform1f(uTemperature, u.temperature)
        GLES20.glUniform1f(uVignette, u.vignette)
        GLES20.glUniform1f(uOpacity, u.opacity)
        GLES20.glUniform1f(uWhipBlur, u.whipBlur)
        GLES20.glUniform1f(uZoomBlur, u.zoomBlur)
        GLES20.glUniform1f(uRgbSplit, u.rgbSplit)
        GLES20.glUniform1f(uGlitch, u.glitch)
        GLES20.glUniform1f(uFlashBloom, u.flashBloom)
        GLES20.glUniform1f(uTime, u.timeSec)
    }

    fun release() { GLES20.glDeleteProgram(programId) }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec3 aPosition;
            attribute vec2 aTexCoord;
            attribute vec3 aNormal;
            uniform mat4 uMvpMatrix;
            varying vec2 vTexCoord;
            varying vec3 vNormal;
            void main() {
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
                vTexCoord = aTexCoord;
                vNormal = aNormal;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 vTexCoord;
            varying vec3 vNormal;
            uniform sampler2D uTexture;
            uniform float uBrightness;
            uniform float uContrast;
            uniform float uSaturation;
            uniform float uTemperature;
            uniform float uVignette;
            uniform float uOpacity;
            uniform float uUseLighting;
            uniform float uUseFlatColor;
            uniform vec4 uFlatColor;
            uniform float uWhipBlur;
            uniform float uZoomBlur;
            uniform float uRgbSplit;
            uniform float uGlitch;
            uniform float uFlashBloom;
            uniform float uTime;

            float hash12(vec2 p) {
                return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
            }

            vec3 sampleWithFx(vec2 uv) {
                vec2 sUv = uv;
                // Digital Glitch slice displacement
                if (uGlitch > 0.01) {
                    float band = floor(sUv.y * 18.0);
                    float rnd = hash12(vec2(band, floor(uTime * 22.0)));
                    if (rnd > 0.62) {
                        sUv.x += (rnd - 0.81) * 0.14 * uGlitch;
                    }
                }
                sUv = clamp(sUv, 0.002, 0.998);

                vec3 col = texture2D(uTexture, sUv).rgb;

                // Whip horizontal directional motion blur
                if (uWhipBlur > 0.01) {
                    float stepX = uWhipBlur * 0.022;
                    vec3 acc = col * 0.28;
                    acc += texture2D(uTexture, clamp(sUv + vec2(stepX, 0.0), 0.002, 0.998)).rgb * 0.22;
                    acc += texture2D(uTexture, clamp(sUv - vec2(stepX, 0.0), 0.002, 0.998)).rgb * 0.22;
                    acc += texture2D(uTexture, clamp(sUv + vec2(stepX * 2.1, 0.0), 0.002, 0.998)).rgb * 0.14;
                    acc += texture2D(uTexture, clamp(sUv - vec2(stepX * 2.1, 0.0), 0.002, 0.998)).rgb * 0.14;
                    col = acc;
                }

                // Radial Zoom Blur from center
                if (uZoomBlur > 0.01) {
                    vec2 dir = sUv - vec2(0.5);
                    vec3 acc = col * 0.30;
                    float z = uZoomBlur * 0.09;
                    acc += texture2D(uTexture, clamp(sUv - dir * z * 0.6, 0.002, 0.998)).rgb * 0.22;
                    acc += texture2D(uTexture, clamp(sUv - dir * z * 1.2, 0.002, 0.998)).rgb * 0.18;
                    acc += texture2D(uTexture, clamp(sUv - dir * z * 1.8, 0.002, 0.998)).rgb * 0.15;
                    acc += texture2D(uTexture, clamp(sUv - dir * z * 2.4, 0.002, 0.998)).rgb * 0.15;
                    col = acc;
                }

                // RGB Split / Chromatic Aberration
                if (uRgbSplit > 0.01) {
                    float shift = uRgbSplit * 0.022;
                    float r = texture2D(uTexture, clamp(sUv + vec2(shift, 0.0), 0.002, 0.998)).r;
                    float b = texture2D(uTexture, clamp(sUv - vec2(shift, 0.0), 0.002, 0.998)).b;
                    col = vec3(mix(col.r, r, 0.85), col.g, mix(col.b, b, 0.85));
                }

                return col;
            }

            void main() {
                vec4 base = (uUseFlatColor > 0.5)
                    ? uFlatColor
                    : vec4(sampleWithFx(vTexCoord), 1.0);
                vec3 col = base.rgb;

                // Brightness & contrast matching EditPro
                col = (col - 0.5) * uContrast + 0.5;
                col *= uBrightness;

                // Saturation (Rec.709)
                float luma = dot(col, vec3(0.2126, 0.7152, 0.0722));
                col = mix(vec3(luma), col, uSaturation);

                // Temperature
                col.r += uTemperature * 0.16;
                col.b -= uTemperature * 0.16;

                // Flash bloom glow
                if (uFlashBloom > 0.01) {
                    float glow = smoothstep(0.25, 1.0, luma) * 0.55 + 0.45;
                    col += vec3(1.0, 0.97, 0.94) * glow * uFlashBloom * 0.75;
                }

                // Subtle directional lighting for 3D primitives
                if (uUseLighting > 0.5) {
                    vec3 lightDir = normalize(vec3(0.35, 0.45, 1.0));
                    float ndl = max(abs(dot(normalize(vNormal), lightDir)), 0.35);
                    col *= mix(0.72, 1.06, ndl);
                }

                // Vignette
                if (uVignette > 0.001) {
                    float dist = distance(vTexCoord, vec2(0.5, 0.5));
                    float vig = smoothstep(0.32, 0.85, dist) * uVignette * 0.82;
                    col *= (1.0 - vig);
                }

                gl_FragColor = vec4(clamp(col, 0.0, 1.0), base.a * uOpacity);
            }
        """

        private fun compile(type: Int, src: String): Int {
            val s = GLES20.glCreateShader(type)
            GLES20.glShaderSource(s, src)
            GLES20.glCompileShader(s)
            val status = IntArray(1)
            GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, status, 0)
            if (status[0] == 0) {
                val log = GLES20.glGetShaderInfoLog(s)
                GLES20.glDeleteShader(s)
                error("GLSL compile error: $log")
            }
            return s
        }

        fun createTexture2D(): Int {
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            val id = ids[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            return id
        }

        fun uploadBitmap(textureId: Int, bmp: Bitmap) {
            if (bmp.isRecycled) return
            val safe = if (bmp.config == Bitmap.Config.ARGB_8888) bmp else bmp.copy(Bitmap.Config.ARGB_8888, false) ?: bmp
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, safe, 0)
            if (safe !== bmp) safe.recycle()
        }
    }
}
