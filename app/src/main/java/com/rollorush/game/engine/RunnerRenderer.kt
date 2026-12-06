package com.rollorush.game.engine

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.rollorush.game.data.BiomeDef
import com.rollorush.game.data.HollowUniverse
import com.rollorush.game.data.SaveRepository
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

class RunnerRenderer(
    private val context: Context,
    private val engine: GameEngine,
) : GLSurfaceView.Renderer {

    private var ctx: GlShaderContext? = null
    private var particleProgram = 0

    private var skyMesh: GlMesh? = null
    private var chevronMesh: GlMesh? = null
    private var cornerRingMesh: GlMesh? = null
    private var skyTexId = 0
    private var coinTexId = 0
    private var sparkleTexId = 0
    private var glowTexId = 0
    private var dotTexId = 0

    private val puffleDrawer = PuffleGlDrawer()

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val identityM = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private val pieceM = FloatArray(16)

    private var lastTimeNs = 0L

    // Cached biome & time-of-day colors
    private var biome: BiomeDef = engine.world.biome
    private var skyTint = floatArrayOf(1f, 0.85f, 0.94f)
    private var fogColor = floatArrayOf(0.95f, 0.84f, 0.92f)
    private var sunColor = floatArrayOf(1f, 0.965f, 0.91f)
    private var hemiSky = floatArrayOf(1f, 1f, 1f)
    private var hemiGround = floatArrayOf(0.663f, 0.690f, 0.847f)

    private var floorRgb = floatArrayOf(0.9f, 0.85f, 0.77f)
    private var floorAltRgb = floatArrayOf(0.85f, 0.80f, 0.70f)
    private var baseRgb = floatArrayOf(0.45f, 0.40f, 0.35f)
    private var railRgb = floatArrayOf(0.78f, 0.71f, 0.61f)
    private var rimRgb = floatArrayOf(1f, 0.94f, 0.84f)
    private var seamRgb = floatArrayOf(0.70f, 0.63f, 0.54f)
    private var laneRgb = floatArrayOf(1f, 0.96f, 0.90f)
    private var leafRgb = floatArrayOf(0.37f, 0.75f, 0.30f)
    private var leafDarkRgb = floatArrayOf(0.25f, 0.60f, 0.24f)
    private var crystalRgb = floatArrayOf(0.56f, 0.94f, 1f)
    private var statueRgb = floatArrayOf(0.77f, 0.72f, 0.64f)
    private var rockRgb = floatArrayOf(0.66f, 0.60f, 0.54f)
    private var waterRgb = floatArrayOf(0.37f, 0.85f, 0.91f)
    private var grassRgb = floatArrayOf(0.49f, 0.88f, 0.31f)
    private var blossomRgb = floatArrayOf(1f, 0.62f, 0.81f)
    private var farRidgeRgb = floatArrayOf(0.75f, 0.68f, 0.78f)
    private var farMtnRgb = floatArrayOf(0.64f, 0.56f, 0.68f)
    private var farCrystalRgb = floatArrayOf(0.76f, 0.86f, 0.96f)
    private var cloudRgb = floatArrayOf(1f, 0.96f, 0.98f)
    private var cloudShadeRgb = floatArrayOf(0.90f, 0.84f, 0.92f)
    private var celestialRgb = floatArrayOf(1f, 0.96f, 0.80f)
    private var celestialHaloRgb = floatArrayOf(1f, 0.90f, 0.60f)

    private val whiteRgb = floatArrayOf(1f, 1f, 1f)
    private val trunkRgb = floatArrayOf(0.561f, 0.396f, 0.278f)
    private val woodRgb = floatArrayOf(0.725f, 0.541f, 0.408f)
    private val woodDarkRgb = floatArrayOf(0.494f, 0.345f, 0.235f)
    private val statueDarkRgb = floatArrayOf(0.561f, 0.506f, 0.439f)
    private val goldRgb = floatArrayOf(1f, 0.812f, 0.271f)
    private val gemRgb = floatArrayOf(1f, 0.722f, 0.863f)
    private val gemEm = floatArrayOf(0.5f, 0.155f, 0.294f)
    private val spikeRgb = floatArrayOf(0.941f, 0.902f, 0.824f)
    private val fireRgb = floatArrayOf(1f, 0.541f, 0.165f)
    private val flameRgb = floatArrayOf(1f, 0.827f, 0.431f)
    private val runeRgb = floatArrayOf(1f, 0.839f, 0.941f)
    private val arrowRgb = floatArrayOf(1f, 0.914f, 0.659f)
    private val pitRgb = floatArrayOf(0.106f, 0.078f, 0.141f)
    private val pitRimRgb = floatArrayOf(0.435f, 0.353f, 0.478f)
    private val boulderRgb = floatArrayOf(0.659f, 0.604f, 0.690f)
    private val metalRgb = floatArrayOf(0.604f, 0.651f, 0.722f)
    private val ropeRgb = floatArrayOf(0.435f, 0.353f, 0.267f)
    private val foamRgb = floatArrayOf(0.847f, 0.984f, 1f)

    // Cross-runner architectural accents (Subway Surfers, Mario Run, Temple Run, Space RUN)
    private val subwayBlueRgb = floatArrayOf(0.18f, 0.54f, 0.90f)
    private val subwayRedRgb = floatArrayOf(0.90f, 0.24f, 0.28f)
    private val subwayYellowRgb = floatArrayOf(1.0f, 0.84f, 0.16f)
    private val steelDarkRgb = floatArrayOf(0.22f, 0.25f, 0.32f)
    private val steelLightRgb = floatArrayOf(0.76f, 0.81f, 0.88f)
    private val marioBrickRgb = floatArrayOf(0.80f, 0.36f, 0.22f)
    private val marioPipeRgb = floatArrayOf(0.18f, 0.76f, 0.28f)
    private val marioPipeDarkRgb = floatArrayOf(0.10f, 0.50f, 0.18f)
    private val spaceTileRgb = floatArrayOf(0.14f, 0.17f, 0.32f)
    private val spaceTileAltRgb = floatArrayOf(0.19f, 0.23f, 0.42f)
    private val neonCyanRgb = floatArrayOf(0.20f, 0.95f, 1.0f)
    private val neonPinkRgb = floatArrayOf(1.0f, 0.32f, 0.74f)
    private val templeStoneRgb = floatArrayOf(0.56f, 0.52f, 0.45f)
    private val templeMossRgb = floatArrayOf(0.26f, 0.58f, 0.32f)

    @Volatile
    private var themeDirty = true

    init {
        engine.onSpeciesVisualChanged = { puffleDrawer.invalidateSpecies() }
        engine.onBiomeVisualChanged = { b ->
            biome = b
            themeDirty = true
        }
    }

    fun markThemeDirty() {
        themeDirty = true
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(1f, 0.839f, 0.918f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        val stdProgram = compileProgram(STD_VERT, STD_FRAG)
        val vtxProgram = compileProgram(VTX_VERT, VTX_FRAG)
        particleProgram = compileProgram(PART_VERT, PART_FRAG)

        skyTexId = TextureHelper.loadAssetTexture(context, "sky_islands.webp")
        coinTexId = TextureHelper.loadAssetTexture(context, "star_coin.webp")
        sparkleTexId = TextureHelper.loadAssetTexture(context, "sparkle.webp")
        glowTexId = TextureHelper.createSoftCircleTexture(128, 0.5f)
        dotTexId = TextureHelper.createSoftCircleTexture(128, 0.75f)
        val shadowTexId = TextureHelper.createSoftCircleTexture(128, 0.35f)

        skyMesh = MeshFactory.createSphere(rings = 24, sectors = 36, radius = 420f, invert = true)
        chevronMesh = MeshFactory.createChevron()
        cornerRingMesh = MeshFactory.createTorus(
            majorR = WorldGenerator.CORNER_R + WorldGenerator.TRACK_HALF + 0.62f,
            minorR = 0.32f,
            majorSeg = 40,
            minorSeg = 6,
        )

        ctx = GlShaderContext(
            stdProgram = stdProgram,
            vtxProgram = vtxProgram,
            boxMesh = MeshFactory.createBox(),
            sphereMesh = MeshFactory.createSphere(12, 16, 0.5f, invert = false),
            hiSphereMesh = MeshFactory.createSphere(24, 32, 0.5f, invert = false),
            cylMesh = MeshFactory.createCylinder(16, 0.5f, 1f),
            hiCylMesh = MeshFactory.createCylinder(24, 0.5f, 1f),
            coneMesh = MeshFactory.createCone(8, 0.5f, 1f),
            hiConeMesh = MeshFactory.createCone(20, 0.5f, 1f),
            octMesh = MeshFactory.createOctahedron(0.5f),
            torusMesh = MeshFactory.createTorus(0.5f, 0.06f, 20, 8),
            hiTorusMesh = MeshFactory.createTorus(0.5f, 0.06f, 32, 12),
            smileTorus = MeshFactory.createTorus(0.050f, 0.011f, 20, 10, PI.toFloat()),
            haloTorus = MeshFactory.createTorus(0.22f, 0.032f, 32, 10),
            quadMesh = MeshFactory.createQuad(),
            glowTexId = glowTexId,
            shadowTexId = shadowTexId,
        )
        puffleDrawer.invalidateSpecies()
        themeDirty = true
        lastTimeNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 60f, aspect, 0.1f, 900f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastTimeNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.1f)
        lastTimeNs = now

        var remaining = dt
        while (remaining > 0f) {
            val step = remaining.coerceAtMost(1f / 60f)
            engine.updateFrame(step)
            remaining -= step
        }

        if (themeDirty) {
            applyTheme()
            themeDirty = false
        }

        val c = ctx ?: return
        GLES20.glClearColor(fogColor[0], fogColor[1], fogColor[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        Matrix.setLookAtM(
            viewMatrix, 0,
            engine.camPosX, engine.camPosY, engine.camPosZ,
            engine.camLookX, engine.camLookY, engine.camLookZ,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        c.setVp(vpMatrix)

        // Extract camera right & up from viewMatrix (column-major rows 0 & 1)
        c.camRightX = viewMatrix[0]; c.camRightY = viewMatrix[4]; c.camRightZ = viewMatrix[8]
        c.camUpX = viewMatrix[1]; c.camUpY = viewMatrix[5]; c.camUpZ = viewMatrix[9]

        uploadLightingUniforms(c)

        // 1. Multi-layer parallax scrolling background (sky, celestial, far peaks, clouds, floating islands)
        drawParallaxBackground(c)

        // 2. Track pieces (straights, chasms, bridges & corners)
        drawWorldPieces(c)

        // 2b. Multi-tier platforms & bounce/boost pads
        drawPlatformsAndPads(c)

        // 3. Obstacles & Hollow gates
        drawObstaclesAndGates(c)

        // 4. Puffle, companions, rides, board & guardian chaser
        puffleDrawer.drawPlayerAndCompanions(c, engine, engine.save.current, dt)

        // 5. Pickups (coins, gems, power-ups)
        drawPickups(c)

        // 6. Particle system
        engine.particles.render(
            program = particleProgram,
            vpMatrix = vpMatrix,
            camRightX = c.camRightX, camRightY = c.camRightY, camRightZ = c.camRightZ,
            camUpX = c.camUpX, camUpY = c.camUpY, camUpZ = c.camUpZ,
            texId = dotTexId,
        )
    }

    private fun applyTheme() {
        val b = biome
        val rock = hexToRgb(b.rock)
        val rockDark = hexToRgb(b.rockDark)
        val crystal = hexToRgb(b.crystal)

        floorRgb = lerpRgb(rock, whiteRgb, 0.66f)
        floorAltRgb = lerpRgb(rock, whiteRgb, 0.56f)
        baseRgb = floatArrayOf(rockDark[0] * 0.72f, rockDark[1] * 0.72f, rockDark[2] * 0.72f)
        railRgb = lerpRgb(rock, whiteRgb, 0.40f)
        seamRgb = lerpRgb(rockDark, whiteRgb, 0.15f)
        rimRgb = lerpRgb(crystal, whiteRgb, 0.55f)
        laneRgb = lerpRgb(crystal, whiteRgb, 0.70f)
        leafRgb = hexToRgb(b.leaf)
        leafDarkRgb = hexToRgb(b.leafDark)
        crystalRgb = crystal
        statueRgb = lerpRgb(rock, whiteRgb, 0.35f)
        rockRgb = lerpRgb(rockDark, whiteRgb, 0.20f)
        waterRgb = lerpRgb(crystal, floatArrayOf(0.22f, 0.776f, 0.878f), 0.5f)
        grassRgb = hexToRgb(b.grass)
        blossomRgb = hexToRgb(b.blossom)

        val season = SaveRepository.currentSeason()
        skyTint = hexToRgb(if (engine.world.biomeIndex == 0 && season != null) season.sky else b.sky)
        fogColor = hexToRgb(if (engine.world.biomeIndex == 0 && season != null) season.fog else b.fog)

        when (engine.save.current.timeOfDay) {
            "sunset" -> {
                sunColor = floatArrayOf(1f, 0.627f, 0.376f)
                fogColor = floatArrayOf(1f, 0.816f, 0.627f)
                skyTint = floatArrayOf(1f, 0.69f, 0.502f)
                hemiSky = floatArrayOf(1f, 0.88f, 0.82f)
                hemiGround = floatArrayOf(0.55f, 0.42f, 0.58f)
                cloudRgb = floatArrayOf(1f, 0.86f, 0.74f)
                cloudShadeRgb = floatArrayOf(0.88f, 0.63f, 0.62f)
                celestialRgb = floatArrayOf(1f, 0.64f, 0.36f)
                celestialHaloRgb = floatArrayOf(1f, 0.48f, 0.30f)
            }
            "night" -> {
                sunColor = floatArrayOf(0.502f, 0.565f, 1f)
                fogColor = floatArrayOf(0.102f, 0.102f, 0.227f)
                skyTint = floatArrayOf(0.22f, 0.22f, 0.45f)
                hemiSky = floatArrayOf(0.45f, 0.48f, 0.75f)
                hemiGround = floatArrayOf(0.14f, 0.12f, 0.24f)
                cloudRgb = floatArrayOf(0.32f, 0.34f, 0.56f)
                cloudShadeRgb = floatArrayOf(0.18f, 0.19f, 0.36f)
                celestialRgb = floatArrayOf(0.90f, 0.94f, 1f)
                celestialHaloRgb = floatArrayOf(0.52f, 0.62f, 1f)
            }
            else -> {
                sunColor = floatArrayOf(1f, 0.965f, 0.91f)
                hemiSky = floatArrayOf(1f, 1f, 1f)
                hemiGround = floatArrayOf(0.663f, 0.690f, 0.847f)
                cloudRgb = lerpRgb(whiteRgb, skyTint, 0.14f)
                cloudShadeRgb = lerpRgb(cloudRgb, fogColor, 0.42f)
                celestialRgb = floatArrayOf(1f, 0.96f, 0.80f)
                celestialHaloRgb = floatArrayOf(1f, 0.90f, 0.58f)
            }
        }

        // Atmospheric-perspective haze colors for distant unlit parallax silhouettes
        farRidgeRgb = lerpRgb(lerpRgb(rock, skyTint, 0.38f), fogColor, 0.68f)
        farMtnRgb = lerpRgb(lerpRgb(rockDark, crystal, 0.26f), fogColor, 0.50f)
        farCrystalRgb = lerpRgb(crystal, fogColor, 0.42f)
    }

    private fun cellHash(gx: Int, gz: Int, salt: Int): Float {
        var n = gx * 374761393 + gz * 668265263 + salt * 1442695041
        n = (n xor (n ushr 13)) * 1274126177
        n = n xor (n ushr 16)
        return ((n and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat())
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        if (edge0 == edge1) return if (x >= edge1) 1f else 0f
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun minTrackClearance(wx: Float, wz: Float): Float {
        var minD = Float.MAX_VALUE
        val pieces = engine.world.pieces
        for (i in pieces.indices) {
            val p = pieces[i]
            if (!p.isCorner) {
                val fx = sin(p.yaw0)
                val fz = -cos(p.yaw0)
                val vx = wx - p.startX
                val vz = wz - p.startZ
                val t = (vx * fx + vz * fz).coerceIn(0f, p.len)
                val dx = wx - (p.startX + fx * t)
                val dz = wz - (p.startZ + fz * t)
                val d = sqrt(dx * dx + dz * dz)
                if (d < minD) minD = d
            } else {
                val dx = wx - p.centerX
                val dz = wz - p.centerZ
                val d = abs(sqrt(dx * dx + dz * dz) - p.radius)
                if (d < minD) minD = d
            }
        }
        val pdx = wx - engine.playerX
        val pdz = wz - engine.playerZ
        val pd = sqrt(pdx * pdx + pdz * pdz)
        if (pd < minD) minD = pd
        val cdx = wx - engine.camPosX
        val cdz = wz - engine.camPosZ
        val cd = sqrt(cdx * cdx + cdz * cdz)
        if (cd < minD) minD = cd
        return minD
    }

    private fun drawParallaxBackground(c: GlShaderContext) {
        val camX = engine.camPosX
        val camY = engine.camPosY
        val camZ = engine.camPosZ
        val t = engine.time
        val tod = engine.save.current.timeOfDay

        // Layer 0: Slowly drifting painted sky dome (parallax ~0.04)
        skyMesh?.let { sky ->
            GLES20.glDepthMask(false)
            val skyYaw = (t * 0.65f + engine.playerS * 0.08f) % 360f
            val skyPitch = sin(t * 0.09f) * 1.6f
            c.drawMesh(
                sky, identityM,
                tx = camX, ty = camY, tz = camZ,
                rxDeg = skyPitch, ryDeg = skyYaw,
                rgb = skyTint, texId = skyTexId, unlit = true,
            )
            GLES20.glDepthMask(true)
        }

        // Layer 1: Celestial Sun/Moon + Glow Halo + Night Twinkle Stars (parallax ~0.02)
        val celAz = -0.52f + (camX * 0.00045f - camZ * 0.00035f) + sin(t * 0.025f) * 0.025f
        val celDist = 290f
        val celElev = when (tod) {
            "sunset" -> 42f
            "night" -> 95f
            else -> 105f
        }
        val celX = camX + sin(celAz) * celDist
        val celY = camY + celElev
        val celZ = camZ - cos(celAz) * celDist

        c.drawBillboard(
            celX, celY, celZ,
            sx = if (tod == "sunset") 112f else 88f,
            sy = if (tod == "sunset") 112f else 88f,
            rgb = celestialHaloRgb,
            alpha = if (tod == "sunset") 0.65f else 0.45f,
            texId = glowTexId,
            additive = true,
        )
        GLES20.glDepthMask(false)
        val discScale = if (tod == "sunset") 26f else 20f
        c.drawMesh(
            c.hiSphereMesh, identityM,
            tx = celX, ty = celY, tz = celZ,
            sx = discScale, sy = discScale, sz = discScale,
            rgb = celestialRgb, unlit = true,
        )

        if (tod == "night") {
            val starDrift = t * 0.006f + (camX * 0.0003f - camZ * 0.0003f)
            for (i in 0 until 16) {
                val az = (i / 16f) * (2f * PI.toFloat()) + starDrift + cellHash(i, 7, 1) * 0.3f
                val el = 38f + cellHash(i, 13, 2) * 105f
                val r = 265f
                val sx = camX + sin(az) * r
                val sz = camZ - cos(az) * r
                val twinkle = 0.35f + 0.55f * abs(sin(t * 1.9f + i * 1.37f))
                val szStar = 4.2f + cellHash(i, 19, 3) * 4.5f
                c.drawBillboard(sx, camY + el, sz, szStar, szStar, whiteRgb, twinkle, sparkleTexId, additive = true)
            }
            GLES20.glDepthMask(false)
        }

        // Layer 2a: Outer Horizon Mountain Belt (parallax 0.11x, unlit + aerial haze)
        run {
            val p = 0.11f
            val step = 105f
            val ax = camX * p
            val az = camZ * p
            val cgx = floor(ax / step).toInt()
            val cgz = floor(az / step).toInt()
            for (dz in -3..3) {
                for (dx in -3..3) {
                    val gx = cgx + dx
                    val gz = cgz + dz
                    if (cellHash(gx, gz, 101) < 0.28f) continue
                    val ox = (cellHash(gx, gz, 102) - 0.5f) * step * 0.65f
                    val oz = (cellHash(gx, gz, 103) - 0.5f) * step * 0.65f
                    val wx = camX + (gx * step + ox - ax)
                    val wz = camZ + (gz * step + oz - az)
                    val d = sqrt((wx - camX) * (wx - camX) + (wz - camZ) * (wz - camZ))
                    if (d < 165f || d > 315f) continue
                    val env = smoothstep(165f, 195f, d) * (1f - smoothstep(265f, 315f, d))
                    if (env < 0.04f) continue
                    val width = (72f + cellHash(gx, gz, 104) * 48f) * (0.65f + 0.35f * env)
                    val height = (54f + cellHash(gx, gz, 105) * 46f) * env
                    val yaw = cellHash(gx, gz, 106) * 360f
                    c.drawMesh(
                        c.coneMesh, identityM,
                        tx = wx, ty = -18f + height * 0.42f, tz = wz,
                        ryDeg = yaw, sx = width, sy = height, sz = width * 0.85f,
                        rgb = farRidgeRgb, unlit = true,
                    )
                }
            }
        }

        // Layer 2b: Inner Mountain & Crystal Spire Ridge (parallax 0.21x, unlit + aerial haze)
        run {
            val p = 0.21f
            val step = 82f
            val ax = camX * p
            val az = camZ * p
            val cgx = floor(ax / step).toInt()
            val cgz = floor(az / step).toInt()
            for (dz in -3..3) {
                for (dx in -3..3) {
                    val gx = cgx + dx
                    val gz = cgz + dz
                    if (cellHash(gx, gz, 201) < 0.34f) continue
                    val ox = (cellHash(gx, gz, 202) - 0.5f) * step * 0.65f
                    val oz = (cellHash(gx, gz, 203) - 0.5f) * step * 0.65f
                    val wx = camX + (gx * step + ox - ax)
                    val wz = camZ + (gz * step + oz - az)
                    val d = sqrt((wx - camX) * (wx - camX) + (wz - camZ) * (wz - camZ))
                    if (d < 130f || d > 240f) continue
                    val env = smoothstep(130f, 155f, d) * (1f - smoothstep(200f, 240f, d))
                    if (env < 0.04f) continue
                    val width = (46f + cellHash(gx, gz, 204) * 34f) * (0.6f + 0.4f * env)
                    val height = (34f + cellHash(gx, gz, 205) * 32f) * env
                    val yaw = cellHash(gx, gz, 206) * 360f
                    c.drawMesh(
                        c.coneMesh, identityM,
                        tx = wx, ty = -15f + height * 0.40f, tz = wz,
                        ryDeg = yaw, sx = width, sy = height, sz = width,
                        rgb = farMtnRgb, unlit = true,
                    )
                    if (cellHash(gx, gz, 207) > 0.62f) {
                        val spH = height * 0.52f
                        c.drawMesh(
                            c.octMesh, identityM,
                            tx = wx + width * 0.16f, ty = -15f + height * 0.58f, tz = wz,
                            ryDeg = yaw + 25f, sx = width * 0.22f, sy = spH, sz = width * 0.22f,
                            rgb = farCrystalRgb, unlit = true,
                        )
                    }
                }
            }
        }

        // Layer 3: Wind-Drifted High Cloud Banks (parallax 0.29x + wind scroll)
        run {
            val p = 0.29f
            val step = 56f
            val ax = camX * p + t * 1.65f
            val az = camZ * p + t * 0.55f
            val cgx = floor(ax / step).toInt()
            val cgz = floor(az / step).toInt()
            for (dz in -3..3) {
                for (dx in -3..3) {
                    val gx = cgx + dx
                    val gz = cgz + dz
                    if (cellHash(gx, gz, 301) < 0.42f) continue
                    val ox = (cellHash(gx, gz, 302) - 0.5f) * step * 0.6f
                    val oz = (cellHash(gx, gz, 303) - 0.5f) * step * 0.6f
                    val wx = camX + (gx * step + ox - ax)
                    val wz = camZ + (gz * step + oz - az)
                    val d = sqrt((wx - camX) * (wx - camX) + (wz - camZ) * (wz - camZ))
                    if (d < 44f || d > 195f) continue
                    val env = smoothstep(44f, 68f, d) * (1f - smoothstep(160f, 195f, d))
                    if (env < 0.05f) continue
                    val phase = cellHash(gx, gz, 304) * 6.28f
                    val wy = 16.5f + cellHash(gx, gz, 305) * 14f + sin(t * 0.5f + phase) * 0.45f
                    val sc = (1.0f + cellHash(gx, gz, 306) * 0.85f) * env
                    // Underside shadow puff + three sunlit puffs
                    c.drawMesh(c.sphereMesh, identityM, tx = wx, ty = wy - 0.7f * sc, tz = wz, sx = 12f * sc, sy = 3.2f * sc, sz = 7.4f * sc, rgb = cloudShadeRgb, unlit = true)
                    c.drawMesh(c.sphereMesh, identityM, tx = wx, ty = wy + 0.5f * sc, tz = wz, sx = 10.5f * sc, sy = 4.5f * sc, sz = 7.0f * sc, rgb = cloudRgb, unlit = true)
                    c.drawMesh(c.sphereMesh, identityM, tx = wx - 4.2f * sc, ty = wy - 0.1f * sc, tz = wz + 1.1f * sc, sx = 7.2f * sc, sy = 3.5f * sc, sz = 5.4f * sc, rgb = cloudRgb, unlit = true)
                    c.drawMesh(c.sphereMesh, identityM, tx = wx + 4.4f * sc, ty = wy, tz = wz - 0.9f * sc, sx = 6.8f * sc, sy = 3.3f * sc, sz = 5.2f * sc, rgb = cloudRgb, unlit = true)
                }
            }
        }
        GLES20.glDepthMask(true)

        // Layer 4: Mid-Far Floating Hollow Islands & Crystal Monoliths (parallax 0.46x, lit + shader fog)
        run {
            val p = 0.46f
            val step = 48f
            val ax = camX * p
            val az = camZ * p
            val cgx = floor(ax / step).toInt()
            val cgz = floor(az / step).toInt()
            for (dz in -3..3) {
                for (dx in -3..3) {
                    val gx = cgx + dx
                    val gz = cgz + dz
                    if (cellHash(gx, gz, 401) < 0.36f) continue
                    val ox = (cellHash(gx, gz, 402) - 0.5f) * step * 0.62f
                    val oz = (cellHash(gx, gz, 403) - 0.5f) * step * 0.62f
                    val wx = camX + (gx * step + ox - ax)
                    val wz = camZ + (gz * step + oz - az)
                    val d = sqrt((wx - camX) * (wx - camX) + (wz - camZ) * (wz - camZ))
                    if (d < 36f || d > 176f) continue
                    val clearD = minTrackClearance(wx, wz)
                    if (clearD < 15f) continue
                    val env = smoothstep(36f, 52f, d) * (1f - smoothstep(145f, 176f, d)) * smoothstep(15f, 25f, clearD)
                    if (env < 0.05f) continue

                    val sc = (0.78f + cellHash(gx, gz, 404) * 0.62f) * env
                    val phase = cellHash(gx, gz, 405) * 6.28f
                    val highRoll = cellHash(gx, gz, 406)
                    val wy = (if (highRoll > 0.42f) 4.2f + highRoll * 10.5f else -9.5f - highRoll * 6.5f) + sin(t * 0.85f + phase) * 0.48f
                    val yaw = cellHash(gx, gz, 407) * 360f

                    // Inverted rocky spire base + biome turf cap
                    c.drawMesh(c.coneMesh, identityM, tx = wx, ty = wy - 2.6f * sc, tz = wz, rxDeg = 180f, ryDeg = yaw, sx = 6.2f * sc, sy = 7.4f * sc, sz = 6.2f * sc, rgb = rockRgb)
                    c.drawMesh(c.cylMesh, identityM, tx = wx, ty = wy + 1.35f * sc, tz = wz, sx = 6.6f * sc, sy = 1.05f * sc, sz = 6.6f * sc, rgb = grassRgb)

                    if (cellHash(gx, gz, 408) > 0.48f) {
                        // Stylized Hollow tree crown
                        c.drawMesh(c.cylMesh, identityM, tx = wx, ty = wy + 3.0f * sc, tz = wz, sx = 0.72f * sc, sy = 2.6f * sc, sz = 0.72f * sc, rgb = trunkRgb)
                        val crownCol = if (cellHash(gx, gz, 409) > 0.68f) blossomRgb else leafRgb
                        c.drawMesh(c.sphereMesh, identityM, tx = wx, ty = wy + 4.9f * sc, tz = wz, sx = 3.6f * sc, sy = 2.9f * sc, sz = 3.6f * sc, rgb = crownCol)
                    } else {
                        // Glowing crystal spire cluster
                        c.drawMesh(c.octMesh, identityM, tx = wx, ty = wy + 3.6f * sc, tz = wz, ryDeg = yaw, sx = 2.1f * sc, sy = 4.8f * sc, sz = 2.1f * sc, rgb = crystalRgb, emissive = crystalRgb, spec = 0.25f)
                        c.drawMesh(c.octMesh, identityM, tx = wx + 1.4f * sc, ty = wy + 2.6f * sc, tz = wz - 0.8f * sc, ryDeg = yaw + 35f, sx = 1.2f * sc, sy = 2.6f * sc, sz = 1.2f * sc, rgb = crystalRgb)
                    }
                }
            }
        }

        // Layer 5: Near-Midground Floating Islets & Flora (parallax 0.72x, lit + fast flanking motion)
        run {
            val p = 0.72f
            val step = 32f
            val ax = camX * p
            val az = camZ * p
            val cgx = floor(ax / step).toInt()
            val cgz = floor(az / step).toInt()
            for (dz in -3..3) {
                for (dx in -3..3) {
                    val gx = cgx + dx
                    val gz = cgz + dz
                    if (cellHash(gx, gz, 501) < 0.46f) continue
                    val ox = (cellHash(gx, gz, 502) - 0.5f) * step * 0.58f
                    val oz = (cellHash(gx, gz, 503) - 0.5f) * step * 0.58f
                    val wx = camX + (gx * step + ox - ax)
                    val wz = camZ + (gz * step + oz - az)
                    val d = sqrt((wx - camX) * (wx - camX) + (wz - camZ) * (wz - camZ))
                    if (d < 22f || d > 122f) continue
                    val clearD = minTrackClearance(wx, wz)
                    if (clearD < 12.5f) continue
                    val env = smoothstep(22f, 34f, d) * (1f - smoothstep(98f, 122f, d)) * smoothstep(12.5f, 20.5f, clearD)
                    if (env < 0.05f) continue

                    val sc = (0.62f + cellHash(gx, gz, 504) * 0.52f) * env
                    val phase = cellHash(gx, gz, 505) * 6.28f
                    val wy = -3.4f + cellHash(gx, gz, 506) * 9.0f + sin(t * 1.15f + phase) * 0.36f
                    val yaw = cellHash(gx, gz, 507) * 360f

                    c.drawMesh(c.coneMesh, identityM, tx = wx, ty = wy - 1.4f * sc, tz = wz, rxDeg = 180f, ryDeg = yaw, sx = 3.2f * sc, sy = 3.8f * sc, sz = 3.2f * sc, rgb = rockRgb)
                    c.drawMesh(c.cylMesh, identityM, tx = wx, ty = wy + 0.65f * sc, tz = wz, sx = 3.5f * sc, sy = 0.65f * sc, sz = 3.5f * sc, rgb = grassRgb)

                    if (cellHash(gx, gz, 508) > 0.5f) {
                        val bushCol = if (cellHash(gx, gz, 509) > 0.5f) blossomRgb else leafDarkRgb
                        c.drawMesh(c.octMesh, identityM, tx = wx, ty = wy + 1.65f * sc, tz = wz, ryDeg = yaw, sx = 2.0f * sc, sy = 1.9f * sc, sz = 2.0f * sc, rgb = bushCol)
                    } else {
                        // Floating lantern orb
                        c.drawMesh(c.cylMesh, identityM, tx = wx, ty = wy + 1.55f * sc, tz = wz, sx = 0.32f * sc, sy = 1.3f * sc, sz = 0.32f * sc, rgb = statueDarkRgb)
                        c.drawMesh(c.sphereMesh, identityM, tx = wx, ty = wy + 2.45f * sc, tz = wz, sx = 0.95f * sc, sy = 0.95f * sc, sz = 0.95f * sc, rgb = flameRgb, emissive = flameRgb, unlit = true)
                    }
                }
            }
        }
    }

    private fun uploadLightingUniforms(c: GlShaderContext) {
        val sx = 0.4f; val sy = 0.82f; val sz = 0.42f
        GLES20.glUseProgram(c.stdProgram)
        GLES20.glUniform3f(c.uSunDir, sx, sy, sz)
        GLES20.glUniform3f(c.uSunColor, sunColor[0], sunColor[1], sunColor[2])
        GLES20.glUniform3f(c.uHemiSky, hemiSky[0], hemiSky[1], hemiSky[2])
        GLES20.glUniform3f(c.uHemiGround, hemiGround[0], hemiGround[1], hemiGround[2])
        GLES20.glUniform3f(c.uFogColor, fogColor[0], fogColor[1], fogColor[2])
        GLES20.glUniform1f(c.uFogNear, 62f)
        GLES20.glUniform1f(c.uFogFar, 185f)
        GLES20.glUniform3f(c.uCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)

        GLES20.glUseProgram(c.vtxProgram)
        GLES20.glUniform3f(c.vuSunDir, sx, sy, sz)
        GLES20.glUniform3f(c.vuSunColor, sunColor[0], sunColor[1], sunColor[2])
        GLES20.glUniform3f(c.vuHemiSky, hemiSky[0], hemiSky[1], hemiSky[2])
        GLES20.glUniform3f(c.vuHemiGround, hemiGround[0], hemiGround[1], hemiGround[2])
        GLES20.glUniform3f(c.vuFogColor, fogColor[0], fogColor[1], fogColor[2])
        GLES20.glUniform1f(c.vuFogNear, 62f)
        GLES20.glUniform1f(c.vuFogFar, 185f)
        GLES20.glUniform3f(c.vuCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
    }

    private fun drawWorldPieces(c: GlShaderContext) {
        val th = WorldGenerator.TRACK_HALF
        val lw = WorldGenerator.LANE_W

        for (p in engine.world.pieces) {
            if (p.s1 < engine.playerS - 34f || p.s0 > engine.playerS + 165f) continue

            if (!p.isCorner) {
                val fx = sin(p.yaw0); val fz = -cos(p.yaw0)
                val cx = p.startX + fx * p.len * 0.5f
                val cz = p.startZ + fz * p.len * 0.5f
                val yawDeg = -Math.toDegrees(p.yaw0.toDouble()).toFloat()

                Matrix.setIdentityM(pieceM, 0)
                Matrix.translateM(pieceM, 0, cx, 0f, cz)
                Matrix.rotateM(pieceM, 0, yawDeg, 0f, 1f, 0f)

                val st = p.style
                val roadCol = when (st) {
                    RunnerMixStyle.SPACE_RUN -> if (p.altFloor) spaceTileAltRgb else spaceTileRgb
                    RunnerMixStyle.TEMPLE -> lerpRgb(templeStoneRgb, floorRgb, 0.45f)
                    RunnerMixStyle.MARIO -> lerpRgb(floorRgb, marioBrickRgb, 0.18f)
                    RunnerMixStyle.SUBWAY -> lerpRgb(floorAltRgb, steelDarkRgb, 0.24f)
                    RunnerMixStyle.ROLLO -> if (p.altFloor) floorAltRgb else floorRgb
                }
                val curbCol = when (st) {
                    RunnerMixStyle.SPACE_RUN -> neonCyanRgb
                    RunnerMixStyle.MARIO -> marioBrickRgb
                    RunnerMixStyle.SUBWAY -> subwayYellowRgb
                    RunnerMixStyle.TEMPLE -> templeMossRgb
                    RunnerMixStyle.ROLLO -> rimRgb
                }
                val railTrimCol = when (st) {
                    RunnerMixStyle.SPACE_RUN -> neonPinkRgb
                    RunnerMixStyle.SUBWAY -> steelDarkRgb
                    RunnerMixStyle.MARIO -> goldRgb
                    RunnerMixStyle.TEMPLE -> templeStoneRgb
                    RunnerMixStyle.ROLLO -> railRgb
                }

                if (p.gapS0 >= 0f) {
                    // Split straight piece around open chasm gap [gapS0 .. gapS1]
                    val seg1Len = (p.gapS0 - p.s0).coerceAtLeast(0.5f)
                    val seg2Len = (p.s1 - p.gapS1).coerceAtLeast(0.5f)
                    val seg1Tz = -p.len * 0.5f + seg1Len * 0.5f
                    val seg2Tz = p.len * 0.5f - seg2Len * 0.5f

                    c.drawMesh(c.boxMesh, pieceM, ty = -0.25f, tz = seg1Tz, sx = th * 2f, sy = 0.5f, sz = seg1Len, rgb = roadCol)
                    c.drawMesh(c.boxMesh, pieceM, ty = -0.25f, tz = seg2Tz, sx = th * 2f, sy = 0.5f, sz = seg2Len, rgb = roadCol)
                    if (st != RunnerMixStyle.SPACE_RUN) {
                        c.drawMesh(c.boxMesh, pieceM, ty = -3f, tz = seg1Tz, sx = th * 2f + 0.9f, sy = 5.2f, sz = seg1Len + 0.2f, rgb = baseRgb)
                        c.drawMesh(c.boxMesh, pieceM, ty = -3f, tz = seg2Tz, sx = th * 2f + 0.9f, sy = 5.2f, sz = seg2Len + 0.2f, rgb = baseRgb)
                    } else {
                        c.drawMesh(c.boxMesh, pieceM, ty = -0.58f, tz = seg1Tz, sx = th * 2f - 0.5f, sy = 0.16f, sz = seg1Len - 0.2f, rgb = neonPinkRgb, unlit = true)
                        c.drawMesh(c.boxMesh, pieceM, ty = -0.58f, tz = seg2Tz, sx = th * 2f - 0.5f, sy = 0.16f, sz = seg2Len - 0.2f, rgb = neonPinkRgb, unlit = true)
                    }

                    // Glowing chasm edge curbs
                    val edge1Tz = -p.len * 0.5f + seg1Len
                    val edge2Tz = p.len * 0.5f - seg2Len
                    c.drawMesh(c.boxMesh, pieceM, ty = 0.03f, tz = edge1Tz, sx = th * 2f, sy = 0.14f, sz = 0.34f, rgb = curbCol, unlit = st == RunnerMixStyle.SPACE_RUN)
                    c.drawMesh(c.boxMesh, pieceM, ty = 0.03f, tz = edge2Tz, sx = th * 2f, sy = 0.14f, sz = 0.34f, rgb = curbCol, unlit = st == RunnerMixStyle.SPACE_RUN)

                    for (le in listOf(-lw / 2f, lw / 2f)) {
                        c.drawMesh(c.boxMesh, pieceM, tx = le, ty = 0.012f, tz = seg1Tz, sx = 0.05f, sy = 0.02f, sz = seg1Len - 0.3f, rgb = if (st == RunnerMixStyle.SPACE_RUN) neonCyanRgb else laneRgb)
                        c.drawMesh(c.boxMesh, pieceM, tx = le, ty = 0.012f, tz = seg2Tz, sx = 0.05f, sy = 0.02f, sz = seg2Len - 0.3f, rgb = if (st == RunnerMixStyle.SPACE_RUN) neonCyanRgb else laneRgb)
                    }

                    // Narrow plank or neon bridge across the chasm when gapSafeLane is present
                    val safeLane = p.gapSafeLane
                    if (safeLane != null) {
                        val gapLen = p.gapS1 - p.gapS0
                        val gapTz = (edge1Tz + edge2Tz) * 0.5f
                        val bx = safeLane * lw
                        val deckCol = if (st == RunnerMixStyle.SPACE_RUN) spaceTileAltRgb else woodRgb
                        val underCol = if (st == RunnerMixStyle.SPACE_RUN) neonCyanRgb else woodDarkRgb
                        c.drawMesh(c.boxMesh, pieceM, tx = bx, ty = -0.14f, tz = gapTz, sx = lw * 0.88f, sy = 0.28f, sz = gapLen + 0.4f, rgb = deckCol)
                        c.drawMesh(c.boxMesh, pieceM, tx = bx, ty = -0.34f, tz = gapTz, sx = lw * 0.72f, sy = 0.22f, sz = gapLen + 0.2f, rgb = underCol, unlit = st == RunnerMixStyle.SPACE_RUN)
                        for (side in listOf(-1f, 1f)) {
                            c.drawMesh(c.boxMesh, pieceM, tx = bx + side * lw * 0.43f, ty = 0.05f, tz = gapTz, sx = 0.14f, sy = 0.14f, sz = gapLen + 0.2f, rgb = curbCol)
                        }
                        var plankZ = edge1Tz + 0.7f
                        while (plankZ < edge2Tz - 0.5f) {
                            c.drawMesh(c.boxMesh, pieceM, tx = bx, ty = 0.02f, tz = plankZ, sx = lw * 0.84f, sy = 0.04f, sz = 0.28f, rgb = if (st == RunnerMixStyle.SPACE_RUN) neonCyanRgb else woodDarkRgb)
                            plankZ += 1.35f
                        }
                    }

                    for (side in listOf(-1f, 1f)) {
                        c.drawMesh(c.boxMesh, pieceM, tx = side * (th - 0.1f), ty = 0.02f, tz = seg1Tz, sx = 0.34f, sy = 0.16f, sz = seg1Len, rgb = curbCol, unlit = st == RunnerMixStyle.SPACE_RUN)
                        c.drawMesh(c.boxMesh, pieceM, tx = side * (th - 0.1f), ty = 0.02f, tz = seg2Tz, sx = 0.34f, sy = 0.16f, sz = seg2Len, rgb = curbCol, unlit = st == RunnerMixStyle.SPACE_RUN)
                        c.drawMesh(c.boxMesh, pieceM, tx = side * (th + 0.18f), ty = 1.02f, tz = seg1Tz, sx = 0.36f, sy = 0.2f, sz = seg1Len, rgb = railTrimCol)
                        c.drawMesh(c.boxMesh, pieceM, tx = side * (th + 0.18f), ty = 1.02f, tz = seg2Tz, sx = 0.36f, sy = 0.2f, sz = seg2Len, rgb = railTrimCol)
                    }
                } else {
                    c.drawMesh(c.boxMesh, pieceM, ty = -0.25f, sx = th * 2f, sy = 0.5f, sz = p.len, rgb = roadCol)
                    if (st != RunnerMixStyle.SPACE_RUN) {
                        c.drawMesh(c.boxMesh, pieceM, ty = -3f, sx = th * 2f + 0.9f, sy = 5.2f, sz = p.len + 0.4f, rgb = baseRgb)
                    } else {
                        c.drawMesh(c.boxMesh, pieceM, ty = -0.58f, sx = th * 2f - 0.5f, sy = 0.16f, sz = p.len - 0.4f, rgb = neonPinkRgb, unlit = true)
                    }

                    for (side in listOf(-1f, 1f)) {
                        c.drawMesh(c.boxMesh, pieceM, tx = side * (th - 0.1f), ty = 0.02f, sx = 0.34f, sy = 0.16f, sz = p.len, rgb = curbCol, unlit = st == RunnerMixStyle.SPACE_RUN)
                        c.drawMesh(c.boxMesh, pieceM, tx = side * (th + 0.18f), ty = 1.02f, sx = 0.36f, sy = 0.2f, sz = p.len, rgb = railTrimCol)
                    }

                    for (le in listOf(-lw / 2f, lw / 2f)) {
                        c.drawMesh(c.boxMesh, pieceM, tx = le, ty = 0.012f, sx = 0.05f, sy = 0.02f, sz = p.len - 0.6f, rgb = if (st == RunnerMixStyle.SPACE_RUN) neonCyanRgb else laneRgb)
                    }

                    val seamStep = if (st == RunnerMixStyle.SPACE_RUN || st == RunnerMixStyle.MARIO) 2.8f else 5.2f
                    val seamColor = when (st) {
                        RunnerMixStyle.SPACE_RUN -> neonCyanRgb
                        RunnerMixStyle.MARIO -> marioBrickRgb
                        else -> seamRgb
                    }
                    var szPos = -p.len / 2f + 2.5f
                    while (szPos < p.len / 2f - 2f) {
                        c.drawMesh(c.boxMesh, pieceM, ty = 0.008f, tz = szPos, sx = th * 2f - 1.2f, sy = 0.02f, sz = 0.08f, rgb = seamColor, unlit = st == RunnerMixStyle.SPACE_RUN)
                        szPos += seamStep
                    }
                }

                // Style-specific track architecture (Subway rails, Mario ?-pylons, Temple stone arches, RUN neon gates)
                when (st) {
                    RunnerMixStyle.SUBWAY -> {
                        // 3-lane steel train track rails & wooden sleepers
                        for (laneIdx in -1..1) {
                            val lx = laneIdx * lw
                            for (side in listOf(-0.46f, 0.46f)) {
                                if (p.gapS0 < 0f) {
                                    c.drawMesh(c.boxMesh, pieceM, tx = lx + side, ty = 0.026f, sx = 0.07f, sy = 0.05f, sz = p.len - 0.5f, rgb = steelLightRgb)
                                }
                            }
                        }
                        var tz = -p.len / 2f + 1.2f
                        while (tz < p.len / 2f - 1.0f) {
                            val sAt = p.s0 + (tz + p.len * 0.5f)
                            if (p.gapS0 < 0f || sAt < p.gapS0 - 0.5f || sAt > p.gapS1 + 0.5f) {
                                for (laneIdx in -1..1) {
                                    c.drawMesh(c.boxMesh, pieceM, tx = laneIdx * lw, ty = 0.01f, tz = tz, sx = 1.32f, sy = 0.024f, sz = 0.22f, rgb = woodDarkRgb)
                                }
                            }
                            tz += 1.65f
                        }
                        // Overhead steel signal gantry arch every 18m
                        var gz = -p.len / 2f + 9f
                        while (gz < p.len / 2f - 4f) {
                            for (side in listOf(-1f, 1f)) {
                                c.drawMesh(c.boxMesh, pieceM, tx = side * (th + 0.1f), ty = 2.4f, tz = gz, sx = 0.34f, sy = 4.8f, sz = 0.34f, rgb = steelDarkRgb)
                            }
                            c.drawMesh(c.boxMesh, pieceM, ty = 4.65f, tz = gz, sx = th * 2f + 0.8f, sy = 0.42f, sz = 0.38f, rgb = steelDarkRgb)
                            c.drawMesh(c.boxMesh, pieceM, ty = 4.35f, tz = gz, sx = 2.6f, sy = 0.18f, sz = 0.44f, rgb = subwayYellowRgb, unlit = true)
                            gz += 18f
                        }
                    }
                    RunnerMixStyle.TEMPLE -> {
                        // Carved stone temple ruin arches
                        var az = -p.len / 2f + 10f
                        while (az < p.len / 2f - 4f) {
                            for (side in listOf(-1f, 1f)) {
                                c.drawMesh(c.boxMesh, pieceM, tx = side * (th + 0.05f), ty = 2.15f, tz = az, sx = 0.62f, sy = 4.3f, sz = 0.62f, rgb = templeStoneRgb)
                                c.drawMesh(c.boxMesh, pieceM, tx = side * (th + 0.05f), ty = 1.4f, tz = az + 0.2f, sx = 0.68f, sy = 0.45f, sz = 0.4f, rgb = templeMossRgb)
                            }
                            c.drawMesh(c.boxMesh, pieceM, ty = 4.35f, tz = az, sx = th * 2f + 1.1f, sy = 0.72f, sz = 0.72f, rgb = templeStoneRgb)
                            c.drawMesh(c.boxMesh, pieceM, ty = 4.82f, tz = az, sx = th * 1.4f, sy = 0.34f, sz = 0.56f, rgb = templeMossRgb)
                            az += 19f
                        }
                    }
                    RunnerMixStyle.MARIO -> {
                        // Floating ?-prize blocks & warp-pipe pillars flanking track
                        var mz = -p.len / 2f + 8f
                        while (mz < p.len / 2f - 4f) {
                            val bob = sin(engine.time * 4.5f + mz) * 0.16f
                            for (side in listOf(-1f, 1f)) {
                                c.drawMesh(c.cylMesh, pieceM, tx = side * (th + 0.9f), ty = 0.65f, tz = mz, sx = 0.85f, sy = 1.3f, sz = 0.85f, rgb = marioPipeRgb)
                                c.drawMesh(c.cylMesh, pieceM, tx = side * (th + 0.9f), ty = 1.35f, tz = mz, sx = 1.05f, sy = 0.28f, sz = 1.05f, rgb = marioPipeDarkRgb)
                                c.drawMesh(c.boxMesh, pieceM, tx = side * (th - 0.5f), ty = 2.75f + bob, tz = mz, sx = 0.75f, sy = 0.75f, sz = 0.75f, rgb = goldRgb, emissive = flameRgb)
                            }
                            mz += 14f
                        }
                    }
                    RunnerMixStyle.SPACE_RUN -> {
                        // Neon space pylons & overhead cyber arch ring
                        var szRing = -p.len / 2f + 9f
                        while (szRing < p.len / 2f - 4f) {
                            for (side in listOf(-1f, 1f)) {
                                c.drawMesh(c.octMesh, pieceM, tx = side * (th + 0.8f), ty = 1.6f + sin(engine.time * 3f + szRing) * 0.25f, tz = szRing, sx = 0.75f, sy = 2.4f, sz = 0.75f, rgb = neonCyanRgb, unlit = true)
                            }
                            c.drawMesh(c.boxMesh, pieceM, ty = 4.2f, tz = szRing, sx = th * 2f + 1.2f, sy = 0.16f, sz = 0.24f, rgb = neonPinkRgb, unlit = true)
                            szRing += 16f
                        }
                    }
                    RunnerMixStyle.ROLLO -> Unit
                }

                var z = -p.len / 2f + 2f
                while (z < p.len / 2f - 1f) {
                    val sAt = p.s0 + (z + p.len * 0.5f)
                    if (p.gapS0 < 0f || sAt < p.gapS0 - 0.5f || sAt > p.gapS1 + 0.5f) {
                        for (side in listOf(-1f, 1f)) {
                            c.drawMesh(c.boxMesh, pieceM, tx = side * (th + 0.18f), ty = 0.5f, tz = z, sx = 0.5f, sy = 1.05f, sz = 0.5f, rgb = railTrimCol)
                            c.drawMesh(c.boxMesh, pieceM, tx = side * (th + 0.18f), ty = 1.08f, tz = z, sx = 0.62f, sy = 0.1f, sz = 0.62f, rgb = curbCol)
                        }
                    }
                    z += 8.5f
                }

                var bz = -p.len / 2f + 6f
                while (bz < p.len / 2f - 4f) {
                    for (side in listOf(-1f, 1f)) {
                        c.drawMesh(c.cylMesh, pieceM, tx = side * (th - 0.42f), ty = 0.67f, tz = bz, sx = 0.44f, sy = 1.35f, sz = 0.44f, rgb = statueDarkRgb)
                        c.drawMesh(c.cylMesh, pieceM, tx = side * (th - 0.42f), ty = 1.4f, tz = bz, sx = 0.68f, sy = 0.16f, sz = 0.68f, rgb = railTrimCol)
                        val flick = 0.9f + sin(engine.time * 14f + bz) * 0.14f
                        c.drawMesh(c.coneMesh, pieceM, tx = side * (th - 0.42f), ty = 1.68f, tz = bz, sx = 0.3f, sy = 0.5f * flick, sz = 0.3f, rgb = if (st == RunnerMixStyle.SPACE_RUN) neonCyanRgb else flameRgb, unlit = true)
                    }
                    bz += 18f
                }

                // Side rocks & trees alongside the track (omitted in sleek SPACE_RUN sections)
                if (st != RunnerMixStyle.SPACE_RUN) {
                    for (prop in p.props) {
                        c.drawMesh(c.octMesh, pieceM, tx = prop.x, ty = prop.y, tz = prop.z, sx = prop.sx, sy = prop.sy, sz = prop.sz, rgb = rockRgb)
                        if (prop.hasTree) {
                            c.drawMesh(c.cylMesh, pieceM, tx = prop.x, ty = prop.treeY, tz = prop.z, sx = 0.32f, sy = 1.8f, sz = 0.32f, rgb = trunkRgb)
                            c.drawMesh(c.octMesh, pieceM, tx = prop.x, ty = prop.y + 2.5f, tz = prop.z, sx = prop.treeScale, sy = prop.treeScale * 0.76f, sz = prop.treeScale, rgb = if (prop.leafAlt) leafRgb else leafDarkRgb)
                        }
                    }
                }

                // Set pieces
                when (p.mode) {
                    "zip" -> {
                        c.drawMesh(c.cylMesh, pieceM, ty = 3.85f, rxDeg = 90f, sx = 0.12f, sy = p.len, sz = 0.12f, rgb = ropeRgb)
                        for (ep in listOf(-p.len / 2f + 0.6f, p.len / 2f - 0.6f)) {
                            for (side in listOf(-1f, 1f)) {
                                c.drawMesh(c.boxMesh, pieceM, tx = side * (th - 0.15f), ty = 2.25f, tz = ep, sx = 0.3f, sy = 4.5f, sz = 0.3f, rgb = woodDarkRgb)
                            }
                            c.drawMesh(c.boxMesh, pieceM, ty = 4.4f, tz = ep, sx = th * 2f - 0.1f, sy = 0.26f, sz = 0.32f, rgb = woodDarkRgb)
                            c.drawMesh(c.boxMesh, pieceM, ty = 3.7f, tz = ep, sx = 0.1f, sy = 1.6f, sz = 0.1f, rgb = ropeRgb)
                        }
                        var hz = -p.len / 2f + 8f
                        while (hz < p.len / 2f - 6f) {
                            c.drawMesh(c.boxMesh, pieceM, ty = 3.6f, tz = hz, sx = 0.05f, sy = 0.45f, sz = 0.05f, rgb = ropeRgb)
                            c.drawMesh(c.boxMesh, pieceM, ty = 3.36f, tz = hz, sx = 0.7f, sy = 0.07f, sz = 0.07f, rgb = goldRgb)
                            hz += 14f
                        }
                    }
                    "cart" -> {
                        for (side in listOf(-1f, 1f)) {
                            c.drawMesh(c.boxMesh, pieceM, tx = side * 0.72f, ty = 0.16f, sx = 0.12f, sy = 0.14f, sz = p.len, rgb = metalRgb)
                        }
                        var slz = -p.len / 2f + 0.8f
                        while (slz < p.len / 2f - 0.6f) {
                            c.drawMesh(c.boxMesh, pieceM, ty = 0.07f, tz = slz, sx = 2.0f, sy = 0.1f, sz = 0.24f, rgb = woodDarkRgb)
                            slz += 1.4f
                        }
                        for (ep in listOf(-p.len / 2f + 0.4f, p.len / 2f - 0.4f)) {
                            for (side in listOf(-1f, 1f)) {
                                c.drawMesh(c.boxMesh, pieceM, tx = side * (th - 0.2f), ty = 1.7f, tz = ep, sx = 0.32f, sy = 3.4f, sz = 0.32f, rgb = woodDarkRgb)
                            }
                            c.drawMesh(c.boxMesh, pieceM, ty = 3.5f, tz = ep, sx = th * 2f, sy = 0.3f, sz = 0.36f, rgb = woodRgb)
                        }
                    }
                    "water" -> {
                        c.drawMesh(c.boxMesh, pieceM, ty = 0.06f, sx = th * 2f - 0.2f, sy = 0.14f, sz = p.len - 0.3f, rgb = waterRgb)
                        var fzPos = -p.len / 2f + 3f
                        while (fzPos < p.len / 2f - 3f) {
                            for (side in listOf(-1f, 1f)) {
                                c.drawMesh(c.boxMesh, pieceM, tx = side * 1.6f, ty = 0.14f, tz = fzPos, sx = 0.4f, sy = 0.02f, sz = 1.4f, rgb = foamRgb, unlit = true)
                            }
                            fzPos += 5.5f
                        }
                        for (side in listOf(-1f, 1f)) {
                            c.drawMesh(c.boxMesh, pieceM, tx = side * (th + 0.3f), ty = 0.5f, sx = 0.8f, sy = 1.0f, sz = p.len, rgb = rockRgb)
                        }
                    }
                }
            } else {
                // Corner circular plaza
                val rad = p.radius + th + 0.9f
                val baseRad = p.radius + th + 0.4f
                c.drawMesh(c.cylMesh, identityM, tx = p.centerX, ty = -0.26f, tz = p.centerZ, sx = rad * 2f, sy = 0.5f, sz = rad * 2f, rgb = floorRgb)
                c.drawMesh(c.cylMesh, identityM, tx = p.centerX, ty = -3.05f, tz = p.centerZ, sx = baseRad * 2f, sy = 5.2f, sz = baseRad * 2f, rgb = baseRgb)
                cornerRingMesh?.let { ring ->
                    c.drawMesh(ring, identityM, tx = p.centerX, ty = 0.02f, tz = p.centerZ, rxDeg = -90f, rgb = rimRgb)
                }

                for (i in 0 until 3) {
                    val a = p.yaw0 + p.turn * (0.35f + i * 0.75f)
                    val px = p.centerX + cos(a) * (p.radius + th + 0.2f)
                    val pz = p.centerZ - sin(a) * (p.radius + th + 0.2f)
                    c.drawMesh(c.boxMesh, identityM, tx = px, ty = 1.2f, tz = pz, sx = 0.75f, sy = 2.4f, sz = 0.75f, rgb = railRgb)
                    c.drawMesh(c.boxMesh, identityM, tx = px, ty = 2.45f, tz = pz, sx = 0.95f, sy = 0.16f, sz = 0.95f, rgb = rimRgb)
                }

                val yaw1 = p.yaw0 + p.turn * WorldGenerator.QUARTER
                val arrowYawDeg = -Math.toDegrees(yaw1.toDouble()).toFloat()
                chevronMesh?.let { chev ->
                    for (i in 0 until 2) {
                        val at = p.s0 + 0.9f + i * 1.8f
                        val f = engine.world.frameAt(at)
                        c.drawMesh(chev, identityM, tx = f.x, ty = 0.03f, tz = f.z, ryDeg = arrowYawDeg, sx = 1.15f, sy = 1.15f, sz = 1.15f, rgb = arrowRgb, unlit = true)
                    }
                }
            }
        }
    }

    private fun drawPlatformsAndPads(c: GlShaderContext) {
        val t = engine.time
        for (pl in engine.world.platforms) {
            if (pl.s1 < engine.playerS - 28f || pl.s0 > engine.playerS + 165f) continue
            val mx = (pl.x0 + pl.x1) * 0.5f
            val mz = (pl.z0 + pl.z1) * 0.5f
            val len = pl.s1 - pl.s0
            val yawDeg = -Math.toDegrees(pl.yaw.toDouble()).toFloat()

            Matrix.setIdentityM(pieceM, 0)
            Matrix.translateM(pieceM, 0, mx, pl.y, mz)
            Matrix.rotateM(pieceM, 0, yawDeg, 0f, 1f, 0f)

            when (pl.style) {
                RunnerMixStyle.SUBWAY -> {
                    // Subway Surfers Train Boxcar with windows, roof trim, headlights & optional boarding ramp
                    val carCol = if ((pl.s0.toInt() and 1) == 0) subwayBlueRgb else subwayRedRgb
                    val bodyH = pl.y.coerceAtLeast(1.1f)
                    c.drawMesh(c.boxMesh, pieceM, ty = -bodyH * 0.5f, sx = pl.width - 0.08f, sy = bodyH, sz = len, rgb = carCol)
                    c.drawMesh(c.boxMesh, pieceM, ty = -0.06f, sx = pl.width + 0.04f, sy = 0.14f, sz = len + 0.06f, rgb = steelLightRgb)
                    c.drawMesh(c.boxMesh, pieceM, ty = -bodyH * 0.45f, sx = pl.width + 0.02f, sy = 0.18f, sz = len + 0.04f, rgb = subwayYellowRgb)
                    // Front headlights facing player
                    for (side in listOf(-0.55f, 0.55f)) {
                        c.drawMesh(c.boxMesh, pieceM, tx = side, ty = -bodyH + 0.36f, tz = len * 0.5f + 0.02f, sx = 0.32f, sy = 0.22f, sz = 0.08f, rgb = flameRgb, unlit = true)
                    }
                    // Sloped boarding ramp on entry end (player approaches from +z local / smaller s = +z in forward -z? Wait: forward is -z local)
                    if (pl.hasRamp) {
                        for (step in 1..4) {
                            val frac = step / 5f
                            c.drawMesh(
                                c.boxMesh, pieceM,
                                ty = -bodyH * frac * 0.8f,
                                tz = len * 0.5f + step * 0.42f,
                                sx = pl.width - 0.18f,
                                sy = 0.28f,
                                sz = 0.55f,
                                rgb = subwayYellowRgb,
                            )
                        }
                    }
                }
                RunnerMixStyle.MARIO -> {
                    // Mario Run Brick & Gold ?-Block Platform
                    c.drawMesh(c.boxMesh, pieceM, ty = -0.18f, sx = pl.width, sy = 0.36f, sz = len, rgb = marioBrickRgb)
                    c.drawMesh(c.boxMesh, pieceM, ty = -0.40f, sx = pl.width - 0.16f, sy = 0.22f, sz = len - 0.16f, rgb = woodDarkRgb)
                    for (side in listOf(-1f, 1f)) {
                        c.drawMesh(c.boxMesh, pieceM, tx = side * (pl.width * 0.5f - 0.06f), ty = -0.03f, sx = 0.16f, sy = 0.14f, sz = len, rgb = goldRgb)
                    }
                    var bPos = -len * 0.36f
                    while (bPos <= len * 0.38f) {
                        c.drawMesh(c.boxMesh, pieceM, ty = 0.02f, tz = bPos, sx = pl.width * 0.44f, sy = 0.05f, sz = 0.72f, rgb = goldRgb, emissive = flameRgb)
                        bPos += 2.2f
                    }
                }
                RunnerMixStyle.SPACE_RUN -> {
                    // RUN Floating Neon Hover Tile
                    val pulse = 0.9f + sin(t * 6f + pl.phase) * 0.12f
                    c.drawMesh(c.boxMesh, pieceM, ty = -0.12f, sx = pl.width, sy = 0.22f, sz = len, rgb = spaceTileAltRgb)
                    for (side in listOf(-1f, 1f)) {
                        c.drawMesh(c.boxMesh, pieceM, tx = side * (pl.width * 0.5f - 0.04f), ty = -0.04f, sx = 0.14f, sy = 0.14f, sz = len, rgb = neonCyanRgb, unlit = true)
                    }
                    c.drawMesh(c.boxMesh, pieceM, ty = -0.32f, sx = pl.width * 0.62f * pulse, sy = 0.1f, sz = len * 0.78f, rgb = neonPinkRgb, unlit = true)
                }
                else -> {
                    val topCol = when (pl.kind) {
                        PlatformKind.MOVING -> crystalRgb
                        PlatformKind.BRIDGE -> woodRgb
                        else -> if (pl.style == RunnerMixStyle.TEMPLE) templeStoneRgb else grassRgb
                    }
                    val bodyCol = when (pl.kind) {
                        PlatformKind.MOVING -> statueDarkRgb
                        PlatformKind.BRIDGE -> woodDarkRgb
                        else -> if (pl.style == RunnerMixStyle.TEMPLE) templeMossRgb else rockRgb
                    }
                    c.drawMesh(c.boxMesh, pieceM, ty = -0.14f, sx = pl.width, sy = 0.28f, sz = len, rgb = topCol)
                    c.drawMesh(c.boxMesh, pieceM, ty = -0.34f, sx = pl.width - 0.16f, sy = 0.24f, sz = len - 0.16f, rgb = bodyCol)
                    for (side in listOf(-1f, 1f)) {
                        c.drawMesh(c.boxMesh, pieceM, tx = side * (pl.width * 0.5f - 0.05f), ty = -0.02f, sx = 0.14f, sy = 0.12f, sz = len, rgb = rimRgb)
                    }
                    if (pl.kind == PlatformKind.MOVING) {
                        val pulse = 0.9f + sin(t * 6f + pl.phase) * 0.12f
                        c.drawMesh(c.boxMesh, pieceM, ty = -0.52f, sx = pl.width * 0.55f * pulse, sy = 0.1f, sz = len * 0.7f, rgb = crystalRgb, unlit = true)
                    }
                }
            }
        }

        for (pad in engine.world.pads) {
            if (pad.s < engine.playerS - 16f || pad.s > engine.playerS + 150f) continue
            val yawDeg = -Math.toDegrees(pad.yaw.toDouble()).toFloat()
            Matrix.setIdentityM(pieceM, 0)
            Matrix.translateM(pieceM, 0, pad.x, pad.y, pad.z)
            Matrix.rotateM(pieceM, 0, yawDeg, 0f, 1f, 0f)

            when (pad.kind) {
                PadKind.BOUNCE -> {
                    val bounce = 0.06f + abs(sin(t * 5.2f + pad.s)) * 0.12f
                    if (pad.style == RunnerMixStyle.MARIO) {
                        // Classic Green Warp Pipe Launcher
                        c.drawMesh(c.cylMesh, pieceM, ty = 0.22f, sx = 1.38f, sy = 0.44f, sz = 1.38f, rgb = marioPipeDarkRgb)
                        c.drawMesh(c.cylMesh, pieceM, ty = 0.48f + bounce * 0.6f, sx = 1.62f, sy = 0.18f, sz = 1.62f, rgb = marioPipeRgb)
                        c.drawMesh(c.torusMesh, pieceM, ty = 0.62f + bounce * 1.4f, rxDeg = 90f, sx = 1.15f, sy = 1.15f, sz = 1.15f, rgb = goldRgb, unlit = true)
                    } else {
                        c.drawMesh(c.cylMesh, pieceM, ty = 0.06f, sx = 1.55f, sy = 0.12f, sz = 1.55f, rgb = statueDarkRgb)
                        val padCol = if (pad.style == RunnerMixStyle.SPACE_RUN) neonCyanRgb else goldRgb
                        c.drawMesh(c.cylMesh, pieceM, ty = 0.14f + bounce, sx = 1.32f, sy = 0.14f, sz = 1.32f, rgb = padCol, emissive = flameRgb, spec = 0.35f)
                        c.drawMesh(c.torusMesh, pieceM, ty = 0.22f + bounce * 1.4f, rxDeg = 90f, sx = 1.1f, sy = 1.1f, sz = 1.1f, rgb = if (pad.style == RunnerMixStyle.SPACE_RUN) neonPinkRgb else gemRgb, unlit = true)
                    }
                }
                PadKind.BOOST -> {
                    c.drawMesh(c.boxMesh, pieceM, ty = 0.03f, sx = 1.65f, sy = 0.07f, sz = 2.6f, rgb = steelDarkRgb)
                    val chev = chevronMesh
                    if (chev != null) {
                        val pulse = 0.85f + sin(t * 9f + pad.s) * 0.15f
                        val c1 = if (pad.style == RunnerMixStyle.SPACE_RUN) neonCyanRgb else if (pad.style == RunnerMixStyle.SUBWAY) subwayYellowRgb else crystalRgb
                        val c2 = if (pad.style == RunnerMixStyle.SPACE_RUN) neonPinkRgb else arrowRgb
                        c.drawMesh(chev, pieceM, ty = 0.09f, tz = 0.45f, sx = 1.1f * pulse, sy = 1f, sz = 1.1f, rgb = c1, unlit = true)
                        c.drawMesh(chev, pieceM, ty = 0.09f, tz = -0.55f, sx = 1.1f * pulse, sy = 1f, sz = 1.1f, rgb = c2, unlit = true)
                    }
                }
            }
        }
    }

    private fun drawObstaclesAndGates(c: GlShaderContext) {
        val th = WorldGenerator.TRACK_HALF
        for (o in engine.world.obstacles) {
            if (o.cleared || o.s < engine.playerS - 16f || o.s > engine.playerS + 150f) continue
            val obsM = FloatArray(16)
            Matrix.setIdentityM(obsM, 0)
            Matrix.translateM(obsM, 0, o.x, 0f, o.z)
            Matrix.rotateM(obsM, 0, -Math.toDegrees(o.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
            val w = o.width
            when (o.kind) {
                ObstacleKind.HURDLE -> {
                    val postCol = when (o.style) {
                        RunnerMixStyle.SUBWAY -> steelDarkRgb
                        RunnerMixStyle.MARIO -> marioPipeDarkRgb
                        RunnerMixStyle.SPACE_RUN -> spaceTileRgb
                        else -> woodDarkRgb
                    }
                    val barCol = when (o.style) {
                        RunnerMixStyle.SUBWAY -> subwayYellowRgb
                        RunnerMixStyle.MARIO -> marioPipeRgb
                        RunnerMixStyle.SPACE_RUN -> neonPinkRgb
                        else -> woodRgb
                    }
                    for (px in listOf(-w / 2f + 0.16f, w / 2f - 0.16f)) {
                        c.drawMesh(c.boxMesh, obsM, tx = px, ty = 0.48f, sx = 0.16f, sy = 0.95f, sz = 0.18f, rgb = postCol)
                    }
                    c.drawMesh(c.boxMesh, obsM, ty = 0.66f, sx = w, sy = 0.34f, sz = 0.22f, rgb = barCol, unlit = o.style == RunnerMixStyle.SPACE_RUN)
                    c.drawMesh(c.boxMesh, obsM, ty = 0.66f, sx = w - 0.12f, sy = 0.1f, sz = 0.25f, rgb = if (o.style == RunnerMixStyle.SUBWAY) steelDarkRgb else rimRgb)
                }
                ObstacleKind.BRANCH -> {
                    val span = th * 2f + 0.3f
                    when (o.style) {
                        RunnerMixStyle.SUBWAY -> {
                            // Overhead steel subway signal beam
                            c.drawMesh(c.boxMesh, obsM, ty = 1.38f, sx = span, sy = 0.44f, sz = 0.42f, rgb = steelDarkRgb)
                            c.drawMesh(c.boxMesh, obsM, ty = 1.38f, sx = span - 0.4f, sy = 0.14f, sz = 0.46f, rgb = subwayYellowRgb, unlit = true)
                            for (side in listOf(-1f, 1f)) {
                                c.drawMesh(c.boxMesh, obsM, tx = side * (span / 2f - 0.2f), ty = 0.72f, sx = 0.32f, sy = 1.44f, sz = 0.32f, rgb = steelDarkRgb)
                            }
                        }
                        RunnerMixStyle.SPACE_RUN -> {
                            // Overhead neon cyber laser bar
                            c.drawMesh(c.boxMesh, obsM, ty = 1.32f, sx = span, sy = 0.28f, sz = 0.28f, rgb = neonPinkRgb, unlit = true)
                            for (side in listOf(-1f, 1f)) {
                                c.drawMesh(c.boxMesh, obsM, tx = side * (span / 2f - 0.2f), ty = 0.72f, sx = 0.3f, sy = 1.44f, sz = 0.3f, rgb = spaceTileAltRgb)
                            }
                        }
                        else -> {
                            c.drawMesh(c.cylMesh, obsM, ty = 1.32f, rzDeg = 90f, sx = 0.52f, sy = span, sz = 0.52f, rgb = trunkRgb)
                            for (i in 0 until 5) {
                                val vx = -span / 2f + 0.7f + (i / 4f) * (span - 1.4f)
                                c.drawMesh(c.coneMesh, obsM, tx = vx, ty = 1.12f, rxDeg = 180f, sx = 0.2f, sy = 0.7f, sz = 0.2f, rgb = if (i % 2 == 1) leafRgb else leafDarkRgb)
                            }
                            for (side in listOf(-1f, 1f)) {
                                c.drawMesh(c.cylMesh, obsM, tx = side * (span / 2f - 0.2f), ty = 0.65f, sx = 0.32f, sy = 1.3f, sz = 0.32f, rgb = woodDarkRgb)
                            }
                        }
                    }
                }
                ObstacleKind.BLOCK -> {
                    val bw = minOf(w, 1.95f)
                    when (o.style) {
                        RunnerMixStyle.SUBWAY -> {
                            // Subway Train Locomotive Front
                            c.drawMesh(c.boxMesh, obsM, ty = 0.95f, sx = bw, sy = 1.9f, sz = 1.25f, rgb = subwayRedRgb)
                            c.drawMesh(c.boxMesh, obsM, ty = 1.35f, tz = 0.62f, sx = bw * 0.78f, sy = 0.55f, sz = 0.08f, rgb = neonCyanRgb, unlit = true)
                            c.drawMesh(c.boxMesh, obsM, ty = 0.85f, sx = bw + 0.04f, sy = 0.16f, sz = 1.28f, rgb = subwayYellowRgb)
                            for (side in listOf(-0.48f, 0.48f)) {
                                c.drawMesh(c.boxMesh, obsM, tx = side, ty = 0.42f, tz = 0.63f, sx = 0.26f, sy = 0.22f, sz = 0.08f, rgb = flameRgb, unlit = true)
                            }
                        }
                        RunnerMixStyle.MARIO -> {
                            // Mario Brick & ?-Block Stack
                            c.drawMesh(c.boxMesh, obsM, ty = 0.5f, sx = bw, sy = 1.0f, sz = 1.0f, rgb = marioBrickRgb)
                            c.drawMesh(c.boxMesh, obsM, ty = 1.5f, sx = bw * 0.9f, sy = 0.95f, sz = 0.95f, rgb = goldRgb, emissive = flameRgb)
                        }
                        RunnerMixStyle.SPACE_RUN -> {
                            // RUN Neon Cyber Barrier
                            c.drawMesh(c.boxMesh, obsM, ty = 0.92f, sx = bw, sy = 1.85f, sz = 0.85f, rgb = spaceTileRgb)
                            c.drawMesh(c.boxMesh, obsM, ty = 1.82f, sx = bw + 0.08f, sy = 0.16f, sz = 0.92f, rgb = neonCyanRgb, unlit = true)
                        }
                        else -> {
                            c.drawMesh(c.boxMesh, obsM, ty = 0.87f, sx = bw, sy = 1.75f, sz = 0.85f, rgb = statueRgb)
                            c.drawMesh(c.octMesh, obsM, ty = 1.95f, sx = 1.15f, sy = 1.05f, sz = 1.05f, rgb = statueRgb)
                            for (side in listOf(-1f, 1f)) {
                                c.drawMesh(c.boxMesh, obsM, tx = side * 0.26f, ty = 2.0f, tz = 0.47f, sx = 0.18f, sy = 0.1f, sz = 0.08f, rgb = runeRgb, unlit = true)
                            }
                            c.drawMesh(c.boxMesh, obsM, ty = 0.1f, sx = minOf(w, 1.95f) + 0.15f, sy = 0.2f, sz = 1f, rgb = statueDarkRgb)
                        }
                    }
                }
                ObstacleKind.PIT -> {
                    c.drawMesh(c.boxMesh, obsM, ty = -0.06f, sx = w, sy = 0.16f, sz = 2.8f, rgb = pitRgb, unlit = true)
                    for (side in listOf(-1f, 1f)) {
                        c.drawMesh(c.boxMesh, obsM, ty = 0.04f, tz = side * 1.4f, sx = w, sy = 0.2f, sz = 0.22f, rgb = pitRimRgb)
                    }
                    for (i in 0 until 4) {
                        val sx = -w / 2f + 0.6f + (i / 3f) * (w - 1.2f)
                        c.drawMesh(c.coneMesh, obsM, tx = sx, ty = 0.3f, tz = if (i % 2 == 0) -0.5f else 0.5f, rxDeg = 180f, sx = 0.16f, sy = 0.6f, sz = 0.16f, rgb = crystalRgb)
                    }
                }
                ObstacleKind.FIRE -> {
                    val flick = 0.9f + sin(engine.time * 17f + o.s) * 0.12f
                    for (i in 0 until 3) {
                        val fx = (i - 1) * (w / 3f)
                        val fScale = if (i == 0) 1.1f * flick else if (i == 2) 1.05f * (2f - flick) else 1.15f
                        c.drawMesh(c.coneMesh, obsM, tx = fx, ty = 0.55f, sx = 0.34f, sy = fScale, sz = 0.34f, rgb = fireRgb, unlit = true)
                        c.drawMesh(c.coneMesh, obsM, tx = fx, ty = 0.50f, sx = 0.19f, sy = 0.75f, sz = 0.19f, rgb = flameRgb, unlit = true)
                    }
                    c.drawMesh(c.boxMesh, obsM, ty = 0.09f, sx = w, sy = 0.18f, sz = 0.5f, rgb = statueDarkRgb)
                }
                ObstacleKind.SPIKES -> {
                    val spCol = if (o.style == RunnerMixStyle.SPACE_RUN) neonPinkRgb else spikeRgb
                    for (i in 0 until 4) {
                        val sx = -w / 2f + 0.28f + (i * (w - 0.56f)) / 3f
                        c.drawMesh(c.coneMesh, obsM, tx = sx, ty = 0.5f, sx = 0.22f, sy = 1.0f, sz = 0.22f, rgb = spCol, unlit = o.style == RunnerMixStyle.SPACE_RUN)
                    }
                    c.drawMesh(c.boxMesh, obsM, ty = 0.07f, sx = w, sy = 0.14f, sz = 0.8f, rgb = statueDarkRgb)
                }
                ObstacleKind.BOULDER -> {
                    val deg = Math.toDegrees(o.spin.toDouble()).toFloat()
                    c.drawMesh(c.octMesh, obsM, ty = 0.88f, rxDeg = deg, rzDeg = deg * 0.7f, sx = 1.75f, sy = 1.75f, sz = 1.75f, rgb = boulderRgb)
                }
            }
        }

        // Hollow Gates
        for (g in engine.world.gates) {
            if (g.s < engine.playerS - 40f || g.s > engine.playerS + 150f) continue
            val gateM = FloatArray(16)
            Matrix.setIdentityM(gateM, 0)
            Matrix.translateM(gateM, 0, g.x, 0f, g.z)
            Matrix.rotateM(gateM, 0, -Math.toDegrees(g.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
            val span = th * 2f + 1.2f
            for (side in listOf(-1f, 1f)) {
                c.drawMesh(c.boxMesh, gateM, tx = side * (th + 0.1f), ty = 2.2f, sx = 0.55f, sy = 4.4f, sz = 0.55f, rgb = statueRgb)
                c.drawMesh(c.boxMesh, gateM, tx = side * (th - 0.12f), ty = 2.3f, tz = 0.3f, sx = 0.12f, sy = 1.6f, sz = 0.08f, rgb = runeRgb, unlit = true)
            }
            c.drawMesh(c.boxMesh, gateM, ty = 4.5f, sx = span, sy = 0.7f, sz = 0.7f, rgb = statueRgb)
            c.drawMesh(c.octMesh, gateM, ty = 5.05f, sx = 1.1f, sy = 1.1f, sz = 1.1f, rgb = crystalRgb, emissive = crystalRgb)
        }
    }

    private fun drawPickups(c: GlShaderContext) {
        val t = engine.time
        for (pk in engine.world.pickups) {
            if (pk.taken || pk.s < engine.playerS - 12f || pk.s > engine.playerS + 150f) continue
            when (pk.kind) {
                PickupKind.COIN -> {
                    val pulse = 0.78f + abs(cos(t * 2.6f + pk.phase)) * 0.28f
                    c.drawBillboard(pk.x, pk.y, pk.z, 0.95f * pulse, 0.95f, whiteRgb, 1f, coinTexId, additive = false)
                }
                PickupKind.GEM -> {
                    val gm = FloatArray(16)
                    Matrix.setIdentityM(gm, 0)
                    Matrix.translateM(gm, 0, pk.x, pk.y, pk.z)
                    Matrix.rotateM(gm, 0, Math.toDegrees((t * 1.9f + pk.phase).toDouble()).toFloat(), 0f, 1f, 0f)
                    Matrix.rotateM(gm, 0, Math.toDegrees((sin(t * 2f + pk.phase) * 0.2f).toDouble()).toFloat(), 0f, 0f, 1f)
                    for (i in 0 until 5) {
                        val a = (i / 5f) * (2f * PI.toFloat())
                        c.drawMesh(c.sphereMesh, gm, tx = cos(a) * 0.15f, ty = sin(a) * 0.15f, sx = 0.22f, sy = 0.22f, sz = 0.1f, rgb = gemRgb, emissive = gemEm)
                    }
                    c.drawMesh(c.sphereMesh, gm, tz = 0.06f, sx = 0.18f, sy = 0.18f, sz = 0.18f, rgb = goldRgb)
                }
                PickupKind.POWER -> {
                    val def = HollowUniverse.POWERUPS[pk.powerKind]
                    val col = if (def != null) hexToRgb(def.color) else whiteRgb
                    val bob = sin(t * 3.8f + pk.phase) * 0.14f
                    val spinDeg = Math.toDegrees((t * 1.9f + pk.phase).toDouble()).toFloat()
                    val pm = FloatArray(16)
                    Matrix.setIdentityM(pm, 0)
                    Matrix.translateM(pm, 0, pk.x, pk.y + bob, pk.z)
                    Matrix.rotateM(pm, 0, spinDeg, 0f, 1f, 0f)
                    when (pk.powerKind) {
                        "magnet" -> {
                            // Classic red & silver horseshoe magnet pickup
                            Matrix.rotateM(pm, 0, 18f, 1f, 0f, 0f)
                            c.drawMesh(c.boxMesh, pm, ty = 0.28f, sx = 0.72f, sy = 0.20f, sz = 0.24f, rgb = subwayRedRgb, emissive = gemEm, spec = 0.4f)
                            for (side in listOf(-1f, 1f)) {
                                c.drawMesh(c.boxMesh, pm, tx = side * 0.26f, ty = 0.02f, sx = 0.20f, sy = 0.42f, sz = 0.24f, rgb = subwayRedRgb, emissive = gemEm, spec = 0.4f)
                                c.drawMesh(c.boxMesh, pm, tx = side * 0.26f, ty = -0.22f, sx = 0.21f, sy = 0.18f, sz = 0.25f, rgb = steelLightRgb, emissive = whiteRgb, spec = 0.75f)
                            }
                            c.drawMesh(c.torusMesh, pm, rxDeg = 72f, ryDeg = 22f, sx = 1.15f, sy = 1.15f, sz = 1.15f, rgb = goldRgb, emissive = flameRgb)
                            c.drawBillboard(pk.x, pk.y + bob, pk.z, 2.3f, 2.3f, neonPinkRgb, 0.85f, sparkleTexId, additive = true)
                        }
                        "shield" -> {
                            // Luminous cyan dual-ring invincibility shield orb
                            val pulse = 0.94f + sin(t * 6.5f + pk.phase) * 0.08f
                            c.drawMesh(c.octMesh, pm, sx = 0.72f * pulse, sy = 0.72f * pulse, sz = 0.72f * pulse, rgb = neonCyanRgb, emissive = neonCyanRgb, spec = 0.9f)
                            c.drawMesh(c.torusMesh, pm, rxDeg = 90f, sx = 1.28f, sy = 1.28f, sz = 1.28f, rgb = whiteRgb, emissive = neonCyanRgb)
                            c.drawMesh(c.torusMesh, pm, rxDeg = 35f, ryDeg = spinDeg * 1.4f, sx = 1.15f, sy = 1.15f, sz = 1.15f, rgb = neonCyanRgb, emissive = neonCyanRgb)
                            c.drawBillboard(pk.x, pk.y + bob, pk.z, 2.4f, 2.4f, neonCyanRgb, 0.9f, sparkleTexId, additive = true)
                        }
                        "rocket" -> {
                            Matrix.rotateM(pm, 0, -28f, 1f, 0f, 0f)
                            c.drawMesh(c.cylMesh, pm, ty = -0.05f, sx = 0.34f, sy = 0.68f, sz = 0.34f, rgb = whiteRgb, emissive = col)
                            c.drawMesh(c.coneMesh, pm, ty = 0.44f, sx = 0.38f, sy = 0.38f, sz = 0.38f, rgb = subwayRedRgb, emissive = fireRgb)
                            c.drawMesh(c.coneMesh, pm, ty = -0.46f, rxDeg = 180f, sx = 0.26f, sy = 0.34f, sz = 0.26f, rgb = flameRgb, unlit = true)
                            c.drawBillboard(pk.x, pk.y + bob, pk.z, 2.1f, 2.1f, col, 0.85f, sparkleTexId, additive = true)
                        }
                        "doubleRewards", "megaCoin" -> {
                            c.drawMesh(c.octMesh, pm, sx = 0.82f, sy = 0.82f, sz = 0.82f, rgb = goldRgb, emissive = flameRgb, spec = 0.85f)
                            c.drawMesh(c.torusMesh, pm, rxDeg = 90f, sx = 1.15f, sy = 1.15f, sz = 1.15f, rgb = whiteRgb, emissive = goldRgb)
                            c.drawMesh(c.torusMesh, pm, rxDeg = 0f, sx = 1.05f, sy = 1.05f, sz = 1.05f, rgb = goldRgb, emissive = flameRgb)
                            c.drawBillboard(pk.x, pk.y + bob, pk.z, 2.2f, 2.2f, goldRgb, 0.85f, sparkleTexId, additive = true)
                        }
                        else -> {
                            c.drawMesh(c.octMesh, pm, sx = 0.9f, sy = 0.9f, sz = 0.9f, rgb = col, emissive = col)
                            c.drawMesh(c.torusMesh, pm, rxDeg = 90f, rgb = whiteRgb, emissive = col)
                            c.drawBillboard(pk.x, pk.y + bob, pk.z, 2.1f, 2.1f, col, 0.85f, sparkleTexId, additive = true)
                        }
                    }
                }
            }
        }
    }

    private fun compileProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val STD_VERT = """
            uniform mat4 uMVP;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNorm;
            attribute vec2 aUv;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying vec2 vUv;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vNormal = normalize(mat3(uModel) * aNorm);
                vUv = aUv;
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """

        private const val STD_FRAG = """
            precision mediump float;
            uniform vec3 uColor;
            uniform vec3 uEmissive;
            uniform float uAlpha;
            uniform float uSpec;
            uniform int uUseTex;
            uniform sampler2D uTex;
            uniform int uUnlit;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uHemiSky;
            uniform vec3 uHemiGround;
            uniform vec3 uFogColor;
            uniform float uFogNear;
            uniform float uFogFar;
            uniform vec3 uCamPos;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying vec2 vUv;
            void main() {
                vec4 tex = uUseTex == 1 ? texture2D(uTex, vUv) : vec4(1.0);
                float alpha = tex.a * uAlpha;
                if (alpha < 0.02) discard;
                vec3 base = tex.rgb * uColor;
                vec3 col;
                if (uUnlit == 1) {
                    col = base + uEmissive;
                    gl_FragColor = vec4(col, alpha);
                    return;
                }
                vec3 N = normalize(vNormal);
                vec3 L = normalize(uSunDir);
                vec3 V = normalize(uCamPos - vWorldPos);
                vec3 H = normalize(L + V);
                float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 ambient = mix(uHemiGround, uHemiSky, hemi) * 0.56 + vec3(0.18);
                float ndotl = max(dot(N, L), 0.0);
                float spec = pow(max(dot(N, H), 0.0), 36.0) * uSpec;
                float rim = pow(1.0 - max(dot(N, V), 0.0), 2.8) * (0.04 + uSpec * 0.22);
                col = base * (ambient + uSunColor * ndotl * 0.62) + uSunColor * spec + uHemiSky * rim + uEmissive * 0.62;
                float dist = length(vWorldPos - uCamPos);
                float fog = clamp((dist - uFogNear) / (uFogFar - uFogNear), 0.0, 1.0);
                col = mix(col, uFogColor, fog);
                gl_FragColor = vec4(col, alpha);
            }
        """

        private const val VTX_VERT = """
            uniform mat4 uMVP;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNorm;
            attribute vec3 aColor;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying vec3 vColor;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vNormal = normalize(mat3(uModel) * aNorm);
                vColor = aColor;
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """

        private const val VTX_FRAG = """
            precision mediump float;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uHemiSky;
            uniform vec3 uHemiGround;
            uniform vec3 uFogColor;
            uniform float uFogNear;
            uniform float uFogFar;
            uniform vec3 uCamPos;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying vec3 vColor;
            void main() {
                vec3 N = normalize(vNormal);
                vec3 L = normalize(uSunDir);
                vec3 V = normalize(uCamPos - vWorldPos);
                vec3 H = normalize(L + V);
                float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 ambient = mix(uHemiGround, uHemiSky, hemi) * 0.56 + vec3(0.24);
                float wrap = clamp(dot(N, L) * 0.68 + 0.32, 0.0, 1.0);
                float spec = pow(max(dot(N, H), 0.0), 20.0) * 0.14;
                float rim = pow(1.0 - max(dot(N, V), 0.0), 2.6) * 0.22;
                vec3 col = vColor * (ambient + uSunColor * wrap * 0.52) + uSunColor * spec + uHemiSky * rim;
                float dist = length(vWorldPos - uCamPos);
                float fog = clamp((dist - uFogNear) / (uFogFar - uFogNear), 0.0, 1.0);
                col = mix(col, uFogColor, fog);
                gl_FragColor = vec4(col, 1.0);
            }
        """

        private const val PART_VERT = """
            uniform mat4 uVP;
            attribute vec3 aPos;
            attribute vec2 aUv;
            attribute vec4 aColor;
            varying vec2 vUv;
            varying vec4 vColor;
            void main() {
                vUv = aUv;
                vColor = aColor;
                gl_Position = uVP * vec4(aPos, 1.0);
            }
        """

        private const val PART_FRAG = """
            precision mediump float;
            uniform sampler2D uTex;
            varying vec2 vUv;
            varying vec4 vColor;
            void main() {
                vec4 tex = texture2D(uTex, vUv);
                float a = tex.a * vColor.a;
                if (a < 0.01) discard;
                gl_FragColor = vec4(tex.rgb * vColor.rgb, a);
            }
        """
    }
}
