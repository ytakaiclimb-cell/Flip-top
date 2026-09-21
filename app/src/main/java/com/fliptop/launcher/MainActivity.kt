package com.fliptop.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.fliptop.launcher.ui.LauncherRoot
import com.fliptop.launcher.ui.LauncherState
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var state: LauncherState

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The launcher is dark in every posture, so the system bars keep light
        // icons and no scrim over the wallpaper.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        state = LauncherState(this)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { state.runTicker() }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { state.fold.track(this@MainActivity) }
        }

        setContent { LauncherRoot(state) }
    }

    override fun onResume() {
        super.onResume()
        state.onResumed()
    }

    /** Pressing HOME while already home backs out of whatever is open. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        state.dismissTop()
    }
}
