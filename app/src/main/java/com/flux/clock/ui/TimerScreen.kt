package com.flux.clock.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.flux.clock.data.Countdown
import com.flux.clock.data.Repo
import com.flux.clock.ui.theme.Ink
import com.flux.clock.ui.theme.Muted
import com.flux.clock.ui.theme.OnSlate
import com.flux.clock.ui.theme.Slate
import com.flux.clock.ui.theme.Surf
import com.flux.clock.ui.theme.Track
import kotlinx.coroutines.delay

@Composable
fun TimerScreen(visible: Boolean) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val view = LocalView.current
    DisposableEffect(view, visible, Repo.awake, tab, Repo.swRunning, Repo.timers.any { it.end > 0 }) {
        view.keepScreenOn =
            visible && Repo.awake && (if (tab == 0) Repo.timers.any { it.end > 0 } else Repo.swRunning)
        onDispose { view.keepScreenOn = false }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        FluxHeader("flux timer", Icons.Rounded.Timer)
        Box(Modifier.padding(horizontal = 16.dp)) {
            SegmentedPill(listOf("Timer", "Stopwatch"), tab) { tab = it }
        }
        Spacer(Modifier.height(12.dp))
        val panes = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally(tween(300)) { it / 4 } + fadeIn(tween(250))) togetherWith
                        (slideOutHorizontally(tween(200)) { -it / 4 } + fadeOut(tween(120)))
                } else {
                    (slideInHorizontally(tween(300)) { -it / 4 } + fadeIn(tween(250))) togetherWith
                        (slideOutHorizontally(tween(200)) { it / 4 } + fadeOut(tween(120)))
                }
            },
            label = "timer-tab",
        ) { t ->
            panes.SaveableStateProvider(t) { if (t == 0) TimerPane(visible) else StopwatchPane(visible) }
        }
    }
}

@Composable
private fun RoundBtn(
    icon: ImageVector,
    desc: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        Modifier.size(64.dp)
            .bounceClick(enabled = enabled, onClick = onClick)
            .clip(CircleShape)
            .background(if (enabled) Surf else Surf.copy(alpha = 0.5f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, desc, tint = if (enabled) Ink else Muted, modifier = Modifier.size(26.dp))
    }
}

/** Big primary button that morphs between a rounded square and a circle. */
@Composable
private fun MorphBtn(playing: Boolean, onClick: () -> Unit) {
    val corner by
        animateDpAsState(if (playing) 44.dp else 28.dp, spring(0.55f, 400f), label = "corner")
    val width by animateDpAsState(if (playing) 88.dp else 116.dp, spring(0.6f, 400f), label = "mw")
    Box(
        Modifier.size(width, 88.dp)
            .bounceClick(onClick = onClick)
            .clip(RoundedCornerShape(corner))
            .background(Slate),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(playing, label = "playpause") { p ->
            Icon(
                if (p) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                if (p) "Pause" else "Start",
                tint = OnSlate,
                modifier = Modifier.size(40.dp),
            )
        }
    }
}

@Composable
private fun TimerPane(visible: Boolean) {
    var id by rememberSaveable { mutableIntStateOf(Repo.timers.firstOrNull()?.id ?: -1) }
    var name by rememberSaveable { mutableStateOf("") }
    val timer = Repo.timers.find { it.id == id }
    val running = timer != null && timer.end > 0
    val paused = timer != null && !running
    val active = timer != null
    val ticking = visible && Repo.timers.any { it.end > 0 } && Repo.visible
    val now by
        produceState(System.currentTimeMillis(), ticking, timer?.end) {
            value = System.currentTimeMillis()
            while (ticking) {
                value = System.currentTimeMillis()
                delay(200)
            }
        }
    val shownMs = timer?.remaining(now) ?: Repo.timerSetMs
    val frac = if (timer == null) 1f else (shownMs.toFloat() / timer.total).coerceIn(0f, 1f)
    val progress = androidx.compose.runtime.key(timer?.id) {
        androidx.compose.animation.core.animateFloatAsState(frac,
            if (running) tween(200, easing = androidx.compose.animation.core.LinearEasing) else spring(.93f, 450f),
            label = "countdown arc")
    }
    val track = Track
    val slate = Slate
    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (Repo.timers.isNotEmpty())
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FluxButton("New", Icons.Rounded.Add, !active) {
                    id = -1
                    name = ""
                }
                Repo.timers.forEach { t ->
                    FluxButton(t.name + " · " + hms(t.remaining(now)), null, t.id == id) {
                        id = t.id
                    }
                }
            }
        if (!active)
            OutlinedTextField(
                name,
                { name = it.take(28) },
                label = { Text("Timer name") },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        else Txt(timer!!.name, 20)
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.size(if (LocalConfiguration.current.screenHeightDp < 680) 210.dp else 260.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val sw = 16.dp.toPx()
                val d = size.minDimension - sw
                drawArc(
                    track,
                    0f,
                    360f,
                    false,
                    Offset(sw / 2, sw / 2),
                    Size(d, d),
                    style = Stroke(sw),
                )
                drawArc(
                    slate,
                    -90f,
                    360f * progress.value,
                    false,
                    Offset(sw / 2, sw / 2),
                    Size(d, d),
                    style = Stroke(sw, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val digits = remember((shownMs + 999) / 1000) { hms(shownMs) }
                RollingText(digits, if (digits.length > 5) 31 else 45, spacing = -2.0)
                Txt(
                    if (paused) "Paused" else if (running) "Remaining" else "Set time",
                    15,
                    color = Muted,
                )
            }
        }
        Spacer(Modifier.height(20.dp))

        if (!active) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(1, 5, 10, 15, 30).forEach { m ->
                    val sel = Repo.timerSetMs == m * 60_000L
                    Box(
                        Modifier.clip(RoundedCornerShape(18.dp))
                            .bounceClick { Repo.timerSetMs = m * 60_000L }
                            .background(if (sel) Slate else Surf)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Txt("$m min", 14, color = if (sel) OnSlate else Ink)
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        } else {
            Spacer(Modifier.height(66.dp))
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (active) {
                RoundBtn(Icons.Rounded.Close, "Reset") {
                    Repo.removeTimer(timer!!)
                    id = -1
                    name = ""
                }
            } else {
                RoundBtn(Icons.Rounded.Remove, "Minus one minute") {
                    Repo.timerSetMs = (Repo.timerSetMs - 60_000L).coerceAtLeast(60_000L)
                }
            }
            MorphBtn(playing = running) {
                when {
                    running ->
                        Repo.updateTimer(
                            timer!!.copy(left = timer.remaining().coerceAtLeast(1), end = 0)
                        )
                    paused ->
                        Repo.updateTimer(
                            timer!!.copy(end = System.currentTimeMillis() + timer.left, left = 0)
                        )
                    else -> {
                        id = Repo.newId()
                        Repo.updateTimer(
                            Countdown(
                                id,
                                name.trim().ifBlank { "Timer " + (Repo.timers.size + 1) },
                                Repo.timerSetMs,
                                System.currentTimeMillis() + Repo.timerSetMs,
                            )
                        )
                    }
                }
            }
            RoundBtn(Icons.Rounded.Add, "Plus one minute") {
                if (active) {
                    Repo.updateTimer(
                        timer!!.copy(
                            total = timer.total + 60000,
                            end = if (running) timer.end + 60000 else 0,
                            left = if (paused) timer.left + 60000 else 0,
                        )
                    )
                } else {
                    Repo.timerSetMs = (Repo.timerSetMs + 60_000L).coerceAtMost(99 * 3_600_000L)
                }
            }
        }
    }
}

@Composable
private fun StopwatchPane(visible: Boolean) {
    val stoppedAt = if (Repo.swRunning) 0L else Repo.swElapsed()
    val laps = remember(Repo.laps.size) { Repo.laps.toList() }
    val durations = remember(laps) { laps.mapIndexed { i, v -> v - (laps.getOrNull(i - 1) ?: 0L) } }
    val best = remember(durations) { durations.minOrNull() }
    val worst = remember(durations) { durations.maxOrNull() }
    val reversed = remember(laps) { laps.reversed() }
    val compact =
        LocalConfiguration.current.screenHeightDp < 570 ||
            LocalConfiguration.current.fontScale > 1.2f

    Column(
        Modifier.fillMaxSize()
            .then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(36.dp))
        StopwatchReadout(compact, stoppedAt, visible)
        Spacer(Modifier.height(32.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (Repo.swRunning) {
                RoundBtn(Icons.Rounded.Flag, "Lap") { Repo.swLap() }
            } else {
                RoundBtn(Icons.Rounded.Refresh, "Reset", enabled = stoppedAt > 0) { Repo.swReset() }
            }
            MorphBtn(playing = Repo.swRunning) { Repo.swToggle() }
            Spacer(Modifier.width(64.dp))
        }
        Spacer(Modifier.height(24.dp))
        LazyColumn(
            if (compact) Modifier.height(300.dp) else Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val rev = reversed
            itemsIndexed(rev, key = { i, _ -> laps.size - i }) { i, total ->
                val n = laps.size - i
                val prev = if (n >= 2) laps[n - 2] else 0L
                val fastest = best != worst && total - prev == best
                val slowest = best != worst && total - prev == worst
                Row(
                    Modifier.animateItem()
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (fastest) com.flux.clock.ui.theme.Navy
                            else if (slowest)
                                androidx.compose.material3.MaterialTheme.colorScheme.errorContainer
                            else Surf
                        )
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Txt(
                        if (fastest) "Best · $n" else if (slowest) "Worst · $n" else "Lap $n",
                        16,
                        Modifier.weight(1f),
                        color = Muted,
                    )
                    Txt(swText(total - prev), 18, weight = FontWeight.ExtraBold)
                    Txt(swText(total), 14, Modifier.padding(start = 14.dp), color = Muted)
                }
            }
        }
    }
}

@Composable
private fun StopwatchReadout(compact: Boolean, stoppedAt: Long, visible: Boolean) {
    val running = Repo.swRunning
    val elapsed = if (visible && running && Repo.visible) {
        produceState(Repo.swElapsed()) {
            while (true) {
                value = Repo.swElapsed()
                delay(33)
            }
        }.value
    } else if (running) Repo.swElapsed() else stoppedAt
    Txt(swText(elapsed), if (compact || elapsed >= 3600000) 36 else 52,
        weight = FontWeight.ExtraBold, spacing = -2.0)
    Txt(if (running) "Running" else if (elapsed > 0) "Stopped" else "Ready", 15, color = Muted)
}
