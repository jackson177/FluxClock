package com.flux.clock.ui

import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.*
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.platform.testTag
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
    Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(RoundedCornerShape(28.dp))
        .background(Surf).padding(5.dp).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { i, label ->
            val active = selected == i
            val start = if (i == 0) 28.dp else 8.dp
            val end = if (i == options.lastIndex) 28.dp else 8.dp
            val bg by animateColorAsState(if (active) Slate else Track, spring(.86f, 520f), label = "segment")
            val fg by animateColorAsState(if (active) OnSlate else Ink, label = "segment ink")
            Box(Modifier.weight(1f).fillMaxHeight().heightIn(min = 44.dp)
                .clip(RoundedCornerShape(start, end, end, start)).background(bg)
                .semantics { this.selected = active; role = Role.Tab }
                .bounceClick { onSelect(i) }.padding(6.dp), contentAlignment = Alignment.Center) {
                Txt(label, if (options.size >= 4) 14 else 16, color = fg, align = TextAlign.Center)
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
    val progress by animateFloatAsState(if (expanded) 1f else 0f,
        spring(1f, 630f, visibilityThreshold = .002f), label = "create")
    val labelWidth = (if (text == "Add city") 90 else 116).dp * LocalDensity.current.fontScale.coerceIn(1f, 1.55f)
    Box(modifier.width(60.dp + labelWidth).height(60.dp), contentAlignment = Alignment.CenterEnd) {
        Box(Modifier.width(60.dp + labelWidth * progress).height(60.dp)
            .bounceClick(onClick = onClick).clip(RoundedCornerShape((18 + 5 * progress).dp))
            .background(Slate).clearAndSetSemantics {
                contentDescription = text
                role = Role.Button
                this.onClick { onClick(); true }
            }, contentAlignment = Alignment.CenterStart) {
            Icon(icon, null, tint = OnSlate, modifier = Modifier.padding(start = 18.dp).size(24.dp))
            if (progress > 0f) Txt(text, 18, Modifier.offset(x = 55.dp)
                .wrapContentWidth(Alignment.Start, unbounded = true).width(labelWidth)
                .graphicsLayer { alpha = ((progress - .45f) / .55f).coerceIn(0f, 1f) },
                color = OnSlate, weight = FontWeight.ExtraBold, maxLines = 1)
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

private fun PagerState.position() = currentPage + currentPageOffsetFraction

@Composable
private fun NavTarget(item: NavItem, index: Int, pager: PagerState, modifier: Modifier, select: (Int) -> Unit) {
    val density = LocalDensity.current
    var slot by remember { mutableStateOf(0f) }
    val filled by remember(pager, index) { derivedStateOf { coversTab(pager.position(), index, slot) } }
    val scale by animateFloatAsState(if (filled) 1.06f else 1f, spring(.75f, 550f), label = "tab")
    Column(modifier.testTag("nav-"+item.label).onSizeChanged { slot = it.width / density.density }.selectable(pager.settledPage == index, role = Role.Tab,
        interactionSource = remember { MutableInteractionSource() }, indication = null) { select(index) },
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(32.dp), contentAlignment = Alignment.Center) {
            Icon(if (filled) item.selectedIcon else item.icon, null,
                Modifier.size(24.dp).graphicsLayer { scaleX = scale; scaleY = scale },
                tint = if (filled) MaterialTheme.colorScheme.onSecondaryContainer else Muted)
        }
        Spacer(Modifier.height(4.dp))
        Txt(item.label, 12, color = if (filled) Ink else Muted, maxLines = 1)
    }
}

@Composable
fun FluxNavBar(items: List<NavItem>, pager: PagerState, onSelect: (Int) -> Unit) {
    val pill = PillBg
    Box(Modifier.fillMaxWidth().background(NavBg).navigationBarsPadding().padding(vertical = 8.dp)) {
        Canvas(Modifier.fillMaxWidth().height(32.dp)) {
            val pos = pager.position()
            val slot = size.width / items.size
            val cx = slot * (pos + .5f)
            val x = if (layoutDirection == LayoutDirection.Rtl) size.width - cx else cx
            val w = minOf(slot, pillWidth(pos).dp.toPx())
            drawRoundRect(pill, Offset(x - w / 2, 0f), Size(w, size.height), CornerRadius(size.height / 2))
        }
        Row(Modifier.fillMaxWidth()) {
            items.forEachIndexed { i, item -> NavTarget(item, i, pager, Modifier.weight(1f), onSelect) }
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
fun SideNav(items: List<NavItem>, pager: PagerState, select: (Int) -> Unit) {
    val pill = PillBg
    Box(Modifier.fillMaxHeight().width(92.dp).background(NavBg).statusBarsPadding()
        .verticalScroll(rememberScrollState()).padding(vertical = 8.dp), contentAlignment = Alignment.TopCenter) {
        val step = (58 + 14 * LocalDensity.current.fontScale).dp
        Canvas(Modifier.width(64.dp).height(step * items.size)) {
            drawRoundRect(pill, Offset(0f, step.toPx() * pager.position()), Size(size.width, 32.dp.toPx()),
                CornerRadius(16.dp.toPx()))
        }
        Column {
            items.forEachIndexed { i, item -> NavTarget(item, i, pager, Modifier.fillMaxWidth().height(step), select) }
        }
    }
}
