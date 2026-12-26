package com.flux.clock.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.flux.clock.data.Alarm
import com.flux.clock.data.Repo
import com.flux.clock.data.daysText
import com.flux.clock.data.nextTrigger
import com.flux.clock.ui.theme.Bg
import com.flux.clock.ui.theme.Ink
import com.flux.clock.ui.theme.Muted
import com.flux.clock.ui.theme.Navy
import com.flux.clock.ui.theme.NavyTxt
import com.flux.clock.ui.theme.OnSlate
import com.flux.clock.ui.theme.Slate
import com.flux.clock.ui.theme.Surf
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmsScreen() {
    val now = rememberNow()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Alarm?>(null) }
    var creating by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val alarms = Repo.alarms.toList()
    val upcoming = remember(alarms, now.withSecond(0).withNano(0)) {
        alarms.filter { it.enabled }.map { it to it.nextTrigger(now) }.sortedBy { it.second }
    }
    val next = upcoming.firstOrNull()
    val list = remember(tab, alarms, upcoming) {
        if (tab == 0) alarms.sortedWith(compareBy<Alarm>({ it.hour }, { it.minute }))
        else upcoming.map { it.first }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            FluxHeader("flux alarms", Icons.Rounded.Alarm)
            LazyColumn(
                Modifier.weight(1f),
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item { NextAlarmCard(next?.first, next?.second?.let { Duration.between(now, it) }) }
                item { SegmentedPill(listOf("All alarms", "Upcoming"), tab) { tab = it } }
                item {
                    Txt(
                        "Your alarms",
                        22,
                        Modifier.padding(start = 4.dp, top = 4.dp),
                        weight = FontWeight.ExtraBold,
                    )
                }
                if (list.isEmpty()) {
                    item {
                        EmptyFlux(
                            Icons.Rounded.Alarm,
                            "No alarms here",
                            "Tap New alarm to schedule your next wake-up.",
                        )
                    }
                }
                itemsIndexed(list, key = { _, a -> a.id }) { i, a ->
                    Box(Modifier.animateItem(placementSpec = spring(.85f, 460f))) {
                        SwipeDelete(onDelete = { Repo.delete(a) }) {
                            AlarmRow(a) { editing = a }
                        }
                    }
                }
            }
        }
        ExtendedFab(
            "New alarm",
            Icons.Rounded.Add,
            Modifier.align(Alignment.BottomEnd).padding(16.dp),
            expanded = listState.fabExpanded(),
        ) {
            creating = true
        }
    }

    if (creating) {
        AlarmEditor(null, onDismiss = { creating = false })
    }
    editing?.let { a -> AlarmEditor(a, onDismiss = { editing = null }) }
}

@Composable
private fun NextAlarmCard(alarm: Alarm?, left: Duration?) {
    val bell = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(alarm?.id, alarm?.hour, alarm?.minute) {
        if (alarm != null) {
            bell.snapTo(-16f)
            bell.animateTo(0f, spring(.28f, 450f))
        } else bell.snapTo(0f)
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Navy).padding(22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Txt("Next alarm", 15, color = NavyTxt)
            if (alarm != null && left != null) {
                val (t, s) = hm(alarm.hour, alarm.minute, Repo.use24h, false)
                Row(verticalAlignment = Alignment.Bottom) {
                    Txt(
                        t,
                        if (LocalConfiguration.current.fontScale > 1.1f) 29 else 42,
                        weight = FontWeight.ExtraBold,
                        spacing = -2.0,
                    )
                    if (s.isNotEmpty()) Txt(s, 20, Modifier.padding(start = 6.dp, bottom = 8.dp))
                }
                Txt(
                    "Rings in ${durText(left)} · ${alarm.nextTrigger().format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM"))}",
                    15,
                    color = NavyTxt,
                )
            } else {
                Txt("No alarms set", 28, weight = FontWeight.ExtraBold)
                Txt("Turn one on below", 15, color = NavyTxt)
            }
        }
        Box(
            Modifier.size(52.dp).clip(CircleShape).background(Slate),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Notifications,
                null,
                tint = OnSlate,
                modifier = Modifier.size(26.dp).graphicsLayer { rotationZ = bell.value },
            )
        }
    }
}

@Composable
private fun AlarmRow(a: Alarm, onClick: () -> Unit) {
    val (t, s) = hm(a.hour, a.minute, Repo.use24h)
    val bg by animateColorAsState(if (a.enabled) androidx.compose.ui.graphics.lerp(Surf, Slate, .09f) else Surf,
        spring(.86f, 470f), label = "alarm surface")
    val radius by androidx.compose.animation.core.animateDpAsState(if (a.enabled) 26.dp else 17.dp,
        spring(.8f, 440f), label = "alarm corners")
    val alpha by animateColorAsState(if (a.enabled) Ink else Muted, label = "alarmtxt")
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 80.dp)
            .clip(RoundedCornerShape(radius))
            .background(bg)
            .bounceClick(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Txt(t, 28, color = alpha, weight = FontWeight.ExtraBold)
                if (s.isNotEmpty())
                    Txt(" $s", 14, color = Muted, modifier = Modifier.padding(bottom = 4.dp))
            }
            Txt("${a.label} · ${daysText(a.days)}", 14, color = Muted, maxLines = 1)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 6.dp),
        ) {
            Box(
                Modifier.semantics(mergeDescendants = true) {
                    contentDescription = a.label + " " + t + " " + s
                }
            ) {
                FluxSwitch(a.enabled) { Repo.setEnabled(a, it) }
            }
            if (a.enabled) {
                val skipped = a.skip >= LocalDate.now().toEpochDay()
                TextButton(
                    onClick = {
                        Repo.save(
                            a.copy(
                                skip =
                                    if (skipped) -1L else a.nextTrigger().toLocalDate().toEpochDay()
                            )
                        )
                    }
                ) {
                    Text(if (skipped) "Undo skip" else "Skip next")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmEditor(initial: Alarm?, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val base = initial ?: Alarm(0, (LocalTime.now().hour + 1) % 24, 0, "Alarm", 0, true)
    val tp = rememberTimePickerState(base.hour, base.minute, Repo.use24h)
    var options by remember { mutableStateOf(base) }
    var input by remember { mutableIntStateOf(0) }
    val click = tick()
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(tp.hour, tp.minute) {
        if (ready) click()
        ready = true
    }
    var label by remember { mutableStateOf(base.label) }
    var days by remember { mutableIntStateOf(base.days) }

    fun close(after: () -> Unit = {}) {
        scope
            .launch { sheet.hide() }
            .invokeOnCompletion {
                after()
                onDismiss()
            }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = Bg,
        contentColor = Ink,
    ) {
        Column(
            Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Txt(
                if (initial == null) "New alarm" else "Edit alarm",
                24,
                weight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.height(16.dp))
            SegmentedPill(listOf("Dial", "Type", "Wheels"), input) { input = it }
            Spacer(Modifier.height(16.dp))
            when (input) {
                0 -> TimePicker(state = tp, layoutType = TimePickerLayoutType.Vertical)
                1 -> TimeInput(state = tp)
                else -> Wheels(tp)
            }
            Spacer(Modifier.height(12.dp))
            TextField(
                value = label,
                onValueChange = { label = it.take(24) },
                placeholder = { Txt("Label", 16, color = Muted) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
                colors =
                    TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor = Surf,
                        unfocusedContainerColor = Surf,
                    ),
            )
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                "MTWTFSS"
                    .forEachIndexed { i, ch ->
                        val on = ((days shr i) and 1) == 1
                        val bg by animateColorAsState(if (on) Slate else Surf, label = "daybg")
                        val fg by animateColorAsState(if (on) OnSlate else Ink, label = "dayfg")
                        Box(
                            Modifier.weight(1f)
                                .height(42.dp)
                                .semantics {
                                    contentDescription = com.flux.clock.data.Days.short[i]
                                    selected = on
                                }
                                .bounceClick { days = days xor (1 shl i) }
                                .clip(CircleShape)
                                .background(bg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Txt(ch.toString(), 16, color = fg, weight = FontWeight.ExtraBold)
                        }
                    }
            }
            Spacer(Modifier.height(6.dp))
            Txt(daysText(days), 14, color = Muted)
            Spacer(Modifier.height(18.dp))
            AlarmOptions(options) { options = it }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (initial != null) {
                    FluxButton("Delete", Icons.Rounded.Delete, false) {
                        close { Repo.delete(initial) }
                    }
                }
                FluxButton("Save", null, true, Modifier.weight(1f)) {
                    val a =
                        options.copy(
                            id = initial?.id ?: Repo.newId(),
                            hour = tp.hour,
                            minute = tp.minute,
                            label = label.ifBlank { "Alarm" },
                            days = days,
                            skip =
                                if (
                                    tp.hour == base.hour &&
                                        tp.minute == base.minute &&
                                        days == base.days
                                )
                                    base.skip
                                else -1L,
                            enabled = true,
                        )
                    close { Repo.save(a) }
                }
            }
        }
    }
}
