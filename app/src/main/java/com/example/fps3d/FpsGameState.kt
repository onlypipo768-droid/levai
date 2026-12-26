package com.example.fps3d

enum class GamePhase {
    MENU,
    PLAYING,
    PAUSED,
    GAME_OVER,
}

enum class LobbyTab {
    PLAY,
    SKINS,
    GRAPHICS,
}

enum class GameMode(val labelAr: String) {
    TRAINING("ساحة التدريب"),
    SURVIVAL("بقاء الأمواج"),
}

enum class MythicBeast {
    FROST_MONSTER,
    CRIMSON_DEMON,
    ABYSS_SHARK,
    INFERNO_DRAGON,
    SERAPH_ANGEL,
    STORM_TITAN,
    SOLAR_PHOENIX,
    COSMIC_NOVA,
}

/**
 * 7 Distinct Mythic Legendary Weapons — each with unique 3D silhouette (wings, horns, shark fin,
 * crystals, thunder coils, flame wings), real combat stats, and its own dramatic Monster Inspect!
 */
enum class MythicWeapon(
    val id: String,
    val nameAr: String,
    val mythicTitleAr: String,
    val categoryAr: String,
    val beast: MythicBeast,
    val damage: Float,
    val headshotMult: Float,
    val fireCooldown: Float,
    val magSize: Int,
    val reserveMax: Int,
    val reloadDuration: Float,
    val spreadHip: Float,
    val spreadAds: Float,
    val pellets: Int,
    val recoilKick: Float,
    val bodyR: Float,
    val bodyG: Float,
    val bodyB: Float,
    val accentR: Float,
    val accentG: Float,
    val accentB: Float,
    val glowR: Float,
    val glowG: Float,
    val glowB: Float,
    val roarBaseHz: Float,
    val inspectDuration: Float,
) {
    FROST_M4(
        id = "frost_m4",
        nameAr = "M4A1 الصقيع",
        mythicTitleAr = "وحش الجليد الأزرق",
        categoryAr = "بندقية",
        beast = MythicBeast.FROST_MONSTER,
        damage = 28f,
        headshotMult = 2.0f,
        fireCooldown = 0.095f,
        magSize = 30,
        reserveMax = 150,
        reloadDuration = 1.55f,
        spreadHip = 0.022f,
        spreadAds = 0.005f,
        pellets = 1,
        recoilKick = 0.020f,
        bodyR = 0.90f, bodyG = 0.78f, bodyB = 0.44f,
        accentR = 0.48f, accentG = 0.88f, accentB = 1.00f,
        glowR = 0.14f, glowG = 0.84f, glowB = 1.00f,
        roarBaseHz = 115f,
        inspectDuration = 3.6f,
    ),
    DEMON_AK(
        id = "demon_ak",
        nameAr = "AK-47 الشيطان",
        mythicTitleAr = "شيطان الجحيم المجنّح",
        categoryAr = "بندقية ثقيلة",
        beast = MythicBeast.CRIMSON_DEMON,
        damage = 38f,
        headshotMult = 2.1f,
        fireCooldown = 0.118f,
        magSize = 30,
        reserveMax = 150,
        reloadDuration = 1.75f,
        spreadHip = 0.026f,
        spreadAds = 0.007f,
        pellets = 1,
        recoilKick = 0.028f,
        bodyR = 0.18f, bodyG = 0.14f, bodyB = 0.16f,
        accentR = 0.88f, accentG = 0.14f, accentB = 0.20f,
        glowR = 1.00f, glowG = 0.18f, glowB = 0.24f,
        roarBaseHz = 78f,
        inspectDuration = 6.2f,
    ),
    SHARK_MP5(
        id = "shark_mp5",
        nameAr = "MP5 قرش الأعماق",
        mythicTitleAr = "القرش المفترس",
        categoryAr = "رشاش خفيف",
        beast = MythicBeast.ABYSS_SHARK,
        damage = 21f,
        headshotMult = 1.85f,
        fireCooldown = 0.072f,
        magSize = 36,
        reserveMax = 180,
        reloadDuration = 1.35f,
        spreadHip = 0.024f,
        spreadAds = 0.008f,
        pellets = 1,
        recoilKick = 0.015f,
        bodyR = 0.16f, bodyG = 0.36f, bodyB = 0.48f,
        accentR = 0.88f, accentG = 0.94f, accentB = 0.98f,
        glowR = 0.12f, glowG = 0.68f, glowB = 1.00f,
        roarBaseHz = 95f,
        inspectDuration = 5.8f,
    ),
    DRAGON_AWM(
        id = "dragon_awm",
        nameAr = "AWM التنين",
        mythicTitleAr = "تنين النار الأسطوري",
        categoryAr = "قناص",
        beast = MythicBeast.INFERNO_DRAGON,
        damage = 115f,
        headshotMult = 2.4f,
        fireCooldown = 0.72f,
        magSize = 8,
        reserveMax = 40,
        reloadDuration = 2.0f,
        spreadHip = 0.045f,
        spreadAds = 0.001f,
        pellets = 1,
        recoilKick = 0.068f,
        bodyR = 0.22f, bodyG = 0.18f, bodyB = 0.15f,
        accentR = 1.00f, accentG = 0.56f, accentB = 0.14f,
        glowR = 1.00f, glowG = 0.42f, glowB = 0.08f,
        roarBaseHz = 68f,
        inspectDuration = 4.8f,
    ),
    ANGEL_M870(
        id = "angel_m870",
        nameAr = "M870 الملاك",
        mythicTitleAr = "أجنحة النور الذهبية",
        categoryAr = "شوزن",
        beast = MythicBeast.SERAPH_ANGEL,
        damage = 18f,
        headshotMult = 1.6f,
        fireCooldown = 0.52f,
        magSize = 8,
        reserveMax = 48,
        reloadDuration = 1.8f,
        spreadHip = 0.075f,
        spreadAds = 0.042f,
        pellets = 6,
        recoilKick = 0.055f,
        bodyR = 0.94f, bodyG = 0.93f, bodyB = 0.90f,
        accentR = 0.98f, accentG = 0.80f, accentB = 0.30f,
        glowR = 1.00f, glowG = 0.88f, glowB = 0.42f,
        roarBaseHz = 220f,
        inspectDuration = 4.6f,
    ),
    STORM_VECTOR(
        id = "storm_vector",
        nameAr = "Vector الصاعقة",
        mythicTitleAr = "وحش الرعد والبرق",
        categoryAr = "رشاش سريع",
        beast = MythicBeast.STORM_TITAN,
        damage = 19f,
        headshotMult = 1.8f,
        fireCooldown = 0.060f,
        magSize = 40,
        reserveMax = 200,
        reloadDuration = 1.30f,
        spreadHip = 0.020f,
        spreadAds = 0.006f,
        pellets = 1,
        recoilKick = 0.012f,
        bodyR = 0.20f, bodyG = 0.16f, bodyB = 0.34f,
        accentR = 0.72f, accentG = 0.46f, accentB = 1.00f,
        glowR = 0.68f, glowG = 0.38f, glowB = 1.00f,
        roarBaseHz = 135f,
        inspectDuration = 4.4f,
    ),
    PHOENIX_M249(
        id = "phoenix_m249",
        nameAr = "M249 العنقاء",
        mythicTitleAr = "عنقاء اللهب الأبدي",
        categoryAr = "رشاش ثقيل",
        beast = MythicBeast.SOLAR_PHOENIX,
        damage = 26f,
        headshotMult = 1.9f,
        fireCooldown = 0.088f,
        magSize = 60,
        reserveMax = 240,
        reloadDuration = 2.25f,
        spreadHip = 0.030f,
        spreadAds = 0.011f,
        pellets = 1,
        recoilKick = 0.022f,
        bodyR = 0.78f, bodyG = 0.32f, bodyB = 0.14f,
        accentR = 1.00f, accentG = 0.78f, accentB = 0.18f,
        glowR = 1.00f, glowG = 0.54f, glowB = 0.12f,
        roarBaseHz = 165f,
        inspectDuration = 5.0f,
    ),
    COSMIC_NOVA(
        id = "cosmic_nova",
        nameAr = "نوفا الفضاء",
        mythicTitleAr = "سيد المجرة وانفجار الكواكب",
        categoryAr = "بندقية فضاء",
        beast = MythicBeast.COSMIC_NOVA,
        damage = 42f,
        headshotMult = 2.2f,
        fireCooldown = 0.086f,
        magSize = 45,
        reserveMax = 225,
        reloadDuration = 1.50f,
        spreadHip = 0.016f,
        spreadAds = 0.002f,
        pellets = 1,
        recoilKick = 0.016f,
        bodyR = 0.12f, bodyG = 0.10f, bodyB = 0.28f,
        accentR = 0.98f, accentG = 0.82f, accentB = 0.34f,
        glowR = 0.38f, glowG = 0.86f, glowB = 1.00f,
        roarBaseHz = 86f,
        inspectDuration = 20.0f,
    ),
}

enum class GraphicsQuality(
    val labelAr: String,
    val maxParticlesPerShot: Int,
    val dynamicLight: Boolean,
    val rimGlow: Boolean,
    val tracersEnabled: Boolean,
) {
    LOW(
        labelAr = "60 FPS سلس",
        maxParticlesPerShot = 2,
        dynamicLight = false,
        rimGlow = false,
        tracersEnabled = true,
    ),
    MEDIUM(
        labelAr = "متوازن",
        maxParticlesPerShot = 4,
        dynamicLight = false,
        rimGlow = true,
        tracersEnabled = true,
    ),
    HIGH(
        labelAr = "عالي",
        maxParticlesPerShot = 7,
        dynamicLight = true,
        rimGlow = true,
        tracersEnabled = true,
    ),
}

enum class TargetFps(val fps: Int, val label: String) {
    FPS_30(30, "30 FPS"),
    FPS_60(60, "60 FPS"),
}

enum class ButtonSizeScale(val factor: Float, val labelResId: String) {
    COMPACT(0.88f, "compact"),
    NORMAL(1.0f, "normal"),
    LARGE(1.14f, "large"),
}

data class ControlSettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val aimAssistEnabled: Boolean = true,
    val buttonSize: ButtonSizeScale = ButtonSizeScale.NORMAL,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.LOW,
    val targetFps: TargetFps = TargetFps.FPS_60,
    val showFpsCounter: Boolean = true,
    val lookSensitivity: Float = 1.0f,
    val activeWeapon: MythicWeapon = MythicWeapon.FROST_M4,
    val gameMode: GameMode = GameMode.TRAINING,
    val trainingEnemyCount: Int = 3,
)

/**
 * Shared thread-safe input snapshot written directly by Compose raw multi-touch handlers
 * and read on the OpenGL render/simulation thread with zero allocation or latency.
 */
class FpsTouchInput {
    @Volatile var moveForward: Float = 0f
    @Volatile var moveRight: Float = 0f
    @Volatile var pendingYawDelta: Float = 0f
    @Volatile var pendingPitchDelta: Float = 0f
    @Volatile var firing: Boolean = false
    @Volatile var adsActive: Boolean = false
    @Volatile var crouchActive: Boolean = false
    @Volatile var jumpEvent: Boolean = false
    @Volatile var reloadEvent: Boolean = false
    @Volatile var inspectEvent: Boolean = false

    private val lookLock = Any()

    fun addLookDelta(dx: Float, dy: Float) {
        synchronized(lookLock) {
            pendingYawDelta += dx
            pendingPitchDelta += dy
        }
    }

    fun consumeLookDelta(): Pair<Float, Float> {
        synchronized(lookLock) {
            val y = pendingYawDelta
            val p = pendingPitchDelta
            pendingYawDelta = 0f
            pendingPitchDelta = 0f
            return y to p
        }
    }

    fun resetAll() {
        moveForward = 0f
        moveRight = 0f
        firing = false
        adsActive = false
        crouchActive = false
        jumpEvent = false
        reloadEvent = false
        inspectEvent = false
        synchronized(lookLock) {
            pendingYawDelta = 0f
            pendingPitchDelta = 0f
        }
    }
}

data class Enemy3D(
    val id: Int,
    var x: Float,
    var y: Float = 0f,
    var z: Float,
    var yaw: Float = 0f,
    var hp: Float = 100f,
    var maxHp: Float = 100f,
    val isHeavy: Boolean = false,
    val isDummy: Boolean = false,
    var walkPhase: Float = 0f,
    var fireCooldown: Float = 1.4f,
    var hitFlash: Float = 0f,
    var muzzleFlash: Float = 0f,
    var isDead: Boolean = false,
    var deathTimer: Float = 0f,
    var deathTilt: Float = 0f,
    var deathSlideVelX: Float = 0f,
    var deathSlideVelZ: Float = 0f,
    var helmetPopY: Float = 1.54f,
    var helmetVelY: Float = 0f,
)

enum class FxKind3D { SPARK, SHARD }

data class Particle3D(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var rot: Float,
    var spin: Float,
    var size: Float,
    var life: Float,
    val maxLife: Float,
    var r: Float,
    var g: Float,
    var b: Float,
    val kind: FxKind3D,
    val gravity: Float = 8f,
)

data class Tracer3D(
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val ex: Float,
    val ey: Float,
    val ez: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    var life: Float = 0.08f,
    val maxLife: Float = 0.08f,
)

data class MinimapEnemyBlip(val x: Float, val z: Float)

data class FpsHudSnapshot(
    val phase: GamePhase = GamePhase.MENU,
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val ap: Float = 50f,
    val maxAp: Float = 50f,
    val ammo: Int = 30,
    val maxAmmo: Int = 30,
    val reserveAmmo: Int = 150,
    val reloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val adsActive: Boolean = false,
    val sprinting: Boolean = false,
    val crouching: Boolean = false,
    val inspecting: Boolean = false,
    val mythicInspectProgress: Float = 0f,
    val mythicInspectWeapon: MythicWeapon = MythicWeapon.FROST_M4,
    val mythicDarkness: Float = 0f,
    val mythicShake: Float = 0f,
    val monsterAlpha: Float = 0f,
    val monsterScale: Float = 0f,
    val inspectWaveLevel: Float = 0f,
    val inspectBurnAlpha: Float = 0f,
    val inspectFlashAlpha: Float = 0f,
    val inspectStage: Int = 0,
    val inspectPromptAr: String? = null,
    val score: Int = 0,
    val bestScore: Int = 0,
    val isNewRecord: Boolean = false,
    val wave: Int = 1,
    val kills: Int = 0,
    val enemiesRemaining: Int = 0,
    val combo: Int = 0,
    val hitMarkerAlpha: Float = 0f,
    val hitMarkerCritical: Boolean = false,
    val damageFlashAlpha: Float = 0f,
    val firePulse: Int = 0,
    val playerX: Float = 0f,
    val playerZ: Float = 8f,
    val playerYaw: Float = 0f,
    val enemyBlips: List<MinimapEnemyBlip> = emptyList(),
    val waveBannerText: String? = null,
    val calloutText: String? = null,
    val settings: ControlSettings = ControlSettings(),
    val lockedTarget: Boolean = false,
    val liveFps: Int = 60,
    val showBag: Boolean = false,
)
