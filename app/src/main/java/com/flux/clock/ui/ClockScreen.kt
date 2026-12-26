package com.flux.clock.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.flux.clock.data.Repo
import com.flux.clock.data.nextTrigger
import com.flux.clock.ui.theme.Bg
import com.flux.clock.ui.theme.Ink
import com.flux.clock.ui.theme.Muted
import com.flux.clock.ui.theme.Slate
import com.flux.clock.ui.theme.Surf
import com.flux.clock.ui.theme.Track
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.delay

@Composable
fun rememberNow(periodMs: Long = 1000L): ZonedDateTime {
    val now by
        produceState(initialValue = ZonedDateTime.now(), periodMs) {
            while (true) {
                value = ZonedDateTime.now()
                delay(
                    if (periodMs == 1000L) 1000L - System.currentTimeMillis() % 1000L else periodMs
                )
            }
        }
    return now
}

@Composable
fun ClockScreen() {
    val now = rememberNow()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    var reorder by rememberSaveable { mutableStateOf(false) }
    var compare by rememberSaveable { mutableStateOf(false) }
    var delta by rememberSaveable { mutableFloatStateOf(0f) }
    val comparison = now.plusMinutes(if (compare) delta.toLong() * 15 else 0L)
    val shown = if (tab == 0) Repo.cities.toList() else Repo.pinned.toList()
    val (main, suffix) = zonedHm(now, Repo.use24h)
    val alarms = Repo.alarms.toList()
    val enabled = remember(alarms) { alarms.filter { it.enabled } }
    val next = remember(enabled, now.withSecond(0).withNano(0)) {
        enabled.map { it to it.nextTrigger(now) }.minByOrNull { it.second }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            FluxHeader("flux clock", Icons.Rounded.Schedule)
            LazyColumn(
                Modifier.weight(1f),
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    val large =
                        LocalDensity.current.fontScale > 1.2f ||
                            androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp <
                                365
                    Row(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(Surf)
                            .padding(22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Txt("Local time", 15, color = Muted)
                            Row(verticalAlignment = Alignment.Bottom) {
                                RollingText(
                                    main,
                                    if (LocalDensity.current.fontScale > 1.1f) 38 else 48,
                                    spacing = -3.0,
                                )
                                if (suffix.isNotEmpty())
                                    Txt(suffix, 22, Modifier.padding(start = 6.dp, bottom = 10.dp))
                            }
                            Txt(dateText(now), 16, color = Muted)
                        }
                        if (!large) AnalogClock(now, Modifier.size(80.dp))
                    }
                }
                item {
                    val (nextTxt, ringsIn) =
                        if (next != null) {
                            hm(next.first.hour, next.first.minute, Repo.use24h, false).let {
                                it.first + (if (it.second.isEmpty()) "" else " " + it.second)
                            } to durText(java.time.Duration.between(now, next.second))
                        } else {
                            "—" to "—"
                        }
                    StatCard(
                        listOf(
                            nextTxt to "Next alarm",
                            ringsIn to "Rings in",
                            "${enabled.size}" to "Active",
                        )
                    )
                }
                item { SegmentedPill(listOf("World clock", "Pinned"), tab) { tab = it } }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Txt(
                            if (tab == 0) "Cities" else "Pinned cities",
                            22,
                            Modifier.weight(1f).padding(start = 4.dp),
                        )
                        IconButton(
                            onClick = {
                                compare = !compare
                                delta = 0f
                            }
                        ) {
                            Icon(
                                Icons.Rounded.CompareArrows,
                                "Compare times",
                                tint = if (compare) Slate else Muted,
                            )
                        }
                        if (shown.size > 1)
                            androidx.compose.material3.TextButton(onClick = { reorder = true }) {
                                Icon(
                                    Icons.Rounded.SwapVert,
                                    null,
                                    Modifier.size(20.dp),
                                    tint = Slate,
                                )
                                Txt("Reorder", 15, Modifier.padding(start = 4.dp), color = Slate)
                            }
                    }
                }
                if (compare)
                    item {
                        Column(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(Surf)
                                .padding(16.dp)
                        ) {
                            val time = zonedHm(comparison, Repo.use24h)
                            Txt(
                                "Local  ·  " +
                                    time.first +
                                    " " +
                                    time.second +
                                    "  ·  " +
                                    comparison.dayOfWeek.name.lowercase(),
                                17,
                            )
                            Slider(
                                value = delta,
                                onValueChange = { delta = it },
                                valueRange = -48f..48f,
                                steps = 95,
                                modifier =
                                    Modifier.semantics {
                                        contentDescription = "Compare times in 15 minute steps"
                                    },
                            )
                        }
                    }
                if (shown.isEmpty()) {
                    item {
                        EmptyFlux(
                            if (tab == 0) Icons.Rounded.Public else Icons.Rounded.PushPin,
                            if (tab == 0) "Your world clock" else "No pinned cities",
                            if (tab == 0) "Add a city to see its local time."
                            else "Tap the pin beside a city in World clock.",
                        )
                    }
                }
                itemsIndexed(shown, key = { _, z -> z }) { _, zone ->
                    Box(Modifier.animateItem()) {
                        SwipeDelete(onDelete = { Repo.removeCity(zone) }) {
                            CityRow(zone, comparison)
                        }
                    }
                }
            }
        }
        ExtendedFab(
            "Add city",
            Icons.Rounded.Add,
            Modifier.align(Alignment.BottomEnd).padding(16.dp),
            expanded = listState.fabExpanded(),
        ) {
            adding = true
        }
    }
    if (reorder && shown.size > 1) CityOrder(shown, tab == 1) { reorder = false }
    if (adding) AddCitySheet(onDismiss = { adding = false })
}

@Composable
private fun CityRow(zone: String, now: ZonedDateTime) {
    val t = now.withZoneSameInstant(cityZone(zone))
    val (m, s) = zonedHm(t, Repo.use24h)
    val pinned = zone in Repo.pinned
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Surf)
            .padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val day = t.hour in 6..17
                Icon(
                    if (day) Icons.Rounded.WbSunny else Icons.Rounded.DarkMode,
                    if (day) "Day" else "Night",
                    Modifier.size(17.dp),
                    tint = Slate,
                )
                Txt(cityName(zone), 18, Modifier.padding(start = 6.dp))
            }
            Txt(relText(now, t), 13, color = Muted)
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Txt(m, 26, weight = FontWeight.ExtraBold)
            if (s.isNotEmpty())
                Txt(" $s", 14, color = Muted, modifier = Modifier.padding(bottom = 4.dp))
        }
        IconButton(onClick = { Repo.togglePin(zone) }) {
            Icon(
                Icons.Rounded.PushPin,
                (if (pinned) "Unpin " else "Pin ") + cityName(zone),
                tint = if (pinned) Slate else Muted.copy(alpha = .55f),
            )
        }
    }
}

@Composable
fun AnalogClock(now: ZonedDateTime, modifier: Modifier = Modifier) {
    val ls = now.toEpochSecond() + now.offset.totalSeconds
    val ls0 = remember { ls }
    // monotonic target so the sweeping second hand never spins backwards
    val sec by
        animateFloatAsState(
            ((ls - ls0) + (ls0 % 60)) * 6f,
            tween(1000, easing = LinearEasing),
            label = "sec",
        )
    val min = (ls % 3600) / 10f
    val hr = (ls % 43200) / 120f
    val track = Track
    val muted = Muted
    val ink = Ink
    val slate = Slate
    Canvas(modifier) {
        val c = center
        val r = size.minDimension / 2
        drawCircle(track, r)
        drawCircle(slate.copy(alpha = .12f), r * .64f)
        for (i in 0 until 12) {
            rotate(i * 30f, c) {
                drawLine(
                    if (i % 3 == 0) slate else muted,
                    Offset(c.x, c.y - r + 6.dp.toPx()),
                    Offset(c.x, c.y - r + (if (i % 3 == 0) 13.dp else 10.dp).toPx()),
                    2.dp.toPx(),
                    StrokeCap.Round,
                )
            }
        }
        rotate(hr, c) {
            drawLine(ink, c, Offset(c.x, c.y - r * 0.45f), 5.dp.toPx(), StrokeCap.Round)
        }
        rotate(min, c) {
            drawLine(ink, c, Offset(c.x, c.y - r * 0.68f), 3.5f.dp.toPx(), StrokeCap.Round)
        }
        rotate(sec, c) {
            drawLine(
                slate,
                Offset(c.x, c.y + r * 0.15f),
                Offset(c.x, c.y - r * 0.78f),
                2.dp.toPx(),
                StrokeCap.Round,
            )
        }
        drawCircle(slate, 5.dp.toPx(), c)
    }
}

fun cityZone(id: String) =
    ZoneId.of(
        when (id) {
            "Europe/Barcelona" -> "Europe/Madrid"
            "Asia/Mosul" -> "Asia/Baghdad"
            else -> id
        }
    )

private val allZones: List<String> by lazy {
    val regions =
        listOf("Africa", "America", "Asia", "Atlantic", "Australia", "Europe", "Indian", "Pacific")
    (ZoneId.getAvailableZoneIds() + setOf("Europe/Barcelona", "Asia/Mosul"))
        .filter { z -> regions.any { z.startsWith("$it/") } }
        .sortedBy { cityName(it) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCitySheet(onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val q = query.trim()
    val list =
        allZones.filter {
            it !in Repo.cities && (q.isEmpty() || cityName(it).contains(q, ignoreCase = true))
        }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = Bg,
        contentColor = Ink,
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.85f).padding(horizontal = 16.dp)) {
            Txt("Add city", 24, weight = FontWeight.ExtraBold)
            Spacer(Modifier.height(12.dp))
            TextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Txt("Search cities", 16, color = Muted) },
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
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(list, key = { _, z -> z }) { _, z ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Surf)
                            .clickable {
                                Repo.addCity(z)
                                onDismiss()
                            }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Txt(cityName(z), 17, Modifier.weight(1f))
                        Txt(regionName(z), 14, color = Muted)
                    }
                }
            }
        }
    }
}
