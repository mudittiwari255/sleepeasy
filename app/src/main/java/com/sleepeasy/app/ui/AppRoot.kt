package com.sleepeasy.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sleepeasy.app.audio.Session
import com.sleepeasy.app.audio.Sound
import com.sleepeasy.app.audio.Voice
import com.sleepeasy.app.data.Store

enum class Tab(val label: String, val icon: ImageVector) {
    TONIGHT("Tonight", Icons.Rounded.Bedtime),
    SOUNDS("Sounds", Icons.Rounded.GraphicEq),
    JOURNAL("Journal", Icons.Rounded.EventNote),
    SETTINGS("Settings", Icons.Rounded.Settings),
}

/** Full-screen pages that sit on top of the tabs. */
enum class Page { NONE, BREATHE, SHUFFLE, BODY_SCAN, CANT_SLEEP }

@Composable
fun AppRoot(store: Store, onDimChanged: (Boolean) -> Unit) {
    var onboarded by rememberSaveable { mutableStateOf(store.onboarded) }
    if (!onboarded) {
        OnboardingScreen(store) { onboarded = true }
        return
    }

    var tab by rememberSaveable { mutableStateOf(Tab.TONIGHT) }
    var page by rememberSaveable { mutableStateOf(Page.NONE) }
    BackHandler(enabled = page != Page.NONE || tab != Tab.TONIGHT) {
        if (page != Page.NONE) page = Page.NONE else tab = Tab.TONIGHT
    }

    AnimatedContent(
        targetState = page,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "page",
    ) { p ->
        when (p) {
            Page.BREATHE -> BreathingScreen { page = Page.NONE }
            Page.SHUFFLE -> ShuffleScreen(store) { page = Page.NONE }
            Page.BODY_SCAN -> BodyScanScreen(store) { page = Page.NONE }
            Page.CANT_SLEEP -> CantSleepScreen(onBack = { page = Page.NONE }, open = { page = it })
            Page.NONE -> Tabs(store, tab, onTab = { tab = it }, open = { page = it }, onDimChanged = onDimChanged)
        }
    }
}

@Composable
private fun Tabs(store: Store, tab: Tab, onTab: (Tab) -> Unit, open: (Page) -> Unit, onDimChanged: (Boolean) -> Unit) {
    Scaffold(
        containerColor = C.Bg,
        bottomBar = {
            Column {
                if (tab != Tab.TONIGHT) MiniPlayer(onOpen = { onTab(Tab.SOUNDS) })
                NavigationBar(containerColor = C.Surface, tonalElevation = 0.dp) {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = t == tab,
                            onClick = { onTab(t) },
                            icon = { Icon(t.icon, contentDescription = t.label) },
                            label = { Text(t.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = C.Bg,
                                selectedTextColor = C.Amber,
                                indicatorColor = C.Amber,
                                unselectedIconColor = C.TextFaint,
                                unselectedTextColor = C.TextFaint,
                            ),
                        )
                    }
                }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            AnimatedContent(targetState = tab, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "tab") { t ->
                when (t) {
                    Tab.TONIGHT -> TonightScreen(store, open = open, goSounds = { onTab(Tab.SOUNDS) }, goJournal = { onTab(Tab.JOURNAL) })
                    Tab.SOUNDS -> SoundsScreen(store)
                    Tab.JOURNAL -> JournalScreen(store)
                    Tab.SETTINGS -> SettingsScreen(store, onDimChanged)
                }
            }
        }
    }
}

/** Compact "now playing" strip shown above the tab bar whenever anything plays. */
@Composable
fun MiniPlayer(onOpen: () -> Unit) {
    val s by Session.state.collectAsState()
    AnimatedVisibility(
        visible = s.isActive,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
    ) {
        val names = buildList {
            when (s.voice) {
                Voice.SHUFFLE -> add("Shuffle")
                Voice.BODY_SCAN -> add("Body scan")
                Voice.NONE -> {}
            }
            Sound.entries.filter { (s.volumes[it] ?: 0f) > 0.001f }.forEach { add(it.label) }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(C.SurfaceHi)
                .border(1.dp, C.Line, RoundedCornerShape(20.dp))
                .clickable(onClick = onOpen)
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PulseDot()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(names.joinToString(" · "), style = MaterialTheme.typography.titleSmall, color = C.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (s.timerMinutes > 0) "Fades out after ${s.timerMinutes} min" else "Plays until you stop it",
                    style = MaterialTheme.typography.bodySmall, color = C.TextDim,
                )
            }
            FilledIconButton(
                onClick = { Session.stopAll() },
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = C.AmberGlow, contentColor = C.Amber),
            ) { Icon(Icons.Rounded.Stop, "Stop", Modifier.size(22.dp)) }
        }
    }
}

@Composable
private fun PulseDot() {
    val t by androidx.compose.animation.core.rememberInfiniteTransition(label = "pulse").animateFloat(
        0.4f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(1600),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "a",
    )
    Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(C.Amber.copy(alpha = t)))
}
