package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.audio.HapticIntensity
import com.example.audio.MusicTrack
import com.example.logic.TriPeaksEngine
import com.example.model.GameMode
import com.example.model.TimeOfDayTheme
import com.example.model.WeatherCycleMode
import com.example.ui.components.BottomControlTray
import com.example.ui.components.SettingsDialog
import com.example.ui.components.TableauBoardView
import com.example.ui.graphics3d.LocalBoardAmbientLighting
import com.example.ui.graphics3d.rememberAnimatedBoardAmbientLighting
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AmbientLightingRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `3d board ambient lighting renders and updates across noon and moonlight weather themes`() {
        val deck = TriPeaksEngine.dealNewGame(GameMode.CLASSIC)
        var activeTheme by mutableStateOf(TimeOfDayTheme.NOON)

        composeTestRule.setContent {
            val lighting = rememberAnimatedBoardAmbientLighting(weatherTheme = activeTheme)
            CompositionLocalProvider(LocalBoardAmbientLighting provides lighting) {
                TableauBoardView(
                    tableau = deck.tableau,
                    wasteCard = deck.wasteCard,
                    isWildMalletActive = false,
                    is3DGraphicsEnabled = true,
                    ambientLighting = lighting,
                    onWhackCard = { _, _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tableau_board_3d_stage").assertExists()
        composeTestRule.onNodeWithTag("tableau_board_ambient_surface").assertExists()
        composeTestRule.onNodeWithTag("board_ambient_lighting_overlay").assertExists()

        activeTheme = TimeOfDayTheme.MOONLIGHT
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tableau_board_ambient_surface").assertExists()
        composeTestRule.onNodeWithTag("board_ambient_lighting_overlay").assertExists()
    }

    @Test
    fun `bottom control tray renders 3d stock and waste piles under moonlight ambient lighting`() {
        val deck = TriPeaksEngine.dealNewGame(GameMode.CLASSIC)

        composeTestRule.setContent {
            val lighting = rememberAnimatedBoardAmbientLighting(weatherTheme = TimeOfDayTheme.MOONLIGHT)
            CompositionLocalProvider(LocalBoardAmbientLighting provides lighting) {
                BottomControlTray(
                    stock = deck.stock,
                    wasteCard = deck.wasteCard,
                    powerMeter = 0,
                    isGoldenMalletActive = false,
                    peekMeter = 0,
                    peekedCard = null,
                    reDealsRemaining = 1,
                    canUndo = false,
                    is3DGraphicsEnabled = true,
                    ambientLighting = lighting,
                    onDrawStock = {},
                    onActivateGoldenMallet = {},
                    onPeek = {},
                    onUndo = {},
                    onHint = {},
                    onNewGame = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stock_pile").assertExists()
        composeTestRule.onNodeWithTag("waste_pile").assertExists()
    }

    @Test
    fun `settings dialog displays 3d ambient lighting level for active weather theme`() {
        var currentTheme by mutableStateOf(TimeOfDayTheme.NOON)

        composeTestRule.setContent {
            SettingsDialog(
                isMusicEnabled = true,
                musicVolume = 0.5f,
                currentTrack = MusicTrack.MENU,
                isSoundEnabled = true,
                soundVolume = 0.8f,
                isHapticsEnabled = true,
                hapticIntensity = HapticIntensity.MEDIUM,
                onToggleMusic = {},
                onChangeMusicVolume = {},
                onSelectMusicTrack = {},
                onToggleSound = {},
                onChangeSoundVolume = {},
                onTestSound = {},
                onToggleHaptics = {},
                onChangeHapticIntensity = {},
                onTestHaptics = {},
                onOpenRules = {},
                is3DGraphicsEnabled = true,
                weatherCycleMode = WeatherCycleMode.MANUAL,
                currentWeatherTheme = currentTheme,
                onSelectWeatherTheme = { currentTheme = it },
                onDismiss = {}
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_ambient_lighting_label")
            .performScrollTo()
            .assertExists()
            .assertTextContains("100%", substring = true)

        composeTestRule.onNodeWithTag("weather_theme_moonlight")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_ambient_lighting_label")
            .performScrollTo()
            .assertExists()
            .assertTextContains("32%", substring = true)
    }
}
