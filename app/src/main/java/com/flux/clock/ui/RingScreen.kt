package com.flux.clock.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.flux.clock.data.Repo
import com.flux.clock.ui.theme.Bg
import com.flux.clock.ui.theme.Ink
import com.flux.clock.ui.theme.Muted
import com.flux.clock.ui.theme.Navy
import com.flux.clock.ui.theme.OnSlate
import com.flux.clock.ui.theme.Slate
import com.flux.clock.ui.theme.Surf
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun RingScreen(
    label: String,
    sub: String,
    defaultSnooze: Int,
    onSnooze: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val now = rememberNow()
    val (main, suffix) = zonedHm(now, Repo.use24h, pad = true)
    val opts = listOf(5, 10, 15)
    var sel by remember { mutableIntStateOf(opts.indexOf(defaultSnooze).coerceAtLeast(0)) }

    val compact =
        LocalConfiguration.current.screenHeightDp < 540 ||
            LocalConfiguration.current.fontScale > 1.25f
    Column(
        Modifier.fillMaxSize()
            .then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .background(Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                Modifier.height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Surf)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.Alarm, null, tint = Ink, modifier = Modifier.size(22.dp))
                Txt(label, 16, maxLines = 1)
            }
            Box(
                Modifier.height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Surf)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Txt(sub, 16, color = Muted)
            }
        }

        BoxWithConstraints(
            (if (compact) Modifier.height(420.dp) else Modifier.weight(1f)).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val fit = 1f
            val bell = (maxHeight.value - 150f).coerceIn(70f, 260f)
            Column(
                Modifier.graphicsLayer {
                    scaleX = fit
                    scaleY = fit
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PulsingBell(bell)
                Spacer(Modifier.height(28.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    RollingText(main, if (compact) 48 else 68, spacing = -4.0)
                    if (suffix.isNotEmpty())
                        Txt(suffix, 24, Modifier.padding(start = 8.dp, bottom = 14.dp))
                }
                Txt(dateText(now), 18, color = Muted, align = TextAlign.Center)
            }
        }

        SegmentedPill(opts.map { "$it min" }, sel) { sel = it }
        Spacer(Modifier.height(12.dp))
        FluxButton("Snooze", Icons.Rounded.Snooze, false, Modifier.fillMaxWidth().height(64.dp)) {
            onSnooze(opts[sel])
        }
        Spacer(Modifier.height(12.dp))
        SlideToDismiss("Slide to dismiss", onDismiss)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PulsingBell(bell: Float) {
    val inf = rememberInfiniteTransition(label = "ring")
    val shake by
        inf.animateFloat(
            0f,
            0f,
            infiniteRepeatable(
                keyframes {
                    durationMillis = 1400
                    0f at 0
                    -14f at 100
                    14f at 200
                    -10f at 300
                    10f at 400
                    0f at 500
                    0f at 1400
                },
                RepeatMode.Restart,
            ),
            label = "shake",
        )
    Box(Modifier.size(bell.dp), contentAlignment = Alignment.Center) {
        for (i in 0..2) {
            val p by
                inf.animateFloat(
                    0f,
                    1f,
                    infiniteRepeatable(
                        tween(2400, easing = LinearOutSlowInEasing),
                        initialStartOffset = StartOffset(i * 800),
                    ),
                    label = "pulse$i",
                )
            Box(
                Modifier.size((bell * 0.65f).dp)
                    .graphicsLayer {
                        val s = 0.9f + 0.55f * p
                        scaleX = s
                        scaleY = s
                        alpha = 0.55f * (1f - p)
                    }
                    .border(2.dp, Slate, CircleShape)
            )
        }
        Box(
            Modifier.size((bell * 0.58f).dp).clip(CircleShape).background(Navy),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Alarm,
                null,
                tint = Slate,
                modifier = Modifier.size((bell * 0.28f).dp).rotate(shake),
            )
        }
    }
}

@Composable
private fun SlideToDismiss(text: String, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    val click = tick()
    val off = remember { Animatable(0f) }
    BoxWithConstraints(
        Modifier.clearAndSetSemantics {
                contentDescription = text
                onClick("Dismiss") {
                    click()
                    onDone()
                    true
                }
            }
            .fillMaxWidth()
            .height(84.dp)
            .clip(RoundedCornerShape(42.dp))
            .background(Slate)
    ) {
        val knob = 68.dp
        val pad = 8.dp
        val maxPx = with(LocalDensity.current) { (maxWidth - knob - pad * 2).toPx() }
        val frac = if (maxPx > 0f) off.value / maxPx else 0f
        Txt(
            text,
            19,
            Modifier.align(Alignment.Center).padding(start = 40.dp).graphicsLayer {
                alpha = 1f - frac
            },
            color = OnSlate,
            weight = FontWeight.ExtraBold,
        )
        Box(
            Modifier.align(Alignment.CenterStart)
                .offset { IntOffset(off.value.roundToInt() + pad.roundToPx(), 0) }
                .size(knob)
                .clip(CircleShape)
                .background(OnSlate)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state =
                        rememberDraggableState { d ->
                            scope.launch { off.snapTo((off.value + d).coerceIn(0f, maxPx)) }
                        },
                    onDragStopped = {
                        if (off.value > maxPx * 0.8f) {
                            click()
                            off.animateTo(maxPx, spring(stiffness = 500f))
                            onDone()
                        } else {
                            off.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 300f))
                        }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.ArrowForward, "Dismiss", tint = Ink, modifier = Modifier.size(28.dp))
        }
    }
}
