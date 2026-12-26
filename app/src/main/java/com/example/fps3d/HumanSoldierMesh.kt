package com.example.fps3d

/**
 * Ultra-lightweight articulated 3D human tactical target soldier (~450 triangles per soldier)
 * for crisp hit detection & locked 60 FPS on Realme C55 even with 10 dummies on screen!
 */
class HumanSoldierAssets {
    val headAndHelmet: GlMesh
    val headSkinAndFace: GlMesh
    val torsoUniform: GlMesh
    val torsoGear: GlMesh
    val leftArm: GlMesh
    val rightArm: GlMesh
    val legUpper: GlMesh
    val legLowerAndBoot: GlMesh
    val soldierRifle: GlMesh
    val heavyArmorVest: GlMesh

    init {
        headAndHelmet = buildHeadAndHelmet()
        headSkinAndFace = buildHeadSkinAndFace()
        torsoUniform = buildTorsoUniform()
        torsoGear = buildTorsoGear()
        leftArm = buildLeftArm()
        rightArm = buildRightArm()
        legUpper = buildLegUpper()
        legLowerAndBoot = buildLegLowerAndBoot()
        soldierRifle = buildSoldierRifle()
        heavyArmorVest = buildHeavyArmorVest()
    }

    private fun buildHeadSkinAndFace(): GlMesh = MeshBuilder().apply {
        limb(Vec3(0f, -0.08f, 0f), Vec3(0f, 0.06f, 0.01f), 0.072f, 0.064f, 5, 0.72f, 0.56f, 0.45f)
        ellipsoid(0f, 0.11f, 0.01f, 0.102f, 0.125f, 0.112f, 4, 6, 0.78f, 0.62f, 0.50f)
    }.build()

    private fun buildHeadAndHelmet(): GlMesh = MeshBuilder().apply {
        ellipsoid(0f, 0.17f, -0.01f, 0.125f, 0.10f, 0.135f, 4, 6, 0.24f, 0.26f, 0.28f)
        box(0f, 0.13f, 0.112f, 0.16f, 0.042f, 0.024f, 0.12f, 0.14f, 0.18f)
    }.build()

    private fun buildTorsoUniform(): GlMesh = MeshBuilder().apply {
        box(0f, 1.18f, 0f, 0.40f, 0.54f, 0.24f, 0.42f, 0.45f, 0.48f)
        box(0f, 0.88f, 0f, 0.34f, 0.14f, 0.22f, 0.36f, 0.38f, 0.42f)
    }.build()

    private fun buildTorsoGear(): GlMesh = MeshBuilder().apply {
        box(0f, 1.24f, 0.12f, 0.34f, 0.36f, 0.07f, 0.22f, 0.23f, 0.25f)
        box(0f, 1.24f, -0.14f, 0.28f, 0.32f, 0.12f, 0.24f, 0.25f, 0.27f)
        // High-contrast crimson hostile shoulders for instant readability against gray arena
        box(-0.26f, 1.33f, 0f, 0.08f, 0.10f, 0.14f, 0.92f, 0.20f, 0.22f)
        box(0.26f, 1.33f, 0f, 0.08f, 0.10f, 0.14f, 0.92f, 0.20f, 0.22f)
    }.build()

    private fun buildHeavyArmorVest(): GlMesh = MeshBuilder().apply {
        box(0f, 1.46f, 0f, 0.34f, 0.10f, 0.28f, 0.18f, 0.20f, 0.24f)
        box(-0.26f, 1.38f, 0f, 0.14f, 0.16f, 0.18f, 0.22f, 0.24f, 0.28f)
        box(0.26f, 1.38f, 0f, 0.14f, 0.16f, 0.18f, 0.22f, 0.24f, 0.28f)
    }.build()

    private fun buildLeftArm(): GlMesh = MeshBuilder().apply {
        limb(Vec3(0f, 0f, 0f), Vec3(0.16f, -0.20f, 0.38f), 0.068f, 0.050f, 5, 0.42f, 0.45f, 0.48f)
    }.build()

    private fun buildRightArm(): GlMesh = MeshBuilder().apply {
        limb(Vec3(0f, 0f, 0f), Vec3(-0.10f, -0.20f, 0.30f), 0.068f, 0.050f, 5, 0.42f, 0.45f, 0.48f)
    }.build()

    private fun buildLegUpper(): GlMesh = MeshBuilder().apply {
        limb(Vec3(0f, 0f, 0f), Vec3(0f, -0.40f, 0f), 0.095f, 0.080f, 5, 0.36f, 0.38f, 0.42f)
    }.build()

    private fun buildLegLowerAndBoot(): GlMesh = MeshBuilder().apply {
        limb(Vec3(0f, 0f, 0f), Vec3(0f, -0.40f, 0f), 0.075f, 0.062f, 5, 0.20f, 0.22f, 0.24f)
        box(0f, -0.42f, 0.07f, 0.12f, 0.08f, 0.22f, 0.12f, 0.12f, 0.14f)
    }.build()

    private fun buildSoldierRifle(): GlMesh = MeshBuilder().apply {
        box(0f, 0f, 0.22f, 0.05f, 0.08f, 0.56f, 0.16f, 0.18f, 0.20f)
        box(0f, -0.09f, 0.22f, 0.036f, 0.12f, 0.05f, 0.14f, 0.15f, 0.17f)
    }.build()
}
