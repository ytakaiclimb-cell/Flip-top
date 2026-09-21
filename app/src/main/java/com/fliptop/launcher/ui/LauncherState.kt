package com.fliptop.launcher.ui

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.fliptop.launcher.data.AppEntry
import com.fliptop.launcher.data.AppRepository
import com.fliptop.launcher.data.COVER_PAGE_SLOTS
import com.fliptop.launcher.data.Layout
import com.fliptop.launcher.data.LayoutStore
import com.fliptop.launcher.data.Slot
import com.fliptop.launcher.data.defaultLayout
import com.fliptop.launcher.device.FoldTracker
import kotlinx.coroutines.delay

/** What is drawn on top of the home screen, if anything. */
sealed interface Overlay {
    data object None : Overlay

    /** The searchable list of every installed app. */
    data object Drawer : Overlay

    /** The long-press menu for one app. */
    data class Menu(val entry: AppEntry, val slot: Slot?) : Overlay

    /** Choosing which app goes into an empty slot. */
    data class Picker(val slot: Slot) : Overlay
}

/** Everything the three home screens read and write. */
class LauncherState(private val activity: ComponentActivity) {

    val repo = AppRepository(activity)
    private val store = LayoutStore(activity)
    val fold = FoldTracker()

    var layout by mutableStateOf(store.load() ?: defaultLayout(repo).also(store::save))
        private set

    var now by mutableStateOf(System.currentTimeMillis())
        private set

    /** Battery level 0..100, or -1 before the first reading. */
    var batteryPercent by mutableStateOf(-1)
        private set

    var charging by mutableStateOf(false)
        private set

    var overlay by mutableStateOf<Overlay>(Overlay.None)
        private set

    var editing by mutableStateOf(false)
        private set

    /** The slot lifted in edit mode; the next slot tapped swaps with it. */
    var held by mutableStateOf<Slot?>(null)
        private set

    var homePage by mutableStateOf(0)
    var coverPage by mutableStateOf(0)
    var query by mutableStateOf("")

    // ---- clock and battery -------------------------------------------------

    suspend fun runTicker() {
        var tick = 0
        while (true) {
            now = System.currentTimeMillis()
            if (tick % 15 == 0) readBattery()
            tick++
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }

    private fun readBattery() {
        val status = activity.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return
        val level = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level >= 0 && scale > 0) batteryPercent = level * 100 / scale
        charging = when (status.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
            BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_STATUS_FULL -> true
            else -> false
        }
    }

    // ---- layout ------------------------------------------------------------

    private fun update(next: Layout) {
        layout = next
        store.save(next)
    }

    fun entryAt(slot: Slot): AppEntry? = repo.byKey(layout[slot])

    fun coverSlot(page: Int, index: Int): Slot.Cover = Slot.Cover(page * COVER_PAGE_SLOTS + index)

    /** A tap: swap in edit mode, otherwise start the app or fill the slot. */
    fun tap(slot: Slot) {
        if (editing) {
            val lifted = held
            when {
                lifted == null -> held = slot
                lifted == slot -> held = null
                else -> {
                    update(layout.swapped(lifted, slot))
                    held = null
                }
            }
            return
        }
        val entry = entryAt(slot)
        if (entry != null) repo.launch(entry) else overlay = Overlay.Picker(slot)
    }

    /** Long press: the app menu on a filled slot, edit mode on an empty one. */
    fun longPress(slot: Slot) {
        val entry = entryAt(slot)
        if (entry == null) startEditing() else overlay = Overlay.Menu(entry, slot)
    }

    fun showMenu(entry: AppEntry, slot: Slot?) {
        overlay = Overlay.Menu(entry, slot)
    }

    fun launch(entry: AppEntry) {
        overlay = Overlay.None
        query = ""
        repo.launch(entry)
    }

    fun assign(slot: Slot, entry: AppEntry) {
        update(layout.with(slot, entry.key))
        overlay = Overlay.None
        query = ""
    }

    fun clear(slot: Slot) {
        update(layout.with(slot, null))
        overlay = Overlay.None
        held = null
    }

    fun addToHome(entry: AppEntry) {
        update(layout.addedToFirstFree(entry.key))
        overlay = Overlay.None
    }

    /** Puts [entry] in the first free cover tile, or the last one if all are full. */
    fun addToCover(entry: AppEntry) {
        val free = layout.cover.indexOfFirst { it == null }
        val index = if (free >= 0) free else layout.cover.lastIndex
        update(layout.with(Slot.Cover(index), entry.key))
        overlay = Overlay.None
    }

    fun addPage() {
        update(layout.withPageAdded())
        homePage = layout.pages.lastIndex
    }

    fun removePage(page: Int) {
        val next = layout.withPageRemoved(page)
        if (next === layout) return
        update(next)
        homePage = homePage.coerceIn(0, next.pages.lastIndex)
    }

    fun resetLayout() {
        repo.refresh()
        store.clear()
        update(defaultLayout(repo))
        homePage = 0
        coverPage = 0
        editing = false
        held = null
        overlay = Overlay.None
    }

    // ---- modes and overlays ------------------------------------------------

    fun toggleEdit() {
        editing = !editing
        held = null
        overlay = Overlay.None
    }

    fun startEditing() {
        editing = true
        held = null
        overlay = Overlay.None
    }

    fun openDrawer() {
        query = ""
        overlay = Overlay.Drawer
    }

    fun closeOverlay() {
        overlay = Overlay.None
        query = ""
    }

    /** True when something was dismissed, so BACK and HOME know to stop there. */
    fun dismissTop(): Boolean {
        if (overlay != Overlay.None) {
            closeOverlay()
            return true
        }
        if (editing) {
            editing = false
            held = null
            return true
        }
        if (homePage != 0 || coverPage != 0) {
            homePage = 0
            coverPage = 0
            return true
        }
        return false
    }

    // ---- lifecycle ---------------------------------------------------------

    /**
     * Apps installed while the launcher was in the background land on the first
     * free home slot; uninstalled ones leave their slots empty.
     */
    fun onResumed() {
        if (!repo.syncInstalled()) return
        val installed = repo.apps().map { it.key }.toSet()
        val known = layout.keys()
        var next = layout
        (known - installed).forEach { next = next.without(it) }
        (installed - known).forEach { next = next.addedToFirstFree(it) }
        if (next != layout) update(next)
    }

    fun searchResults(): List<AppEntry> {
        val needle = query.trim()
        if (needle.isEmpty()) return repo.apps()
        return repo.apps().filter { it.label.contains(needle, ignoreCase = true) }
    }

    fun context(): Context = activity
}
