package com.example.fps3d

import android.content.SharedPreferences
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import com.example.audio.HapticEngine
import com.example.audio.SoundEngine
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Ultra-fast OpenGL ES 2.0 3D First-Person Shooter Engine tuned for locked 60 FPS on Realme C55:
 * - Minimal pure gray square arena (36m x 36m) with zero clutter or heavy shaders
 * - All 7 distinct Mythic 3D weapons swappable anytime via the Backpack button
 * - Dramatic 3.6s Mythic Inspect animation: single finger presses weapon core -> glow surge ->
 *   screen plunges into darkness -> violent shaking & colored sparks -> roaring beast apparition
 * - Live Training Mode dummy count control from 0 to 10
 */
class FpsRenderer(
    private val input: FpsTouchInput,
    private val soundEngine: SoundEngine,
    private val hapticEngine: HapticEngine,
    private val prefs: SharedPreferences,
    private val onHudUpdate: (FpsHudSnapshot) -> Unit,
) : GLSurfaceView.Renderer {

    private lateinit var litProgram: FpsShaders.LitProgram
    private lateinit var unlitProgram: FpsShaders.UnlitProgram
    private lateinit var textures: ProceduralTextures
    private lateinit var assets: FrostRifleAssets
    private lateinit var humanAssets: HumanSoldierAssets
    val world: FpsWorld = FpsWorld()

    // Pre-allocated scratch matrices to eliminate per-frame GC pauses
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val vmProjMatrix = FloatArray(16)
    private val vmModelMatrix = FloatArray(16)
    private val torsoM = FloatArray(16)
    private val leftArmM = FloatArray(16)
    private val rightArmM = FloatArray(16)
    private val rifleM = FloatArray(16)
    private val leftUpperM = FloatArray(16)
    private val leftLowerM = FloatArray(16)
    private val rightUpperM = FloatArray(16)
    private val rightLowerM = FloatArray(16)
    private val faceM = FloatArray(16)
    private val helmM = FloatArray(16)
    private val magM = FloatArray(16)
    private val fireM = FloatArray(16)
    private val fingerM = FloatArray(16)
    private val idMat = FloatArray(16).also { Mat4.identity(it) }

    // Viewport & FPS tracking
    private var viewWidth = 1
    private var viewHeight = 1
    private var lastFrameNanos = 0L
    private var hudEmitAccum = 0f
    private var fpsFrameCount = 0
    private var fpsAccumSec = 0f
    @Volatile private var liveFps = 60

    // Game phase & settings
    @Volatile var phase: GamePhase = GamePhase.MENU
    @Volatile var settings: ControlSettings = loadSettings()

    init {
        soundEngine.enabled = settings.soundEnabled
        hapticEngine.enabled = settings.hapticsEnabled
    }

    private fun loadSettings(): ControlSettings {
        val btnName = prefs.getString(KEY_BTN_SIZE, ButtonSizeScale.NORMAL.name) ?: ButtonSizeScale.NORMAL.name
        val gfxName = prefs.getString(KEY_GFX_QUALITY, GraphicsQuality.LOW.name) ?: GraphicsQuality.LOW.name
        val fpsName = prefs.getString(KEY_TARGET_FPS, TargetFps.FPS_60.name) ?: TargetFps.FPS_60.name
        val weaponName = prefs.getString(KEY_ACTIVE_WEAPON, MythicWeapon.FROST_M4.name) ?: MythicWeapon.FROST_M4.name
        val modeName = prefs.getString(KEY_GAME_MODE, GameMode.TRAINING.name) ?: GameMode.TRAINING.name
        return ControlSettings(
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            aimAssistEnabled = prefs.getBoolean(KEY_AIM_ASSIST, true),
            buttonSize = ButtonSizeScale.entries.firstOrNull { it.name == btnName } ?: ButtonSizeScale.NORMAL,
            graphicsQuality = GraphicsQuality.entries.firstOrNull { it.name == gfxName } ?: GraphicsQuality.LOW,
            targetFps = TargetFps.entries.firstOrNull { it.name == fpsName } ?: TargetFps.FPS_60,
            showFpsCounter = prefs.getBoolean(KEY_SHOW_FPS, true),
            lookSensitivity = prefs.getFloat(KEY_SENSITIVITY, 1.0f).coerceIn(0.5f, 1.8f),
            activeWeapon = MythicWeapon.entries.firstOrNull { it.name == weaponName } ?: MythicWeapon.FROST_M4,
            gameMode = GameMode.entries.firstOrNull { it.name == modeName } ?: GameMode.TRAINING,
            trainingEnemyCount = prefs.getInt(KEY_TRAINING_COUNT, 3).coerceIn(0, 10),
        )
    }

    fun persistSettings(next: ControlSettings) {
        val clamped = next.copy(trainingEnemyCount = next.trainingEnemyCount.coerceIn(0, 10))
        settings = clamped
        soundEngine.enabled = clamped.soundEnabled
        hapticEngine.enabled = clamped.hapticsEnabled
        prefs.edit()
            .putBoolean(KEY_SOUND, clamped.soundEnabled)
            .putBoolean(KEY_HAPTICS, clamped.hapticsEnabled)
            .putBoolean(KEY_AIM_ASSIST, clamped.aimAssistEnabled)
            .putString(KEY_BTN_SIZE, clamped.buttonSize.name)
            .putString(KEY_GFX_QUALITY, clamped.graphicsQuality.name)
            .putString(KEY_TARGET_FPS, clamped.targetFps.name)
            .putBoolean(KEY_SHOW_FPS, clamped.showFpsCounter)
            .putFloat(KEY_SENSITIVITY, clamped.lookSensitivity)
            .putString(KEY_ACTIVE_WEAPON, clamped.activeWeapon.name)
            .putString(KEY_GAME_MODE, clamped.gameMode.name)
            .putInt(KEY_TRAINING_COUNT, clamped.trainingEnemyCount)
            .apply()
    }

    fun swapWeapon(weapon: MythicWeapon) {
        persistSettings(settings.copy(activeWeapon = weapon))
        ammo = weapon.magSize
        reserveAmmo = weapon.reserveMax
        reloading = false
        reloadTimer = 0f
        fireCooldown = 0.14f
        clearInspectState()
        soundEngine.playWeaponSwap()
        hapticEngine.buttonTap()
    }

    fun setTrainingEnemyCount(count: Int) {
        val clamped = count.coerceIn(0, 10)
        persistSettings(settings.copy(trainingEnemyCount = clamped))
        if (settings.gameMode == GameMode.TRAINING) {
            pendingSyncTrainingCount = clamped
        }
    }

    // Player 3D FPS state
    private var playerX = 0f
    private var playerY = 0f
    private var playerZ = 8.5f
    private var playerVy = 0f
    private var grounded = true
    private var coyoteTimer = 0f
    private var eyeHeight = 1.68f
    private var yaw = 0f
    private var pitch = 0.01f
    private var recoilPitch = 0f
    private var recoilYaw = 0f
    private var strafeRoll = 0f
    private var bobPhase = 0f
    private var bobAmount = 0f
    private var lastFootHalf = 0
    private var currentFov = 72f
    private var isSprinting = false
    private var deathCamTimer = 0f

    // Combat stats driven by active MythicWeapon
    private var hp = 100f
    private val maxHp = 100f
    private var ap = 50f
    private val maxAp = 50f
    private var ammo = settings.activeWeapon.magSize
    private var reserveAmmo = settings.activeWeapon.reserveMax
    private var reloading = false
    private var reloadTimer = 0f
    private var fireCooldown = 0f
    private var firePulse = 0

    // Weapon animation & Mythic Inspect state
    private var adsBlend = 0f
    private var sprintBlend = 0f
    private var weaponKickZ = 0f
    private var weaponKickPitch = 0f
    private var muzzleFlashTimer = 0f
    private var muzzleFlashSpin = 0f
    private var inspectTimer = 0f
    private var inspectDuration = 3.6f
    private var inspectWeapon: MythicWeapon = settings.activeWeapon
    private var inspectChargePlayed = false
    private var inspectRoarPlayed = false
    private var inspectCue1Played = false
    private var inspectCue2Played = false
    private var inspectCue3Played = false
    private var inspectCue4Played = false
    private var inspectSparkAccum = 0f
    private var mythicDarkness = 0f
    private var mythicShake = 0f
    private var monsterAlpha = 0f
    private var monsterScale = 0f
    private var inspectWaveLevel = 0f
    private var inspectBurnAlpha = 0f
    private var inspectFlashAlpha = 0f
    private var inspectStage = 0
    private var inspectPromptAr: String? = null
    private var inspectCamRoll = 0f
    private var inspectCamBob = 0f
    private var swayX = 0f
    private var swayY = 0f
    private var worldTime = 0f

    // Match scoring & wave progression
    private var score = 0
    private var bestScore = prefs.getInt(KEY_BEST, 0)
    private var isNewRecord = false
    private var wave = 1
    private var kills = 0
    private var combo = 0
    private var comboTimer = 0f
    private var waveSpawnQueue = 0
    private var spawnTimer = 0f
    private var nextWaveDelay = 0f
    private var waveBannerText: String? = null
    private var waveBannerTimer = 0f
    private var calloutText: String? = null
    private var calloutTimer = 0f
    private var hitMarkerTimer = 0f
    private var hitMarkerCritical = false
    private var damageFlashAlpha = 0f
    private var lockedTarget = false
    private var nextEnemyId = 1

    // Lightweight dynamic entity pools
    private val enemies = mutableListOf<Enemy3D>()
    private val particles = mutableListOf<Particle3D>()
    private val tracers = mutableListOf<Tracer3D>()

    @Volatile private var pendingStart = false
    @Volatile private var pendingMenu = false
    @Volatile private var pendingSyncTrainingCount = -1

    fun initialSnapshot(): FpsHudSnapshot = FpsHudSnapshot(
        phase = phase,
        ammo = settings.activeWeapon.magSize,
        maxAmmo = settings.activeWeapon.magSize,
        reserveAmmo = settings.activeWeapon.reserveMax,
        bestScore = bestScore,
        settings = settings,
        liveFps = liveFps,
    )

    fun requestStartGame() {
        input.resetAll()
        phase = GamePhase.PLAYING
        pendingMenu = false
        pendingStart = true
    }

    fun requestReturnMenu() {
        input.resetAll()
        phase = GamePhase.MENU
        pendingStart = false
        pendingMenu = true
        clearInspectState()
    }

    fun pauseGame() {
        input.resetAll()
        if (phase == GamePhase.PLAYING) phase = GamePhase.PAUSED
    }

    fun resumeGame() {
        if (phase == GamePhase.PAUSED) {
            input.resetAll()
            lastFrameNanos = System.nanoTime()
            phase = GamePhase.PLAYING
        }
    }

    private fun clearInspectState() {
        inspectTimer = 0f
        inspectChargePlayed = false
        inspectRoarPlayed = false
        inspectCue1Played = false
        inspectCue2Played = false
        inspectCue3Played = false
        inspectCue4Played = false
        inspectSparkAccum = 0f
        mythicDarkness = 0f
        mythicShake = 0f
        monsterAlpha = 0f
        monsterScale = 0f
        inspectWaveLevel = 0f
        inspectBurnAlpha = 0f
        inspectFlashAlpha = 0f
        inspectStage = 0
        inspectPromptAr = null
        inspectCamRoll = 0f
        inspectCamBob = 0f
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        // Bright clean matte gray studio room so silhouettes & mythic weapons pop sharply
        GLES20.glClearColor(0.74f, 0.76f, 0.80f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        litProgram = FpsShaders.createLitProgram()
        unlitProgram = FpsShaders.createUnlitProgram()
        textures = ProceduralTextures()
        assets = FrostRifleAssets()
        humanAssets = HumanSoldierAssets()
        lastFrameNanos = System.nanoTime()
        if (phase == GamePhase.MENU) {
            resetWorld()
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
    }

    private fun resetWorld() {
        input.resetAll()
        val w = settings.activeWeapon
        playerX = 0f
        playerY = 0f
        playerZ = 8.5f
        playerVy = 0f
        grounded = true
        eyeHeight = 1.68f
        yaw = 0f
        pitch = 0.01f
        recoilPitch = 0f
        recoilYaw = 0f
        strafeRoll = 0f
        bobPhase = 0f
        bobAmount = 0f
        hp = maxHp
        ap = maxAp
        ammo = w.magSize
        reserveAmmo = w.reserveMax
        reloading = false
        reloadTimer = 0f
        fireCooldown = 0f
        adsBlend = 0f
        sprintBlend = 0f
        weaponKickZ = 0f
        weaponKickPitch = 0f
        muzzleFlashTimer = 0f
        clearInspectState()
        deathCamTimer = 0f
        score = 0
        isNewRecord = false
        wave = 1
        kills = 0
        combo = 0
        comboTimer = 0f
        hitMarkerTimer = 0f
        damageFlashAlpha = 0f
        calloutText = null
        calloutTimer = 0f
        nextWaveDelay = 0f
        enemies.clear()
        particles.clear()
        tracers.clear()
        if (settings.gameMode == GameMode.TRAINING) {
            syncTrainingEnemies(settings.trainingEnemyCount)
            waveBannerText = if (settings.trainingEnemyCount == 0) "تدريب حر (0 أعداء)" else "ساحة التدريب (${settings.trainingEnemyCount})"
            waveBannerTimer = 1.8f
            waveSpawnQueue = 0
        } else {
            startWave(1)
        }
    }

    fun syncTrainingEnemies(targetCount: Int) {
        val clamped = targetCount.coerceIn(0, 10)
        if (clamped == 0) {
            enemies.clear()
            return
        }
        while (enemies.size > clamped) {
            enemies.removeAt(enemies.lastIndex)
        }
        val spots = arrayOf(
            -5.0f to -4.0f,
            0.0f to -6.5f,
            5.0f to -4.0f,
            -3.0f to -11.0f,
            3.0f to -11.0f,
            -9.5f to -8.0f,
            9.5f to -8.0f,
            0.0f to -14.0f,
            -7.5f to -13.5f,
            7.5f to -13.5f,
        )
        while (enemies.size < clamped) {
            val idx = enemies.size % spots.size
            val (tx, tz) = spots[idx]
            val pos = world.resolvePlayerXZ(tx, tz, 0.7f)
            val heavy = idx >= 7
            val mHp = if (heavy) 160f else 90f
            enemies.add(
                Enemy3D(
                    id = nextEnemyId++,
                    x = pos.first,
                    z = pos.second,
                    yaw = atan2(playerX - pos.first, playerZ - pos.second),
                    hp = mHp,
                    maxHp = mHp,
                    isHeavy = heavy,
                    isDummy = true,
                )
            )
        }
    }

    private fun startWave(waveNum: Int) {
        wave = waveNum
        waveSpawnQueue = 3 + waveNum * 2
        spawnTimer = 0.6f
        waveBannerText = "الموجة $waveNum"
        waveBannerTimer = 2.0f
    }

    override fun onDrawFrame(gl: GL10?) {
        val frameStartNanos = System.nanoTime()
        val rawDt = ((frameStartNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastFrameNanos = frameStartNanos

        fpsFrameCount++
        fpsAccumSec += rawDt
        if (fpsAccumSec >= 0.45f) {
            liveFps = (fpsFrameCount / fpsAccumSec).toInt().coerceIn(1, 120)
            fpsFrameCount = 0
            fpsAccumSec = 0f
        }

        if (pendingStart) {
            pendingStart = false
            resetWorld()
            phase = GamePhase.PLAYING
        }
        if (pendingMenu) {
            pendingMenu = false
            resetWorld()
            phase = GamePhase.MENU
        }
        val syncCount = pendingSyncTrainingCount
        if (syncCount >= 0) {
            pendingSyncTrainingCount = -1
            if (settings.gameMode == GameMode.TRAINING) {
                syncTrainingEnemies(syncCount)
            }
        }

        worldTime += rawDt

        when (phase) {
            GamePhase.MENU -> stepMenuShowcase(rawDt)
            GamePhase.PLAYING -> stepGameplay(rawDt)
            GamePhase.PAUSED, GamePhase.GAME_OVER -> {}
        }

        renderScene()

        val emitInterval = if (inspectTimer > 0f) 0.032f else 0.085f
        hudEmitAccum += rawDt
        if (hudEmitAccum >= emitInterval && !pendingStart && !pendingMenu) {
            hudEmitAccum = 0f
            onHudUpdate(buildHudSnapshot())
        }

        if (settings.targetFps == TargetFps.FPS_30) {
            val targetNanos = 33_333_333L
            val elapsed = System.nanoTime() - frameStartNanos
            val remainingMs = (targetNanos - elapsed) / 1_000_000L
            if (remainingMs in 1L..32L) {
                try {
                    Thread.sleep(remainingMs)
                } catch (_: InterruptedException) {
                }
            }
        }
    }

    private fun stepMenuShowcase(dt: Float) {
        yaw = sin(worldTime * 0.20f) * 0.28f
        pitch = 0.02f + sin(worldTime * 0.28f) * 0.02f
        playerX = sin(worldTime * 0.14f) * 0.8f
        playerZ = 9.0f
        eyeHeight = 1.66f
        clearInspectState()
        muzzleFlashTimer = (muzzleFlashTimer - dt).coerceAtLeast(0f)
        weaponKickZ *= 0.85f
        if (Random.nextFloat() < dt * 1.15f && muzzleFlashTimer <= 0f) {
            muzzleFlashTimer = 0.09f
            muzzleFlashSpin = Random.nextFloat() * 360f
            weaponKickZ = 0.035f
            spawnWeaponMuzzleParticles(small = true)
        }
        updateParticles(dt)
    }

    private fun stepGameplay(dt: Float) {
        if (hp <= 0f) {
            clearInspectState()
            deathCamTimer += dt
            eyeHeight += (0.34f - eyeHeight) * (dt * 4.5f)
            pitch += (-0.38f - pitch) * (dt * 3.5f)
            strafeRoll += (28f - strafeRoll) * (dt * 4f)
            damageFlashAlpha = (0.55f * (1f - deathCamTimer * 0.4f)).coerceIn(0.18f, 0.6f)
            updateParticles(dt)
            updateEnemies(dt)
            if (deathCamTimer >= 1.5f) {
                phase = GamePhase.GAME_OVER
                if (score > bestScore) {
                    bestScore = score
                    isNewRecord = true
                    prefs.edit().putInt(KEY_BEST, bestScore).apply()
                }
                onHudUpdate(buildHudSnapshot())
            }
            return
        }

        val (dxLook, dyLook) = input.consumeLookDelta()
        val sens = settings.lookSensitivity.coerceIn(0.5f, 1.8f)
        val adsSensMult = (if (input.adsActive) 0.56f else 1.0f) * sens
        yaw -= dxLook * 0.0044f * adsSensMult
        pitch = (pitch - dyLook * 0.0038f * adsSensMult).coerceIn(-1.12f, 1.12f)
        swayX += (-dxLook * 0.00050f - swayX) * (dt * 10f).coerceAtMost(1f)
        swayY += (dyLook * 0.00040f - swayY) * (dt * 10f).coerceAtMost(1f)

        if (settings.aimAssistEnabled && enemies.isNotEmpty()) {
            applyAimAssist(dt)
        } else {
            lockedTarget = false
        }

        val forwardX = -sin(yaw)
        val forwardZ = -cos(yaw)
        val rightX = cos(yaw)
        val rightZ = -sin(yaw)

        val mf = input.moveForward.coerceIn(-1f, 1f)
        val mr = input.moveRight.coerceIn(-1f, 1f)
        val moveLen = hypot(mf, mr)
        isSprinting = mf > 0.78f && !input.adsActive && !input.crouchActive && !input.firing && !reloading && inspectTimer <= 0f
        val baseSpeed = when {
            input.crouchActive -> 3.0f
            input.adsActive -> 3.6f
            isSprinting -> 7.6f
            else -> 5.4f
        }

        val wishX = (forwardX * mf + rightX * mr) * baseSpeed
        val wishZ = (forwardZ * mf + rightZ * mr) * baseSpeed
        val resolved = world.resolvePlayerXZ(playerX + wishX * dt, playerZ + wishZ * dt, 0.58f)
        playerX = resolved.first
        playerZ = resolved.second

        val targetRoll = -mr * 2.0f
        strafeRoll += (targetRoll - strafeRoll) * (dt * 9f).coerceAtMost(1f)

        if (grounded && moveLen > 0.14f) {
            val bobFreq = if (isSprinting) 13.5f else 9.0f
            bobPhase += dt * bobFreq * moveLen.coerceIn(0.4f, 1f)
            bobAmount += (moveLen.coerceAtMost(1f) - bobAmount) * (dt * 10f).coerceAtMost(1f)
            val half = (bobPhase / PI.toFloat()).toInt()
            if (half != lastFootHalf) {
                lastFootHalf = half
                soundEngine.playStep()
            }
        } else {
            bobAmount *= (1f - dt * 10f).coerceAtLeast(0f)
        }

        val targetEye = if (input.crouchActive) 1.12f else 1.68f
        eyeHeight += (targetEye - eyeHeight) * (dt * 11f).coerceAtMost(1f)

        if (grounded) coyoteTimer = 0.12f else coyoteTimer = (coyoteTimer - dt).coerceAtLeast(0f)
        if (input.jumpEvent) {
            input.jumpEvent = false
            if (coyoteTimer > 0f) {
                playerVy = 6.2f
                grounded = false
                coyoteTimer = 0f
                soundEngine.playJump()
                hapticEngine.jump()
            }
        }
        playerVy -= 15.8f * dt
        playerY += playerVy * dt
        if (playerY <= 0f) {
            playerY = 0f
            playerVy = 0f
            grounded = true
        }

        // Unique Per-Weapon Cinematic Inspect Trigger!
        if (input.inspectEvent) {
            input.inspectEvent = false
            if (!reloading && !input.firing) {
                inspectWeapon = settings.activeWeapon
                inspectDuration = inspectWeapon.inspectDuration
                inspectTimer = inspectDuration
                inspectChargePlayed = false
                inspectRoarPlayed = false
                inspectCue1Played = false
                inspectCue2Played = false
                inspectCue3Played = false
                inspectCue4Played = false
                inspectSparkAccum = 0f
                inspectStage = 0
                inspectPromptAr = null
                hapticEngine.buttonTap()
            }
        }
        updateMythicInspect(dt)

        val targetAds = if (input.adsActive && !reloading && !isSprinting && inspectTimer <= 0f) 1f else 0f
        adsBlend += (targetAds - adsBlend) * (dt * 14f).coerceAtMost(1f)
        sprintBlend += ((if (isSprinting) 1f else 0f) - sprintBlend) * (dt * 9f).coerceAtMost(1f)
        val sniperZoom = if (settings.activeWeapon == MythicWeapon.DRAGON_AWM) 42f else 26f
        val targetFov = when {
            adsBlend > 0.05f -> 72f - adsBlend * sniperZoom
            isSprinting -> 79f
            else -> 72f
        }
        currentFov += (targetFov - currentFov) * (dt * 11f).coerceAtMost(1f)

        if (input.reloadEvent) {
            input.reloadEvent = false
            startReload()
        }
        if (reloading) {
            reloadTimer += dt
            val w = settings.activeWeapon
            if (reloadTimer >= w.reloadDuration) {
                val needed = w.magSize - ammo
                val take = minOf(needed, reserveAmmo)
                ammo += take
                reserveAmmo -= take
                reloading = false
                reloadTimer = 0f
                soundEngine.playReloadEnd()
                hapticEngine.buttonTap()
                spawnWeaponMuzzleParticles(small = true)
            }
        }

        fireCooldown = (fireCooldown - dt).coerceAtLeast(0f)
        recoilPitch *= (1f - dt * 11f).coerceAtLeast(0f)
        recoilYaw *= (1f - dt * 11f).coerceAtLeast(0f)
        weaponKickZ *= (1f - dt * 18f).coerceAtLeast(0f)
        weaponKickPitch *= (1f - dt * 16f).coerceAtLeast(0f)
        muzzleFlashTimer = (muzzleFlashTimer - dt).coerceAtLeast(0f)
        hitMarkerTimer = (hitMarkerTimer - dt).coerceAtLeast(0f)
        damageFlashAlpha = (damageFlashAlpha - dt * 2.2f).coerceAtLeast(0f)
        if (waveBannerTimer > 0f) {
            waveBannerTimer -= dt
            if (waveBannerTimer <= 0f) waveBannerText = null
        }
        if (calloutTimer > 0f) {
            calloutTimer -= dt
            if (calloutTimer <= 0f) calloutText = null
        }
        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) combo = 0
        }

        if (input.firing && !reloading && fireCooldown <= 0f) {
            if (ammo > 0) {
                fireActiveWeapon()
            } else if (reserveAmmo > 0) {
                startReload()
            }
        }

        updateWaveSpawning(dt)
        updateEnemies(dt)
        updateParticles(dt)
    }

    private fun updateMythicInspect(dt: Float) {
        if (inspectTimer <= 0f) {
            mythicDarkness = 0f
            mythicShake = 0f
            monsterAlpha = 0f
            monsterScale = 0f
            inspectWaveLevel = 0f
            inspectBurnAlpha = 0f
            inspectFlashAlpha = 0f
            inspectStage = 0
            inspectPromptAr = null
            inspectCamRoll = 0f
            inspectCamBob = 0f
            return
        }
        if (input.firing || input.adsActive || reloading) {
            clearInspectState()
            return
        }
        inspectTimer = (inspectTimer - dt).coerceAtLeast(0f)
        if (inspectTimer <= 0f) {
            clearInspectState()
            return
        }

        val t = (1f - inspectTimer / inspectDuration).coerceIn(0f, 1f)
        val w = inspectWeapon
        inspectFlashAlpha = (inspectFlashAlpha - dt * 2.8f).coerceAtLeast(0f)
        inspectBurnAlpha = (inspectBurnAlpha - dt * 1.4f).coerceAtLeast(0f)
        inspectWaveLevel = 0f
        inspectCamRoll = 0f
        inspectCamBob = 0f

        when (w) {
            MythicWeapon.DEMON_AK -> updateDemonAkInspect(dt, t, w)
            MythicWeapon.SHARK_MP5 -> updateSharkInspect(dt, t, w)
            MythicWeapon.COSMIC_NOVA -> updateCosmicNovaInspect(dt, t, w)
            else -> updateClassicMythicInspect(dt, t, w)
        }
    }

    /**
     * DEMON AK-47 (6.2s): Throw AK forward -> transforms into roaring fire-breathing Dragon ->
     * player catches burning AK -> hand burns & yanks away -> violent shake -> cools & returns!
     */
    private fun updateDemonAkInspect(dt: Float, t: Float, w: MythicWeapon) {
        if (t < 0.18f) {
            inspectStage = 0
            inspectPromptAr = "رمي السلاح!"
            if (!inspectChargePlayed && t >= 0.04f) {
                inspectChargePlayed = true
                soundEngine.playDash()
                hapticEngine.buttonTap()
            }
            mythicDarkness = smoothstep(t / 0.18f) * 0.45f
            mythicShake = 0f
            monsterAlpha = 0f
            monsterScale = 0.5f
        } else if (t < 0.54f) {
            inspectStage = 1
            inspectPromptAr = "تحوّل إلى تنين ينفث اللهب!"
            if (!inspectRoarPlayed) {
                inspectRoarPlayed = true
                soundEngine.playMythicRoar(72f)
                hapticEngine.kill()
                inspectFlashAlpha = 0.65f
            }
            mythicDarkness = 0.45f + smoothstep((t - 0.18f) / 0.10f) * 0.45f
            monsterAlpha = when {
                t < 0.25f -> smoothstep((t - 0.18f) / 0.07f)
                t < 0.48f -> 1f
                else -> 1f - smoothstep((t - 0.48f) / 0.06f)
            }
            monsterScale = 0.65f + smoothstep(((t - 0.18f) / 0.16f).coerceIn(0f, 1f)) * 0.58f
            mythicShake = 0.65f
            inspectCamRoll = sin(t * 28f) * 3.5f
            inspectSparkAccum += dt
            if (inspectSparkAccum >= 0.055f) {
                inspectSparkAccum = 0f
                spawnInspectSparkBurst(w, speedBoost = 1.6f)
            }
        } else if (t < 0.66f) {
            inspectStage = 2
            inspectPromptAr = "السلاح يحرق اليد!"
            if (!inspectCue1Played) {
                inspectCue1Played = true
                soundEngine.playPlayerHit()
                hapticEngine.hurt()
                inspectBurnAlpha = 0.92f
                inspectFlashAlpha = 0.55f
            }
            mythicDarkness = 0.82f
            monsterAlpha = 0f
            inspectBurnAlpha = maxOf(inspectBurnAlpha, 0.78f)
            mythicShake = 1.15f
            inspectCamRoll = sin(t * 60f) * 5.0f
            inspectSparkAccum += dt
            if (inspectSparkAccum >= 0.045f) {
                inspectSparkAccum = 0f
                spawnInspectSparkBurst(w, speedBoost = 1.8f)
            }
        } else if (t < 0.86f) {
            inspectStage = 3
            inspectPromptAr = "إبعاد اليد — اهتزاز عنيف!"
            mythicDarkness = 0.72f * (1f - (t - 0.66f) / 0.20f)
            monsterAlpha = 0f
            mythicShake = 1.0f - (t - 0.66f) / 0.22f
            inspectSparkAccum += dt
            if (inspectSparkAccum >= 0.06f) {
                inspectSparkAccum = 0f
                spawnInspectSparkBurst(w, speedBoost = 1.3f)
            }
        } else {
            inspectStage = 4
            inspectPromptAr = null
            mythicDarkness = 0f
            monsterAlpha = 0f
            mythicShake = 0f
        }
    }

    /**
     * SHARK MP5 (5.8s): Giant ocean waves sweep up & carry player + weapon ->
     * colossal shark lunges forward screaming and slams/bites -> waves drain away!
     */
    private fun updateSharkInspect(dt: Float, t: Float, w: MythicWeapon) {
        if (t < 0.32f) {
            inspectStage = 0
            inspectPromptAr = "أمواج المحيط تجرفك!"
            if (!inspectChargePlayed && t >= 0.05f) {
                inspectChargePlayed = true
                soundEngine.playMythicCharge()
                hapticEngine.buttonTap()
            }
            inspectWaveLevel = smoothstep(t / 0.28f) * 1.15f
            mythicDarkness = smoothstep(t / 0.30f) * 0.62f
            inspectCamRoll = sin(t * 11f) * 8.5f * inspectWaveLevel
            inspectCamBob = sin(t * 14f) * 0.14f * inspectWaveLevel
            monsterAlpha = 0f
            mythicShake = 0.25f * inspectWaveLevel
        } else if (t < 0.68f) {
            inspectStage = 1
            inspectPromptAr = "القرش يهجم ويضرب!"
            inspectWaveLevel = 1.15f
            mythicDarkness = 0.74f
            if (!inspectRoarPlayed) {
                inspectRoarPlayed = true
                soundEngine.playMythicRoar(88f)
                hapticEngine.kill()
            }
            if (!inspectCue1Played && t >= 0.50f) {
                inspectCue1Played = true
                soundEngine.playIceShatter()
                soundEngine.playShotgun()
                hapticEngine.hurt()
                inspectFlashAlpha = 0.90f
            }
            monsterAlpha = when {
                t < 0.40f -> smoothstep((t - 0.32f) / 0.08f)
                t < 0.62f -> 1f
                else -> 1f - smoothstep((t - 0.62f) / 0.06f)
            }
            val biteLunge = if (t in 0.48f..0.56f) sin(((t - 0.48f) / 0.08f) * PI.toFloat()) * 0.45f else 0f
            monsterScale = 0.65f + smoothstep(((t - 0.32f) / 0.16f).coerceIn(0f, 1f)) * 0.55f + biteLunge
            mythicShake = if (t in 0.48f..0.60f) 1.35f else 0.65f
            inspectCamRoll = sin(t * 18f) * 9.0f
            inspectCamBob = cos(t * 16f) * 0.16f
            inspectSparkAccum += dt
            if (inspectSparkAccum >= 0.07f) {
                inspectSparkAccum = 0f
                spawnInspectSparkBurst(w, speedBoost = 1.1f)
            }
        } else {
            inspectStage = 2
            inspectPromptAr = if (t < 0.85f) "انحسار الأمواج" else null
            val out = ((t - 0.68f) / 0.32f).coerceIn(0f, 1f)
            inspectWaveLevel = (1f - smoothstep(out)) * 1.15f
            mythicDarkness = (1f - smoothstep(out)) * 0.74f
            monsterAlpha = 0f
            mythicShake = (1f - out) * 0.4f
            inspectCamRoll = sin(t * 8f) * 5.0f * (1f - out)
        }
    }

    /**
     * COSMIC NOVA (20.0 SECONDS!!): Escalating Space Masterpiece!
     * 0-3s: Core touch & starfield | 3-7s: Orbiting planets | 7-11s: First Planet Explodes |
     * 11-15s: Twin Planet Collision & Meteor Storm | 15-18.4s: SUPERNOVA CLIMAX | 18.4-20s: Stardust Return!
     */
    private fun updateCosmicNovaInspect(dt: Float, t: Float, w: MythicWeapon) {
        val sec = t * inspectDuration
        when {
            sec < 3.0f -> {
                inspectStage = 0
                inspectPromptAr = "إيقاظ نواة المجرة"
                mythicDarkness = smoothstep(sec / 2.6f) * 0.78f
                mythicShake = (sec / 3.0f) * 0.12f
                monsterAlpha = 0f
                if (!inspectChargePlayed && sec >= 0.8f) {
                    inspectChargePlayed = true
                    soundEngine.playMythicCharge()
                    hapticEngine.buttonTap()
                }
            }
            sec < 7.0f -> {
                inspectStage = 1
                inspectPromptAr = "دوران الكواكب والنجوم"
                mythicDarkness = 0.82f + ((sec - 3f) / 4f) * 0.10f
                mythicShake = 0.16f + ((sec - 3f) / 4f) * 0.20f
                inspectCamRoll = sin(sec * 1.6f) * 3.5f
                monsterAlpha = 0f
                if (!inspectCue1Played && sec >= 4.2f) {
                    inspectCue1Played = true
                    soundEngine.playWaveClear()
                    hapticEngine.buttonTap()
                }
            }
            sec < 11.0f -> {
                inspectStage = 2
                inspectPromptAr = "انفجار الكوكب الأول!"
                mythicDarkness = 0.92f
                mythicShake = 0.55f + sin(sec * 18f) * 0.12f
                inspectCamRoll = sin(sec * 3.4f) * 5.0f
                if (!inspectCue2Played && sec >= 7.1f) {
                    inspectCue2Played = true
                    soundEngine.playShotgun()
                    soundEngine.playIceShatter()
                    hapticEngine.kill()
                    inspectFlashAlpha = 0.88f
                }
                inspectSparkAccum += dt
                if (inspectSparkAccum >= 0.08f) {
                    inspectSparkAccum = 0f
                    spawnInspectSparkBurst(w, speedBoost = 1.4f)
                }
            }
            sec < 15.0f -> {
                inspectStage = 3
                inspectPromptAr = "تصادم الكواكب وعاصفة النيازك!"
                mythicDarkness = 0.95f
                mythicShake = 0.88f
                inspectCamRoll = sin(sec * 5.2f) * 7.0f
                if (!inspectCue3Played && sec >= 11.1f) {
                    inspectCue3Played = true
                    soundEngine.playMythicRoar(104f)
                    soundEngine.playShotgun()
                    hapticEngine.hurt()
                    inspectFlashAlpha = 0.95f
                }
                monsterAlpha = smoothstep(((sec - 12.2f) / 2.2f).coerceIn(0f, 1f)) * 0.60f
                monsterScale = 0.65f + ((sec - 11f) / 4f) * 0.35f
                inspectSparkAccum += dt
                if (inspectSparkAccum >= 0.055f) {
                    inspectSparkAccum = 0f
                    spawnInspectSparkBurst(w, speedBoost = 1.9f)
                }
            }
            sec < 18.4f -> {
                inspectStage = 4
                inspectPromptAr = "السوبرنوفا الأسطورية!"
                mythicDarkness = 0.96f
                mythicShake = 1.32f
                inspectCamRoll = sin(sec * 9.0f) * 8.5f
                if (!inspectRoarPlayed) {
                    inspectRoarPlayed = true
                    soundEngine.playMythicRoar(64f)
                    soundEngine.playIceShatter()
                    hapticEngine.kill()
                    inspectFlashAlpha = 1.0f
                }
                if (!inspectCue4Played && sec >= 16.6f) {
                    inspectCue4Played = true
                    soundEngine.playShotgun()
                    soundEngine.playMythicRoar(88f)
                    hapticEngine.kill()
                    inspectFlashAlpha = 0.85f
                }
                monsterAlpha = 1.0f
                monsterScale = 1.15f + sin(sec * 24f) * 0.08f
                inspectSparkAccum += dt
                if (inspectSparkAccum >= 0.042f) {
                    inspectSparkAccum = 0f
                    spawnInspectSparkBurst(w, speedBoost = 2.3f)
                }
            }
            else -> {
                inspectStage = 5
                inspectPromptAr = "العودة من النجوم"
                val out = ((sec - 18.4f) / 1.6f).coerceIn(0f, 1f)
                mythicDarkness = (1f - smoothstep(out)) * 0.95f
                monsterAlpha = 1f - smoothstep(out)
                monsterScale = 1.15f - out * 0.45f
                mythicShake = (1f - out) * 0.55f
            }
        }
    }

    /**
     * Classic iconic Frost M4A1 finger-press + Dragon AWM / Angel M870 / Storm Vector / Phoenix M249.
     */
    private fun updateClassicMythicInspect(dt: Float, t: Float, w: MythicWeapon) {
        if (t >= 0.14f && !inspectChargePlayed) {
            inspectChargePlayed = true
            soundEngine.playMythicCharge()
            hapticEngine.buttonTap()
        }
        mythicDarkness = when {
            t < 0.18f -> 0f
            t < 0.32f -> smoothstep((t - 0.18f) / 0.14f) * 0.90f
            t < 0.76f -> 0.90f
            else -> (1f - smoothstep((t - 0.76f) / 0.24f)) * 0.90f
        }
        if (t >= 0.32f && !inspectRoarPlayed) {
            inspectRoarPlayed = true
            soundEngine.playMythicRoar(w.roarBaseHz)
            hapticEngine.kill()
            inspectFlashAlpha = if (w == MythicWeapon.ANGEL_M870 || w == MythicWeapon.STORM_VECTOR) 0.75f else 0.45f
        }
        inspectPromptAr = when {
            t < 0.22f -> null
            t < 0.78f -> w.mythicTitleAr
            else -> null
        }
        mythicShake = when {
            t < 0.22f -> 0f
            t < 0.32f -> ((t - 0.22f) / 0.10f) * 0.45f
            t < 0.72f -> if (w == MythicWeapon.STORM_VECTOR) 1.2f else 1.0f
            t < 0.84f -> 1f - (t - 0.72f) / 0.12f
            else -> 0f
        }
        monsterAlpha = when {
            t < 0.31f -> 0f
            t < 0.40f -> smoothstep((t - 0.31f) / 0.09f)
            t < 0.68f -> 1f
            t < 0.84f -> 1f - smoothstep((t - 0.68f) / 0.16f)
            else -> 0f
        }
        monsterScale = when {
            t < 0.31f -> 0.45f
            t < 0.42f -> 0.45f + smoothstep((t - 0.31f) / 0.11f) * 0.72f
            t < 0.70f -> 1.15f + sin(t * 50f) * 0.05f
            else -> 1.15f - ((t - 0.70f) / 0.30f) * 0.35f
        }
        if (t in 0.24f..0.74f) {
            inspectSparkAccum += dt
            if (inspectSparkAccum >= 0.065f) {
                inspectSparkAccum = 0f
                spawnInspectSparkBurst(w)
            }
        }
    }

    private fun smoothstep(x: Float): Float {
        val c = x.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    private fun spawnInspectSparkBurst(w: MythicWeapon, speedBoost: Float = 1.0f) {
        val eyeY = playerY + eyeHeight
        val fx = -sin(yaw) * cos(pitch)
        val fy = sin(pitch)
        val fz = -cos(yaw) * cos(pitch)
        val ox = playerX + fx * 0.72f
        val oy = eyeY + fy * 0.72f - 0.05f
        val oz = playerZ + fz * 0.72f
        val cap = settings.graphicsQuality.maxParticlesPerShot.coerceAtLeast(3)
        repeat(cap) { i ->
            val a = Random.nextFloat() * PI.toFloat() * 2f
            val spd = (1.6f + Random.nextFloat() * 3.8f) * speedBoost
            val useGold = w == MythicWeapon.COSMIC_NOVA && i % 3 == 0
            particles.add(
                Particle3D(
                    x = ox, y = oy, z = oz,
                    vx = cos(a) * spd,
                    vy = (Random.nextFloat() - 0.25f) * 3.4f * speedBoost,
                    vz = sin(a) * spd,
                    rot = Random.nextFloat() * 360f,
                    spin = 360f + Random.nextFloat() * 420f,
                    size = if (i % 2 == 0) 0.28f + Random.nextFloat() * 0.25f else 0.065f,
                    life = 0.28f + Random.nextFloat() * 0.28f,
                    maxLife = 0.56f,
                    r = if (useGold) 1f else w.glowR,
                    g = if (useGold) 0.80f else w.glowG,
                    b = if (useGold) 0.22f else w.glowB,
                    kind = if (i % 2 == 0) FxKind3D.SHARD else FxKind3D.SPARK,
                    gravity = if (w == MythicWeapon.COSMIC_NOVA) 0.4f else 4.5f,
                )
            )
        }
    }

    private fun startReload() {
        val w = settings.activeWeapon
        if (reloading || ammo >= w.magSize || reserveAmmo <= 0) return
        reloading = true
        reloadTimer = 0f
        clearInspectState()
        soundEngine.playReloadStart()
        hapticEngine.reload()
    }

    private fun applyAimAssist(dt: Float) {
        val eyeY = playerY + eyeHeight
        val lookX = -sin(yaw) * cos(pitch)
        val lookY = sin(pitch)
        val lookZ = -cos(yaw) * cos(pitch)

        var bestDot = 0.968f
        var bestYaw = yaw
        var bestPitch = pitch
        var found = false

        for (e in enemies) {
            if (e.isDead) continue
            val tx = e.x - playerX
            val ty = (e.y + 1.25f) - eyeY
            val tz = e.z - playerZ
            val dist = hypot(hypot(tx, ty), tz)
            if (dist < 0.8f || dist > 30f) continue
            val dot = (tx * lookX + ty * lookY + tz * lookZ) / dist
            if (dot > bestDot) {
                bestDot = dot
                bestYaw = atan2(-tx, -tz)
                bestPitch = atan2(ty, hypot(tx, tz))
                found = true
            }
        }

        lockedTarget = found
        if (found) {
            val strength = if (input.firing || input.adsActive) 4.0f else 1.8f
            yaw += normalizeAngle(bestYaw - yaw) * (dt * strength).coerceAtMost(0.3f)
            pitch += (bestPitch - pitch) * (dt * strength).coerceAtMost(0.3f)
        }
    }

    private fun fireActiveWeapon() {
        val w = settings.activeWeapon
        ammo--
        fireCooldown = w.fireCooldown
        firePulse++
        clearInspectState()

        val adsMult = 1f - adsBlend * 0.45f
        recoilPitch += (w.recoilKick + Random.nextFloat() * w.recoilKick * 0.45f) * adsMult
        recoilYaw += (Random.nextFloat() - 0.5f) * w.recoilKick * 0.7f * adsMult
        weaponKickZ = (w.recoilKick * 3.0f).coerceIn(0.038f, 0.11f)
        weaponKickPitch = (w.recoilKick * 200f).coerceIn(2.6f, 9.0f) * adsMult
        muzzleFlashTimer = 0.065f
        muzzleFlashSpin = Random.nextFloat() * 360f

        val eyeY = playerY + eyeHeight
        val effYaw = yaw + recoilYaw
        val effPitch = pitch + recoilPitch
        val forwardX = -sin(effYaw) * cos(effPitch)
        val forwardY = sin(effPitch)
        val forwardZ = -cos(effYaw) * cos(effPitch)
        val rightX = cos(effYaw)
        val rightZ = -sin(effYaw)

        val mx = playerX + forwardX * 0.85f + rightX * (0.17f * (1f - adsBlend))
        val my = eyeY + forwardY * 0.85f - 0.13f * (1f - adsBlend * 0.6f)
        val mz = playerZ + forwardZ * 0.85f + rightZ * (0.17f * (1f - adsBlend))

        spawnWeaponMuzzleParticles()

        val spread = if (adsBlend > 0.7f) w.spreadAds else w.spreadHip
        val maxDist = 44f
        var anyHit = false
        var anyHead = false

        for (p in 0 until w.pellets) {
            val rdx = forwardX + (Random.nextFloat() - 0.5f) * spread
            val rdy = forwardY + (Random.nextFloat() - 0.5f) * spread
            val rdz = forwardZ + (Random.nextFloat() - 0.5f) * spread
            val rlen = hypot(hypot(rdx, rdy), rdz).coerceAtLeast(0.001f)
            val dx = rdx / rlen
            val dy = rdy / rlen
            val dz = rdz / rlen

            val wallDist = world.raycastWalls(playerX, eyeY, playerZ, dx, dy, dz, maxDist)
            var hitEnemy: Enemy3D? = null
            var hitHead = false
            var bestDist = wallDist

            for (e in enemies) {
                if (e.isDead) continue
                val halfW = if (e.isHeavy) 0.46f else 0.36f
                val t = world.intersectRayBox(
                    playerX, eyeY, playerZ, dx, dy, dz,
                    e.x - halfW, e.y, e.z - halfW,
                    e.x + halfW, e.y + 1.82f, e.z + halfW,
                )
                if (t != null && t in 0.25f..bestDist) {
                    bestDist = t
                    hitEnemy = e
                    val hitY = eyeY + dy * t
                    hitHead = hitY > e.y + 1.44f
                }
            }

            val endX = playerX + dx * bestDist
            val endY = eyeY + dy * bestDist
            val endZ = playerZ + dz * bestDist

            if (settings.graphicsQuality.tracersEnabled && (p == 0 || p % 2 == 0)) {
                tracers.add(Tracer3D(mx, my, mz, endX, endY, endZ, w.glowR, w.glowG, w.glowB))
            }

            if (hitEnemy != null) {
                anyHit = true
                if (hitHead) anyHead = true
                val dmg = if (hitHead) w.damage * w.headshotMult else w.damage
                hitEnemy.hp -= dmg
                hitEnemy.hitFlash = 0.11f
                if (p == 0) spawnImpactBurst(endX, endY, endZ, isEnemy = true, critical = hitHead)
                if (hitEnemy.hp <= 0f) {
                    killEnemy(hitEnemy, dx, dz, hitHead)
                }
            } else if (wallDist < maxDist - 0.1f && p == 0) {
                spawnImpactBurst(endX, endY, endZ, isEnemy = false, critical = false)
            }
        }

        if (anyHit) {
            hitMarkerTimer = 0.16f
            hitMarkerCritical = anyHead
            soundEngine.playHit(anyHead)
        }

        when (w) {
            MythicWeapon.ANGEL_M870 -> soundEngine.playShotgun()
            MythicWeapon.STORM_VECTOR -> soundEngine.playPlasma()
            MythicWeapon.FROST_M4, MythicWeapon.SHARK_MP5 -> soundEngine.playFrostRifle()
            else -> soundEngine.playRifle()
        }
        hapticEngine.fireLight()

        if (ammo <= 0 && reserveAmmo > 0) {
            startReload()
        }
    }

    private fun killEnemy(e: Enemy3D, dirX: Float, dirZ: Float, isHeadshot: Boolean) {
        val w = settings.activeWeapon
        e.isDead = true
        e.deathTimer = 0f
        e.deathSlideVelX = dirX * 2.8f
        e.deathSlideVelZ = dirZ * 2.8f
        e.helmetVelY = 4.2f
        combo++
        comboTimer = 4.0f
        val mult = (1 + (combo - 1) / 2).coerceAtMost(5)
        score += (if (e.isHeavy) 250 else 120) * mult + (if (isHeadshot) 80 else 0)
        kills++

        if (isHeadshot) {
            calloutText = "إصابة رأس قاتلة!"
            calloutTimer = 1.1f
        }
        ap = (ap + 6f).coerceAtMost(maxAp)
        reserveAmmo = (reserveAmmo + w.magSize / 2).coerceAtMost(w.reserveMax)

        val burst = (settings.graphicsQuality.maxParticlesPerShot + 3).coerceAtMost(9)
        repeat(burst) { i ->
            val a = Random.nextFloat() * PI.toFloat() * 2f
            val spd = 1.8f + Random.nextFloat() * 4.2f
            particles.add(
                Particle3D(
                    x = e.x, y = e.y + 0.9f + Random.nextFloat() * 0.6f, z = e.z,
                    vx = cos(a) * spd + dirX * 1.2f,
                    vy = 1.6f + Random.nextFloat() * 3.2f,
                    vz = sin(a) * spd + dirZ * 1.2f,
                    rot = Random.nextFloat() * 360f,
                    spin = 260f + Random.nextFloat() * 380f,
                    size = if (i % 2 == 0) 0.65f else 0.09f,
                    life = 0.55f + Random.nextFloat() * 0.4f,
                    maxLife = 0.95f,
                    r = w.glowR, g = w.glowG, b = w.glowB,
                    kind = if (i % 2 == 0) FxKind3D.SHARD else FxKind3D.SPARK,
                    gravity = 10.5f,
                )
            )
        }
        soundEngine.playIceShatter()
        hapticEngine.kill()
    }

    private fun spawnWeaponMuzzleParticles(small: Boolean = false) {
        val w = settings.activeWeapon
        val eyeY = playerY + eyeHeight
        val fx = -sin(yaw) * cos(pitch)
        val fy = sin(pitch)
        val fz = -cos(yaw) * cos(pitch)
        val rx = cos(yaw)
        val rz = -sin(yaw)
        val ox = playerX + fx * 0.92f + rx * (0.18f * (1f - adsBlend))
        val oy = eyeY + fy * 0.92f - 0.13f * (1f - adsBlend * 0.55f)
        val oz = playerZ + fz * 0.92f + rz * (0.18f * (1f - adsBlend))

        val qMax = settings.graphicsQuality.maxParticlesPerShot
        val count = (if (small) 2 else qMax).coerceAtLeast(1)
        repeat(count) { i ->
            particles.add(
                Particle3D(
                    x = ox, y = oy, z = oz,
                    vx = fx * (4.2f + Random.nextFloat() * 4.5f) + rx * (Random.nextFloat() - 0.5f) * 3.0f,
                    vy = fy * 3.8f + (Random.nextFloat() - 0.25f) * 2.5f,
                    vz = fz * (4.2f + Random.nextFloat() * 4.5f) + rz * (Random.nextFloat() - 0.5f) * 3.0f,
                    rot = Random.nextFloat() * 360f,
                    spin = 400f + Random.nextFloat() * 360f,
                    size = if (i % 2 == 0) 0.34f else 0.06f,
                    life = 0.22f + Random.nextFloat() * 0.18f,
                    maxLife = 0.40f,
                    r = w.glowR, g = w.glowG, b = w.glowB,
                    kind = if (i % 2 == 0) FxKind3D.SHARD else FxKind3D.SPARK,
                    gravity = 8.0f,
                )
            )
        }
    }

    private fun spawnImpactBurst(x: Float, y: Float, z: Float, isEnemy: Boolean, critical: Boolean) {
        val w = settings.activeWeapon
        val count = (if (critical) 5 else if (isEnemy) 4 else 2).coerceAtMost(settings.graphicsQuality.maxParticlesPerShot + 1)
        repeat(count) { i ->
            val a = Random.nextFloat() * PI.toFloat() * 2f
            val spd = 1.6f + Random.nextFloat() * 3.2f
            particles.add(
                Particle3D(
                    x = x, y = y, z = z,
                    vx = cos(a) * spd, vy = 0.9f + Random.nextFloat() * 2.6f, vz = sin(a) * spd,
                    rot = Random.nextFloat() * 360f, spin = 320f,
                    size = if (isEnemy) 0.38f else 0.25f,
                    life = 0.28f + Random.nextFloat() * 0.18f,
                    maxLife = 0.46f,
                    r = if (critical) 1f else w.glowR,
                    g = if (critical) 0.9f else w.glowG,
                    b = if (critical) 0.35f else w.glowB,
                    kind = if (i % 2 == 0) FxKind3D.SHARD else FxKind3D.SPARK,
                    gravity = 9.5f,
                )
            )
        }
    }

    private fun updateWaveSpawning(dt: Float) {
        if (settings.gameMode == GameMode.TRAINING) {
            // Respect exact user-chosen count from 0 to 10!
            return
        }
        val alive = enemies.count { !it.isDead }
        if (waveSpawnQueue > 0) {
            spawnTimer -= dt
            if (spawnTimer <= 0f && alive < (4 + wave).coerceAtMost(8)) {
                spawnEnemy()
                waveSpawnQueue--
                spawnTimer = (2.1f - wave * 0.1f).coerceAtLeast(0.85f)
            }
        } else if (alive == 0) {
            if (nextWaveDelay <= 0f) {
                nextWaveDelay = 2.0f
                waveBannerText = "تم تطهير الموجة $wave"
                waveBannerTimer = 1.8f
                hp = (hp + 22f).coerceAtMost(maxHp)
                ap = (ap + 25f).coerceAtMost(maxAp)
                soundEngine.playWaveClear()
                hapticEngine.waveClear()
            } else {
                nextWaveDelay -= dt
                if (nextWaveDelay <= 0f) startWave(wave + 1)
            }
        }
    }

    private fun spawnEnemy() {
        val angle = Random.nextFloat() * PI.toFloat() * 2f
        val dist = 12f + Random.nextFloat() * 5f
        val rawX = (playerX + cos(angle) * dist).coerceIn(-16f, 16f)
        val rawZ = (playerZ + sin(angle) * dist).coerceIn(-16f, 16f)
        val pos = world.resolvePlayerXZ(rawX, rawZ, 0.7f)
        val heavy = wave >= 2 && Random.nextFloat() < 0.25f
        val mHp = if (heavy) 140f + wave * 15f else 75f + wave * 10f
        enemies.add(
            Enemy3D(
                id = nextEnemyId++,
                x = pos.first,
                z = pos.second,
                hp = mHp,
                maxHp = mHp,
                isHeavy = heavy,
                fireCooldown = 1.2f + Random.nextFloat() * 0.8f,
            )
        )
    }

    private fun updateEnemies(dt: Float) {
        val iter = enemies.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            e.hitFlash = (e.hitFlash - dt).coerceAtLeast(0f)
            e.muzzleFlash = (e.muzzleFlash - dt).coerceAtLeast(0f)
            if (e.isDead) {
                e.deathTimer += dt
                e.deathTilt += (88f - e.deathTilt) * (dt * 7.5f).coerceAtMost(1f)
                e.x += e.deathSlideVelX * dt
                e.z += e.deathSlideVelZ * dt
                e.deathSlideVelX *= 0.88f
                e.deathSlideVelZ *= 0.88f
                e.helmetVelY -= 12f * dt
                e.helmetPopY = (e.helmetPopY + e.helmetVelY * dt).coerceAtLeast(0.18f)
                if (e.deathTimer > 2.4f) {
                    if (e.isDummy) {
                        e.isDead = false
                        e.hp = e.maxHp
                        e.deathTimer = 0f
                        e.deathTilt = 0f
                        e.helmetPopY = 1.54f
                        e.helmetVelY = 0f
                        e.hitFlash = 0f
                    } else {
                        iter.remove()
                    }
                }
                continue
            }

            if (hp <= 0f) continue

            val dx = playerX - e.x
            val dz = playerZ - e.z
            val dist = hypot(dx, dz).coerceAtLeast(0.01f)
            e.yaw = atan2(dx, dz)

            if (e.isDummy) continue

            val desired = if (e.isHeavy) 8.5f else 11f
            val spd = if (e.isHeavy) 2.2f else 3.3f
            if (dist > desired) {
                val res = world.resolvePlayerXZ(e.x + (dx / dist) * spd * dt, e.z + (dz / dist) * spd * dt, 0.55f)
                e.x = res.first
                e.z = res.second
                e.walkPhase += dt * spd * 3.1f
            } else if (dist < 4.5f) {
                val res = world.resolvePlayerXZ(e.x - (dx / dist) * spd * 0.6f * dt, e.z - (dz / dist) * spd * 0.6f * dt, 0.55f)
                e.x = res.first
                e.z = res.second
                e.walkPhase += dt * spd * 2.0f
            }

            e.fireCooldown -= dt
            if (e.fireCooldown <= 0f && dist < 24f) {
                val eyeY = playerY + eyeHeight
                e.muzzleFlash = 0.08f
                tracers.add(Tracer3D(e.x, 1.28f, e.z, playerX, eyeY - 0.25f, playerZ, 1f, 0.30f, 0.22f))
                soundEngine.playEnemyShot()
                if (Random.nextFloat() < 0.55f) {
                    var dmg = if (e.isHeavy) 14f else 8f
                    if (ap > 0f) {
                        val absorb = minOf(ap, dmg * 0.65f)
                        ap -= absorb
                        dmg -= absorb
                    }
                    hp = (hp - dmg).coerceAtLeast(0f)
                    damageFlashAlpha = 0.42f
                    hapticEngine.hurt()
                    soundEngine.playPlayerHit()
                }
                e.fireCooldown = if (e.isHeavy) 1.5f + Random.nextFloat() * 0.6f else 1.25f + Random.nextFloat() * 0.7f
            }
        }
    }

    private fun updateParticles(dt: Float) {
        val pi = particles.iterator()
        while (pi.hasNext()) {
            val p = pi.next()
            p.life -= dt
            if (p.life <= 0f) {
                pi.remove()
                continue
            }
            p.vy -= p.gravity * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.rot += p.spin * dt
            if (p.y < 0.05f && p.gravity > 0f) {
                p.y = 0.05f
                p.vy = -p.vy * 0.32f
                p.vx *= 0.60f
                p.vz *= 0.60f
            }
        }
        val ti = tracers.iterator()
        while (ti.hasNext()) {
            val t = ti.next()
            t.life -= dt
            if (t.life <= 0f) ti.remove()
        }
    }

    private fun renderScene() {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val aspect = viewWidth.toFloat() / viewHeight.toFloat()
        Mat4.perspective(projMatrix, currentFov, aspect, 0.1f, 80f)

        val bobY = sin(bobPhase * 2f) * 0.045f * bobAmount + inspectCamBob
        val camY = playerY + eyeHeight + bobY
        val effYaw = yaw + recoilYaw
        val effPitch = (pitch + recoilPitch).coerceIn(-1.35f, 1.35f)

        Mat4.identity(viewMatrix)
        Mat4.rotate(viewMatrix, strafeRoll + inspectCamRoll, 0f, 0f, 1f)
        Mat4.rotate(viewMatrix, -effPitch * (180f / PI.toFloat()), 1f, 0f, 0f)
        Mat4.rotate(viewMatrix, -effYaw * (180f / PI.toFloat()), 0f, 1f, 0f)
        Mat4.translate(viewMatrix, -playerX, -camY, -playerZ)
        Mat4.multiply(vpMatrix, projMatrix, viewMatrix)

        // 1. Minimal Flat Matte Gray Square Arena (maximum FPS!)
        GLES20.glUseProgram(litProgram.id)
        GLES20.glUniform3f(litProgram.uSunDir, 0.35f, 0.78f, 0.52f)
        GLES20.glUniform1f(litProgram.uFlashWhite, 0f)
        GLES20.glUniform3f(litProgram.uBaseTint, 1f, 1f, 1f)
        GLES20.glUniform3f(litProgram.uGlowColor, 0f, 0f, 0f)

        drawLitMesh(world.grayFloorMesh, textures.grayFloorTex, idMat, 0f, 1f, 0f)
        drawLitMesh(world.grayWallsMesh, textures.grayWallTex, idMat, 0f, 1f, 0f)
        drawLitMesh(world.trimMesh, 0, idMat, 0f, 1f, 0f)

        // 2. Low-poly Tactical Human Soldiers
        for (e in enemies) {
            drawEnemy(e)
        }

        // 3. Flying colored shards, sparks & tracers
        drawParticlesAndTracers()

        // 4. Foreground 3D Mythic Weapon + Hands + Single-Finger Core Press Inspect
        if (hp > 0f) {
            renderWeaponViewmodel(aspect)
        }
    }

    private fun drawEnemy(e: Enemy3D) {
        val sc = if (e.isHeavy) 1.12f else 1.0f
        val flash = if (e.hitFlash > 0f) 0.75f else 0f
        val yawDeg = e.yaw * (180f / PI.toFloat())
        val stride = if (e.isDead || e.isDummy) 0f else sin(e.walkPhase)
        val strideAmp = if (e.isHeavy) 22f else 30f

        Mat4.identity(modelMatrix)
        Mat4.translate(modelMatrix, e.x, e.y, e.z)
        Mat4.rotate(modelMatrix, yawDeg, 0f, 1f, 0f)
        if (e.isDead) {
            Mat4.translate(modelMatrix, 0f, 0.14f, 0f)
            Mat4.rotate(modelMatrix, -e.deathTilt, 1f, 0f, 0f)
        }
        Mat4.scale(modelMatrix, sc, sc, sc)

        GLES20.glUniform1f(litProgram.uFlashWhite, flash)
        GLES20.glUniform3f(litProgram.uBaseTint, 1f, 1f, 1f)

        System.arraycopy(modelMatrix, 0, torsoM, 0, 16)
        drawLitMesh(humanAssets.torsoUniform, 0, torsoM, 0f, 1f, 0f)
        drawLitMesh(humanAssets.torsoGear, 0, torsoM, 0f, 1f, 0f)
        if (e.isHeavy) drawLitMesh(humanAssets.heavyArmorVest, 0, torsoM, 0f, 1f, 0f)

        System.arraycopy(torsoM, 0, leftArmM, 0, 16)
        Mat4.translate(leftArmM, -0.245f, 1.38f, 0f)
        drawLitMesh(humanAssets.leftArm, 0, leftArmM, 0f, 1f, 0f)

        System.arraycopy(torsoM, 0, rightArmM, 0, 16)
        Mat4.translate(rightArmM, 0.245f, 1.38f, 0f)
        drawLitMesh(humanAssets.rightArm, 0, rightArmM, 0f, 1f, 0f)

        System.arraycopy(torsoM, 0, rifleM, 0, 16)
        Mat4.translate(rifleM, 0.04f, 1.20f, 0.10f)
        drawLitMesh(humanAssets.soldierRifle, 0, rifleM, 0f, 1f, 0f)

        val lHipAngle = stride * strideAmp
        val lKneeAngle = (stride * 20f).coerceAtLeast(0f)
        System.arraycopy(modelMatrix, 0, leftUpperM, 0, 16)
        Mat4.translate(leftUpperM, -0.105f, 0.85f, 0f)
        Mat4.rotate(leftUpperM, lHipAngle, 1f, 0f, 0f)
        drawLitMesh(humanAssets.legUpper, 0, leftUpperM, 0f, 1f, 0f)
        System.arraycopy(leftUpperM, 0, leftLowerM, 0, 16)
        Mat4.translate(leftLowerM, 0f, -0.40f, 0f)
        Mat4.rotate(leftLowerM, lKneeAngle, 1f, 0f, 0f)
        drawLitMesh(humanAssets.legLowerAndBoot, 0, leftLowerM, 0f, 1f, 0f)

        val rHipAngle = -stride * strideAmp
        val rKneeAngle = (-stride * 20f).coerceAtLeast(0f)
        System.arraycopy(modelMatrix, 0, rightUpperM, 0, 16)
        Mat4.translate(rightUpperM, 0.105f, 0.85f, 0f)
        Mat4.rotate(rightUpperM, rHipAngle, 1f, 0f, 0f)
        drawLitMesh(humanAssets.legUpper, 0, rightUpperM, 0f, 1f, 0f)
        System.arraycopy(rightUpperM, 0, rightLowerM, 0, 16)
        Mat4.translate(rightLowerM, 0f, -0.40f, 0f)
        Mat4.rotate(rightLowerM, rKneeAngle, 1f, 0f, 0f)
        drawLitMesh(humanAssets.legLowerAndBoot, 0, rightLowerM, 0f, 1f, 0f)

        System.arraycopy(torsoM, 0, faceM, 0, 16)
        Mat4.translate(faceM, 0f, 1.50f, 0f)
        drawLitMesh(humanAssets.headSkinAndFace, 0, faceM, 0f, 1f, 0f)

        if (e.isDead) {
            Mat4.identity(helmM)
            Mat4.translate(helmM, e.x, e.helmetPopY, e.z)
            Mat4.rotate(helmM, yawDeg + e.deathTimer * 240f, 1f, 1f, 0f)
            Mat4.scale(helmM, sc, sc, sc)
        } else {
            System.arraycopy(faceM, 0, helmM, 0, 16)
        }
        drawLitMesh(humanAssets.headAndHelmet, 0, helmM, 0f, 1f, 0f)
        GLES20.glUniform1f(litProgram.uFlashWhite, 0f)
    }

    private fun drawParticlesAndTracers() {
        // Spinning 3D colored shards
        GLES20.glUseProgram(litProgram.id)
        for (p in particles) {
            if (p.kind == FxKind3D.SHARD) {
                val frac = (p.life / p.maxLife).coerceIn(0f, 1f)
                Mat4.identity(modelMatrix)
                Mat4.translate(modelMatrix, p.x, p.y, p.z)
                Mat4.rotate(modelMatrix, p.rot, 1f, 1f, 0f)
                Mat4.scale(modelMatrix, p.size, p.size, p.size)
                GLES20.glUniform3f(litProgram.uBaseTint, p.r * 0.55f + 0.45f, p.g * 0.55f + 0.45f, p.b * 0.55f + 0.45f)
                GLES20.glUniform3f(litProgram.uGlowColor, p.r, p.g, p.b)
                drawLitMesh(assets.shardUnit, 0, modelMatrix, 0.55f, frac, 0.45f)
            }
        }
        GLES20.glUniform3f(litProgram.uBaseTint, 1f, 1f, 1f)
        GLES20.glUniform3f(litProgram.uGlowColor, 0f, 0f, 0f)

        // Glowing sparks & tracers using lightweight unlit cubes
        GLES20.glUseProgram(unlitProgram.id)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        for (p in particles) {
            if (p.kind == FxKind3D.SPARK) {
                val frac = (p.life / p.maxLife).coerceIn(0f, 1f)
                Mat4.identity(modelMatrix)
                Mat4.translate(modelMatrix, p.x, p.y, p.z)
                Mat4.scale(modelMatrix, p.size, p.size, p.size)
                Mat4.multiply(mvpMatrix, vpMatrix, modelMatrix)
                GLES20.glUniformMatrix4fv(unlitProgram.uMVP, 1, false, mvpMatrix, 0)
                GLES20.glUniform4f(unlitProgram.uTint, p.r, p.g, p.b, frac)
                assets.cubeUnit.bindAndDraw(unlitProgram.aPosition, -1, -1, unlitProgram.aColor)
            }
        }
        for (t in tracers) {
            val alpha = (t.life / t.maxLife).coerceIn(0f, 1f)
            val dx = t.ex - t.sx; val dy = t.ey - t.sy; val dz = t.ez - t.sz
            val len = hypot(hypot(dx, dy), dz).coerceAtLeast(0.05f)
            val mx = (t.sx + t.ex) * 0.5f; val my = (t.sy + t.ey) * 0.5f; val mz = (t.sz + t.ez) * 0.5f
            val yawT = atan2(dx, dz) * (180f / PI.toFloat())
            val pitchT = -atan2(dy, hypot(dx, dz)) * (180f / PI.toFloat())
            Mat4.identity(modelMatrix)
            Mat4.translate(modelMatrix, mx, my, mz)
            Mat4.rotate(modelMatrix, yawT, 0f, 1f, 0f)
            Mat4.rotate(modelMatrix, pitchT, 1f, 0f, 0f)
            Mat4.scale(modelMatrix, 0.022f, 0.022f, len * 0.85f)
            Mat4.multiply(mvpMatrix, vpMatrix, modelMatrix)
            GLES20.glUniformMatrix4fv(unlitProgram.uMVP, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlitProgram.uTint, t.r, t.g, t.b, alpha)
            assets.cubeUnit.bindAndDraw(unlitProgram.aPosition, -1, -1, unlitProgram.aColor)
        }
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    }

    private fun renderWeaponViewmodel(aspect: Float) {
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        val isPortrait = aspect < 1f
        val vmFov = if (isPortrait) 68f else 60f
        Mat4.perspective(vmProjMatrix, vmFov, aspect, 0.04f, 10f)

        val w = if (inspectTimer > 0f) inspectWeapon else settings.activeWeapon
        val pack = assets.weapons[w] ?: return

        val isMenu = phase == GamePhase.MENU
        val hipX = when {
            isMenu && isPortrait -> 0.02f
            isMenu -> 0.07f
            isPortrait -> 0.08f
            else -> 0.19f
        }
        val hipY = when {
            isMenu -> -0.05f
            isPortrait -> -0.18f
            else -> -0.19f
        }
        val hipZ = when {
            isMenu && isPortrait -> -0.88f
            isMenu -> -0.60f
            isPortrait -> -0.78f
            else -> -0.50f
        }

        var gx = hipX * (1f - adsBlend)
        var gy = hipY * (1f - adsBlend) + (-0.095f) * adsBlend
        var gz = hipZ * (1f - adsBlend) + (-0.34f) * adsBlend

        var rotY = when {
            isMenu -> 58f + sin(worldTime * 0.55f) * 16f
            isPortrait -> 10f * (1f - adsBlend)
            else -> 5f * (1f - adsBlend)
        }
        var rotX = if (isMenu) 5f * sin(worldTime * 0.65f) else 0f
        var rotZ = if (isMenu) -6f else 0f

        val idleBreathX = sin(worldTime * 1.4f) * 0.004f * (1f - adsBlend * 0.75f)
        val idleBreathY = cos(worldTime * 2.1f) * 0.003f * (1f - adsBlend * 0.75f)
        val walkBobX = cos(bobPhase) * 0.016f * bobAmount * (1f - adsBlend * 0.75f)
        val walkBobY = abs(sin(bobPhase)) * 0.018f * bobAmount * (1f - adsBlend * 0.75f)

        gx += idleBreathX + walkBobX + swayX * (1f - adsBlend * 0.65f)
        gy += idleBreathY - walkBobY + swayY * (1f - adsBlend * 0.65f)
        gz += weaponKickZ
        rotX += weaponKickPitch

        if (sprintBlend > 0.01f) {
            gx -= 0.06f * sprintBlend
            gy -= 0.04f * sprintBlend
            rotY += 24f * sprintBlend
            rotX -= 9f * sprintBlend
            rotZ -= 14f * sprintBlend
        }

        // Unique Per-Weapon 3D Inspect Choreography!
        var showFingerHand = false
        var fingerPressT = 0f
        var handPullBack = 0f
        var glowBoost = 0f
        if (inspectTimer > 0f) {
            val t = (1f - inspectTimer / inspectDuration).coerceIn(0f, 1f)
            when (w) {
                MythicWeapon.DEMON_AK -> {
                    // 0.00-0.18: Throw AK forward/up spinning! | 0.18-0.52: Hovers far transformed into dragon!
                    // 0.52-0.64: Snaps back burning player's hand! | 0.64-0.86: Hand yanked away while gun shakes violently!
                    when {
                        t < 0.18f -> {
                            val th = smoothstep(t / 0.18f)
                            gz -= th * 1.45f
                            gy += th * 0.42f
                            rotX += th * 540f
                            rotZ += th * 180f
                            handPullBack = th * 0.25f
                        }
                        t < 0.52f -> {
                            // Transformed in mid-air dragon distance
                            gz = -1.95f
                            gy = 0.26f + sin(t * 20f) * 0.05f
                            rotY = 90f + sin(t * 16f) * 24f
                            rotX = 12f
                            glowBoost = 1.25f
                            handPullBack = 1.0f // hide hands while dragon breathes fire
                        }
                        t < 0.64f -> {
                            val ret = smoothstep((t - 0.52f) / 0.12f)
                            gx = gx * (1f - ret) + 0.02f * ret
                            gy = gy * (1f - ret) - 0.06f * ret
                            gz = -1.95f * (1f - ret) + (-0.52f) * ret
                            rotY = 90f * (1f - ret) + 64f * ret
                            glowBoost = 1.45f
                            handPullBack = (1f - ret) * 0.2f
                        }
                        t < 0.86f -> {
                            // Caught hot! Hand yanks away violently while AK floats & shakes red-hot!
                            val yank = sin(((t - 0.64f) / 0.22f) * PI.toFloat()).coerceIn(0f, 1f)
                            gx = 0.02f
                            gy = -0.04f + sin(worldTime * 80f) * 0.022f
                            gz = -0.58f
                            rotY = 72f
                            rotZ = -12f + sin(worldTime * 95f) * 14f
                            glowBoost = 1.35f * (1f - (t - 0.64f) / 0.22f)
                            handPullBack = 0.35f + yank * 0.55f
                        }
                        else -> {
                            val settle = smoothstep((t - 0.86f) / 0.14f)
                            gx = 0.02f * (1f - settle) + gx * settle
                            gy = -0.04f * (1f - settle) + gy * settle
                            gz = -0.58f * (1f - settle) + gz * settle
                            rotY = 72f * (1f - settle) + rotY * settle
                            handPullBack = (1f - settle) * 0.3f
                        }
                    }
                }

                MythicWeapon.SHARK_MP5 -> {
                    // Weapon floats & tilts dramatically inside surging ocean waves!
                    val env = sin(t * PI.toFloat()).coerceIn(0f, 1f)
                    gx += sin(t * 14f) * 0.10f * env
                    gy += sin(t * 10f) * 0.08f * env
                    gz -= 0.18f * env
                    rotY += 56f * env
                    rotZ += sin(t * 12f) * 26f * env
                    rotX += cos(t * 11f) * 12f * env
                    glowBoost = env * 0.85f
                }

                MythicWeapon.COSMIC_NOVA -> {
                    // 20s Weightless Zero-Gravity Cosmic Levitation & Escalating Orbital Spin!
                    val env = when {
                        t < 0.08f -> smoothstep(t / 0.08f)
                        t < 0.92f -> 1f
                        else -> 1f - smoothstep((t - 0.92f) / 0.08f)
                    }
                    gx = gx * (1f - env) + sin(t * 28f) * 0.05f * env
                    gy = gy * (1f - env) + (0.02f + sin(t * 18f) * 0.04f) * env
                    gz = gz * (1f - env) + (if (isPortrait) -0.78f else -0.56f) * env
                    rotY = rotY * (1f - env) + (70f + t * 720f) * env
                    rotX = rotX * (1f - env) + sin(t * 22f) * 14f * env
                    rotZ = rotZ * (1f - env) + cos(t * 20f) * 10f * env
                    if (t in 0.02f..0.14f) {
                        showFingerHand = true
                        fingerPressT = sin(((t - 0.02f) / 0.12f) * PI.toFloat()).coerceIn(0f, 1f)
                    }
                    glowBoost = (0.35f + t * 1.45f) * env
                }

                else -> {
                    // Classic Frost M4A1 finger-press core glow + other mythic weapons
                    val env = when {
                        t < 0.14f -> smoothstep(t / 0.14f)
                        t < 0.80f -> 1f
                        else -> 1f - smoothstep((t - 0.80f) / 0.20f)
                    }
                    gx = gx * (1f - env) + (if (isPortrait) 0.0f else -0.02f) * env
                    gy = gy * (1f - env) + (if (isPortrait) -0.04f else -0.06f) * env
                    gz = gz * (1f - env) + (if (isPortrait) -0.74f else -0.54f) * env
                    rotY = rotY * (1f - env) + 74f * env
                    rotX = rotX * (1f - env) + (if (w == MythicWeapon.ANGEL_M870) 14f else 6f) * env
                    rotZ = rotZ * (1f - env) - 6f * env

                    if (t in 0.04f..0.28f) {
                        showFingerHand = true
                        fingerPressT = when {
                            t < 0.14f -> smoothstep((t - 0.04f) / 0.10f)
                            t < 0.22f -> 1f
                            else -> 1f - smoothstep((t - 0.22f) / 0.06f)
                        }
                    }
                    if (t in 0.14f..0.82f) {
                        glowBoost = (sin(((t - 0.14f) / 0.68f) * PI.toFloat()).coerceIn(0f, 1f)) * 1.15f
                    }
                }
            }

            if (mythicShake > 0.01f) {
                gx += sin(worldTime * 96f) * 0.026f * mythicShake
                gy += cos(worldTime * 112f) * 0.022f * mythicShake
                gz += sin(worldTime * 84f) * 0.020f * mythicShake
                rotZ += sin(worldTime * 105f) * 9.5f * mythicShake
                rotX += cos(worldTime * 118f) * 6.5f * mythicShake
            }
        }

        // Reload tilt & magazine drop
        var magDropY = 0f
        var magDropRot = 0f
        if (reloading) {
            val p = (reloadTimer / w.reloadDuration).coerceIn(0f, 1f)
            val tiltEnv = sin(p * PI.toFloat())
            rotZ += 26f * tiltEnv
            rotX += 12f * tiltEnv
            gy -= 0.05f * tiltEnv
            if (p < 0.45f) {
                val drop = p / 0.45f
                magDropY = -0.36f * drop * drop
                magDropRot = 24f * drop
            } else if (p < 0.80f) {
                val insert = (p - 0.45f) / 0.35f
                magDropY = -0.36f * (1f - insert)
                magDropRot = 24f * (1f - insert)
            }
        }

        Mat4.identity(vmModelMatrix)
        Mat4.translate(vmModelMatrix, gx, gy, gz)
        Mat4.rotate(vmModelMatrix, rotY, 0f, 1f, 0f)
        Mat4.rotate(vmModelMatrix, rotX, 1f, 0f, 0f)
        Mat4.rotate(vmModelMatrix, rotZ, 0f, 0f, 1f)

        GLES20.glUseProgram(litProgram.id)
        GLES20.glUniform3f(litProgram.uSunDir, 0.35f, 0.72f, 0.58f)
        GLES20.glUniform1f(litProgram.uFlashWhite, 0f)
        GLES20.glUniform3f(litProgram.uBaseTint, 1f, 1f, 1f)
        GLES20.glUniform3f(litProgram.uGlowColor, w.glowR, w.glowG, w.glowB)

        val baseGlow = if (settings.graphicsQuality.rimGlow) 0.10f else 0.04f
        drawVmMesh(pack.body, 0, vmModelMatrix, 0.08f + glowBoost * 0.45f, 1f, baseGlow + glowBoost * 0.55f)
        drawVmMesh(pack.metal, 0, vmModelMatrix, 0.04f, 1f, baseGlow * 0.5f + glowBoost * 0.25f)
        drawVmMesh(pack.ornament, 0, vmModelMatrix, 0.35f + glowBoost * 0.5f, 0.96f, 0.14f + glowBoost * 0.65f)

        if (showFingerHand) {
            // Single extended finger hand slides straight onto the weapon's glowing core!
            System.arraycopy(vmModelMatrix, 0, fingerM, 0, 16)
            val offsetOut = (1f - fingerPressT) * 0.26f
            Mat4.translate(fingerM, -0.09f - offsetOut, -0.02f - offsetOut * 0.4f, 0.04f + offsetOut * 0.5f)
            Mat4.rotate(fingerM, -22f, 0f, 1f, 0f)
            drawVmMesh(assets.inspectFingerHand, 0, fingerM, 0.15f + fingerPressT * 0.35f, 1f, 0.12f + fingerPressT * 0.55f)
        } else if (handPullBack < 0.95f) {
            if (handPullBack > 0.01f) {
                // Yanking burned hands sharply backward away from the hot shaking Demon AK!
                System.arraycopy(vmModelMatrix, 0, fingerM, 0, 16)
                Mat4.translate(fingerM, 0f, -handPullBack * 0.36f, handPullBack * 0.32f)
                Mat4.rotate(fingerM, -handPullBack * 28f, 1f, 0f, 0f)
                drawVmMesh(assets.handsCamo, 0, fingerM, 0f, 1f, 0f)
                drawVmMesh(assets.handsGloved, 0, fingerM, inspectBurnAlpha * 0.45f, 1f, inspectBurnAlpha * 0.45f)
            } else {
                drawVmMesh(assets.handsCamo, 0, vmModelMatrix, 0f, 1f, 0f)
                drawVmMesh(assets.handsGloved, 0, vmModelMatrix, 0f, 1f, 0f)
            }
        }

        // Animated Magazine
        System.arraycopy(vmModelMatrix, 0, magM, 0, 16)
        Mat4.translate(magM, 0f, magDropY, 0f)
        Mat4.rotate(magM, magDropRot, 0f, 0f, 1f)
        drawVmMesh(pack.magazine, 0, magM, 0.22f + glowBoost * 0.35f, 1f, 0.08f + glowBoost * 0.35f)

        // Glowing core strips & holographic reticle
        GLES20.glUseProgram(unlitProgram.id)
        Mat4.multiply(mvpMatrix, vmProjMatrix, vmModelMatrix)
        GLES20.glUniformMatrix4fv(unlitProgram.uMVP, 1, false, mvpMatrix, 0)
        val pulse = (0.80f + 0.20f * sin(worldTime * 7f) + glowBoost).coerceIn(0f, 1f)
        GLES20.glUniform4f(unlitProgram.uTint, w.glowR, w.glowG, w.glowB, pulse)
        pack.glow.bindAndDraw(unlitProgram.aPosition, -1, -1, unlitProgram.aColor)
        GLES20.glUniform4f(unlitProgram.uTint, w.glowR * 0.5f + 0.5f, w.glowG * 0.5f + 0.5f, w.glowB * 0.5f + 0.5f, 0.96f)
        assets.holoReticle.bindAndDraw(unlitProgram.aPosition, -1, -1, unlitProgram.aColor)

        // Explosive colored muzzle blast
        if (muzzleFlashTimer > 0f) {
            val flashFrac = (muzzleFlashTimer / 0.065f).coerceIn(0f, 1.2f)
            System.arraycopy(vmModelMatrix, 0, fireM, 0, 16)
            Mat4.rotate(fireM, muzzleFlashSpin * 0.08f, 0f, 0f, 1f)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
            Mat4.multiply(mvpMatrix, vmProjMatrix, fireM)
            GLES20.glUniformMatrix4fv(unlitProgram.uMVP, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlitProgram.uTint, w.glowR, w.glowG, w.glowB, flashFrac.coerceAtMost(1f))
            pack.muzzleBlast.bindAndDraw(unlitProgram.aPosition, -1, -1, unlitProgram.aColor)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        }
    }

    private fun drawLitMesh(mesh: GlMesh, texId: Int, model: FloatArray, emissive: Float, alpha: Float, glowPower: Float) {
        Mat4.multiply(mvpMatrix, vpMatrix, model)
        GLES20.glUniformMatrix4fv(litProgram.uMVP, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(litProgram.uModel, 1, false, model, 0)
        GLES20.glUniform1f(litProgram.uEmissive, emissive)
        GLES20.glUniform1f(litProgram.uAlpha, alpha)
        GLES20.glUniform1f(litProgram.uGlowPower, glowPower)
        if (texId != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniform1i(litProgram.uTexture, 0)
            GLES20.glUniform1f(litProgram.uUseTexture, 1f)
        } else {
            GLES20.glUniform1f(litProgram.uUseTexture, 0f)
        }
        mesh.bindAndDraw(litProgram.aPosition, litProgram.aNormal, litProgram.aUV, litProgram.aColor)
    }

    private fun drawVmMesh(mesh: GlMesh, texId: Int, model: FloatArray, emissive: Float, alpha: Float, glowPower: Float) {
        Mat4.multiply(mvpMatrix, vmProjMatrix, model)
        GLES20.glUniformMatrix4fv(litProgram.uMVP, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(litProgram.uModel, 1, false, model, 0)
        GLES20.glUniform1f(litProgram.uEmissive, emissive)
        GLES20.glUniform1f(litProgram.uAlpha, alpha)
        GLES20.glUniform1f(litProgram.uGlowPower, glowPower)
        if (texId != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniform1i(litProgram.uTexture, 0)
            GLES20.glUniform1f(litProgram.uUseTexture, 1f)
        } else {
            GLES20.glUniform1f(litProgram.uUseTexture, 0f)
        }
        mesh.bindAndDraw(litProgram.aPosition, litProgram.aNormal, litProgram.aUV, litProgram.aColor)
    }

    private fun normalizeAngle(a: Float): Float {
        if (!a.isFinite()) return 0f
        var r = a
        while (r > PI) r -= (PI * 2).toFloat()
        while (r < -PI) r += (PI * 2).toFloat()
        return r
    }

    fun buildHudSnapshot(): FpsHudSnapshot {
        val w = settings.activeWeapon
        val blips = enemies.filter { !it.isDead }.map { MinimapEnemyBlip(it.x, it.z) }
        val inspectProgress = if (inspectTimer > 0f) (1f - inspectTimer / inspectDuration).coerceIn(0f, 1f) else 0f
        return FpsHudSnapshot(
            phase = phase,
            hp = hp,
            maxHp = maxHp,
            ap = ap,
            maxAp = maxAp,
            ammo = ammo,
            maxAmmo = w.magSize,
            reserveAmmo = reserveAmmo,
            reloading = reloading,
            reloadProgress = if (reloading) (reloadTimer / w.reloadDuration).coerceIn(0f, 1f) else 0f,
            adsActive = input.adsActive,
            sprinting = isSprinting,
            crouching = input.crouchActive,
            inspecting = inspectTimer > 0f,
            mythicInspectProgress = inspectProgress,
            mythicInspectWeapon = inspectWeapon,
            mythicDarkness = mythicDarkness,
            mythicShake = mythicShake,
            monsterAlpha = monsterAlpha,
            monsterScale = monsterScale,
            inspectWaveLevel = inspectWaveLevel,
            inspectBurnAlpha = inspectBurnAlpha,
            inspectFlashAlpha = inspectFlashAlpha,
            inspectStage = inspectStage,
            inspectPromptAr = inspectPromptAr,
            score = score,
            bestScore = bestScore,
            isNewRecord = isNewRecord,
            wave = wave,
            kills = kills,
            enemiesRemaining = enemies.count { !it.isDead } + waveSpawnQueue,
            combo = combo,
            hitMarkerAlpha = (hitMarkerTimer / 0.16f).coerceIn(0f, 1f),
            hitMarkerCritical = hitMarkerCritical,
            damageFlashAlpha = damageFlashAlpha,
            firePulse = firePulse,
            playerX = playerX,
            playerZ = playerZ,
            playerYaw = yaw,
            enemyBlips = blips,
            waveBannerText = waveBannerText,
            calloutText = calloutText,
            settings = settings,
            lockedTarget = lockedTarget,
            liveFps = liveFps,
        )
    }

    companion object {
        private const val KEY_BEST = "sf3d_best_score"
        private const val KEY_SOUND = "sf3d_sound"
        private const val KEY_HAPTICS = "sf3d_haptics"
        private const val KEY_AIM_ASSIST = "sf3d_aim_assist"
        private const val KEY_BTN_SIZE = "sf3d_btn_size"
        private const val KEY_GFX_QUALITY = "sf3d_gfx_quality"
        private const val KEY_TARGET_FPS = "sf3d_target_fps"
        private const val KEY_SHOW_FPS = "sf3d_show_fps"
        private const val KEY_SENSITIVITY = "sf3d_sensitivity"
        private const val KEY_ACTIVE_WEAPON = "sf3d_active_weapon"
        private const val KEY_GAME_MODE = "sf3d_game_mode"
        private const val KEY_TRAINING_COUNT = "sf3d_training_count"
    }
}
