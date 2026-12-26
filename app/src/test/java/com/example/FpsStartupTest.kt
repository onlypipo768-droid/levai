package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.audio.HapticEngine
import com.example.audio.SoundEngine
import com.example.fps3d.FpsRenderer
import com.example.fps3d.FpsTouchInput
import com.example.fps3d.FpsWorld
import com.example.fps3d.FrostRifleAssets
import com.example.fps3d.GameMode
import com.example.fps3d.GamePhase
import com.example.fps3d.GraphicsQuality
import com.example.fps3d.HumanSoldierAssets
import com.example.fps3d.MythicWeapon
import com.example.fps3d.TargetFps
import com.example.ui.theme.ShadowFireTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FpsStartupTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun meshes_haveValidFiniteVertices() {
        val world = FpsWorld()
        val armory = FrostRifleAssets()
        val soldier = HumanSoldierAssets()

        assertEquals(8, armory.weapons.size)
        assertEquals(20.0f, MythicWeapon.COSMIC_NOVA.inspectDuration, 0.01f)
        val meshes = mutableListOf(
            world.grayFloorMesh,
            world.grayWallsMesh,
            world.trimMesh,
            armory.handsCamo,
            armory.handsGloved,
            armory.inspectFingerHand,
            armory.shardUnit,
            armory.cubeUnit,
            armory.holoReticle,
            soldier.headAndHelmet,
            soldier.headSkinAndFace,
            soldier.torsoUniform,
            soldier.torsoGear,
            soldier.leftArm,
            soldier.rightArm,
            soldier.legUpper,
            soldier.legLowerAndBoot,
            soldier.soldierRifle,
            soldier.heavyArmorVest,
        )
        for (w in MythicWeapon.entries) {
            val pack = armory.weapons[w]
            assertTrue("Missing mesh pack for $w", pack != null)
            meshes.add(pack!!.body)
            meshes.add(pack.metal)
            meshes.add(pack.ornament)
            meshes.add(pack.magazine)
            meshes.add(pack.glow)
            meshes.add(pack.muzzleBlast)
        }

        for (mesh in meshes) {
            assertTrue("Expected positive vertexCount", mesh.vertexCount > 0)
            val buf = mesh.buffer
            val total = mesh.vertexCount * 12
            for (i in 0 until total) {
                val v = buf.get(i)
                assertFalse("Found NaN at $i", v.isNaN())
                assertFalse("Found Infinite at $i", v.isInfinite())
            }
        }
    }

    @Test
    fun renderer_swapsWeaponsAndControlsTrainingEnemyCount() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_sf_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val input = FpsTouchInput()
        val sound = SoundEngine()
        val haptics = HapticEngine(context)
        val renderer = FpsRenderer(input, sound, haptics, prefs) {}

        val snap = renderer.initialSnapshot()
        assertEquals(GamePhase.MENU, snap.phase)
        assertEquals(GraphicsQuality.LOW, snap.settings.graphicsQuality)
        assertEquals(GameMode.TRAINING, snap.settings.gameMode)

        // Swap to Dragon AWM and verify mag/reserve update
        renderer.swapWeapon(MythicWeapon.DRAGON_AWM)
        assertEquals(MythicWeapon.DRAGON_AWM, renderer.settings.activeWeapon)
        assertEquals(MythicWeapon.DRAGON_AWM.magSize, renderer.buildHudSnapshot().ammo)

        // Zero training enemies -> 0 spawned!
        renderer.setTrainingEnemyCount(0)
        renderer.syncTrainingEnemies(0)
        assertEquals(0, renderer.buildHudSnapshot().enemiesRemaining)

        // Five training enemies -> 5 spawned!
        renderer.setTrainingEnemyCount(5)
        renderer.syncTrainingEnemies(5)
        assertEquals(5, renderer.buildHudSnapshot().enemiesRemaining)

        // Persist target FPS
        renderer.persistSettings(renderer.settings.copy(targetFps = TargetFps.FPS_60))
        input.moveForward = 1f
        input.firing = true
        renderer.requestStartGame()
        assertEquals(GamePhase.PLAYING, renderer.phase)
        assertEquals(0f, input.moveForward, 0.001f)
        assertFalse(input.firing)

        renderer.pauseGame()
        assertEquals(GamePhase.PAUSED, renderer.phase)
        renderer.resumeGame()
        assertEquals(GamePhase.PLAYING, renderer.phase)
        renderer.requestReturnMenu()
        assertEquals(GamePhase.MENU, renderer.phase)
        sound.release()
    }

    @Test
    fun lobbyBagAndGameplayNavigation_workCleanly() {
        composeRule.setContent {
            ShadowFireTheme {
                FrostFpsApp()
            }
        }

        // Starts in Lobby with Training mode enemy count presets
        composeRule.onNodeWithTag("play_button").assertIsDisplayed()
        composeRule.onNodeWithTag("dummy_preset_0").performScrollTo().performClick()

        // Navigate tabs inside Lobby and pick a mythic weapon
        composeRule.onNodeWithTag("tab_skins").performClick()
        composeRule.onNodeWithTag("weapon_demon_ak").performScrollTo().performClick()
        composeRule.onNodeWithTag("tab_graphics").performClick()
        composeRule.onNodeWithTag("gfx_low").performClick()
        composeRule.onNodeWithTag("tab_play").performClick()

        // Start game -> HUD & Bag button shown
        composeRule.onNodeWithTag("play_button").performClick()
        composeRule.onNodeWithTag("bag_button").assertIsDisplayed()

        // Open Bag -> Swap to Cosmic Nova -> Bag closes back to gameplay
        composeRule.onNodeWithTag("bag_button").performClick()
        composeRule.onNodeWithTag("bag_weapon_cosmic_nova").performScrollTo().performClick()
        composeRule.onNodeWithTag("bag_button").assertIsDisplayed()

        // Pause -> Resume -> Pause -> Home returns to Lobby
        composeRule.onNodeWithTag("pause_button").performClick()
        composeRule.onNodeWithTag("resume_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("resume_button").performClick()
        composeRule.onNodeWithTag("pause_button").performClick()
        composeRule.onNodeWithTag("pause_home_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("play_button").assertIsDisplayed()
    }
}
