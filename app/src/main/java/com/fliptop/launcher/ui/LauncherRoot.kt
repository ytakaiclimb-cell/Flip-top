package com.fliptop.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.fliptop.launcher.device.Posture
import com.fliptop.launcher.device.postureFor

/**
 * Picks the home screen for the current posture and hangs the overlays on top.
 * The window is redrawn, not restarted, when the phone is opened or closed, so
 * the three screens are three layouts over one piece of state.
 */
@Composable
fun LauncherRoot(state: LauncherState) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Skin.amber,
            onPrimary = Skin.ink,
            background = Skin.ink,
            onBackground = Skin.text,
            surface = Skin.panel,
            onSurface = Skin.text,
        )
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(Skin.ink.copy(alpha = 0.88f))
        ) {
            val posture = postureFor(
                widthDp = maxWidth.value,
                heightDp = maxHeight.value,
                halfOpened = state.fold.halfOpened,
            )

            when (posture) {
                Posture.COVER -> CoverHome(state)
                Posture.FLEX -> FlexHome(state)
                Posture.OPEN -> OpenHome(state)
            }

            if (state.editing) {
                Box(Modifier.align(Alignment.BottomCenter)) { EditBar(state) }
            }

            when (val overlay = state.overlay) {
                Overlay.None -> Unit
                Overlay.Drawer -> AppSheet(state, "ALL APPS") { state.launch(it) }
                is Overlay.Picker -> AppSheet(state, "SELECT APP") { state.assign(overlay.slot, it) }
                is Overlay.Menu -> AppMenu(state, overlay.entry, overlay.slot)
            }

            // On a home screen there is nothing behind the launcher, so BACK
            // only ever closes what the launcher itself opened.
            BackHandler { state.dismissTop() }
        }
    }
}
