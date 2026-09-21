package com.fliptop.launcher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fliptop.launcher.data.AppEntry
import com.fliptop.launcher.data.Slot

/** A tap target that swallows clicks without drawing a ripple. */
@Composable
private fun tapAway(onClick: () -> Unit): Modifier = Modifier.clickable(
    interactionSource = remember { MutableInteractionSource() },
    indication = null,
    onClick = onClick,
)

/**
 * Every installed app, searchable. Used both as the app drawer and as the
 * picker that fills an empty slot.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppSheet(
    state: LauncherState,
    title: String,
    onPick: (AppEntry) -> Unit,
) {
    val results = state.searchResults()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Skin.ink.copy(alpha = 0.97f))
            .then(tapAway { })
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .padding(horizontal = Skin.gutter),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp),
        ) {
            Caption(title, Skin.amber)
            Spacer(Modifier.weight(1f))
            Caption("${results.size}")
            Spacer(Modifier.width(12.dp))
            PillButton("閉じる", tint = Skin.dim, fill = Skin.panel) { state.closeOverlay() }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Skin.panel)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            BasicTextField(
                value = state.query,
                onValueChange = { state.query = it },
                singleLine = true,
                textStyle = TextStyle(color = Skin.text, fontSize = 15.sp),
                cursorBrush = SolidColor(Skin.amber),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (state.query.isEmpty()) {
                            Text("アプリを検索", style = Skin.label(Skin.faint, 15))
                        }
                        inner()
                    }
                },
            )
        }

        Spacer(Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
            items(results, key = { it.key }) { entry ->
                val haptic = LocalHapticFeedback.current
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .combinedClickable(
                            onClick = { onPick(entry) },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                state.showMenu(entry, null)
                            },
                        )
                        .padding(vertical = 6.dp),
                ) {
                    AppGlyph(state, entry, 52.dp)
                    Text(
                        text = entry.label,
                        style = Skin.label(Skin.dim, 11),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

/** The long-press menu for one app. */
@Composable
fun AppMenu(state: LauncherState, entry: AppEntry, slot: Slot?) {
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Skin.ink.copy(alpha = 0.72f))
            .then(tapAway { state.closeOverlay() }),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(tapAway { })
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(Skin.gutter)
                .clip(RoundedCornerShape(24.dp))
                .background(Skin.panel)
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppGlyph(state, entry, 44.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(entry.label, style = Skin.label(Skin.text, 16))
                    Text(
                        text = entry.packageName,
                        style = Skin.label(Skin.faint, 11),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            MenuRow("起動") { state.launch(entry) }
            MenuRow("ホームに追加") { state.addToHome(entry) }
            MenuRow("カバー画面に追加") { state.addToCover(entry) }
            if (slot != null) {
                MenuRow("この位置を空にする", Skin.amber) { state.clear(slot) }
            }
            MenuRow("アプリ情報") {
                state.closeOverlay()
                state.repo.openAppInfo(entry)
            }
            MenuRow("アンインストール", Skin.danger) {
                state.closeOverlay()
                state.repo.requestUninstall(entry)
            }
        }
    }
}

@Composable
private fun MenuRow(label: String, tint: Color = Skin.text, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 6.dp),
    ) {
        Text(label, style = Skin.label(tint, 15))
    }
}

/** The bar that appears while the home screen is being rearranged. */
@Composable
fun EditBar(state: LauncherState, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Skin.panelHigh)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Caption(
            if (state.held == null) "アイコンをタップして持ち上げ、行き先をタップ"
            else "行き先のマスをタップすると入れ替わります",
            if (state.held == null) Skin.dim else Skin.amber,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("ページ追加", fill = Skin.panel) { state.addPage() }
            PillButton("ページ削除", fill = Skin.panel, tint = Skin.danger) {
                state.removePage(state.homePage)
            }
            PillButton("初期化", fill = Skin.panel, tint = Skin.danger) { state.resetLayout() }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("ホームアプリ設定", fill = Skin.panel) { state.repo.openHomeSettings() }
            PillButton("完了", fill = Skin.amber, tint = Skin.ink) { state.toggleEdit() }
        }
    }
}
