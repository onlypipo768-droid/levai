package com.example.fps3d

import android.opengl.GLES20
import android.util.Log

/**
 * Ultra-fast GLSL ES 1.00 shaders tuned for locked 60 FPS on budget GPUs (Realme C55 / Mali-G52).
 * Zero expensive pow()/exp() fog loops on the gray arena; clean crisp directional + ambient light
 * with optional lightweight specular/rim glow for the mythic 3D weapons.
 */
object FpsShaders {

    private const val TAG = "FpsShaders"

    private const val LIT_VERTEX = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec2 aUV;
        attribute vec4 aColor;
        varying vec3 vNormal;
        varying vec2 vUV;
        varying vec4 vColor;
        void main() {
            vec3 n = (uModel * vec4(aNormal, 0.0)).xyz;
            float nLen = length(n);
            vNormal = nLen > 0.0001 ? (n / nLen) : vec3(0.0, 1.0, 0.0);
            vUV = aUV;
            vColor = aColor;
            gl_Position = uMVP * vec4(aPosition, 1.0);
        }
    """

    private const val LIT_FRAGMENT = """
        precision mediump float;
        uniform sampler2D uTexture;
        uniform float uUseTexture;
        uniform vec3 uSunDir;
        uniform vec3 uGlowColor;
        uniform float uGlowPower;
        uniform float uEmissive;
        uniform float uAlpha;
        uniform float uFlashWhite;
        uniform vec3 uBaseTint;
        varying vec3 vNormal;
        varying vec2 vUV;
        varying vec4 vColor;
        void main() {
            vec4 tex = mix(vec4(1.0, 1.0, 1.0, 1.0), texture2D(uTexture, vUV), uUseTexture);
            vec3 base = tex.rgb * vColor.rgb * uBaseTint;
            vec3 N = normalize(vNormal);
            vec3 L = normalize(uSunDir);

            // Fast clean two-sided studio lighting (zero pow/exp cost!)
            float ndl = abs(dot(N, L));
            float hemi = N.y * 0.5 + 0.5;
            vec3 shade = mix(vec3(0.46, 0.48, 0.52), vec3(0.92, 0.94, 0.98), hemi) * 0.72 + vec3(0.32) * ndl;
            vec3 col = base * (shade + vec3(uEmissive)) + uGlowColor * uGlowPower;
            col = mix(col, vec3(1.0, 1.0, 1.0), uFlashWhite);

            gl_FragColor = vec4(col, vColor.a * tex.a * uAlpha);
        }
    """

    private const val UNLIT_VERTEX = """
        uniform mat4 uMVP;
        attribute vec3 aPosition;
        attribute vec4 aColor;
        varying vec4 vColor;
        void main() {
            vColor = aColor;
            gl_Position = uMVP * vec4(aPosition, 1.0);
        }
    """

    private const val UNLIT_FRAGMENT = """
        precision mediump float;
        uniform vec4 uTint;
        varying vec4 vColor;
        void main() {
            gl_FragColor = vColor * uTint;
        }
    """

    class LitProgram(val id: Int) {
        val uMVP = GLES20.glGetUniformLocation(id, "uMVP")
        val uModel = GLES20.glGetUniformLocation(id, "uModel")
        val uTexture = GLES20.glGetUniformLocation(id, "uTexture")
        val uUseTexture = GLES20.glGetUniformLocation(id, "uUseTexture")
        val uSunDir = GLES20.glGetUniformLocation(id, "uSunDir")
        val uGlowColor = GLES20.glGetUniformLocation(id, "uGlowColor")
        val uGlowPower = GLES20.glGetUniformLocation(id, "uGlowPower")
        val uEmissive = GLES20.glGetUniformLocation(id, "uEmissive")
        val uAlpha = GLES20.glGetUniformLocation(id, "uAlpha")
        val uFlashWhite = GLES20.glGetUniformLocation(id, "uFlashWhite")
        val uBaseTint = GLES20.glGetUniformLocation(id, "uBaseTint")

        val aPosition = GLES20.glGetAttribLocation(id, "aPosition")
        val aNormal = GLES20.glGetAttribLocation(id, "aNormal")
        val aUV = GLES20.glGetAttribLocation(id, "aUV")
        val aColor = GLES20.glGetAttribLocation(id, "aColor")
    }

    class UnlitProgram(val id: Int) {
        val uMVP = GLES20.glGetUniformLocation(id, "uMVP")
        val uTint = GLES20.glGetUniformLocation(id, "uTint")
        val aPosition = GLES20.glGetAttribLocation(id, "aPosition")
        val aColor = GLES20.glGetAttribLocation(id, "aColor")
    }

    fun createLitProgram(): LitProgram = LitProgram(linkProgram(LIT_VERTEX, LIT_FRAGMENT, "LIT"))
    fun createUnlitProgram(): UnlitProgram = UnlitProgram(linkProgram(UNLIT_VERTEX, UNLIT_FRAGMENT, "UNLIT"))

    private fun compileShader(type: Int, source: String, label: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Shader compile error ($label): ${GLES20.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    private fun linkProgram(vertSrc: String, fragSrc: String, label: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc, "${label}_VS")
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc, "${label}_FS")
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        val status = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Program link error ($label): ${GLES20.glGetProgramInfoLog(program)}")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return program
    }
}
