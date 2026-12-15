package com.sleepeasy.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.sleepeasy.app.data.Store
import com.sleepeasy.app.ui.BodyScanScreen
import com.sleepeasy.app.ui.BrainDumpScreen
import com.sleepeasy.app.ui.BreathingScreen
import com.sleepeasy.app.ui.CantSleepScreen
import com.sleepeasy.app.ui.DiaryScreen
import com.sleepeasy.app.ui.HomeScreen
import com.sleepeasy.app.ui.Night
import com.sleepeasy.app.ui.RoutineScreen
import com.sleepeasy.app.ui.ShuffleScreen
import com.sleepeasy.app.ui.SleepTheme
import com.sleepeasy.app.ui.SoundsScreen

enum class Dest { HOME, SHUFFLE, BREATHING, BODY_SCAN, SOUNDS, BRAIN_DUMP, CANT_SLEEP, DIARY, ROUTINE }

class MainActivity : ComponentActivity() {

    private lateinit var store: Store

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
        )
        applyDim(store.dimScreen)
        setContent {
            SleepTheme {
                Box(Modifier.fillMaxSize().background(Night.Black)) {
                    App(store, onDimChanged = ::applyDim)
                }
            }
        }
    }

    /** Lowers this window's brightness so the app is gentle in a dark room. */
    fun applyDim(dim: Boolean) {
        val lp = window.attributes
        lp.screenBrightness = if (dim) 0.03f else -1f
        window.attributes = lp
    }
}

@Composable
private fun App(store: Store, onDimChanged: (Boolean) -> Unit) {
    var dest by rememberSaveable { mutableStateOf(Dest.HOME) }
    val go: (Dest) -> Unit = { dest = it }
    val back = { dest = Dest.HOME }
    BackHandler(enabled = dest != Dest.HOME) { back() }

    when (dest) {
        Dest.HOME -> HomeScreen(go)
        Dest.SHUFFLE -> ShuffleScreen(back)
        Dest.BREATHING -> BreathingScreen(back)
        Dest.BODY_SCAN -> BodyScanScreen(back)
        Dest.SOUNDS -> SoundsScreen(back)
        Dest.BRAIN_DUMP -> BrainDumpScreen(store, back)
        Dest.CANT_SLEEP -> CantSleepScreen(back, go)
        Dest.DIARY -> DiaryScreen(store, back)
        Dest.ROUTINE -> RoutineScreen(store, back, onDimChanged)
    }
}
