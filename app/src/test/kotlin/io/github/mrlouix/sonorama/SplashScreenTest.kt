package io.github.mrlouix.sonorama

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.mrlouix.sonorama.ui.splash.SPLASH_ANIMATION_MS
import io.github.mrlouix.sonorama.ui.splash.SplashScreen
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Écran de chargement : animation, conseil, bouton « Passer » et sortie automatique. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-420dpi")
class SplashScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private fun capture(name: String) = rule.onRoot().captureRoboImage("build/screens/$name.png")

    @Test
    fun animationRunsThenLeavesOnItsOwn() {
        var finished = false
        rule.mainClock.autoAdvance = false
        rule.setContent { SplashScreen(ready = true, onFinished = { finished = true }) }

        rule.mainClock.advanceTimeBy(200)
        capture("chargement-1-nuit")
        rule.mainClock.advanceTimeBy(SPLASH_ANIMATION_MS * 21L / 100)
        capture("chargement-2-lune-couchant")
        rule.mainClock.advanceTimeBy(SPLASH_ANIMATION_MS * 24L / 100)
        capture("chargement-3-lune-couchee")
        rule.mainClock.advanceTimeBy(SPLASH_ANIMATION_MS * 20L / 100)
        capture("chargement-4-soleil-levant")
        rule.mainClock.advanceTimeBy(SPLASH_ANIMATION_MS * 40L / 100)
        capture("chargement-5-aube")

        rule.onNodeWithText("Astuce").assertExists()
        rule.onNodeWithText("Passer").assertExists()
        assertFalse(finished)

        rule.mainClock.autoAdvance = true
        rule.waitUntil(10_000) { finished }
    }

    @Test
    fun skipShowsSpinnerThenLeavesWhenAppIsReady() {
        var ready by mutableStateOf(false)
        var finished = false
        rule.setContent { SplashScreen(ready = ready, onFinished = { finished = true }) }

        rule.onNodeWithText("Passer").performClick()
        rule.onNodeWithContentDescription("Chargement").assertExists()
        capture("chargement-6-passer")
        assertFalse(finished)

        ready = true
        rule.waitUntil(5_000) { finished }
    }

    @Test
    fun skipNeverWaitsForeverOnTheApp() {
        var finished = false
        rule.setContent { SplashScreen(ready = false, onFinished = { finished = true }) }

        rule.onNodeWithText("Passer").performClick()
        rule.waitUntil(10_000) { finished }
    }
}
