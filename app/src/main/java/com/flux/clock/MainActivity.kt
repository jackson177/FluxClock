package com.flux.clock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.flux.clock.alarm.AlarmScheduler
import com.flux.clock.data.Repo
import com.flux.clock.ui.AlarmsScreen
import com.flux.clock.ui.ClockScreen
import com.flux.clock.ui.FluxNavBar
import com.flux.clock.ui.MenuScreen
import com.flux.clock.ui.NavItem
import com.flux.clock.ui.Permissions
import com.flux.clock.ui.SideNav
import com.flux.clock.ui.TimerScreen
import com.flux.clock.ui.theme.Bg
import com.flux.clock.ui.theme.FluxTheme

class MainActivity : ComponentActivity() {
    private var request by mutableIntStateOf(0)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra("alarms", false)) request++
    }

    override fun onResume() {
        super.onResume()
        Repo.visible = true
        if (
            Repo.lastDismiss == 0L ||
                android.os.SystemClock.elapsedRealtime() - Repo.lastDismiss > 1500L
        )
            Repo.restorePending(opened = true)
        com.flux.clock.data.Signals.refresh(this)
    }

    override fun onPause() {
        Repo.visible = false
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        AlarmScheduler.rescheduleAll(this)
        if (intent.getBooleanExtra("alarms", false)) request++
        setContent {
            FluxTheme {
                val light = Bg.luminance() > 0.5f
                val view = LocalView.current
                SideEffect {
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = light
                        isAppearanceLightNavigationBars = light
                    }
                }
                com.flux.clock.ui.ProfileHost(this@MainActivity) { FluxRoot(request) }
            }
        }
    }
}

@Composable
private fun navigationItems() =
    listOf(
        NavItem("Clock", Icons.Outlined.Schedule, Icons.Rounded.WatchLater),
        NavItem("Alarms", Icons.Outlined.Alarm, ImageVector.vectorResource(R.drawable.alarm_selected)),
        NavItem("Timer", Icons.Outlined.Timer, Icons.Rounded.Timer),
        NavItem("Menu", Icons.Outlined.MoreVert, Icons.Rounded.MoreVert),
    )

@Composable
private fun FluxRoot(request: Int) {
    val navItems = navigationItems()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val c = LocalContext.current
    val active = Repo.active
    LaunchedEffect(active, Repo.visible) {
        if (active != null && Repo.visible)
            c.startActivity(
                android.content.Intent(c, com.flux.clock.alarm.RingActivity::class.java)
            )
    }
    LaunchedEffect(request) { if (request > 0) tab = 1 }
    if (!Repo.walked)
        Permissions {
            Repo.walked = true
            Repo.options()
        }
    BackHandler(enabled = tab != 0) { tab = 0 }

    BoxWithConstraints(Modifier.fillMaxSize().background(Bg)) {
        val wide = maxWidth >= 600.dp || maxWidth > maxHeight
        Row(Modifier.fillMaxSize().then(if (wide) Modifier.navigationBarsPadding() else Modifier)) {
            if (wide) SideNav(navItems, tab) { tab = it }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.weight(1f).widthIn(max = 700.dp).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = tab,
                        transitionSpec = {
                            (fadeIn(tween(240, delayMillis = 60)) +
                                slideInVertically(tween(320)) { it / 24 }) togetherWith
                                fadeOut(tween(120))
                        },
                        label = "tabs",
                    ) { t ->
                        when (t) {
                            0 -> ClockScreen()
                            1 -> AlarmsScreen()
                            2 -> TimerScreen()
                            else -> MenuScreen()
                        }
                    }
                }
                if (!wide) FluxNavBar(navItems, tab) { tab = it }
            }
        }
    }
}
