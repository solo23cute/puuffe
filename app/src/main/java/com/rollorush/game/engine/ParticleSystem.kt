package com.rollorush.game.engine

import android.opengl.GLES20
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class ParticleSystem(private val max: Int = 650) {

    private val posX = FloatArray(max)
    private val posY = FloatArray(max)
    private val posZ = FloatArray(max)
    private val velX = FloatArray(max)
    private val velY = FloatArray(max)
    private val velZ = FloatArray(max)
    private val colR = FloatArray(max)
    private val colG = FloatArray(max)
    private val colB = FloatArray(max)
    private val life = FloatArray(max)
    private val span = FloatArray(max)
    private val grav = FloatArray(max)
    private val drag = FloatArray(max)
    private val size0 = FloatArray(max)
    private val alp = FloatArray(max)
    private val siz = FloatArray(max)

    private var cursor = 0
    private val rng = Random.Default

    // Billboard vertex buffer: 6 verts * 8 floats (x, y, z, u, v, r, g, b, a -> 9 floats)
    private val strideFloats = 9
    private val drawArray = FloatArray(max * 6 * strideFloats)
    private val drawBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(drawArray.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    fun spawn(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        colorHex: Int, size: Float, lifeSec: Float,
        gravity: Float = -3f, dragVal: Float = 1.8f,
    ) {
        val i = cursor
        cursor = (cursor + 1) % max
        posX[i] = x; posY[i] = y; posZ[i] = z
        velX[i] = vx; velY[i] = vy; velZ[i] = vz
        colR[i] = ((colorHex shr 16) and 255) / 255f
        colG[i] = ((colorHex shr 8) and 255) / 255f
        colB[i] = (colorHex and 255) / 255f
        size0[i] = size
        siz[i] = size
        life[i] = lifeSec
        span[i] = max(0.01f, lifeSec)
        alp[i] = 1f
        grav[i] = gravity
        drag[i] = dragVal
    }

    fun burst(
        x: Float, y: Float, z: Float, count: Int,
        colors: List<Int>, speed: Float = 3f, size: Float = 0.7f,
        lifeSec: Float = 0.7f, gravity: Float = -4f,
    ) {
        for (k in 0 until count) {
            val a = rng.nextFloat() * (2f * PI.toFloat())
            val up = rng.nextFloat() * 0.9f + 0.15f
            val r = rng.nextFloat() * speed
            spawn(
                x, y, z,
                cos(a) * r, up * speed * 0.85f, sin(a) * r,
                colors[rng.nextInt(colors.size)],
                size * 0.35f * (0.6f + rng.nextFloat() * 0.8f),
                lifeSec * (0.7f + rng.nextFloat() * 0.6f),
                gravity,
                2.1f,
            )
        }
    }

    fun clear() {
        life.fill(0f)
        alp.fill(0f)
    }

    fun update(dt: Float) {
        for (i in 0 until max) {
            if (life[i] <= 0f) {
                alp[i] = 0f
                continue
            }
            life[i] -= dt
            val d = max(0f, 1f - drag[i] * dt)
            velX[i] *= d
            velY[i] = velY[i] * d + grav[i] * dt
            velZ[i] *= d
            posX[i] += velX[i] * dt
            posY[i] += velY[i] * dt
            posZ[i] += velZ[i] * dt
            val t = max(0f, life[i] / span[i])
            alp[i] = min(1f, t * 2.4f)
            siz[i] = size0[i] * (0.55f + t * 0.55f)
        }
    }

    fun render(
        program: Int,
        vpMatrix: FloatArray,
        camRightX: Float, camRightY: Float, camRightZ: Float,
        camUpX: Float, camUpY: Float, camUpZ: Float,
        texId: Int,
    ) {
        var vertCursor = 0
        for (i in 0 until max) {
            val a = alp[i]
            if (a <= 0.01f) continue
            val half = siz[i] * 0.5f
            val cx = posX[i]; val cy = posY[i]; val cz = posZ[i]
            val rx = camRightX * half; val ry = camRightY * half; val rz = camRightZ * half
            val ux = camUpX * half; val uy = camUpY * half; val uz = camUpZ * half
            val r = colR[i]; val g = colG[i]; val b = colB[i]

            fun put(px: Float, py: Float, pz: Float, u: Float, v: Float) {
                drawArray[vertCursor++] = px
                drawArray[vertCursor++] = py
                drawArray[vertCursor++] = pz
                drawArray[vertCursor++] = u
                drawArray[vertCursor++] = v
                drawArray[vertCursor++] = r
                drawArray[vertCursor++] = g
                drawArray[vertCursor++] = b
                drawArray[vertCursor++] = a
            }
            // BL, BR, TR, BL, TR, TL
            val blx = cx - rx - ux; val bly = cy - ry - uy; val blz = cz - rz - uz
            val brx = cx + rx - ux; val bry = cy + ry - uy; val brz = cz + rz - uz
            val trx = cx + rx + ux; val tryy = cy + ry + uy; val trz = cz + rz + uz
            val tlx = cx - rx + ux; val tly = cy - ry + uy; val tlz = cz - rz + uz

            put(blx, bly, blz, 0f, 1f)
            put(brx, bry, brz, 1f, 1f)
            put(trx, tryy, trz, 1f, 0f)
            put(blx, bly, blz, 0f, 1f)
            put(trx, tryy, trz, 1f, 0f)
            put(tlx, tly, tlz, 0f, 0f)
        }
        val activeVerts = vertCursor / strideFloats
        if (activeVerts == 0) return

        drawBuffer.position(0)
        drawBuffer.put(drawArray, 0, vertCursor)
        drawBuffer.position(0)

        GLES20.glUseProgram(program)
        val uVp = GLES20.glGetUniformLocation(program, "uVP")
        val uTex = GLES20.glGetUniformLocation(program, "uTex")
        GLES20.glUniformMatrix4fv(uVp, 1, false, vpMatrix, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(uTex, 0)

        val aPos = GLES20.glGetAttribLocation(program, "aPos")
        val aUv = GLES20.glGetAttribLocation(program, "aUv")
        val aCol = GLES20.glGetAttribLocation(program, "aColor")
        val strideBytes = strideFloats * 4

        drawBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, strideBytes, drawBuffer)

        drawBuffer.position(3)
        GLES20.glEnableVertexAttribArray(aUv)
        GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, strideBytes, drawBuffer)

        drawBuffer.position(5)
        GLES20.glEnableVertexAttribArray(aCol)
        GLES20.glVertexAttribPointer(aCol, 4, GLES20.GL_FLOAT, false, strideBytes, drawBuffer)

        GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, activeVerts)
        GLES20.glDepthMask(true)
    }
}
