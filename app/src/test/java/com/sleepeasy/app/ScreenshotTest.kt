package com.sleepeasy.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.sleepeasy.app.audio.Session
import com.sleepeasy.app.audio.Sound
import com.sleepeasy.app.data.DiaryEntry
import com.sleepeasy.app.data.Store
import com.sleepeasy.app.ui.AppRoot
import com.sleepeasy.app.ui.BreathingScreen
import com.sleepeasy.app.ui.C
import com.sleepeasy.app.ui.CantSleepScreen
import com.sleepeasy.app.ui.JournalScreen
import com.sleepeasy.app.ui.OnboardingScreen
import com.sleepeasy.app.ui.SettingsScreen
import com.sleepeasy.app.ui.ShuffleScreen
import com.sleepeasy.app.ui.SleepTheme
import com.sleepeasy.app.ui.SoundsScreen
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class ScreenshotTest {

    @get:Rule val compose = createComposeRule()

    private val store get() = Store(RuntimeEnvironment.getApplication())

    @After fun reset() = Session.stopAll()

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            SleepTheme { Box(Modifier.fillMaxSize().background(C.Bg)) { content() } }
        }
        compose.mainClock.advanceTimeBy(1500)
        compose.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    @Test fun onboarding() = shot("01_onboarding") { OnboardingScreen(store) {} }

    @Test fun tonight() {
        store.onboarded = true
        shot("02_tonight") { AppRoot(store) {} }
    }

    @Test fun tonightPlaying() {
        store.onboarded = true
        Session.startSleep(mapOf(Sound.BROWN to 0.5f, Sound.RAIN to 0.3f), 45)
        shot("03_tonight_playing") { AppRoot(store) {} }
    }

    @Test fun sounds() {
        Session.startSleep(mapOf(Sound.BROWN to 0.6f, Sound.RAIN to 0.3f, Sound.FIRE to 0.4f), 45)
        shot("04_sounds") { SoundsScreen(store) }
    }

    @Test fun breathe() = shot("05_breathe") { BreathingScreen {} }

    @Test fun shuffle() = shot("06_shuffle") { ShuffleScreen(store) {} }

    @Test fun journal() {
        val s = store
        val today = LocalDate.now()
        listOf(3 to 75, 2 to 50, 1 to 90).forEach { (d, awake) ->
            s.saveDiary(DiaryEntry(today.minusDays(d.toLong()).toString(), 23 * 60, 7 * 60, awake))
        }
        shot("07_journal") { JournalScreen(s) }
    }

    @Test fun settings() = shot("08_settings") { SettingsScreen(store) {} }

    @Test fun cantSleep() = shot("09_cant_sleep") { CantSleepScreen({}, {}) }
}
