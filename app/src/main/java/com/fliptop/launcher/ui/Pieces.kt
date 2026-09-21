package com.fliptop.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fliptop.launcher.data.AppEntry
import com.fliptop.launcher.data.Slot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** How an app is drawn: bare icon on the inner screen, plated on the cover. */
enum class TileStyle { ICON, PLATE }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTile(
    state: LauncherState,
    slot: Slot,
    size: Dp,
    style: TileStyle,
    showLabel: Boolean = true,
    labelSize: Int = 11,
) {
    val entry = state.entryAt(slot)
    val haptic = LocalHapticFeedback.current
    val lifted = state.held == slot
    val shape = RoundedCornerShape(size * Skin.tileRadius)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(size),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .clip(shape)
                .then(
                    when {
                        style == TileStyle.PLATE && entry != null -> Modifier.background(Skin.panel)
                        style == TileStyle.PLATE -> Modifier.background(Skin.panel.copy(alpha = 0.45f))
                        else -> Modifier
                    }
                )
                .then(if (lifted) Modifier.border(2.dp, Skin.amber, shape) else Modifier)
                .combinedClickable(
                    onClick = { state.tap(slot) },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        state.longPress(slot)
                    },
                ),
        ) {
            if (entry != null) {
                AppGlyph(state, entry, size * if (style == TileStyle.PLATE) 0.56f else 0.86f)
            } else if (state.editing || style == TileStyle.PLATE) {
                PlusGlyph(size * 0.3f, if (state.editing) Skin.amber else Skin.faint)
            }

            if (state.editing && entry != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(size * 0.32f)
                        .clip(CircleShape)
                        .background(Skin.danger)
                        .clickable { state.clear(slot) },
                ) {
                    Text("×", style = Skin.label(Skin.text, 12))
                }
            }
        }

        if (showLabel) {
            Text(
                text = entry?.label ?: "",
                style = Skin.label(if (entry == null) Skin.faint else Skin.dim, labelSize),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 5.dp).width(size),
            )
        }
    }
}

/** The app icon, or its first letter when the icon cannot be decoded. */
@Composable
fun AppGlyph(state: LauncherState, entry: AppEntry, size: Dp) {
    val bitmap = state.repo.icon(entry)
    if (bitmap != null) {
        Image(bitmap, entry.label, modifier = Modifier.size(size))
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size).clip(CircleShape).background(Skin.panelHigh),
        ) {
            Text(entry.label.take(1), style = Skin.label(Skin.dim, 16))
        }
    }
}

@Composable
fun PlusGlyph(size: Dp, color: Color) {
    Canvas(Modifier.size(size)) {
        val half = this.size.minDimension / 2f
        val arm = half * 0.72f
        val stroke = half * 0.16f
        drawLine(color, Offset(half - arm, half), Offset(half + arm, half), stroke)
        drawLine(color, Offset(half, half - arm), Offset(half, half + arm), stroke)
    }
}

/** hh:mm with the date underneath. [size] is the type size of the time. */
@Composable
fun ClockBlock(
    state: LauncherState,
    size: Int,
    showSeconds: Boolean = false,
    align: Alignment.Horizontal = Alignment.Start,
) {
    val date = Date(state.now)
    val time = SimpleDateFormat(if (showSeconds) "H:mm:ss" else "H:mm", Locale.JAPAN).format(date)
    val day = SimpleDateFormat("M月d日 (E)", Locale.JAPAN).format(date)

    Column(horizontalAlignment = align) {
        Text(time, style = Skin.clock(size))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(day, style = Skin.caption())
            Text("  ·  ", style = Skin.caption(Skin.faint))
            BatteryReadout(state)
        }
    }
}

@Composable
fun BatteryReadout(state: LauncherState) {
    val percent = state.batteryPercent
    val color = when {
        state.charging -> Skin.amber
        percent in 0..15 -> Skin.danger
        else -> Skin.dim
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = if (percent < 0) "--%" else "$percent%",
            style = Skin.caption(color),
        )
        if (state.charging) Text(" ⚡", style = Skin.caption(Skin.amber))
    }
}

/** The page indicator; the current page is a longer amber bar. */
@Composable
fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    if (count <= 1) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        repeat(count) { index ->
            val active = index == current
            Box(
                Modifier
                    .size(width = if (active) 16.dp else 5.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(if (active) Skin.amber else Skin.faint)
            )
        }
    }
}

/** A small monospace heading, e.g. "COVER" or "APPS". */
@Composable
fun Caption(text: String, color: Color = Skin.faint, modifier: Modifier = Modifier) {
    Text(text, style = Skin.caption(color), modifier = modifier)
}

/** A pill-shaped button used by the edit bar and the sheets. */
@Composable
fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = Skin.text,
    fill: Color = Skin.panelHigh,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(fill)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(text, style = Skin.label(tint, 13), maxLines = 1, softWrap = false)
    }
}
