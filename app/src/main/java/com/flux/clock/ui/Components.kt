package com.flux.clock.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.flux.clock.R
import com.flux.clock.data.Repo
import androidx.compose.ui.semantics.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flux.clock.ui.theme.Bg
import com.flux.clock.ui.theme.Ink
import com.flux.clock.ui.theme.Muted
import com.flux.clock.ui.theme.NavBg
import com.flux.clock.ui.theme.OnSlate
import com.flux.clock.ui.theme.PillBg
import com.flux.clock.ui.theme.Slate
import com.flux.clock.ui.theme.Surf
import com.flux.clock.ui.theme.Track
import kotlinx.coroutines.delay

// ------------------------------------------------------------------ text
@Composable
fun Txt(
    text: String,
    size: Int,
    modifier: Modifier = Modifier,
    color: Color = Ink,
    weight: FontWeight = FontWeight.Bold,
    spacing: Double = 0.0,
    align: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text,
        modifier,
        color = color,
        fontSize = size.sp,
        fontFamily = com.flux.clock.ui.theme.Figtree,
        fontWeight = weight,
        letterSpacing = spacing.sp,
        textAlign = align,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(fontFeatureSettings = "tnum", lineHeight = (size * 1.15).sp),
    )
}

/** Each character rolls vertically when it changes (clock digits). */
@Composable
fun RollingText(
    text: String,
    size: Int,
    modifier: Modifier = Modifier,
    color: Color = Ink,
    spacing: Double = 0.0,
    weight: FontWeight = FontWeight.ExtraBold,
) {
    Row(modifier.clearAndSetSemantics { contentDescription = text }) {
        text.forEachIndexed { i, ch ->
            key(i) {
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        (slideInVertically(spring(0.8f, 500f)) { it / 2 } +
                            fadeIn(tween(150))) togetherWith
                            (slideOutVertically(tween(150)) { -it / 2 } + fadeOut(tween(100)))
                    },
                    label = "roll",
                ) { c ->
                    Txt(c.toString(), size, color = color, weight = weight, spacing = spacing)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ interaction
/** Springy press-scale + click. */
@Composable
fun Modifier.bounceClick(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by
        animateFloatAsState(
            if (pressed) 0.94f else 1f,
            spring(dampingRatio = 0.5f, stiffness = 500f),
            label = "bounce",
        )
    return this.graphicsLayer {
            scaleX = s
            scaleY = s
        }
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

/** Fades + slides a list item in with a small delay per index. */
@Composable
fun Staggered(index: Int, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index.coerceAtMost(8)) * 45L)
        shown = true
    }
    AnimatedVisibility(
        visible = shown,
        enter = fadeIn(tween(250)) + slideInVertically(spring(0.8f, 300f)) { it / 3 },
    ) {
        content()
    }
}

// ------------------------------------------------------------------ pieces
@Composable
fun LiveHeaderClockIcon(themed: Boolean, modifier: Modifier = Modifier) {
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            val nextDelay = (1000L - (nowMs % 1000L)).coerceIn(250L, 1000L)
            delay(nextDelay)
        }
    }
    val cal = remember(nowMs) {
        Calendar.getInstance().apply { timeInMillis = nowMs }
    }
    val minutes = cal.get(Calendar.MINUTE) + cal.get(Calendar.SECOND) / 60f
    val hours = (cal.get(Calendar.HOUR) % 12) + minutes / 60f
    val minuteAngle = minutes * 6f
    val hourAngle = hours * 30f
    val themeColor = Slate

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f
        val scale = size.minDimension / 50f

        // 12-lobe scalloped Material 3 Expressive cookie clock silhouette (matching launcher icon)
        val faceStroke = 3.8f * scale
        val baseR = if (themed) radius - faceStroke * 0.72f else radius * 0.93f
        val amp = 0.068
        val lobes = 12
        val steps = 120
        val scalloped = Path().apply {
            for (i in 0..steps) {
                val angle = (i * 2.0 * Math.PI) / steps
                val r = baseR * (1.0 + amp * cos(lobes * angle))
                val px = center.x + (r * cos(angle)).toFloat()
                val py = center.y + (r * sin(angle)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }

        if (themed) {
            drawPath(
                path = scalloped,
                color = themeColor,
                style = Stroke(width = faceStroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        } else {
            drawPath(
                path = scalloped,
                color = Color(0xFFB4A3E8),
            )
        }

        val hourColor = if (themed) themeColor else Color(0xFF473585)
        val minuteColor = if (themed) themeColor else Color(0xFF6B54B6)
        val dotColor = if (themed) themeColor else Color(0xFF2E1E5C)

        rotate(hourAngle, pivot = center) {
            drawLine(
                color = hourColor,
                start = center,
                end = Offset(center.x, center.y - 11.5f * scale),
                strokeWidth = 5.0f * scale,
                cap = StrokeCap.Round,
            )
        }
        rotate(minuteAngle, pivot = center) {
            drawLine(
                color = minuteColor,
                start = center,
                end = Offset(center.x, center.y - 16.5f * scale),
                strokeWidth = 3.8f * scale,
                cap = StrokeCap.Round,
            )
        }
        drawCircle(
            color = dotColor,
            radius = 2.6f * scale,
            center = center,
        )
    }
}

@Composable
fun FluxHeader(title: String, icon: ImageVector) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LiveHeaderClockIcon(
            themed = Repo.themedHeaderIcon,
            modifier = Modifier.size(30.dp),
        )
        Txt(
            title,
            if (LocalDensity.current.fontScale > 1.25f) 24 else 32,
            Modifier.weight(1f),
            weight = FontWeight.ExtraBold,
            spacing = -1.0,
        )
        ProfileButton()
    }
}

@Composable
fun SegmentedPill(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val scale = LocalDensity.current.fontScale
    val tall = scale > 1.25f
    BoxWithConstraints(
        Modifier.fillMaxWidth()
            .height(if (tall) 78.dp else 52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Surf)
            .padding(4.dp)
    ) {
        val w = maxWidth / options.size
        val x by
            animateDpAsState(
                w * selected,
                spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                label = "seg",
            )
        Box(
            Modifier.offset(x, 0.dp)
                .width(w)
                .fillMaxHeight()
                .clip(RoundedCornerShape(22.dp))
                .background(Slate)
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { i, s ->
                val c by animateColorAsState(if (i == selected) OnSlate else Ink, label = "segc")
                Box(
                    Modifier.weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(22.dp))
                        .semantics {
                            this.selected = i == selected
                            role = Role.Tab
                        }
                        .bounceClick { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Txt(s, if (options.size >= 4) 14 else 16, color = c, align = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun StatCard(items: List<Pair<String, String>>) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Surf).padding(16.dp)
    ) {
        val font = LocalDensity.current.fontScale
        val cellSize = if (maxWidth.value / font < 355) 19 else 22
        if (maxWidth.value / font < 302 || items[1].first.length > 8) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { (v, l) ->
                    Row(
                        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Txt(l, 15, Modifier.weight(1f), color = Muted)
                        Txt(v, 18, Modifier.weight(1.3f), align = TextAlign.End)
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                items.forEachIndexed { i, (v, l) ->
                    Column(
                        Modifier.weight(listOf(1.25f, 1.35f, 0.8f)[i]).semantics(
                            mergeDescendants = true
                        ) {},
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Txt(
                            v,
                            cellSize,
                            weight = FontWeight.ExtraBold,
                            spacing = -0.5,
                            align = TextAlign.Center,
                        )
                        Txt(l, 13, color = Muted)
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyFlux(icon: ImageVector, heading: String, hint: String) {
    Column(
        Modifier.fillMaxWidth().padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(94.dp).clip(RoundedCornerShape(34.dp)).background(PillBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, Modifier.size(48.dp), tint = Slate)
            Box(
                Modifier.align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(12.dp)
                    .background(Slate, CircleShape)
            )
        }
        Txt(heading, 20, align = TextAlign.Center)
        Txt(hint, 15, color = Muted, align = TextAlign.Center)
    }
}

@Composable
fun tick(): () -> Unit {
    val view = LocalView.current
    return { view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK) }
}

@Composable
fun FluxSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val click = tick()
    val x by animateDpAsState(if (checked) 26.dp else 4.dp, spring(0.6f, 500f), label = "sw")
    val bg by animateColorAsState(if (checked) Slate else Track, label = "swbg")
    val knob by animateColorAsState(if (checked) OnSlate else Color(0xFF9AA1A8), label = "swk")
    val d by animateDpAsState(if (checked) 22.dp else 18.dp, spring(0.6f, 500f), label = "swd")
    Box(
        Modifier.size(52.dp, 30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(bg)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = {
                    click()
                    onChange(it)
                },
            )
    ) {
        Box(Modifier.offset(x, 15.dp - d / 2).size(d).clip(CircleShape).background(knob))
    }
}

@Composable
fun ExtendedFab(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    onClick: () -> Unit,
) {
    val start by
        animateDpAsState(if (expanded) 20.dp else 18.dp, spring(0.8f, 400f), label = "fabs")
    val end by animateDpAsState(if (expanded) 24.dp else 18.dp, spring(0.8f, 400f), label = "fabe")
    Row(
        modifier
            .height(60.dp)
            .bounceClick(onClick = onClick)
            .clip(RoundedCornerShape(22.dp))
            .background(Slate)
            .padding(start = start, end = end)
            .animateContentSize(spring(0.8f, 400f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, text, tint = OnSlate, modifier = Modifier.size(24.dp))
        AnimatedVisibility(
            visible = expanded,
            enter = expandHorizontally(spring(0.8f, 400f)) + fadeIn(tween(200)),
            exit = shrinkHorizontally(spring(0.8f, 400f)) + fadeOut(tween(100)),
        ) {
            Txt(
                text,
                18,
                Modifier.padding(start = 12.dp),
                color = OnSlate,
                weight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
    }
}

/**
 * true at the top of the list or while scrolling up; false while scrolling down (collapses the
 * FAB).
 */
@Composable
fun LazyListState.fabExpanded(): Boolean {
    val state = this
    return remember(state) {
            derivedStateOf {
                !state.lastScrolledForward ||
                    (state.firstVisibleItemIndex == 0 && state.firstVisibleItemScrollOffset < 10)
            }
        }
        .value
}

@Composable
fun FluxButton(
    text: String,
    icon: ImageVector?,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .heightIn(min = 54.dp)
            .bounceClick(onClick = onClick)
            .clip(RoundedCornerShape(20.dp))
            .background(if (filled) Slate else Surf)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null)
            Icon(icon, null, tint = if (filled) OnSlate else Ink, modifier = Modifier.size(22.dp))
        Txt(text, 17, color = if (filled) OnSlate else Ink, weight = FontWeight.ExtraBold)
    }
}

data class NavItem(val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

@Composable
fun FluxNavBar(items: List<NavItem>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(NavBg).navigationBarsPadding().padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        items.forEachIndexed { i, item ->
            val sel = i == selected
            // pill grows from the middle out to both sides
            val scale by
                animateFloatAsState(if (sel) 1f else 0f, spring(0.79f, 520f), label = "navs")
            val alpha by animateFloatAsState(if (sel) 1f else 0f, tween(200), label = "nava")
            Column(
                Modifier.weight(1f).selectable(
                    sel,
                    role = Role.Tab,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    onSelect(i)
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.width(64.dp).height(32.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.matchParentSize()
                            .graphicsLayer {
                                scaleX = scale
                                this.alpha = alpha
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .background(PillBg)
                    )
                    Icon(
                        item.icon,
                        null,
                        Modifier.size(24.dp).graphicsLayer { this.alpha = 1f - alpha },
                        tint = Muted,
                    )
                    Icon(
                        item.selectedIcon,
                        null,
                        Modifier.size(24.dp).graphicsLayer {
                            this.alpha = alpha
                            scaleX = 0.9f + alpha * 0.1f
                            scaleY = scaleX
                        },
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Txt(item.label, 12, color = if (sel) Ink else Muted)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeDelete(onDelete: () -> Unit, content: @Composable () -> Unit) {
    val state =
        rememberSwipeToDismissBoxState(
            confirmValueChange = { v ->
                if (v == SwipeToDismissBoxValue.EndToStart) {
                    onDelete()
                    true
                } else {
                    false
                }
            }
        )
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier.fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF5A2B2B))
                    .padding(end = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(Icons.Rounded.Delete, "Delete", tint = Color(0xFFFFB4AB))
            }
        },
        content = { content() },
    )
}

/** Surface behind everything on a screen. */
@Composable
fun ScreenBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Bg)) { content() }
}

@Composable
fun SideNav(items: List<NavItem>, selected: Int, select: (Int) -> Unit) {
    Column(
        Modifier.fillMaxHeight()
            .width(92.dp)
            .background(NavBg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items.forEachIndexed { i, item ->
            val active = i == selected
            val scale by
                animateFloatAsState(if (active) 1f else 0f, spring(.79f, 520f), label = "rail")
            Column(
                Modifier.fillMaxWidth()
                    .selectable(active, role = Role.Tab, onClick = { select(i) })
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(64.dp, 32.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.matchParentSize()
                            .graphicsLayer { scaleX = scale }
                            .background(PillBg, CircleShape)
                    )
                    Icon(
                        item.icon,
                        null,
                        Modifier.graphicsLayer { alpha = 1f - scale },
                        tint = Muted,
                    )
                    Icon(
                        item.selectedIcon,
                        null,
                        Modifier.graphicsLayer { alpha = scale },
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Txt(item.label, 12)
            }
        }
    }
}
