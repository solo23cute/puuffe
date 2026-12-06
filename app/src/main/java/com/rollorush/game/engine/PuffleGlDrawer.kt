package com.rollorush.game.engine

import android.opengl.GLES20
import android.opengl.Matrix
import com.rollorush.game.data.Catalog
import com.rollorush.game.data.PuffleSpecies
import com.rollorush.game.data.SaveData
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class GlShaderContext(
    val stdProgram: Int,
    val vtxProgram: Int,
    val boxMesh: GlMesh,
    val sphereMesh: GlMesh,
    val hiSphereMesh: GlMesh,
    val cylMesh: GlMesh,
    val hiCylMesh: GlMesh,
    val coneMesh: GlMesh,
    val hiConeMesh: GlMesh,
    val octMesh: GlMesh,
    val torusMesh: GlMesh,
    val hiTorusMesh: GlMesh,
    val smileTorus: GlMesh,
    val haloTorus: GlMesh,
    val quadMesh: GlMesh,
    val glowTexId: Int,
    val shadowTexId: Int,
) {
    // Shared scratch matrices to avoid per-draw allocations
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)
    private val vp = FloatArray(16)

    // Cached stdProgram uniform/attrib locations
    val uMvp = GLES20.glGetUniformLocation(stdProgram, "uMVP")
    val uModel = GLES20.glGetUniformLocation(stdProgram, "uModel")
    val uColor = GLES20.glGetUniformLocation(stdProgram, "uColor")
    val uEmissive = GLES20.glGetUniformLocation(stdProgram, "uEmissive")
    val uAlpha = GLES20.glGetUniformLocation(stdProgram, "uAlpha")
    val uSpec = GLES20.glGetUniformLocation(stdProgram, "uSpec")
    val uUseTex = GLES20.glGetUniformLocation(stdProgram, "uUseTex")
    val uTex = GLES20.glGetUniformLocation(stdProgram, "uTex")
    val uUnlit = GLES20.glGetUniformLocation(stdProgram, "uUnlit")
    val uSunDir = GLES20.glGetUniformLocation(stdProgram, "uSunDir")
    val uSunColor = GLES20.glGetUniformLocation(stdProgram, "uSunColor")
    val uHemiSky = GLES20.glGetUniformLocation(stdProgram, "uHemiSky")
    val uHemiGround = GLES20.glGetUniformLocation(stdProgram, "uHemiGround")
    val uFogColor = GLES20.glGetUniformLocation(stdProgram, "uFogColor")
    val uFogNear = GLES20.glGetUniformLocation(stdProgram, "uFogNear")
    val uFogFar = GLES20.glGetUniformLocation(stdProgram, "uFogFar")
    val uCamPos = GLES20.glGetUniformLocation(stdProgram, "uCamPos")
    val aPos = GLES20.glGetAttribLocation(stdProgram, "aPos")
    val aNorm = GLES20.glGetAttribLocation(stdProgram, "aNorm")
    val aUv = GLES20.glGetAttribLocation(stdProgram, "aUv")

    // Cached vtxProgram locations
    val vuMvp = GLES20.glGetUniformLocation(vtxProgram, "uMVP")
    val vuModel = GLES20.glGetUniformLocation(vtxProgram, "uModel")
    val vuSunDir = GLES20.glGetUniformLocation(vtxProgram, "uSunDir")
    val vuSunColor = GLES20.glGetUniformLocation(vtxProgram, "uSunColor")
    val vuHemiSky = GLES20.glGetUniformLocation(vtxProgram, "uHemiSky")
    val vuHemiGround = GLES20.glGetUniformLocation(vtxProgram, "uHemiGround")
    val vuFogColor = GLES20.glGetUniformLocation(vtxProgram, "uFogColor")
    val vuFogNear = GLES20.glGetUniformLocation(vtxProgram, "uFogNear")
    val vuFogFar = GLES20.glGetUniformLocation(vtxProgram, "uFogFar")
    val vuCamPos = GLES20.glGetUniformLocation(vtxProgram, "uCamPos")
    val vaPos = GLES20.glGetAttribLocation(vtxProgram, "aPos")
    val vaNorm = GLES20.glGetAttribLocation(vtxProgram, "aNorm")
    val vaColor = GLES20.glGetAttribLocation(vtxProgram, "aColor")

    var camRightX = 1f; var camRightY = 0f; var camRightZ = 0f
    var camUpX = 0f; var camUpY = 1f; var camUpZ = 0f

    fun setVp(vpMat: FloatArray) {
        System.arraycopy(vpMat, 0, vp, 0, 16)
    }

    fun drawMesh(
        mesh: GlMesh,
        parentMatrix: FloatArray,
        tx: Float = 0f, ty: Float = 0f, tz: Float = 0f,
        rxDeg: Float = 0f, ryDeg: Float = 0f, rzDeg: Float = 0f,
        sx: Float = 1f, sy: Float = 1f, sz: Float = 1f,
        rgb: FloatArray,
        emissive: FloatArray = ZERO_RGB,
        alpha: Float = 1f,
        texId: Int = 0,
        unlit: Boolean = false,
        spec: Float = 0.06f,
    ) {
        Matrix.setIdentityM(model, 0)
        if (tx != 0f || ty != 0f || tz != 0f) Matrix.translateM(model, 0, tx, ty, tz)
        if (ryDeg != 0f) Matrix.rotateM(model, 0, ryDeg, 0f, 1f, 0f)
        if (rxDeg != 0f) Matrix.rotateM(model, 0, rxDeg, 1f, 0f, 0f)
        if (rzDeg != 0f) Matrix.rotateM(model, 0, rzDeg, 0f, 0f, 1f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(model, 0, sx, sy, sz)

        val worldModel = FloatArray(16)
        Matrix.multiplyMM(worldModel, 0, parentMatrix, 0, model, 0)
        Matrix.multiplyMM(mvp, 0, vp, 0, worldModel, 0)

        GLES20.glUseProgram(stdProgram)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, worldModel, 0)
        GLES20.glUniform3f(uColor, rgb[0], rgb[1], rgb[2])
        GLES20.glUniform3f(uEmissive, emissive[0], emissive[1], emissive[2])
        GLES20.glUniform1f(uAlpha, alpha)
        GLES20.glUniform1f(uSpec, spec)
        GLES20.glUniform1i(uUnlit, if (unlit) 1 else 0)
        if (texId > 0) {
            GLES20.glUniform1i(uUseTex, 1)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniform1i(uTex, 0)
        } else {
            GLES20.glUniform1i(uUseTex, 0)
        }
        mesh.draw(aPos, aNorm, aUv)
    }

    fun drawColoredMesh(
        mesh: GlColoredMesh,
        parentMatrix: FloatArray,
        ty: Float = 0f,
    ) {
        Matrix.setIdentityM(model, 0)
        if (ty != 0f) Matrix.translateM(model, 0, 0f, ty, 0f)
        val worldModel = FloatArray(16)
        Matrix.multiplyMM(worldModel, 0, parentMatrix, 0, model, 0)
        Matrix.multiplyMM(mvp, 0, vp, 0, worldModel, 0)
        GLES20.glUseProgram(vtxProgram)
        GLES20.glUniformMatrix4fv(vuMvp, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(vuModel, 1, false, worldModel, 0)
        mesh.draw(vaPos, vaNorm, vaColor)
    }

    fun drawBillboard(
        wx: Float, wy: Float, wz: Float,
        sx: Float, sy: Float,
        rgb: FloatArray,
        alpha: Float,
        texId: Int,
        additive: Boolean = false,
    ) {
        val m = FloatArray(16)
        m[0] = camRightX * sx; m[1] = camRightY * sx; m[2] = camRightZ * sx; m[3] = 0f
        m[4] = camUpX * sy; m[5] = camUpY * sy; m[6] = camUpZ * sy; m[7] = 0f
        // forward = right x up
        val fx = camRightY * camUpZ - camRightZ * camUpY
        val fy = camRightZ * camUpX - camRightX * camUpZ
        val fz = camRightX * camUpY - camRightY * camUpX
        m[8] = fx; m[9] = fy; m[10] = fz; m[11] = 0f
        m[12] = wx; m[13] = wy; m[14] = wz; m[15] = 1f

        Matrix.multiplyMM(mvp, 0, vp, 0, m, 0)
        GLES20.glUseProgram(stdProgram)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, m, 0)
        GLES20.glUniform3f(uColor, rgb[0], rgb[1], rgb[2])
        GLES20.glUniform3f(uEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(uAlpha, alpha)
        GLES20.glUniform1i(uUnlit, 1)
        GLES20.glUniform1i(uUseTex, 1)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(uTex, 0)

        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDepthMask(false)
        if (additive) {
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        } else {
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        }
        quadMesh.draw(aPos, aNorm, aUv)
        GLES20.glDepthMask(true)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    companion object {
        val ZERO_RGB = floatArrayOf(0f, 0f, 0f)
    }
}

class PuffleGlDrawer {
    private val BODY_R = 0.52f
    private val BODY_Y = 0.56f
    private val BLINK_TIME = 0.17f

    private var playerMesh: GlColoredMesh? = null
    private var playerSpeciesId: String = ""
    private val petMeshes = HashMap<String, GlColoredMesh>()

    private var blinkT = 0f
    private var nextBlink = 1.8f
    private val rng = Random.Default

    private val whiteRgb = floatArrayOf(1f, 1f, 1f)
    private val darkRimRgb = floatArrayOf(0.173f, 0.141f, 0.267f)
    private val pupilRgb = floatArrayOf(0.09f, 0.07f, 0.165f)
    private val noseRgb = floatArrayOf(1f, 0.576f, 0.706f)
    private val smileRgb = floatArrayOf(0.549f, 0.208f, 0.337f)
    private val footRgb = floatArrayOf(1f, 0.702f, 0.788f)
    private val shadowRgb = floatArrayOf(0.29f, 0.169f, 0.322f)
    private val goldRgb = floatArrayOf(1f, 0.886f, 0.478f)
    private val goldEmissive = floatArrayOf(0.45f, 0.28f, 0.04f)
    private val woodRgb = floatArrayOf(0.725f, 0.541f, 0.408f)
    private val woodDarkRgb = floatArrayOf(0.435f, 0.29f, 0.2f)
    private val metalRgb = floatArrayOf(0.667f, 0.702f, 0.761f)

    fun invalidateSpecies() {
        playerSpeciesId = ""
    }

    private fun bodyMeshFor(sp: PuffleSpecies, isPlayer: Boolean): GlColoredMesh {
        if (isPlayer) {
            if (playerMesh == null || playerSpeciesId != sp.id) {
                playerMesh = MeshFactory.createPuffleBody(
                    hexToRgb(sp.bodyTop), hexToRgb(sp.bodyBottom), sp.rainbow
                )
                playerSpeciesId = sp.id
            }
            return playerMesh!!
        }
        return petMeshes.getOrPut(sp.id) {
            MeshFactory.createPuffleBody(hexToRgb(sp.bodyTop), hexToRgb(sp.bodyBottom), sp.rainbow)
        }
    }

    fun stepBlink(dt: Float): Float {
        if (blinkT > 0f) {
            blinkT = max(0f, blinkT - dt)
        } else {
            nextBlink -= dt
            if (nextBlink <= 0f) {
                blinkT = BLINK_TIME
                nextBlink = 2.2f + rng.nextFloat() * 3f
            }
        }
        return if (blinkT > 0f) 1f - sin((1f - blinkT / BLINK_TIME) * PI.toFloat()) * 0.92f else 1f
    }

    fun drawPlayerAndCompanions(ctx: GlShaderContext, engine: GameEngine, save: SaveData, dt: Float) {
        val lidScaleY = stepBlink(dt)

        // Ground shadow (aligned to platform surface, hidden over open chasm)
        if ((engine.state != GamePhase.DEAD || engine.deathReason != "fall") && engine.supportY > -5f) {
            val hAbove = max(0f, engine.playerY - engine.supportY)
            val k = (1f - hAbove / 5f).coerceIn(0.15f, 1f)
            val shadowM = FloatArray(16)
            Matrix.setIdentityM(shadowM, 0)
            Matrix.translateM(shadowM, 0, engine.playerX, engine.supportY + 0.02f, engine.playerZ)
            Matrix.rotateM(shadowM, 0, -90f, 1f, 0f, 0f)
            val s = 0.9f + k * 0.35f
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDepthMask(false)
            ctx.drawMesh(
                ctx.quadMesh, shadowM,
                sx = 1.05f * s, sy = 1.05f * s,
                rgb = shadowRgb, alpha = 0.24f * k,
                texId = ctx.shadowTexId, unlit = true,
            )
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)
        }

        // Companions orbiting during active run
        if (engine.state == GamePhase.PLAYING && engine.petSpeciesList.isNotEmpty()) {
            engine.petSpeciesList.forEachIndexed { i, petSp ->
                val a = engine.time * 0.9f + i * 1.35f
                val side = if (i % 2 == 0) -1f else 1f
                val ring = 1.25f + (i / 2) * 0.4f
                val px = engine.playerX + side * ring + cos(a) * 0.25f
                val py = engine.playerY + 1.35f + sin(a * 1.6f) * 0.16f
                val pz = engine.playerZ - 0.55f - abs(cos(a)) * 0.55f
                val petM = FloatArray(16)
                Matrix.setIdentityM(petM, 0)
                Matrix.translateM(petM, 0, px, py, pz)
                Matrix.rotateM(petM, 0, Math.toDegrees((-a * 0.6f).toDouble()).toFloat(), 0f, 1f, 0f)
                Matrix.rotateM(petM, 0, Math.toDegrees((sin(a * 2f) * 0.1f).toDouble()).toFloat(), 0f, 0f, 1f)
                Matrix.scaleM(petM, 0, 0.38f, 0.38f, 0.38f)
                drawPuffleModel(
                    ctx, petM, petSp, engine.time + i * 1.7f,
                    stridePhase = engine.time * 6.4f + i * 1.4f,
                    moveBlend = 0.48f,
                    airborne = false,
                    sliding = false,
                    lidScaleY = 1f,
                    isPlayer = false,
                )
            }
        }

        // On Title screen, showcase the Puffle facing the 3/4 camera (+X, +Z) cleanly
        val yawDeg = if (engine.state == GamePhase.TITLE) {
            22f
        } else {
            180f - Math.toDegrees(engine.faceYaw.toDouble()).toFloat()
        }
        if (engine.mode == "cart") {
            val cartM = FloatArray(16)
            Matrix.setIdentityM(cartM, 0)
            Matrix.translateM(cartM, 0, engine.playerX, engine.playerY, engine.playerZ)
            Matrix.rotateM(cartM, 0, yawDeg, 0f, 1f, 0f)
            Matrix.rotateM(cartM, 0, Math.toDegrees((engine.cartLean * 0.06f).toDouble()).toFloat(), 0f, 0f, 1f)
            drawCart(ctx, cartM)
        } else if (engine.mode == "water") {
            val raftM = FloatArray(16)
            Matrix.setIdentityM(raftM, 0)
            Matrix.translateM(raftM, 0, engine.playerX, 0.06f, engine.playerZ)
            Matrix.rotateM(raftM, 0, yawDeg, 0f, 1f, 0f)
            drawRaft(ctx, raftM)
        } else if (engine.mode == "zip" && !engine.zipOff) {
            val zipM = FloatArray(16)
            Matrix.setIdentityM(zipM, 0)
            Matrix.translateM(zipM, 0, engine.playerX, engine.playerY + 1.0f, engine.playerZ)
            Matrix.rotateM(zipM, 0, yawDeg, 0f, 1f, 0f)
            drawZipBar(ctx, zipM)
        }

        // Player invuln flicker
        val blinkHidden = engine.invuln > 0f && engine.state == GamePhase.PLAYING && ((engine.time * 16f).toInt() % 2 != 0)
        if (!blinkHidden) {
            val bob = if (engine.state == GamePhase.TITLE) sin(engine.time * 2.1f) * 0.02f else 0f
            val rideLift = if (engine.mode == "water") 0.3f else 0f

            val pivotM = FloatArray(16)
            Matrix.setIdentityM(pivotM, 0)
            Matrix.translateM(pivotM, 0, engine.playerX, engine.playerY + bob + rideLift, engine.playerZ)
            Matrix.rotateM(pivotM, 0, yawDeg, 0f, 1f, 0f)

            if (engine.boardActive) {
                drawHoverboard(ctx, pivotM, save.selectedBoard, engine.time, engine.steer)
            }

            val rootM = FloatArray(16)
            System.arraycopy(pivotM, 0, rootM, 0, 16)
            val wide = 1f / sqrt(engine.squash.coerceAtLeast(0.4f))
            val giantScale = if ((engine.power["giant"] ?: 0f) > 0f) 1.45f else 1f
            Matrix.rotateM(rootM, 0, Math.toDegrees(engine.lean.toDouble()).toFloat(), 0f, 0f, 1f)
            Matrix.rotateM(rootM, 0, Math.toDegrees(engine.tilt.toDouble()).toFloat(), 1f, 0f, 0f)
            Matrix.scaleM(rootM, 0, wide * giantScale, engine.squash * giantScale, wide * giantScale)
            val spinDeg = if (engine.spinT > 0f) (engine.spinT / 0.34f) * 360f else 0f
            Matrix.rotateM(rootM, 0, Math.toDegrees(engine.yaw.toDouble()).toFloat() + spinDeg, 0f, 1f, 0f)

            val isSliding = engine.state == GamePhase.PLAYING && engine.slide > 0f
            val airborne = engine.state == GamePhase.PLAYING && !engine.grounded
            val ridingVehicle = engine.mode == "cart" || engine.mode == "water" || (engine.mode == "zip" && !engine.zipOff)
            val moveBlend = when {
                engine.state == GamePhase.TITLE -> engine.gaitBlend
                engine.state == GamePhase.PLAYING && !airborne && !isSliding && !ridingVehicle -> engine.gaitBlend
                else -> 0f
            }
            drawPuffleModel(
                ctx = ctx,
                rootM = rootM,
                sp = engine.activeSpecies,
                t = engine.time,
                stridePhase = engine.stridePhase,
                moveBlend = moveBlend,
                airborne = airborne,
                sliding = isSliding,
                lidScaleY = lidScaleY,
                isPlayer = true,
            )

            if (engine.state == GamePhase.PLAYING) {
                val shieldRem = engine.power["shield"] ?: 0f
                if (shieldRem > 0f && (shieldRem > 2.0f || ((engine.time * 12f).toInt() % 2 == 0))) {
                    val shieldRgb = floatArrayOf(0.32f, 0.92f, 1.0f)
                    val rot1 = (engine.time * 130f) % 360f
                    val rot2 = (-engine.time * 95f) % 360f
                    ctx.drawMesh(ctx.hiTorusMesh, pivotM, ty = BODY_Y + 0.08f, rxDeg = 24f, ryDeg = rot1, sx = 2.05f, sy = 2.05f, sz = 2.05f, rgb = shieldRgb, emissive = shieldRgb, unlit = true)
                    ctx.drawMesh(ctx.hiTorusMesh, pivotM, ty = BODY_Y + 0.08f, rxDeg = -58f, ryDeg = rot2, sx = 1.92f, sy = 1.92f, sz = 1.92f, rgb = whiteRgb, emissive = shieldRgb, unlit = true)
                    ctx.drawBillboard(engine.playerX, engine.playerY + BODY_Y + 0.08f, engine.playerZ, 2.5f, 2.5f, shieldRgb, 0.34f, ctx.glowTexId, additive = true)
                }

                val magnetRem = engine.power["magnet"] ?: 0f
                if (magnetRem > 0f && (magnetRem > 1.8f || ((engine.time * 12f).toInt() % 2 == 0))) {
                    val magPinkRgb = floatArrayOf(1.0f, 0.37f, 0.62f)
                    val magRedRgb = floatArrayOf(0.95f, 0.22f, 0.34f)
                    val orbitAng = engine.time * 4.2f
                    val pulse = 1.75f + sin(engine.time * 8f) * 0.12f
                    ctx.drawMesh(ctx.hiTorusMesh, pivotM, ty = BODY_Y - 0.12f, rxDeg = 90f, sx = pulse, sy = pulse, sz = pulse, rgb = magPinkRgb, emissive = goldRgb, unlit = true)
                    val magM = FloatArray(16)
                    System.arraycopy(pivotM, 0, magM, 0, 16)
                    Matrix.translateM(magM, 0, cos(orbitAng) * 0.92f, BODY_Y + 0.42f + sin(orbitAng * 2f) * 0.12f, sin(orbitAng) * 0.92f)
                    Matrix.rotateM(magM, 0, Math.toDegrees((-orbitAng).toDouble()).toFloat(), 0f, 1f, 0f)
                    ctx.drawMesh(ctx.boxMesh, magM, ty = 0.11f, sx = 0.28f, sy = 0.08f, sz = 0.09f, rgb = magRedRgb, emissive = magPinkRgb)
                    for (side in listOf(-1f, 1f)) {
                        ctx.drawMesh(ctx.boxMesh, magM, tx = side * 0.10f, ty = 0.01f, sx = 0.08f, sy = 0.16f, sz = 0.09f, rgb = magRedRgb, emissive = magPinkRgb)
                        ctx.drawMesh(ctx.boxMesh, magM, tx = side * 0.10f, ty = -0.09f, sx = 0.085f, sy = 0.07f, sz = 0.095f, rgb = whiteRgb, emissive = whiteRgb)
                    }
                }

                if ((engine.power["boost"] ?: 0f) > 0f || (engine.power["dash"] ?: 0f) > 0f || (engine.power["rocket"] ?: 0f) > 0f) {
                    val spdRgb = floatArrayOf(1.0f, 0.84f, 0.28f)
                    ctx.drawMesh(ctx.hiTorusMesh, pivotM, ty = BODY_Y + 0.05f, tz = 0.35f, sx = 1.6f, sy = 1.6f, sz = 1.6f, rgb = spdRgb, emissive = spdRgb, unlit = true)
                }
            }
        }

        // Guardian chaser on hit death
        if (engine.state == GamePhase.DEAD && engine.deathReason != "fall") {
            val gap = max(1.1f, engine.chaseGap - engine.deadT * 9f)
            val f = engine.world.frameAt(max(0f, engine.playerS - gap))
            val wobble = sin(engine.time * 8f) * 0.09f
            val s = 1f + sin(engine.time * 5f) * 0.03f
            val chM = FloatArray(16)
            Matrix.setIdentityM(chM, 0)
            Matrix.translateM(chM, 0, f.x, 0.55f + wobble, f.z)
            Matrix.rotateM(chM, 0, -Math.toDegrees(f.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.scaleM(chM, 0, s, s, s)
            drawChaser(ctx, chM)
        }
    }

    private fun drawPuffleModel(
        ctx: GlShaderContext,
        rootM: FloatArray,
        sp: PuffleSpecies,
        t: Float,
        stridePhase: Float,
        moveBlend: Float,
        airborne: Boolean,
        sliding: Boolean,
        lidScaleY: Float,
        isPlayer: Boolean,
    ) {
        val breath = sin(t * 2.6f)
        val air = if (airborne) 1f else 0f
        val stride = if (!airborne && !sliding) moveBlend.coerceIn(0f, 1f) else 0f
        val bounce = if (stride > 0.01f) abs(sin(stridePhase)) * (0.045f + 0.035f * stride) * stride else 0f
        val forwardLeanDeg = when {
            sliding -> -16f
            airborne -> -5f
            else -> stride * (5f + 8f * stride)
        }
        val torsoTwistDeg = sin(stridePhase) * 8.5f * stride
        val hipRollDeg = cos(stridePhase) * 3.2f * stride

        val innerM = FloatArray(16)
        System.arraycopy(rootM, 0, innerM, 0, 16)
        Matrix.translateM(innerM, 0, 0f, 0.03f + bounce, 0f)
        Matrix.rotateM(innerM, 0, torsoTwistDeg, 0f, 1f, 0f)
        Matrix.rotateM(innerM, 0, forwardLeanDeg, 1f, 0f, 0f)
        Matrix.rotateM(innerM, 0, hipRollDeg, 0f, 0f, 1f)
        Matrix.scaleM(
            innerM, 0,
            (1f - breath * 0.009f) * (1f - air * 0.03f),
            (1f + breath * 0.018f) * (1f + air * 0.07f),
            (1f - breath * 0.009f) * (1f - air * 0.03f),
        )

        val bodyMesh = bodyMeshFor(sp, isPlayer)
        ctx.drawColoredMesh(bodyMesh, innerM, ty = BODY_Y)

        // Smoothly contoured belly patch
        val bellyRgb = lerpRgb(hexToRgb(sp.belly), whiteRgb, 0.16f)
        ctx.drawMesh(
            ctx.hiSphereMesh, innerM,
            tx = 0f, ty = 0.295f, tz = 0.432f,
            rxDeg = 16f,
            sx = 0.41f, sy = 0.27f, sz = 0.145f,
            rgb = bellyRgb, spec = 0.14f,
        )

        // Articulated Legs/Feet, Shoulder-Pivoted Arms/Paws, Cheeks & Layered Glossy Eyes
        val bodyBotRgb = hexToRgb(sp.bodyBottom)
        val fluffRgb = hexToRgb(sp.fluff)
        val cheekRgb = hexToRgb(sp.cheek)
        val irisRgb = lerpRgb(hexToRgb(sp.iris), floatArrayOf(0.173f, 0.227f, 0.549f), 0.35f)
        val irisEmissive = hexToRgb(sp.iris).let { floatArrayOf(it[0] * 0.28f, it[1] * 0.28f, it[2] * 0.28f) }

        for ((idx, side) in listOf(-1f, 1f).withIndex()) {
            val legPhase = stridePhase + idx * PI.toFloat()
            val legSwing = sin(legPhase) * stride
            val legLift = max(0f, sin(legPhase + 0.6f)) * stride

            // Articulated Hip -> Leg -> Foot
            val hipM = FloatArray(16)
            System.arraycopy(innerM, 0, hipM, 0, 16)
            Matrix.translateM(hipM, 0, side * 0.185f, 0.22f + legLift * 0.045f, 0.05f)
            val hipPitchDeg = when {
                airborne -> if (idx == 0) -34f else 22f
                sliding -> -56f
                else -> -legSwing * (24f + 26f * stride)
            }
            Matrix.rotateM(hipM, 0, hipPitchDeg, 1f, 0f, 0f)
            Matrix.rotateM(hipM, 0, side * 10f, 0f, 1f, 0f)
            ctx.drawMesh(
                ctx.hiSphereMesh, hipM,
                tx = 0f, ty = -0.10f, tz = 0f,
                sx = 0.14f, sy = 0.19f, sz = 0.14f,
                rgb = bodyBotRgb, spec = 0.15f,
            )
            ctx.drawMesh(
                ctx.hiSphereMesh, hipM,
                tx = 0f, ty = -0.175f, tz = 0.10f,
                rxDeg = legSwing * 14f,
                sx = 0.205f, sy = 0.105f, sz = 0.275f,
                rgb = footRgb, spec = 0.22f,
            )

            // Articulated Shoulder -> Upper Arm -> Bent Forearm -> Paw
            // Opposite phase to legs so arms pump naturally as character walks or runs!
            val armSwing = -sin(legPhase) * stride
            val shoulderM = FloatArray(16)
            System.arraycopy(innerM, 0, shoulderM, 0, 16)
            Matrix.translateM(shoulderM, 0, side * 0.46f, BODY_Y - 0.08f, 0.05f)
            val shoulderPitchDeg = when {
                airborne -> -68f
                sliding -> 54f
                else -> -armSwing * (30f + 36f * stride)
            }
            val shoulderFlareDeg = side * (18f + stride * 8f)
            Matrix.rotateM(shoulderM, 0, shoulderPitchDeg, 1f, 0f, 0f)
            Matrix.rotateM(shoulderM, 0, shoulderFlareDeg, 0f, 0f, 1f)
            // Upper arm
            ctx.drawMesh(
                ctx.hiSphereMesh, shoulderM,
                tx = 0f, ty = -0.10f, tz = 0f,
                sx = 0.14f, sy = 0.22f, sz = 0.14f,
                rgb = bodyBotRgb, spec = 0.15f,
            )
            // Elbow bend pivot
            val elbowM = FloatArray(16)
            System.arraycopy(shoulderM, 0, elbowM, 0, 16)
            Matrix.translateM(elbowM, 0, 0f, -0.18f, 0f)
            val elbowBendDeg = when {
                airborne -> -22f
                sliding -> 12f
                else -> -20f - stride * 34f + max(0f, armSwing) * 14f
            }
            Matrix.rotateM(elbowM, 0, elbowBendDeg, 1f, 0f, 0f)
            ctx.drawMesh(
                ctx.hiSphereMesh, elbowM,
                tx = 0f, ty = -0.065f, tz = 0f,
                sx = 0.125f, sy = 0.155f, sz = 0.125f,
                rgb = fluffRgb, spec = 0.16f,
            )
            ctx.drawMesh(
                ctx.hiSphereMesh, elbowM,
                tx = 0f, ty = -0.14f, tz = 0.02f,
                sx = 0.155f, sy = 0.145f, sz = 0.155f,
                rgb = fluffRgb, spec = 0.20f,
            )
            // Tangent blush cheek
            ctx.drawMesh(
                ctx.hiSphereMesh, innerM,
                tx = side * 0.295f, ty = BODY_Y - 0.058f, tz = 0.415f,
                ryDeg = side * 26f,
                sx = 0.145f, sy = 0.088f, sz = 0.056f,
                rgb = cheekRgb, spec = 0.12f,
            )
            // Tangent-aligned layered glossy eye (zero Z-fighting, glints sit cleanly in front of pupil)
            val eyeM = FloatArray(16)
            System.arraycopy(innerM, 0, eyeM, 0, 16)
            Matrix.translateM(eyeM, 0, side * 0.172f, BODY_Y + 0.088f, 0.448f)
            Matrix.rotateM(eyeM, 0, side * 16f, 0f, 1f, 0f)
            Matrix.rotateM(eyeM, 0, -6f, 1f, 0f, 0f)
            Matrix.scaleM(eyeM, 0, 1f, lidScaleY, 1f)
            ctx.drawMesh(ctx.hiSphereMesh, eyeM, tz = 0.000f, sx = 0.290f, sy = 0.310f, sz = 0.090f, rgb = darkRimRgb, spec = 0.35f)
            ctx.drawMesh(ctx.hiSphereMesh, eyeM, tz = 0.014f, sx = 0.268f, sy = 0.288f, sz = 0.090f, rgb = whiteRgb, spec = 0.45f)
            ctx.drawMesh(ctx.hiSphereMesh, eyeM, ty = -0.008f, tz = 0.030f, sx = 0.195f, sy = 0.215f, sz = 0.080f, rgb = irisRgb, emissive = irisEmissive, spec = 0.65f)
            ctx.drawMesh(ctx.hiSphereMesh, eyeM, ty = -0.010f, tz = 0.044f, sx = 0.124f, sy = 0.138f, sz = 0.068f, rgb = pupilRgb, spec = 0.85f)
            ctx.drawMesh(ctx.hiSphereMesh, eyeM, tx = 0.034f, ty = 0.042f, tz = 0.068f, sx = 0.056f, sy = 0.056f, sz = 0.032f, rgb = whiteRgb, unlit = true)
            ctx.drawMesh(ctx.hiSphereMesh, eyeM, tx = -0.030f, ty = -0.032f, tz = 0.068f, sx = 0.026f, sy = 0.026f, sz = 0.024f, rgb = whiteRgb, unlit = true)
        }

        // Cute button nose & clearly surfaced smile arc
        ctx.drawMesh(ctx.hiSphereMesh, innerM, ty = BODY_Y - 0.012f, tz = 0.522f, sx = 0.078f, sy = 0.054f, sz = 0.048f, rgb = noseRgb, spec = 0.55f)
        ctx.drawMesh(ctx.smileTorus, innerM, ty = BODY_Y - 0.028f, tz = 0.522f, rxDeg = 8f, rzDeg = 180f, rgb = smileRgb, unlit = true)

        // Refined jewel-like forehead crystal
        val crystalRgb = hexToRgb(sp.crystal)
        val crystalEm = floatArrayOf(crystalRgb[0] * 0.5f, crystalRgb[1] * 0.5f, crystalRgb[2] * 0.5f)
        ctx.drawMesh(
            ctx.octMesh, innerM,
            tx = 0f, ty = BODY_Y + 0.36f, tz = 0.34f,
            rxDeg = -22f, ryDeg = Math.toDegrees((t * 1.1f).toDouble()).toFloat(),
            sx = 0.125f, sy = 0.21f, sz = 0.105f,
            rgb = crystalRgb, emissive = crystalEm, spec = 0.90f,
        )

        // Headpiece
        drawHeadpiece(ctx, innerM, sp)

        // Orbiting petals
        val auraRgb = hexToRgb(sp.aura)
        val auraEm = floatArrayOf(auraRgb[0] * 0.55f, auraRgb[1] * 0.55f, auraRgb[2] * 0.55f)
        for (i in 0 until 3) {
            val a = t * 1.5f + (i / 3f) * (2f * PI.toFloat())
            val ps = 0.11f + i * 0.012f
            ctx.drawMesh(
                ctx.hiSphereMesh, innerM,
                tx = cos(a) * 0.72f, ty = BODY_Y + 0.06f + sin(a * 2f) * 0.09f, tz = sin(a) * 0.72f,
                rxDeg = 23f, ryDeg = -Math.toDegrees(a.toDouble()).toFloat(),
                sx = ps, sy = ps * 1.4f, sz = ps * 0.35f,
                rgb = auraRgb, emissive = auraEm, spec = 0.30f,
            )
        }

        // Soft behind-character aura glow (offset behind Puffle along view axis so it never slices the face)
        if (isPlayer) {
            val fx = ctx.camRightY * ctx.camUpZ - ctx.camRightZ * ctx.camUpY
            val fy = ctx.camRightZ * ctx.camUpX - ctx.camRightX * ctx.camUpZ
            val fz = ctx.camRightX * ctx.camUpY - ctx.camRightY * ctx.camUpX
            val wx = innerM[12] - fx * 0.60f
            val wy = innerM[13] + BODY_Y + 0.08f - fy * 0.60f
            val wz = innerM[14] - fz * 0.60f
            val auraScale = 1.95f + sin(t * 2.4f) * 0.07f
            val auraOp = 0.22f + sin(t * 3f) * 0.04f
            ctx.drawBillboard(wx, wy, wz, auraScale, auraScale, auraRgb, auraOp, ctx.glowTexId, additive = true)
        }
    }

    private fun drawHeadpiece(ctx: GlShaderContext, innerM: FloatArray, sp: PuffleSpecies) {
        val top = BODY_Y + 0.47f
        val bodyTopRgb = hexToRgb(sp.bodyTop)
        val bodyBotRgb = hexToRgb(sp.bodyBottom)
        val crystalRgb = hexToRgb(sp.crystal)

        when (sp.accessory) {
            "leaf" -> {
                val leafRgb = floatArrayOf(0.455f, 0.824f, 0.29f)
                for (side in listOf(-1f, 1f)) {
                    ctx.drawMesh(ctx.hiSphereMesh, innerM, tx = side * 0.20f, ty = top + 0.02f, tz = 0.02f, rzDeg = side * -38f, sx = 0.24f, sy = 0.36f, sz = 0.07f, rgb = leafRgb, spec = 0.24f)
                }
                val fRgb = floatArrayOf(1f, 0.81f, 0.29f)
                ctx.drawMesh(ctx.hiSphereMesh, innerM, ty = top + 0.05f, tz = 0.04f, sx = 0.20f, sy = 0.20f, sz = 0.09f, rgb = fRgb, emissive = goldEmissive, spec = 0.35f)
                ctx.drawMesh(ctx.hiSphereMesh, innerM, ty = top + 0.065f, tz = 0.10f, sx = 0.095f, sy = 0.095f, sz = 0.06f, rgb = goldRgb, emissive = goldEmissive, spec = 0.45f)
            }
            "petal", "prime" -> {
                val fRgb = if (sp.id == "special.sprinklepuff") floatArrayOf(1f, 0.81f, 0.29f) else floatArrayOf(1f, 0.70f, 0.85f)
                for (i in 0 until 5) {
                    val a = i * 72f
                    val rad = Math.toRadians(a.toDouble()).toFloat()
                    ctx.drawMesh(
                        ctx.hiSphereMesh, innerM,
                        tx = cos(rad) * 0.105f, ty = top + 0.055f + sin(rad) * 0.065f, tz = 0.03f,
                        rxDeg = 22f, sx = 0.135f, sy = 0.135f, sz = 0.068f, rgb = fRgb, spec = 0.26f,
                    )
                }
                ctx.drawMesh(ctx.hiSphereMesh, innerM, ty = top + 0.075f, tz = 0.08f, sx = 0.115f, sy = 0.115f, sz = 0.075f, rgb = goldRgb, spec = 0.45f)
            }
            "cloud" -> {
                ctx.drawMesh(ctx.hiSphereMesh, innerM, tx = 0f, ty = top + 0.04f, tz = 0f, sx = 0.38f, sy = 0.29f, sz = 0.33f, rgb = whiteRgb, spec = 0.15f)
                ctx.drawMesh(ctx.hiSphereMesh, innerM, tx = -0.15f, ty = top - 0.01f, tz = 0.02f, sx = 0.28f, sy = 0.22f, sz = 0.25f, rgb = whiteRgb, spec = 0.15f)
                ctx.drawMesh(ctx.hiSphereMesh, innerM, tx = 0.15f, ty = top - 0.01f, tz = 0.02f, sx = 0.28f, sy = 0.22f, sz = 0.25f, rgb = whiteRgb, spec = 0.15f)
            }
            "ice" -> {
                val c1 = floatArrayOf(0.75f, 0.95f, 1f)
                val em = floatArrayOf(0.25f, 0.45f, 0.55f)
                ctx.drawMesh(ctx.octMesh, innerM, tx = -0.19f, ty = top + 0.02f, tz = 0.02f, rzDeg = 26f, sx = 0.13f, sy = 0.31f, sz = 0.13f, rgb = c1, emissive = em, spec = 0.85f)
                ctx.drawMesh(ctx.octMesh, innerM, tx = 0.01f, ty = top + 0.09f, tz = 0.02f, sx = 0.15f, sy = 0.37f, sz = 0.15f, rgb = whiteRgb, emissive = em, spec = 0.90f)
                ctx.drawMesh(ctx.octMesh, innerM, tx = 0.20f, ty = top - 0.01f, tz = 0.02f, rzDeg = -28f, sx = 0.12f, sy = 0.28f, sz = 0.12f, rgb = c1, emissive = em, spec = 0.85f)
            }
            "crown" -> {
                val altRgb = floatArrayOf(0.851f, 0.776f, 1f)
                ctx.drawMesh(ctx.haloTorus, innerM, tx = 0f, ty = top - 0.02f, tz = 0f, rxDeg = 90f, sx = 0.88f, sy = 0.88f, sz = 0.88f, rgb = goldRgb, emissive = goldEmissive, spec = 0.75f)
                for (i in 0 until 5) {
                    val a = (i / 5f) * (2f * PI.toFloat())
                    val col = if (i % 2 == 1) altRgb else crystalRgb
                    val em = floatArrayOf(col[0] * 0.45f, col[1] * 0.45f, col[2] * 0.45f)
                    ctx.drawMesh(
                        ctx.octMesh, innerM,
                        tx = sin(a) * 0.18f, ty = top + 0.04f, tz = cos(a) * 0.16f,
                        rzDeg = Math.toDegrees((sin(a) * 0.35f).toDouble()).toFloat(),
                        sx = 0.105f, sy = 0.22f, sz = 0.105f, rgb = col, emissive = em, spec = 0.85f,
                    )
                }
            }
            "star" -> {
                ctx.drawMesh(ctx.octMesh, innerM, tx = 0f, ty = top + 0.14f, tz = 0.02f, sx = 0.27f, sy = 0.27f, sz = 0.12f, rgb = goldRgb, emissive = goldEmissive, spec = 0.85f)
                ctx.drawMesh(ctx.octMesh, innerM, tx = 0f, ty = top + 0.14f, tz = 0.02f, rzDeg = 45f, sx = 0.22f, sy = 0.22f, sz = 0.10f, rgb = goldRgb, emissive = goldEmissive, spec = 0.85f)
            }
            "halo" -> {
                ctx.drawMesh(ctx.haloTorus, innerM, tx = 0f, ty = top + 0.24f, tz = 0f, rxDeg = 90f, rgb = goldRgb, emissive = goldEmissive, spec = 0.80f)
                val wingRgb = floatArrayOf(1f, 0.965f, 0.82f)
                for (side in listOf(-1f, 1f)) {
                    ctx.drawMesh(ctx.hiSphereMesh, innerM, tx = side * 0.44f, ty = BODY_Y + 0.16f, tz = -0.10f, rzDeg = side * 66f, sx = 0.26f, sy = 0.42f, sz = 0.075f, rgb = wingRgb, spec = 0.22f)
                }
            }
            "crescent" -> {
                ctx.drawMesh(ctx.haloTorus, innerM, tx = 0f, ty = top + 0.13f, tz = 0.04f, rzDeg = 63f, sx = 0.85f, sy = 0.85f, sz = 1.15f, rgb = floatArrayOf(1f, 0.851f, 0.541f), emissive = goldEmissive, spec = 0.70f)
            }
            "antler" -> {
                val antRgb = floatArrayOf(0.851f, 0.776f, 1f)
                for (side in listOf(-1f, 1f)) {
                    ctx.drawMesh(ctx.hiCylMesh, innerM, tx = side * 0.18f, ty = top + 0.10f, rzDeg = side * 17f, sx = 0.052f, sy = 0.28f, sz = 0.052f, rgb = antRgb, spec = 0.35f)
                    for (i in 0..1) {
                        ctx.drawMesh(ctx.hiCylMesh, innerM, tx = side * (0.23f + i * 0.05f), ty = top + 0.21f + i * 0.08f, rzDeg = side * (52f + i * 14f), sx = 0.038f, sy = 0.16f, sz = 0.038f, rgb = antRgb, spec = 0.35f)
                    }
                }
            }
            "fin" -> {
                val finRgb = lerpRgb(bodyBotRgb, floatArrayOf(0.184f, 0.498f, 0.722f), 0.45f)
                ctx.drawMesh(ctx.hiConeMesh, innerM, ty = top + 0.01f, tz = -0.06f, rxDeg = -18f, ryDeg = 45f, sx = 0.28f, sy = 0.38f, sz = 0.09f, rgb = finRgb, spec = 0.35f)
                for (side in listOf(-1f, 1f)) {
                    ctx.drawMesh(ctx.hiConeMesh, innerM, tx = side * 0.45f, ty = BODY_Y - 0.06f, tz = 0.02f, ryDeg = 45f, rzDeg = side * 66f, sx = 0.18f, sy = 0.30f, sz = 0.065f, rgb = finRgb, spec = 0.35f)
                }
            }
            "wing" -> {
                val wRgb = lerpRgb(bodyTopRgb, whiteRgb, 0.35f)
                for (side in listOf(-1f, 1f)) {
                    for (i in 0..2) {
                        ctx.drawMesh(ctx.hiSphereMesh, innerM, tx = side * (0.42f + i * 0.03f), ty = BODY_Y + 0.13f - i * 0.065f, tz = -0.12f, rzDeg = side * (66f + i * 8f), sx = 0.14f, sy = 0.38f - i * 0.055f, sz = 0.045f, rgb = wRgb, spec = 0.20f)
                    }
                }
                for (i in -1..1) {
                    ctx.drawMesh(ctx.hiSphereMesh, innerM, tx = i * 0.065f, ty = top + 0.05f, tz = 0.02f, rxDeg = -11f, rzDeg = -i * 26f, sx = 0.09f, sy = 0.18f, sz = 0.08f, rgb = wRgb, spec = 0.20f)
                }
            }
            "collar" -> {
                ctx.drawMesh(ctx.hiTorusMesh, innerM, ty = BODY_Y - 0.20f, rxDeg = 83f, sx = 0.90f, sy = 0.90f, sz = 1.45f, rgb = floatArrayOf(1f, 0.435f, 0.561f), spec = 0.35f)
                ctx.drawMesh(ctx.hiCylMesh, innerM, ty = BODY_Y - 0.33f, tz = 0.44f, rxDeg = 90f, sx = 0.16f, sy = 0.03f, sz = 0.16f, rgb = goldRgb, emissive = goldEmissive, spec = 0.75f)
            }
            "horn" -> {
                val hRgb = floatArrayOf(1f, 0.902f, 0.659f)
                ctx.drawMesh(ctx.hiConeMesh, innerM, ty = top + 0.18f, tz = 0.04f, rxDeg = -7f, sx = 0.135f, sy = 0.42f, sz = 0.135f, rgb = hRgb, emissive = goldEmissive, spec = 0.70f)
                for (i in 0..2) {
                    val sc = (0.052f - i * 0.013f) * 2f
                    ctx.drawMesh(ctx.haloTorus, innerM, ty = top + 0.07f + i * 0.11f, tz = 0.04f, rxDeg = 83f, sx = sc, sy = sc, sz = sc, rgb = hRgb, emissive = goldEmissive, spec = 0.75f)
                }
            }
            "skull" -> {
                val boneRgb = floatArrayOf(1f, 0.973f, 0.949f)
                val sockRgb = floatArrayOf(0.227f, 0.102f, 0.165f)
                ctx.drawMesh(ctx.hiSphereMesh, innerM, ty = top + 0.09f, tz = 0.05f, sx = 0.25f, sy = 0.24f, sz = 0.19f, rgb = boneRgb, spec = 0.28f)
                ctx.drawMesh(ctx.hiSphereMesh, innerM, ty = top + 0.01f, tz = 0.10f, sx = 0.145f, sy = 0.10f, sz = 0.115f, rgb = boneRgb, spec = 0.28f)
                for (side in listOf(-1f, 1f)) {
                    ctx.drawMesh(ctx.hiSphereMesh, innerM, tx = side * 0.050f, ty = top + 0.105f, tz = 0.15f, sx = 0.062f, sy = 0.062f, sz = 0.052f, rgb = sockRgb)
                }
                ctx.drawMesh(ctx.hiSphereMesh, innerM, tx = -0.105f, ty = top + 0.15f, tz = 0.10f, sx = 0.050f, sy = 0.050f, sz = 0.045f, rgb = floatArrayOf(1f, 0.435f, 0.682f))
                ctx.drawMesh(ctx.hiSphereMesh, innerM, tx = 0.105f, ty = top + 0.15f, tz = 0.10f, sx = 0.050f, sy = 0.050f, sz = 0.045f, rgb = floatArrayOf(0.373f, 1f, 0.816f))
            }
        }
    }

    private fun drawHoverboard(ctx: GlShaderContext, pivotM: FloatArray, boardId: String, t: Float, steer: Float) {
        val board = Catalog.getBoard(boardId)
        val boardM = FloatArray(16)
        System.arraycopy(pivotM, 0, boardM, 0, 16)
        Matrix.translateM(boardM, 0, 0f, 0.02f + sin(t * 6f) * 0.02f, 0f)
        Matrix.rotateM(boardM, 0, Math.toDegrees((-steer * 0.04f).toDouble()).toFloat(), 0f, 0f, 1f)
        ctx.drawMesh(ctx.boxMesh, boardM, ty = 0.04f, sx = 1.25f, sy = 0.09f, sz = 0.62f, rgb = hexToRgb(board.deck))
        val glowRgb = hexToRgb(board.glow)
        ctx.drawMesh(ctx.torusMesh, boardM, ty = 0.07f, rxDeg = -90f, sx = 1.25f, sy = 0.62f, sz = 1f, rgb = hexToRgb(board.rim), emissive = glowRgb)
    }

    private fun drawCart(ctx: GlShaderContext, cartM: FloatArray) {
        ctx.drawMesh(ctx.boxMesh, cartM, ty = 0.36f, sx = 1.7f, sy = 0.66f, sz = 2.4f, rgb = woodRgb)
        ctx.drawMesh(ctx.boxMesh, cartM, ty = 0.70f, sx = 1.78f, sy = 0.10f, sz = 2.48f, rgb = woodDarkRgb)
        for (sx in listOf(-1f, 1f)) {
            for (sz in listOf(-1f, 1f)) {
                ctx.drawMesh(ctx.cylMesh, cartM, tx = sx * 0.82f, ty = 0.24f, tz = sz * 0.78f, rzDeg = 90f, sx = 0.48f, sy = 0.12f, sz = 0.48f, rgb = metalRgb)
            }
        }
        ctx.drawMesh(ctx.sphereMesh, cartM, ty = 0.85f, tz = -1.05f, sx = 0.24f, sy = 0.24f, sz = 0.24f, rgb = goldRgb, emissive = goldEmissive)
    }

    private fun drawRaft(ctx: GlShaderContext, raftM: FloatArray) {
        for (i in 0 until 5) {
            ctx.drawMesh(ctx.cylMesh, raftM, tx = (i - 2) * 0.42f, ty = 0.12f, rxDeg = 90f, sx = 0.40f, sy = 2.9f, sz = 0.40f, rgb = woodRgb)
        }
        for (z in listOf(-0.9f, 0.9f)) {
            ctx.drawMesh(ctx.boxMesh, raftM, ty = 0.30f, tz = z, sx = 2.2f, sy = 0.05f, sz = 0.1f, rgb = woodDarkRgb)
        }
    }

    private fun drawZipBar(ctx: GlShaderContext, zipM: FloatArray) {
        ctx.drawMesh(ctx.cylMesh, zipM, ty = 0.35f, sx = 0.06f, sy = 0.7f, sz = 0.06f, rgb = woodDarkRgb)
        ctx.drawMesh(ctx.cylMesh, zipM, rzDeg = 90f, sx = 0.1f, sy = 0.9f, sz = 0.1f, rgb = metalRgb)
        for (sx in listOf(-0.28f, 0.28f)) {
            ctx.drawMesh(ctx.cylMesh, zipM, tx = sx, ty = -0.25f, sx = 0.05f, sy = 0.55f, sz = 0.05f, rgb = woodDarkRgb)
        }
    }

    private fun drawChaser(ctx: GlShaderContext, chM: FloatArray) {
        val bodyCol = floatArrayOf(0.141f, 0.102f, 0.2f)
        val bodyEm = floatArrayOf(0.18f, 0.085f, 0.215f)
        ctx.drawMesh(ctx.octMesh, chM, ty = 0.95f, sx = 1.9f, sy = 1.8f, sz = 2.0f, rgb = bodyCol, emissive = bodyEm)
        ctx.drawMesh(ctx.coneMesh, chM, ty = 1.95f, sx = 1.0f, sy = 0.9f, sz = 1.0f, rgb = floatArrayOf(0.078f, 0.051f, 0.125f))
        val eyeCol = floatArrayOf(1f, 0.498f, 0.749f)
        val hornCol = floatArrayOf(0.227f, 0.141f, 0.314f)
        for (side in listOf(-1f, 1f)) {
            ctx.drawMesh(ctx.sphereMesh, chM, tx = side * 0.28f, ty = 1.15f, tz = -0.8f, sx = 0.22f, sy = 0.22f, sz = 0.22f, rgb = eyeCol, unlit = true)
            ctx.drawMesh(ctx.coneMesh, chM, tx = side * 0.42f, ty = 1.75f, tz = 0.2f, rzDeg = Math.toDegrees((side * 0.4f).toDouble()).toFloat(), sx = 0.24f, sy = 0.5f, sz = 0.24f, rgb = hornCol)
        }
        ctx.drawBillboard(chM[12], chM[13] + 1.1f, chM[14], 4.0f, 4.0f, floatArrayOf(0.56f, 0.31f, 0.84f), 0.4f, ctx.glowTexId, additive = true)
    }
}
