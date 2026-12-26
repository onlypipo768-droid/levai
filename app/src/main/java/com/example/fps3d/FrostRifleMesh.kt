package com.example.fps3d

import kotlin.math.cos
import kotlin.math.sin

data class WeaponMeshPack(
    val body: GlMesh,
    val metal: GlMesh,
    val ornament: GlMesh,
    val magazine: GlMesh,
    val glow: GlMesh,
    val muzzleBlast: GlMesh,
)

/**
 * Ultra-fast stylized 3D Mythic Armory holding ALL 7 distinct weapons:
 * 1. Frost M4A1 (ice shards)
 * 2. Demon AK-47 (crimson devil horns + bat wings)
 * 3. Shark MP5 (dorsal shark fin + pectoral fins + jagged teeth)
 * 4. Dragon AWM Sniper (long barrel + scope + fiery dragon wings)
 * 5. Angel M870 Shotgun (pearl white + golden feathered angel wings + halo)
 * 6. Storm Vector SMG (plasma thunder wings + lightning prongs)
 * 7. Phoenix M249 LMG (wide box mag + blazing flame wings)
 * 8. Cosmic Nova Space Rifle (orbiting ringed planet + crescent star-wings)
 * Plus a dedicated 3D gloved hand with extended index finger for the Mythic Inspect core press!
 */
class FrostRifleAssets {
    val weapons: Map<MythicWeapon, WeaponMeshPack>
    val handsCamo: GlMesh
    val handsGloved: GlMesh
    val inspectFingerHand: GlMesh
    val shardUnit: GlMesh
    val cubeUnit: GlMesh
    val holoReticle: GlMesh

    init {
        weapons = mapOf(
            MythicWeapon.FROST_M4 to buildFrostM4(),
            MythicWeapon.DEMON_AK to buildDemonAk(),
            MythicWeapon.SHARK_MP5 to buildSharkMp5(),
            MythicWeapon.DRAGON_AWM to buildDragonAwm(),
            MythicWeapon.ANGEL_M870 to buildAngelM870(),
            MythicWeapon.STORM_VECTOR to buildStormVector(),
            MythicWeapon.PHOENIX_M249 to buildPhoenixM249(),
            MythicWeapon.COSMIC_NOVA to buildCosmicNova(),
        )
        handsCamo = buildSleeves()
        handsGloved = buildGlovedHands()
        inspectFingerHand = buildInspectFingerHand()
        shardUnit = buildShardUnit()
        cubeUnit = MeshBuilder().apply { box(0f, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f) }.build()
        holoReticle = buildHoloReticle()
    }

    private fun addWingPair(
        m: MeshBuilder,
        y: Float,
        z: Float,
        span: Float,
        height: Float,
        sweepBack: Float,
        r: Float,
        g: Float,
        b: Float,
        feathered: Boolean = false,
    ) {
        for (side in intArrayOf(-1, 1)) {
            val sx = side.toFloat()
            val x0 = sx * 0.032f
            // Swept main wing blade
            m.quad(
                x0, y, z - 0.04f,
                x0 + sx * span, y + height * 0.72f, z + sweepBack * 0.55f,
                x0 + sx * span * 0.85f, y + height * 0.10f, z + sweepBack,
                x0, y - 0.025f, z + 0.05f,
                r, g, b, 0.96f,
            )
            // Secondary sharp wing feather/claw
            val fScale = if (feathered) 0.78f else 0.65f
            m.tri(
                x0 + sx * 0.01f, y - 0.01f, z + 0.01f,
                x0 + sx * span * fScale, y + height * 0.22f, z + sweepBack * 1.15f,
                x0 + sx * span * 0.35f, y - 0.04f, z + sweepBack * 0.95f,
                (r * 0.88f).coerceAtLeast(0f), (g * 0.88f).coerceAtLeast(0f), (b * 0.88f).coerceAtLeast(0f), 0.94f,
            )
            if (feathered) {
                m.tri(
                    x0 + sx * 0.02f, y + 0.02f, z - 0.02f,
                    x0 + sx * span * 1.08f, y + height * 1.05f, z + sweepBack * 0.40f,
                    x0 + sx * span * 0.68f, y + height * 0.45f, z + sweepBack * 0.25f,
                    1f, 0.96f, 0.78f, 0.96f,
                )
            }
        }
    }

    private fun addOpenSight(m: MeshBuilder, z: Float, y: Float, r: Float, g: Float, b: Float) {
        m.box(0f, y - 0.032f, z, 0.048f, 0.018f, 0.095f, r, g, b)
        m.box(-0.024f, y, z, 0.008f, 0.056f, 0.068f, r, g, b)
        m.box(0.024f, y, z, 0.008f, 0.056f, 0.068f, r, g, b)
        m.box(0f, y + 0.028f, z, 0.056f, 0.010f, 0.070f, r, g, b)
    }

    private fun addMuzzleBlast(m: MeshBuilder, zTip: Float, y: Float, r: Float, g: Float, b: Float) {
        m.crystalSpike(Vec3(0f, y, zTip), Vec3(0f, 0f, -1f), 0.36f, 0.058f, 1f, 1f, 1f, 0.96f, sides = 5)
        for (i in 0 until 4) {
            val a = i * (Math.PI.toFloat() * 0.5f) + 0.4f
            m.crystalSpike(Vec3(0f, y, zTip), Vec3(cos(a) * 0.75f, sin(a) * 0.75f, -0.6f), 0.24f, 0.038f, r, g, b, 0.90f, sides = 4)
        }
    }

    private fun addBaseGrips(metal: MeshBuilder, body: MeshBuilder) {
        metal.limb(Vec3(0f, -0.048f, 0.068f), Vec3(0f, -0.175f, 0.125f), 0.020f, 0.022f, 6, 0.20f, 0.22f, 0.26f)
        metal.limb(Vec3(0f, -0.025f, -0.275f), Vec3(0f, -0.140f, -0.265f), 0.018f, 0.019f, 6, 0.22f, 0.24f, 0.28f)
        body.box(0f, 0.018f, 0.24f, 0.040f, 0.095f, 0.16f, 0.28f, 0.30f, 0.34f)
    }

    private fun buildFrostM4(): WeaponMeshPack {
        val w = MythicWeapon.FROST_M4
        val body = MeshBuilder()
        val metal = MeshBuilder()
        val orn = MeshBuilder()
        val mag = MeshBuilder()
        val glow = MeshBuilder()
        val blast = MeshBuilder()

        // Classic iconic Frost-Gold M4A1 silhouette (clean, no wings!)
        body.box(0f, 0.018f, -0.04f, 0.062f, 0.070f, 0.30f, 0.92f, 0.78f, 0.38f)
        body.cylinderZ(0f, 0.016f, -0.42f, -0.17f, 0.032f, 0.032f, 7, 0.86f, 0.72f, 0.34f)
        body.cylinderZ(0f, 0.018f, 0.09f, 0.25f, 0.022f, 0.022f, 7, 0.90f, 0.76f, 0.38f)
        // Classic crisp gold buttstock
        body.box(0f, 0.012f, 0.25f, 0.042f, 0.102f, 0.16f, 0.88f, 0.74f, 0.36f)
        metal.cylinderZ(0f, 0.018f, -0.62f, -0.42f, 0.012f, 0.014f, 7, 0.30f, 0.34f, 0.40f)
        metal.box(0f, 0.018f, -0.62f, 0.024f, 0.024f, 0.045f, 0.90f, 0.76f, 0.36f)
        addOpenSight(metal, -0.02f, 0.094f, 0.26f, 0.34f, 0.44f)
        addBaseGrips(metal, body)

        // Classic bold jutting translucent ice crystals (front barrel, sides, optic & stock — zero wings!)
        orn.crystalSpike(Vec3(-0.034f, 0.030f, -0.34f), Vec3(-0.75f, 0.60f, -0.30f), 0.125f, 0.022f, w.accentR, w.accentG, w.accentB, 0.95f, 4)
        orn.crystalSpike(Vec3(0.034f, 0.030f, -0.31f), Vec3(0.75f, 0.58f, -0.25f), 0.118f, 0.021f, w.accentR, w.accentG, w.accentB, 0.95f, 4)
        orn.crystalSpike(Vec3(-0.030f, 0.010f, -0.24f), Vec3(-0.85f, -0.35f, -0.20f), 0.095f, 0.018f, 0.62f, 0.94f, 1.0f, 0.94f, 4)
        orn.crystalSpike(Vec3(0.030f, 0.010f, -0.22f), Vec3(0.85f, -0.35f, -0.20f), 0.095f, 0.018f, 0.62f, 0.94f, 1.0f, 0.94f, 4)
        orn.crystalSpike(Vec3(0f, 0.048f, -0.28f), Vec3(0f, 0.92f, -0.35f), 0.095f, 0.019f, w.accentR, w.accentG, w.accentB, 0.96f, 4)
        orn.crystalSpike(Vec3(0f, 0.118f, -0.02f), Vec3(0.15f, 0.96f, 0.25f), 0.075f, 0.016f, 0.70f, 0.95f, 1.0f, 0.94f, 4)
        orn.crystalSpike(Vec3(-0.026f, 0.034f, 0.24f), Vec3(-0.52f, 0.62f, 0.70f), 0.115f, 0.022f, w.accentR, w.accentG, w.accentB, 0.95f, 4)
        orn.crystalSpike(Vec3(0.026f, 0.034f, 0.25f), Vec3(0.52f, 0.62f, 0.70f), 0.115f, 0.022f, w.accentR, w.accentG, w.accentB, 0.95f, 4)
        orn.crystalSpike(Vec3(0f, -0.032f, -0.14f), Vec3(0f, -0.82f, -0.45f), 0.090f, 0.018f, 0.54f, 0.90f, 1.0f, 0.95f, 4)

        mag.limb(Vec3(0f, -0.03f, -0.07f), Vec3(0f, -0.215f, -0.105f), 0.025f, 0.023f, 6, 0.42f, 0.88f, 1.0f, 0.95f)
        glow.box(0f, 0.020f, -0.08f, 0.068f, 0.013f, 0.24f, w.glowR, w.glowG, w.glowB)
        glow.box(0f, 0.018f, -0.32f, 0.068f, 0.011f, 0.14f, w.glowR, w.glowG, w.glowB)
        addMuzzleBlast(blast, -0.62f, 0.018f, w.glowR, w.glowG, w.glowB)
        return WeaponMeshPack(body.build(), metal.build(), orn.build(), mag.build(), glow.build(), blast.build())
    }

    private fun buildDemonAk(): WeaponMeshPack {
        val w = MythicWeapon.DEMON_AK
        val body = MeshBuilder()
        val metal = MeshBuilder()
        val orn = MeshBuilder()
        val mag = MeshBuilder()
        val glow = MeshBuilder()
        val blast = MeshBuilder()

        body.box(0f, 0.018f, -0.05f, 0.064f, 0.074f, 0.34f, w.bodyR, w.bodyG, w.bodyB)
        body.box(0f, 0.018f, -0.31f, 0.050f, 0.054f, 0.22f, 0.28f, 0.10f, 0.12f)
        metal.cylinderZ(0f, 0.024f, -0.64f, -0.40f, 0.013f, 0.015f, 7, 0.22f, 0.20f, 0.24f)
        addOpenSight(metal, -0.01f, 0.095f, 0.34f, 0.10f, 0.14f)
        addBaseGrips(metal, body)

        // Sweeping crimson devil wings + curved forward demon horns!
        addWingPair(orn, 0.036f, -0.02f, 0.23f, 0.16f, 0.18f, w.accentR, w.accentG, w.accentB)
        orn.crystalSpike(Vec3(-0.03f, 0.045f, -0.34f), Vec3(-0.4f, 0.8f, -0.6f), 0.14f, 0.020f, 0.96f, 0.22f, 0.18f, 0.96f, 4)
        orn.crystalSpike(Vec3(0.03f, 0.045f, -0.34f), Vec3(0.4f, 0.8f, -0.6f), 0.14f, 0.020f, 0.96f, 0.22f, 0.18f, 0.96f, 4)

        // Iconic curved AK banana mag
        mag.limb(Vec3(0f, -0.03f, -0.08f), Vec3(0f, -0.14f, -0.10f), 0.026f, 0.026f, 6, 0.30f, 0.10f, 0.12f)
        mag.limb(Vec3(0f, -0.14f, -0.10f), Vec3(0f, -0.25f, -0.16f), 0.025f, 0.022f, 6, w.accentR, w.accentG, w.accentB)
        glow.box(0f, 0.022f, -0.12f, 0.070f, 0.015f, 0.30f, w.glowR, w.glowG, w.glowB)
        glow.box(0f, 0.056f, -0.02f, 0.028f, 0.012f, 0.16f, 1f, 0.45f, 0.15f)
        addMuzzleBlast(blast, -0.64f, 0.024f, w.glowR, w.glowG, w.glowB)
        return WeaponMeshPack(body.build(), metal.build(), orn.build(), mag.build(), glow.build(), blast.build())
    }

    private fun buildSharkMp5(): WeaponMeshPack {
        val w = MythicWeapon.SHARK_MP5
        val body = MeshBuilder()
        val metal = MeshBuilder()
        val orn = MeshBuilder()
        val mag = MeshBuilder()
        val glow = MeshBuilder()
        val blast = MeshBuilder()

        // Sleek rounded shark torso body
        body.ellipsoid(0f, 0.022f, -0.10f, 0.044f, 0.050f, 0.25f, 5, 8, w.bodyR, w.bodyG, w.bodyB)
        metal.cylinderZ(0f, 0.022f, -0.50f, -0.32f, 0.014f, 0.016f, 7, 0.20f, 0.28f, 0.34f)
        addOpenSight(metal, -0.02f, 0.095f, 0.18f, 0.40f, 0.56f)
        addBaseGrips(metal, body)

        // Prominent dorsal shark fin + side pectoral fins + white jagged shark teeth!
        orn.tri(0f, 0.06f, -0.18f, 0f, 0.19f, -0.02f, 0f, 0.055f, 0.02f, 0.14f, 0.42f, 0.58f)
        addWingPair(orn, 0.00f, -0.16f, 0.17f, -0.04f, 0.16f, 0.18f, 0.48f, 0.66f)
        for (i in 0..3) {
            val tz = -0.34f + i * 0.036f
            orn.crystalSpike(Vec3(-0.036f, 0.005f, tz), Vec3(-0.6f, -0.7f, -0.3f), 0.042f, 0.012f, 0.96f, 0.98f, 1f, 1f, 3)
            orn.crystalSpike(Vec3(0.036f, 0.005f, tz), Vec3(0.6f, -0.7f, -0.3f), 0.042f, 0.012f, 0.96f, 0.98f, 1f, 1f, 3)
        }
        mag.limb(Vec3(0f, -0.03f, -0.10f), Vec3(0f, -0.22f, -0.13f), 0.020f, 0.018f, 6, 0.14f, 0.32f, 0.44f)
        // Shark gill glowing cyan slits
        for (i in 0..2) {
            glow.box(-0.044f, 0.022f, -0.06f + i * 0.028f, 0.008f, 0.036f, 0.010f, w.glowR, w.glowG, w.glowB)
            glow.box(0.044f, 0.022f, -0.06f + i * 0.028f, 0.008f, 0.036f, 0.010f, w.glowR, w.glowG, w.glowB)
        }
        addMuzzleBlast(blast, -0.50f, 0.022f, w.glowR, w.glowG, w.glowB)
        return WeaponMeshPack(body.build(), metal.build(), orn.build(), mag.build(), glow.build(), blast.build())
    }

    private fun buildDragonAwm(): WeaponMeshPack {
        val w = MythicWeapon.DRAGON_AWM
        val body = MeshBuilder()
        val metal = MeshBuilder()
        val orn = MeshBuilder()
        val mag = MeshBuilder()
        val glow = MeshBuilder()
        val blast = MeshBuilder()

        // Extra-long precision sniper rifle body + long barrel + tall sniper scope
        body.box(0f, 0.014f, -0.06f, 0.058f, 0.066f, 0.42f, w.bodyR, w.bodyG, w.bodyB)
        metal.cylinderZ(0f, 0.022f, -0.82f, -0.26f, 0.012f, 0.016f, 8, 0.24f, 0.22f, 0.20f)
        metal.box(0f, 0.022f, -0.82f, 0.034f, 0.028f, 0.060f, 0.96f, 0.56f, 0.14f)
        // High-magnification sniper scope
        metal.cylinderZ(0f, 0.095f, -0.20f, 0.10f, 0.024f, 0.028f, 8, 0.16f, 0.16f, 0.18f)
        addBaseGrips(metal, body)

        // Sweeping fiery dragon wings + dragon snout spikes
        addWingPair(orn, 0.044f, -0.04f, 0.25f, 0.17f, 0.22f, w.accentR, w.accentG, w.accentB)
        for (i in 0..3) {
            orn.crystalSpike(Vec3(0f, 0.05f, -0.34f - i * 0.09f), Vec3(0f, 0.85f, 0.35f), 0.068f, 0.016f, 1f, 0.62f, 0.14f, 0.96f, 4)
        }
        mag.box(0f, -0.075f, -0.06f, 0.038f, 0.10f, 0.070f, 0.85f, 0.40f, 0.10f)
        glow.box(0f, 0.018f, -0.28f, 0.064f, 0.012f, 0.40f, w.glowR, w.glowG, w.glowB)
        glow.cylinderZ(0f, 0.095f, -0.202f, -0.198f, 0.018f, 0.018f, 8, 1f, 0.72f, 0.16f)
        addMuzzleBlast(blast, -0.82f, 0.022f, w.glowR, w.glowG, w.glowB)
        return WeaponMeshPack(body.build(), metal.build(), orn.build(), mag.build(), glow.build(), blast.build())
    }

    private fun buildAngelM870(): WeaponMeshPack {
        val w = MythicWeapon.ANGEL_M870
        val body = MeshBuilder()
        val metal = MeshBuilder()
        val orn = MeshBuilder()
        val mag = MeshBuilder()
        val glow = MeshBuilder()
        val blast = MeshBuilder()

        // Heavy pearl-white tactical shotgun with twin tube barrels
        body.box(0f, 0.018f, -0.05f, 0.068f, 0.074f, 0.34f, w.bodyR, w.bodyG, w.bodyB)
        metal.cylinderZ(0f, 0.032f, -0.58f, -0.20f, 0.018f, 0.018f, 8, 0.88f, 0.84f, 0.72f)
        metal.cylinderZ(0f, -0.008f, -0.54f, -0.20f, 0.016f, 0.016f, 8, 0.94f, 0.78f, 0.28f)
        addOpenSight(metal, -0.01f, 0.092f, 0.94f, 0.80f, 0.34f)
        addBaseGrips(metal, body)

        // Radiant feathered golden Angel Wings + floating halo ring above sight!
        addWingPair(orn, 0.042f, -0.03f, 0.26f, 0.18f, 0.20f, w.accentR, w.accentG, w.accentB, feathered = true)
        val haloSegs = 10
        val hr = 0.046f
        for (i in 0 until haloSegs) {
            val a0 = (i * Math.PI * 2.0 / haloSegs).toFloat()
            val a1 = ((i + 1) * Math.PI * 2.0 / haloSegs).toFloat()
            glow.limb(
                Vec3(cos(a0) * hr, 0.155f, -0.02f + sin(a0) * hr),
                Vec3(cos(a1) * hr, 0.155f, -0.02f + sin(a1) * hr),
                0.005f, 0.005f, 4, 1f, 0.92f, 0.45f,
            )
        }
        mag.box(0f, -0.045f, -0.22f, 0.052f, 0.044f, 0.16f, 0.94f, 0.78f, 0.30f)
        glow.box(0f, 0.022f, -0.10f, 0.072f, 0.012f, 0.24f, w.glowR, w.glowG, w.glowB)
        addMuzzleBlast(blast, -0.58f, 0.030f, w.glowR, w.glowG, w.glowB)
        return WeaponMeshPack(body.build(), metal.build(), orn.build(), mag.build(), glow.build(), blast.build())
    }

    private fun buildStormVector(): WeaponMeshPack {
        val w = MythicWeapon.STORM_VECTOR
        val body = MeshBuilder()
        val metal = MeshBuilder()
        val orn = MeshBuilder()
        val mag = MeshBuilder()
        val glow = MeshBuilder()
        val blast = MeshBuilder()

        // Signature tall boxy Vector SMG body
        body.box(0f, 0.005f, -0.08f, 0.064f, 0.115f, 0.26f, w.bodyR, w.bodyG, w.bodyB)
        metal.cylinderZ(0f, 0.030f, -0.44f, -0.20f, 0.014f, 0.014f, 7, 0.30f, 0.26f, 0.46f)
        addOpenSight(metal, -0.02f, 0.098f, 0.42f, 0.30f, 0.72f)
        addBaseGrips(metal, body)

        // Electric violet lightning wings + twin front Tesla prongs
        addWingPair(orn, 0.038f, -0.05f, 0.21f, 0.14f, 0.15f, w.accentR, w.accentG, w.accentB)
        orn.crystalSpike(Vec3(-0.028f, 0.03f, -0.22f), Vec3(-0.18f, 0.15f, -1f), 0.16f, 0.012f, 0.78f, 0.56f, 1f, 0.96f, 4)
        orn.crystalSpike(Vec3(0.028f, 0.03f, -0.22f), Vec3(0.18f, 0.15f, -1f), 0.16f, 0.012f, 0.78f, 0.56f, 1f, 0.96f, 4)
        mag.limb(Vec3(0f, -0.05f, -0.11f), Vec3(0f, -0.23f, -0.13f), 0.022f, 0.020f, 6, 0.62f, 0.38f, 1f)
        glow.box(0f, 0.012f, -0.08f, 0.070f, 0.022f, 0.24f, w.glowR, w.glowG, w.glowB)
        addMuzzleBlast(blast, -0.44f, 0.030f, w.glowR, w.glowG, w.glowB)
        return WeaponMeshPack(body.build(), metal.build(), orn.build(), mag.build(), glow.build(), blast.build())
    }

    private fun buildPhoenixM249(): WeaponMeshPack {
        val w = MythicWeapon.PHOENIX_M249
        val body = MeshBuilder()
        val metal = MeshBuilder()
        val orn = MeshBuilder()
        val mag = MeshBuilder()
        val glow = MeshBuilder()
        val blast = MeshBuilder()

        // Heavy chunky LMG receiver + big drum box mag
        body.box(0f, 0.018f, -0.07f, 0.084f, 0.082f, 0.38f, w.bodyR, w.bodyG, w.bodyB)
        metal.cylinderZ(0f, 0.026f, -0.66f, -0.26f, 0.016f, 0.018f, 8, 0.30f, 0.24f, 0.22f)
        addOpenSight(metal, -0.01f, 0.100f, 0.92f, 0.48f, 0.14f)
        addBaseGrips(metal, body)

        // Blazing huge Phoenix flame wings
        addWingPair(orn, 0.048f, -0.04f, 0.28f, 0.20f, 0.20f, w.accentR, w.accentG, w.accentB, feathered = true)
        orn.crystalSpike(Vec3(0f, 0.055f, -0.34f), Vec3(0f, 0.85f, -0.4f), 0.11f, 0.022f, 1f, 0.84f, 0.18f, 0.96f, 4)
        mag.box(0f, -0.095f, -0.09f, 0.098f, 0.11f, 0.12f, 0.86f, 0.44f, 0.12f)
        glow.box(0f, 0.024f, -0.09f, 0.090f, 0.018f, 0.32f, w.glowR, w.glowG, w.glowB)
        addMuzzleBlast(blast, -0.66f, 0.026f, w.glowR, w.glowG, w.glowB)
        return WeaponMeshPack(body.build(), metal.build(), orn.build(), mag.build(), glow.build(), blast.build())
    }

    /**
     * 8th Legendary Weapon: COSMIC NOVA Space Rifle!
     * Obsidian-indigo star hull, golden-cyan plasma barrel, swept star-blade wings,
     * and a glowing floating Ringed Planet hovering above the holographic sight!
     */
    private fun buildCosmicNova(): WeaponMeshPack {
        val w = MythicWeapon.COSMIC_NOVA
        val body = MeshBuilder()
        val metal = MeshBuilder()
        val orn = MeshBuilder()
        val mag = MeshBuilder()
        val glow = MeshBuilder()
        val blast = MeshBuilder()

        // Sleek sculpted futuristic cosmic hull
        body.box(0f, 0.018f, -0.05f, 0.066f, 0.072f, 0.36f, w.bodyR, w.bodyG, w.bodyB)
        body.ellipsoid(0f, 0.022f, -0.32f, 0.042f, 0.040f, 0.18f, 5, 8, 0.16f, 0.12f, 0.38f)
        metal.cylinderZ(0f, 0.020f, -0.68f, -0.36f, 0.014f, 0.018f, 8, 0.22f, 0.24f, 0.42f)
        addOpenSight(metal, -0.02f, 0.096f, 0.88f, 0.72f, 0.28f)
        addBaseGrips(metal, body)

        // Swept cosmic star-wings (violet-gold energy blades)
        addWingPair(orn, 0.038f, -0.06f, 0.24f, 0.16f, 0.19f, w.accentR, w.accentG, w.accentB, feathered = true)
        orn.crystalSpike(Vec3(-0.038f, 0.02f, -0.38f), Vec3(-0.6f, 0.5f, -0.5f), 0.11f, 0.018f, 0.56f, 0.84f, 1f, 0.96f, 4)
        orn.crystalSpike(Vec3(0.038f, 0.02f, -0.38f), Vec3(0.6f, 0.5f, -0.5f), 0.11f, 0.018f, 0.56f, 0.84f, 1f, 0.96f, 4)

        // Floating glowing Ringed Planet hovering over the weapon receiver!
        glow.ellipsoid(0f, 0.175f, -0.02f, 0.030f, 0.030f, 0.030f, 5, 8, 0.98f, 0.72f, 0.28f)
        val segs = 12
        val rx = 0.068f
        val rz = 0.056f
        for (i in 0 until segs) {
            val a0 = (i * Math.PI * 2.0 / segs).toFloat()
            val a1 = ((i + 1) * Math.PI * 2.0 / segs).toFloat()
            glow.limb(
                Vec3(cos(a0) * rx, 0.175f + sin(a0) * 0.018f, -0.02f + sin(a0) * rz),
                Vec3(cos(a1) * rx, 0.175f + sin(a1) * 0.018f, -0.02f + sin(a1) * rz),
                0.0045f, 0.0045f, 4, 0.42f, 0.92f, 1f,
            )
        }

        mag.limb(Vec3(0f, -0.03f, -0.08f), Vec3(0f, -0.22f, -0.10f), 0.024f, 0.022f, 6, 0.48f, 0.34f, 0.96f)
        glow.box(0f, 0.020f, -0.10f, 0.072f, 0.016f, 0.34f, w.glowR, w.glowG, w.glowB)
        glow.box(0f, 0.020f, -0.52f, 0.034f, 0.012f, 0.24f, 1f, 0.78f, 0.26f)
        addMuzzleBlast(blast, -0.68f, 0.020f, w.glowR, w.glowG, w.glowB)
        return WeaponMeshPack(body.build(), metal.build(), orn.build(), mag.build(), glow.build(), blast.build())
    }

    private fun buildSleeves(): GlMesh {
        val m = MeshBuilder()
        // Left sleeve firmly connected to left wrist
        m.limb(Vec3(-0.24f, -0.28f, 0.05f), Vec3(-0.14f, -0.18f, -0.12f), 0.052f, 0.045f, 7, 0.22f, 0.24f, 0.28f)
        m.limb(Vec3(-0.14f, -0.18f, -0.12f), Vec3(-0.075f, -0.122f, -0.224f), 0.045f, 0.040f, 7, 0.22f, 0.24f, 0.28f)
        // Right sleeve firmly connected to pistol grip wrist
        m.limb(Vec3(0.24f, -0.29f, 0.28f), Vec3(0.13f, -0.19f, 0.195f), 0.052f, 0.045f, 7, 0.22f, 0.24f, 0.28f)
        m.limb(Vec3(0.13f, -0.19f, 0.195f), Vec3(0.055f, -0.134f, 0.140f), 0.045f, 0.040f, 7, 0.22f, 0.24f, 0.28f)
        return m.build()
    }

    private fun buildGlovedHands(): GlMesh {
        val m = MeshBuilder()
        // Left wrist + palm gripping foregrip
        m.limb(Vec3(-0.078f, -0.124f, -0.222f), Vec3(-0.042f, -0.098f, -0.268f), 0.036f, 0.033f, 7, 0.14f, 0.16f, 0.19f)
        m.box(-0.025f, -0.098f, -0.275f, 0.046f, 0.068f, 0.052f, 0.22f, 0.25f, 0.29f)
        m.limb(Vec3(-0.038f, -0.072f, -0.252f), Vec3(-0.030f, -0.015f, -0.278f), 0.011f, 0.009f, 5, 0.28f, 0.31f, 0.36f)
        // Right wrist + palm gripping pistol grip
        m.limb(Vec3(0.056f, -0.135f, 0.142f), Vec3(0.030f, -0.112f, 0.106f), 0.036f, 0.032f, 7, 0.14f, 0.16f, 0.19f)
        m.box(0.022f, -0.112f, 0.100f, 0.044f, 0.070f, 0.050f, 0.22f, 0.25f, 0.29f)
        m.limb(Vec3(0.026f, -0.072f, 0.084f), Vec3(0.005f, -0.064f, 0.028f), 0.008f, 0.0065f, 5, 0.28f, 0.31f, 0.36f)
        return m.build()
    }

    /**
     * Dedicated 3D gloved hand with ONE extended index finger that visibly presses the glowing
     * center of the weapon during the Mythic Inspect animation!
     */
    private fun buildInspectFingerHand(): GlMesh {
        val m = MeshBuilder()
        // Closed fist palm
        m.box(-0.02f, -0.03f, 0.02f, 0.052f, 0.058f, 0.060f, 0.20f, 0.22f, 0.26f)
        // Forearm extending toward lower-left
        m.limb(Vec3(-0.18f, -0.22f, 0.22f), Vec3(-0.03f, -0.04f, 0.04f), 0.044f, 0.038f, 7, 0.22f, 0.24f, 0.28f)
        // SINGLE dramatic extended index finger pointing straight at the weapon core!
        m.limb(Vec3(0.0f, -0.005f, 0.00f), Vec3(0.045f, 0.015f, -0.095f), 0.0125f, 0.0095f, 6, 0.30f, 0.34f, 0.40f)
        // Glowing fingertip pad
        m.ellipsoid(0.048f, 0.016f, -0.098f, 0.011f, 0.011f, 0.011f, 4, 6, 0.85f, 0.96f, 1.0f)
        return m.build()
    }

    private fun buildHoloReticle(): GlMesh {
        val m = MeshBuilder()
        val cy = 0.096f
        val cz = -0.018f
        m.box(0f, cy, cz, 0.004f, 0.004f, 0.002f, 1f, 1f, 1f)
        val r = 0.013f
        val segs = 10
        for (i in 0 until segs) {
            val a0 = (i * Math.PI * 2.0 / segs).toFloat()
            val a1 = ((i + 1) * Math.PI * 2.0 / segs).toFloat()
            m.limb(Vec3(cos(a0) * r, cy + sin(a0) * r, cz), Vec3(cos(a1) * r, cy + sin(a1) * r, cz), 0.0014f, 0.0014f, 4, 1f, 1f, 1f)
        }
        return m.build()
    }

    private fun buildShardUnit(): GlMesh {
        val m = MeshBuilder()
        m.crystalSpike(Vec3(0f, -0.05f, 0f), Vec3(0f, 1f, 0f), 0.12f, 0.036f, 1f, 1f, 1f, 0.96f, 4)
        m.crystalSpike(Vec3(0f, -0.05f, 0f), Vec3(0f, -1f, 0f), 0.07f, 0.036f, 0.8f, 0.9f, 1f, 0.96f, 4)
        return m.build()
    }
}
