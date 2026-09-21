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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fliptop.launcher.data.COVER_COLUMNS
import com.fliptop.launcher.data.COVER_PAGES
import com.fliptop.launcher.data.COVER_ROWS

/**
 * The 4.1" cover screen. Six plated tiles a thumb can hit without looking,
 * over two pages, with the clock filling the top of the lid.
 */
@Composable
fun CoverHome(state: LauncherState) {
    val pagerState = rememberPagerState(initialPage = state.coverPage) { COVER_PAGES }

    LaunchedEffect(pagerState.currentPage) { state.coverPage = pagerState.currentPage }
    LaunchedEffect(state.coverPage) {
        if (state.coverPage != pagerState.currentPage) pagerState.animateScrollToPage(state.coverPage)
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        val tile = ((maxWidth - 20.dp) / COVER_COLUMNS) * 0.84f

        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(onLongPress = { state.startEditing() })
                    }
                    .padding(start = 4.dp, top = 4.dp, bottom = 10.dp)
            ) {
                ClockBlock(state, size = 56)
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) { page ->
                CoverGrid(state, page, tile)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
            ) {
                PageDots(COVER_PAGES, pagerState.currentPage)
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Skin.panel)
                        .clickable { state.openDrawer() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Caption("ALL APPS", Skin.dim)
                }
            }
        }
    }
}

@Composable
private fun CoverGrid(state: LauncherState, page: Int, tile: Dp) {
    Column(
        verticalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier.fillMaxSize(),
    ) {
        repeat(COVER_ROWS) { row ->
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                repeat(COVER_COLUMNS) { column ->
                    AppTile(
                        state = state,
                        slot = state.coverSlot(page, row * COVER_COLUMNS + column),
                        size = tile,
                        style = TileStyle.PLATE,
                        labelSize = 10,
                    )
                }
            }
        }
    }
}
