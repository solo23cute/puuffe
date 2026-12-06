package com.rollorush.game.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class GlMesh(
    vertices: FloatArray, // interleaved: x, y, z, nx, ny, nz, u, v (8 floats per vertex)
) {
    val vertexCount: Int = vertices.size / 8
    private val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }

    fun draw(posHandle: Int, normHandle: Int, uvHandle: Int) {
        val stride = 8 * 4
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(normHandle)
        GLES20.glVertexAttribPointer(normHandle, 3, GLES20.GL_FLOAT, false, stride, buffer)

        if (uvHandle >= 0) {
            buffer.position(6)
            GLES20.glEnableVertexAttribArray(uvHandle)
            GLES20.glVertexAttribPointer(uvHandle, 2, GLES20.GL_FLOAT, false, stride, buffer)
        }

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }
}

class GlColoredMesh(
    vertices: FloatArray, // interleaved: x, y, z, nx, ny, nz, r, g, b (9 floats per vertex)
) {
    val vertexCount: Int = vertices.size / 9
    private val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }

    fun draw(posHandle: Int, normHandle: Int, colHandle: Int) {
        val stride = 9 * 4
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(normHandle)
        GLES20.glVertexAttribPointer(normHandle, 3, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(6)
        GLES20.glEnableVertexAttribArray(colHandle)
        GLES20.glVertexAttribPointer(colHandle, 3, GLES20.GL_FLOAT, false, stride, buffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }
}

object MeshFactory {

    private fun pushTri(
        out: MutableList<Float>,
        p1: FloatArray, n1: FloatArray, uv1: FloatArray,
        p2: FloatArray, n2: FloatArray, uv2: FloatArray,
        p3: FloatArray, n3: FloatArray, uv3: FloatArray,
    ) {
        out.addAll(listOf(p1[0], p1[1], p1[2], n1[0], n1[1], n1[2], uv1[0], uv1[1]))
        out.addAll(listOf(p2[0], p2[1], p2[2], n2[0], n2[1], n2[2], uv2[0], uv2[1]))
        out.addAll(listOf(p3[0], p3[1], p3[2], n3[0], n3[1], n3[2], uv3[0], uv3[1]))
    }

    fun createBox(): GlMesh {
        val h = 0.5f
        val faces = listOf(
            // normal, 4 corners
            Pair(floatArrayOf(0f, 0f, 1f), arrayOf(
                floatArrayOf(-h, -h, h), floatArrayOf(h, -h, h), floatArrayOf(h, h, h), floatArrayOf(-h, h, h))),
            Pair(floatArrayOf(0f, 0f, -1f), arrayOf(
                floatArrayOf(h, -h, -h), floatArrayOf(-h, -h, -h), floatArrayOf(-h, h, -h), floatArrayOf(h, h, -h))),
            Pair(floatArrayOf(1f, 0f, 0f), arrayOf(
                floatArrayOf(h, -h, h), floatArrayOf(h, -h, -h), floatArrayOf(h, h, -h), floatArrayOf(h, h, h))),
            Pair(floatArrayOf(-1f, 0f, 0f), arrayOf(
                floatArrayOf(-h, -h, -h), floatArrayOf(-h, -h, h), floatArrayOf(-h, h, h), floatArrayOf(-h, h, -h))),
            Pair(floatArrayOf(0f, 1f, 0f), arrayOf(
                floatArrayOf(-h, h, h), floatArrayOf(h, h, h), floatArrayOf(h, h, -h), floatArrayOf(-h, h, -h))),
            Pair(floatArrayOf(0f, -1f, 0f), arrayOf(
                floatArrayOf(-h, -h, -h), floatArrayOf(h, -h, -h), floatArrayOf(h, -h, h), floatArrayOf(-h, -h, h))),
        )
        val out = ArrayList<Float>(6 * 6 * 8)
        val uv00 = floatArrayOf(0f, 0f)
        val uv10 = floatArrayOf(1f, 0f)
        val uv11 = floatArrayOf(1f, 1f)
        val uv01 = floatArrayOf(0f, 1f)
        for ((n, c) in faces) {
            pushTri(out, c[0], n, uv00, c[1], n, uv10, c[2], n, uv11)
            pushTri(out, c[0], n, uv00, c[2], n, uv11, c[3], n, uv01)
        }
        return GlMesh(out.toFloatArray())
    }

    fun createQuad(): GlMesh {
        val h = 0.5f
        val n = floatArrayOf(0f, 0f, 1f)
        val p0 = floatArrayOf(-h, -h, 0f)
        val p1 = floatArrayOf(h, -h, 0f)
        val p2 = floatArrayOf(h, h, 0f)
        val p3 = floatArrayOf(-h, h, 0f)
        val out = ArrayList<Float>(6 * 8)
        pushTri(out, p0, n, floatArrayOf(0f, 1f), p1, n, floatArrayOf(1f, 1f), p2, n, floatArrayOf(1f, 0f))
        pushTri(out, p0, n, floatArrayOf(0f, 1f), p2, n, floatArrayOf(1f, 0f), p3, n, floatArrayOf(0f, 0f))
        return GlMesh(out.toFloatArray())
    }

    fun createChevron(): GlMesh {
        val n = floatArrayOf(0f, 1f, 0f)
        val p0 = floatArrayOf(0f, 0f, -0.8f)
        val p1 = floatArrayOf(-0.62f, 0f, 0.42f)
        val p2 = floatArrayOf(0.62f, 0f, 0.42f)
        val out = ArrayList<Float>(24)
        pushTri(out, p0, n, floatArrayOf(0.5f, 0f), p1, n, floatArrayOf(0f, 1f), p2, n, floatArrayOf(1f, 1f))
        return GlMesh(out.toFloatArray())
    }

    fun createSphere(rings: Int = 14, sectors: Int = 18, radius: Float = 0.5f, invert: Boolean = false): GlMesh {
        val out = ArrayList<Float>(rings * sectors * 6 * 8)
        for (r in 0 until rings) {
            val v0 = r.toFloat() / rings
            val v1 = (r + 1).toFloat() / rings
            val phi0 = (v0 * PI).toFloat()
            val phi1 = (v1 * PI).toFloat()
            for (s in 0 until sectors) {
                val u0 = s.toFloat() / sectors
                val u1 = (s + 1).toFloat() / sectors
                val th0 = (u0 * 2.0 * PI).toFloat()
                val th1 = (u1 * 2.0 * PI).toFloat()

                fun vert(phi: Float, th: Float): Pair<FloatArray, FloatArray> {
                    val x = sin(phi) * cos(th)
                    val y = cos(phi)
                    val z = sin(phi) * sin(th)
                    val nSign = if (invert) -1f else 1f
                    return floatArrayOf(x * radius, y * radius, z * radius) to floatArrayOf(x * nSign, y * nSign, z * nSign)
                }

                val (p00, n00) = vert(phi0, th0)
                val (p01, n01) = vert(phi0, th1)
                val (p10, n10) = vert(phi1, th0)
                val (p11, n11) = vert(phi1, th1)

                if (invert) {
                    pushTri(out, p00, n00, floatArrayOf(u0, v0), p01, n01, floatArrayOf(u1, v0), p11, n11, floatArrayOf(u1, v1))
                    pushTri(out, p00, n00, floatArrayOf(u0, v0), p11, n11, floatArrayOf(u1, v1), p10, n10, floatArrayOf(u0, v1))
                } else {
                    pushTri(out, p00, n00, floatArrayOf(u0, v0), p10, n10, floatArrayOf(u0, v1), p11, n11, floatArrayOf(u1, v1))
                    pushTri(out, p00, n00, floatArrayOf(u0, v0), p11, n11, floatArrayOf(u1, v1), p01, n01, floatArrayOf(u1, v0))
                }
            }
        }
        return GlMesh(out.toFloatArray())
    }

    fun createCylinder(segments: Int = 16, radius: Float = 0.5f, height: Float = 1f): GlMesh {
        val out = ArrayList<Float>()
        val hy = height * 0.5f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val p00 = floatArrayOf(c0 * radius, -hy, s0 * radius)
            val p01 = floatArrayOf(c1 * radius, -hy, s1 * radius)
            val p10 = floatArrayOf(c0 * radius, hy, s0 * radius)
            val p11 = floatArrayOf(c1 * radius, hy, s1 * radius)
            val n0 = floatArrayOf(c0, 0f, s0)
            val n1 = floatArrayOf(c1, 0f, s1)
            val uv = floatArrayOf(0f, 0f)
            pushTri(out, p00, n0, uv, p01, n1, uv, p11, n1, uv)
            pushTri(out, p00, n0, uv, p11, n1, uv, p10, n0, uv)

            // Top cap
            val topCenter = floatArrayOf(0f, hy, 0f)
            val topN = floatArrayOf(0f, 1f, 0f)
            pushTri(out, topCenter, topN, uv, p11, topN, uv, p10, topN, uv)

            // Bottom cap
            val botCenter = floatArrayOf(0f, -hy, 0f)
            val botN = floatArrayOf(0f, -1f, 0f)
            pushTri(out, botCenter, botN, uv, p00, botN, uv, p01, botN, uv)
        }
        return GlMesh(out.toFloatArray())
    }

    fun createCone(segments: Int = 10, radius: Float = 0.5f, height: Float = 1f): GlMesh {
        val out = ArrayList<Float>()
        val hy = height * 0.5f
        val apex = floatArrayOf(0f, hy, 0f)
        val botCenter = floatArrayOf(0f, -hy, 0f)
        val botN = floatArrayOf(0f, -1f, 0f)
        val uv = floatArrayOf(0f, 0f)
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val p0 = floatArrayOf(c0 * radius, -hy, s0 * radius)
            val p1 = floatArrayOf(c1 * radius, -hy, s1 * radius)
            val ny = radius / height
            val n0 = normalize(c0, ny, s0)
            val n1 = normalize(c1, ny, s1)
            val na = normalize((c0 + c1) * 0.5f, ny, (s0 + s1) * 0.5f)
            pushTri(out, p0, n0, uv, apex, na, uv, p1, n1, uv)
            pushTri(out, botCenter, botN, uv, p0, botN, uv, p1, botN, uv)
        }
        return GlMesh(out.toFloatArray())
    }

    fun createOctahedron(radius: Float = 0.5f): GlMesh {
        val out = ArrayList<Float>()
        val px = floatArrayOf(radius, 0f, 0f)
        val nx = floatArrayOf(-radius, 0f, 0f)
        val py = floatArrayOf(0f, radius, 0f)
        val ny = floatArrayOf(0f, -radius, 0f)
        val pz = floatArrayOf(0f, 0f, radius)
        val nz = floatArrayOf(0f, 0f, -radius)
        val faces = listOf(
            Triple(py, pz, px), Triple(py, px, nz), Triple(py, nz, nx), Triple(py, nx, pz),
            Triple(ny, px, pz), Triple(ny, nz, px), Triple(ny, nx, nz), Triple(ny, pz, nx),
        )
        val uv = floatArrayOf(0f, 0f)
        for ((a, b, c) in faces) {
            val n = faceNormal(a, b, c)
            pushTri(out, a, n, uv, b, n, uv, c, n, uv)
        }
        return GlMesh(out.toFloatArray())
    }

    fun createTorus(
        majorR: Float = 0.5f,
        minorR: Float = 0.06f,
        majorSeg: Int = 20,
        minorSeg: Int = 8,
        arc: Float = (2f * PI).toFloat(),
    ): GlMesh {
        val out = ArrayList<Float>()
        val uv = floatArrayOf(0f, 0f)
        for (i in 0 until majorSeg) {
            val u0 = (i.toFloat() / majorSeg) * arc
            val u1 = ((i + 1).toFloat() / majorSeg) * arc
            for (j in 0 until minorSeg) {
                val v0 = (j.toFloat() / minorSeg) * (2f * PI.toFloat())
                val v1 = ((j + 1).toFloat() / minorSeg) * (2f * PI.toFloat())
                fun pt(u: Float, v: Float): Pair<FloatArray, FloatArray> {
                    val cu = cos(u); val su = sin(u)
                    val cv = cos(v); val sv = sin(v)
                    val r = majorR + minorR * cv
                    val p = floatArrayOf(r * cu, r * su, minorR * sv)
                    val n = floatArrayOf(cv * cu, cv * su, sv)
                    return p to n
                }
                val (p00, n00) = pt(u0, v0)
                val (p01, n01) = pt(u0, v1)
                val (p10, n10) = pt(u1, v0)
                val (p11, n11) = pt(u1, v1)
                pushTri(out, p00, n00, uv, p10, n10, uv, p11, n11, uv)
                pushTri(out, p00, n00, uv, p11, n11, uv, p01, n01, uv)
            }
        }
        return GlMesh(out.toFloatArray())
    }

    /** Smooth, clean plush Puffle body mesh with recomputed normals and gradient/rainbow vertex colors. */
    fun createPuffleBody(topRgb: FloatArray, bottomRgb: FloatArray, rainbow: Boolean): GlColoredMesh {
        val rings = 28
        val sectors = 38
        val bodyR = 0.52f
        val out = ArrayList<Float>(rings * sectors * 6 * 9)

        fun evalPos(phi: Float, th: Float): FloatArray {
            val sp = sin(phi)
            val cp = cos(phi)
            val dx = sp * cos(th)
            val dy = cp
            val dz = sp * sin(th)
            // Subtle, ultra-clean plush pear-puff silhouette (slightly fuller lower cheeks, gentle rounded crown)
            val pear = 1f + 0.045f * (1f - dy) * sp * sp - 0.025f * dy * dy
            val r = bodyR * pear
            return floatArrayOf(dx * r, dy * r * 0.97f, dz * r)
        }

        fun evalVertex(phi: Float, th: Float): Pair<FloatArray, FloatArray> {
            val p = evalPos(phi, th)
            val eps = 0.02f
            val n = if (phi < 0.01f) {
                floatArrayOf(0f, 1f, 0f)
            } else if (phi > PI.toFloat() - 0.01f) {
                floatArrayOf(0f, -1f, 0f)
            } else {
                val pPhi = evalPos((phi + eps).coerceAtMost(PI.toFloat() - 0.001f), th)
                val pTh = evalPos(phi, th + eps)
                val dPhiX = pPhi[0] - p[0]; val dPhiY = pPhi[1] - p[1]; val dPhiZ = pPhi[2] - p[2]
                val dThX = pTh[0] - p[0]; val dThY = pTh[1] - p[1]; val dThZ = pTh[2] - p[2]
                // tangent_th x tangent_phi points outward
                val nx = dThY * dPhiZ - dThZ * dPhiY
                val ny = dThZ * dPhiX - dThX * dPhiZ
                val nz = dThX * dPhiY - dThY * dPhiX
                normalize(nx, ny, nz)
            }

            val t = ((p[1] + bodyR) / (bodyR * 2f)).coerceIn(0f, 1f)
            val col = if (rainbow) {
                val hue = (((kotlin.math.atan2(p[2], p[0]) / (2f * PI.toFloat())) + 1.6f) % 1f)
                hslToRgb(hue, 0.68f, 0.62f + t * 0.16f)
            } else {
                val k = t.toDouble().pow(1.12).toFloat()
                floatArrayOf(
                    bottomRgb[0] + (topRgb[0] - bottomRgb[0]) * k,
                    bottomRgb[1] + (topRgb[1] - bottomRgb[1]) * k,
                    bottomRgb[2] + (topRgb[2] - bottomRgb[2]) * k,
                )
            }
            return floatArrayOf(p[0], p[1], p[2], n[0], n[1], n[2]) to col
        }

        for (r in 0 until rings) {
            val phi0 = (r.toFloat() / rings) * PI.toFloat()
            val phi1 = ((r + 1).toFloat() / rings) * PI.toFloat()
            for (s in 0 until sectors) {
                val th0 = (s.toFloat() / sectors) * (2f * PI.toFloat())
                val th1 = ((s + 1).toFloat() / sectors) * (2f * PI.toFloat())
                val (v00, c00) = evalVertex(phi0, th0)
                val (v01, c01) = evalVertex(phi0, th1)
                val (v10, c10) = evalVertex(phi1, th0)
                val (v11, c11) = evalVertex(phi1, th1)
                out.addAll(listOf(v00[0], v00[1], v00[2], v00[3], v00[4], v00[5], c00[0], c00[1], c00[2]))
                out.addAll(listOf(v10[0], v10[1], v10[2], v10[3], v10[4], v10[5], c10[0], c10[1], c10[2]))
                out.addAll(listOf(v11[0], v11[1], v11[2], v11[3], v11[4], v11[5], c11[0], c11[1], c11[2]))

                out.addAll(listOf(v00[0], v00[1], v00[2], v00[3], v00[4], v00[5], c00[0], c00[1], c00[2]))
                out.addAll(listOf(v11[0], v11[1], v11[2], v11[3], v11[4], v11[5], c11[0], c11[1], c11[2]))
                out.addAll(listOf(v01[0], v01[1], v01[2], v01[3], v01[4], v01[5], c01[0], c01[1], c01[2]))
            }
        }
        return GlColoredMesh(out.toFloatArray())
    }

    private fun normalize(x: Float, y: Float, z: Float): FloatArray {
        val len = sqrt(x * x + y * y + z * z).coerceAtLeast(1e-5f)
        return floatArrayOf(x / len, y / len, z / len)
    }

    private fun faceNormal(a: FloatArray, b: FloatArray, c: FloatArray): FloatArray {
        val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
        val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
        return normalize(uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx)
    }

    private fun hslToRgb(h: Float, s: Float, l: Float): FloatArray {
        val q = if (l < 0.5f) l * (1f + s) else l + s - l * s
        val p = 2f * l - q
        fun h2c(tIn: Float): Float {
            var t = tIn
            if (t < 0f) t += 1f
            if (t > 1f) t -= 1f
            return when {
                t < 1f / 6f -> p + (q - p) * 6f * t
                t < 1f / 2f -> q
                t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f
                else -> p
            }
        }
        return floatArrayOf(h2c(h + 1f / 3f), h2c(h), h2c(h - 1f / 3f))
    }
}

object TextureHelper {
    fun loadAssetTexture(context: Context, assetName: String): Int {
        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        val bmp = context.assets.open(assetName).use { BitmapFactory.decodeStream(it) }
        if (bmp != null) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texIds[0])
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            bmp.recycle()
        }
        return texIds[0]
    }

    fun createSoftCircleTexture(size: Int = 128, hardness: Float = 0.6f): Int {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val half = size / 2f
        paint.shader = RadialGradient(
            half, half, half,
            intArrayOf(0xFFFFFFFF.toInt(), 0x8CFFFFFF.toInt(), 0x00FFFFFF),
            floatArrayOf(0.04f, hardness, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texIds[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()
        return texIds[0]
    }
}

fun hexToRgb(hex: String): FloatArray {
    val clean = hex.removePrefix("#")
    val n = clean.toLong(16).toInt()
    return floatArrayOf(
        ((n shr 16) and 255) / 255f,
        ((n shr 8) and 255) / 255f,
        (n and 255) / 255f,
    )
}

fun intColorToRgb(color: Int): FloatArray = floatArrayOf(
    ((color shr 16) and 255) / 255f,
    ((color shr 8) and 255) / 255f,
    (color and 255) / 255f,
)

fun lerpRgb(a: FloatArray, b: FloatArray, t: Float): FloatArray = floatArrayOf(
    a[0] + (b[0] - a[0]) * t,
    a[1] + (b[1] - a[1]) * t,
    a[2] + (b[2] - a[2]) * t,
)
