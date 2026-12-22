package com.flux.clock.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.flux.clock.data.Repo
import com.flux.clock.ui.theme.*
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

internal fun reposition(cities: List<String>, from: Int, to: Int): List<String> {
    if (from !in cities.indices || to !in cities.indices || from == to) return cities
    return cities.toMutableList().apply { add(to, removeAt(from)) }
}

@Composable
fun CityOrder(cities: List<String>, pinned: Boolean, close: () -> Unit) {
    var rows by rememberSaveable { mutableStateOf(ArrayList(cities)) }
    val scroll = rememberScrollState()
    var viewport by remember { mutableIntStateOf(0) }
    val height = with(LocalDensity.current) { 68.dp.roundToPx().toFloat() }
    var source by remember { mutableIntStateOf(-1) }
    var startScroll by remember { mutableIntStateOf(0) }
    var motion by remember { mutableFloatStateOf(0f) }
    val distance = motion + scroll.value - startScroll
    val target =
        if (source < 0) -1
        else (source + (distance / height).roundToInt()).coerceIn(0, rows.lastIndex)
    val haptic = tick()
    fun move(from: Int, to: Int) {
        rows = ArrayList(reposition(rows, from, to))
    }
    LaunchedEffect(target) { if (target >= 0 && target != source) haptic() }
    LaunchedEffect(source) {
        if (source < 0) return@LaunchedEffect
        while (true) {
            val y = (source + 0.5f) * height + motion - startScroll
            val speed =
                when {
                    y < height * 0.6f -> -height / 12
                    y > viewport - height * 0.6f -> height / 12
                    else -> 0f
                }
            if (speed != 0f) scroll.scrollBy(speed)
            delay(16)
        }
    }
    Dialog(onDismissRequest = close) {
        Surface(color = Bg, shape = RoundedCornerShape(30.dp)) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Txt(if (pinned) "Reorder pinned cities" else "Reorder cities", 21)
                Txt("Drag a handle or tap the arrows.", 14, color = Muted)
                Column(
                    Modifier.weight(1f, fill = false)
                        .onSizeChanged { viewport = it.height }
                        .verticalScroll(scroll, enabled = source < 0)
                ) {
                    rows.forEachIndexed { i, city ->
                        val held = source == i
                        val shift =
                            when {
                                source < 0 -> 0f
                                i > source && i <= target -> -height
                                i < source && i >= target -> height
                                else -> 0f
                            }
                        val offset by
                            animateFloatAsState(
                                shift,
                                tween(if (source < 0) 0 else 135),
                                label = "row",
                            )
                        Row(
                            Modifier.fillMaxWidth()
                                .height(68.dp)
                                .zIndex(if (held) 1f else 0f)
                                .graphicsLayer { translationY = if (held) distance else offset }
                                .padding(vertical = 3.dp)
                                .background(if (held) PillBg else Surf, RoundedCornerShape(20.dp)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(48.dp)
                                    .draggable(
                                        state = rememberDraggableState { motion += it },
                                        orientation = Orientation.Vertical,
                                        startDragImmediately = true,
                                        onDragStarted = {
                                            startScroll = scroll.value
                                            motion = 0f
                                            source = i
                                            haptic()
                                        },
                                        onDragStopped = {
                                            val dest =
                                                (i +
                                                        ((motion + scroll.value - startScroll) /
                                                                height)
                                                            .roundToInt())
                                                    .coerceIn(0, rows.lastIndex)
                                            move(i, dest)
                                            source = -1
                                            motion = 0f
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.DragHandle,
                                    "Drag " + cityName(city),
                                    tint = Slate,
                                )
                            }
                            Txt(cityName(city), 16, Modifier.weight(1f), maxLines = 2)
                            IconButton(
                                onClick = {
                                    move(i, i - 1)
                                    haptic()
                                },
                                enabled = i > 0 && source < 0,
                            ) {
                                Icon(
                                    Icons.Rounded.KeyboardArrowUp,
                                    "Move " + cityName(city) + " up",
                                )
                            }
                            IconButton(
                                onClick = {
                                    move(i, i + 1)
                                    haptic()
                                },
                                enabled = i < rows.lastIndex && source < 0,
                            ) {
                                Icon(
                                    Icons.Rounded.KeyboardArrowDown,
                                    "Move " + cityName(city) + " down",
                                )
                            }
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = close) { Text("Cancel") }
                    Button(
                        onClick = {
                            Repo.saveCityOrder(rows, pinned)
                            close()
                        },
                        enabled = source < 0,
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}
