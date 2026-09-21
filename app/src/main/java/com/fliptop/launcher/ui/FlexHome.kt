package com.fliptop.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fliptop.launcher.data.FLEX_COLUMNS
import com.fliptop.launcher.data.FLEX_SLOTS
import com.fliptop.launcher.data.Slot

/**
 * Half open on a desk. The upper half becomes a clock face, the lower half a
 * console of eight tiles, and the hinge is left empty between them.
 */
@Composable
fun FlexHome(state: LauncherState) {
    val density = LocalDensity.current

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val hingeTop = with(density) { state.fold.hingeTopPx.toDp() }
        val hingeBottom = with(density) { state.fold.hingeBottomPx.toDp() }
        val usable = hingeTop > 100.dp && hingeBottom in hingeTop..maxHeight
        val topHeight = if (usable) hingeTop else maxHeight / 2
        val hingeGap = if (usable) hingeBottom - hingeTop else 0.dp
        val tile = ((maxWidth - 40.dp) / FLEX_COLUMNS) * 0.66f

        Column(Modifier.fillMaxSize()) {
            FlexFace(state, topHeight)

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(hingeGap.coerceAtLeast(1.dp))
                    .background(Skin.ink)
            )

            FlexConsole(state, tile, Modifier.fillMaxWidth().weight(1f))
        }
    }
}

@Composable
private fun FlexFace(state: LauncherState, height: Dp) {
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 26.dp)
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { state.startEditing() })
            },
    ) {
        Caption("FLEX")
        Spacer(Modifier.height(10.dp))
        ClockBlock(state, size = 84, showSeconds = true)
    }
}

@Composable
private fun FlexConsole(state: LauncherState, tile: Dp, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        repeat(FLEX_SLOTS / FLEX_COLUMNS) { row ->
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            ) {
                repeat(FLEX_COLUMNS) { column ->
                    AppTile(
                        state = state,
                        slot = Slot.Flex(row * FLEX_COLUMNS + column),
                        size = tile,
                        style = TileStyle.PLATE,
                        labelSize = 10,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Skin.panel)
                    .clickable { state.openDrawer() }
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Caption("ALL APPS", Skin.dim)
            }
        }
    }
}
