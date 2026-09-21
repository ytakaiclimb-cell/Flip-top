package com.fliptop.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fliptop.launcher.data.DOCK_SLOTS
import com.fliptop.launcher.data.HOME_COLUMNS
import com.fliptop.launcher.data.HOME_ROWS
import com.fliptop.launcher.data.Slot

/** The inner screen: a paged grid, a dock, and the drawer handle. */
@Composable
fun OpenHome(state: LauncherState) {
    val pages = state.layout.pages.size
    val pagerState = rememberPagerState(initialPage = state.homePage.coerceIn(0, pages - 1)) { pages }

    LaunchedEffect(pagerState.currentPage) { state.homePage = pagerState.currentPage }
    LaunchedEffect(state.homePage) {
        if (state.homePage != pagerState.currentPage) pagerState.animateScrollToPage(state.homePage)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val tile = ((maxWidth - Skin.gutter * 2) / HOME_COLUMNS) * 0.62f

        Column(Modifier.fillMaxSize()) {
            Header(state)

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) { page ->
                HomeGrid(state, page, tile)
            }

            PageDots(
                count = pages,
                current = pagerState.currentPage,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 14.dp),
            )

            Dock(state, tile * 0.95f)

            DrawerHandle(state)
        }
    }
}

@Composable
private fun Header(state: LauncherState) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = Skin.gutter, vertical = 18.dp)
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { state.startEditing() })
            },
    ) {
        ClockBlock(state, size = 34)
        Spacer(Modifier.weight(1f))
        SearchPill(state)
    }
}

@Composable
private fun SearchPill(state: LauncherState) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Skin.panel)
            .clickable { state.openDrawer() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(Skin.amber))
        Spacer(Modifier.width(8.dp))
        Caption("SEARCH", Skin.dim)
    }
}

@Composable
private fun HomeGrid(state: LauncherState, page: Int, tile: Dp) {
    Column(
        verticalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Skin.gutter)
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { state.startEditing() })
            },
    ) {
        repeat(HOME_ROWS) { row ->
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth(),
            ) {
                repeat(HOME_COLUMNS) { column ->
                    AppTile(
                        state = state,
                        slot = Slot.Home(page, row * HOME_COLUMNS + column),
                        size = tile,
                        style = TileStyle.ICON,
                    )
                }
            }
        }
    }
}

@Composable
private fun Dock(state: LauncherState, tile: Dp) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Skin.gutter)
            .clip(RoundedCornerShape(26.dp))
            .background(Skin.panel.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        repeat(DOCK_SLOTS) { index ->
            AppTile(
                state = state,
                slot = Slot.Dock(index),
                size = tile,
                style = TileStyle.ICON,
                showLabel = false,
            )
        }
    }
}

/** The strip under the dock: flick it up, or tap it, to open the drawer. */
@Composable
private fun DrawerHandle(state: LauncherState) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -6f) state.openDrawer()
                }
            }
            .clickable { state.openDrawer() }
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(top = 12.dp, bottom = 10.dp),
    ) {
        Box(
            Modifier
                .width(64.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(Skin.line)
        )
        Spacer(Modifier.height(8.dp))
        Caption("ALL APPS")
    }
}
