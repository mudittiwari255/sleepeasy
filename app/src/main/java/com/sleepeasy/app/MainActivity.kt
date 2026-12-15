package com.sleepeasy.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sleepeasy.app.data.Store
import com.sleepeasy.app.ui.AppRoot
import com.sleepeasy.app.ui.SleepTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        applyDim(store.dimScreen)
        setContent {
            SleepTheme {
                AppRoot(store, onDimChanged = ::applyDim)
            }
        }
    }

    /** Optional extra-dim mode for very dark rooms. */
    fun applyDim(dim: Boolean) {
        val lp = window.attributes
        lp.screenBrightness = if (dim) 0.12f else -1f
        window.attributes = lp
    }
}
