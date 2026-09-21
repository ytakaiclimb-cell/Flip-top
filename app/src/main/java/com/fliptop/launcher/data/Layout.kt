package com.fliptop.launcher.data

import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject

/** The inner screen home grid. */
const val HOME_COLUMNS = 4
const val HOME_ROWS = 5
const val HOME_SLOTS = HOME_COLUMNS * HOME_ROWS

/** The row that sits above the gesture bar on the inner screen. */
const val DOCK_SLOTS = 5

/** The cover screen keeps two pages of six big tiles. */
const val COVER_COLUMNS = 3
const val COVER_ROWS = 2
const val COVER_PAGE_SLOTS = COVER_COLUMNS * COVER_ROWS
const val COVER_PAGES = 2
const val COVER_SLOTS = COVER_PAGE_SLOTS * COVER_PAGES

/** Flex mode puts eight tiles on the lower half. */
const val FLEX_COLUMNS = 4
const val FLEX_SLOTS = 8

/**
 * Where a single app sits. Every zone is a flat list of nullable keys, so one
 * pair of accessors moves apps anywhere, including between zones.
 */
sealed interface Slot {
    val index: Int

    data class Home(val page: Int, override val index: Int) : Slot
    data class Dock(override val index: Int) : Slot
    data class Cover(override val index: Int) : Slot
    data class Flex(override val index: Int) : Slot
}

/**
 * Everything the launcher remembers. Each posture keeps its own arrangement:
 * the cover screen is not a squeezed copy of the inner screen.
 */
data class Layout(
    val pages: List<List<String?>>,
    val dock: List<String?>,
    val cover: List<String?>,
    val flex: List<String?>,
) {

    operator fun get(slot: Slot): String? = when (slot) {
        is Slot.Home -> pages.getOrNull(slot.page)?.getOrNull(slot.index)
        is Slot.Dock -> dock.getOrNull(slot.index)
        is Slot.Cover -> cover.getOrNull(slot.index)
        is Slot.Flex -> flex.getOrNull(slot.index)
    }

    fun with(slot: Slot, key: String?): Layout = when (slot) {
        is Slot.Home -> {
            val page = pages.getOrNull(slot.page) ?: return this
            copy(pages = pages.replaced(slot.page, page.replaced(slot.index, key)))
        }
        is Slot.Dock -> copy(dock = dock.replaced(slot.index, key))
        is Slot.Cover -> copy(cover = cover.replaced(slot.index, key))
        is Slot.Flex -> copy(flex = flex.replaced(slot.index, key))
    }

    fun swapped(a: Slot, b: Slot): Layout {
        if (a == b) return this
        val first = this[a]
        val second = this[b]
        return with(a, second).with(b, first)
    }

    /** Drops [key] wherever it appears, used when an app is uninstalled. */
    fun without(key: String): Layout = Layout(
        pages = pages.map { page -> page.map { if (it == key) null else it } },
        dock = dock.map { if (it == key) null else it },
        cover = cover.map { if (it == key) null else it },
        flex = flex.map { if (it == key) null else it },
    )

    /** Puts [key] in the first free slot of the page it is added to. */
    fun addedToFirstFree(key: String): Layout {
        pages.forEachIndexed { pageIndex, page ->
            val free = page.indexOfFirst { it == null }
            if (free >= 0) return with(Slot.Home(pageIndex, free), key)
        }
        val fresh = blank(HOME_SLOTS).replaced(0, key)
        return copy(pages = pages + listOf(fresh))
    }

    fun withPageAdded(): Layout = copy(pages = pages + listOf(blank(HOME_SLOTS)))

    fun withPageRemoved(page: Int): Layout {
        if (pages.size <= 1 || page !in pages.indices) return this
        return copy(pages = pages.filterIndexed { index, _ -> index != page })
    }

    /** Every app key the layout mentions, in any zone. */
    fun keys(): Set<String> {
        val all = LinkedHashSet<String>()
        pages.forEach { page -> page.forEach { key -> key?.let(all::add) } }
        listOf(dock, cover, flex).forEach { zone -> zone.forEach { key -> key?.let(all::add) } }
        return all
    }

    fun toJson(): String {
        val root = JSONObject()
        val pageArray = JSONArray()
        pages.forEach { pageArray.put(it.toJsonArray()) }
        root.put("pages", pageArray)
        root.put("dock", dock.toJsonArray())
        root.put("cover", cover.toJsonArray())
        root.put("flex", flex.toJsonArray())
        return root.toString()
    }
}

private fun List<String?>.toJsonArray(): JSONArray {
    val array = JSONArray()
    forEach { array.put(it ?: JSONObject.NULL) }
    return array
}

private fun <T> List<T>.replaced(index: Int, value: T): List<T> {
    if (index !in indices) return this
    val copy = toMutableList()
    copy[index] = value
    return copy
}

private fun blank(size: Int): List<String?> = List(size) { null }

/** Pads or trims a stored list so a layout written by an older build still loads. */
private fun List<String?>.fitted(size: Int): List<String?> =
    if (this.size == size) this else List(size) { getOrNull(it) }

fun layoutFromJson(raw: String): Layout? = runCatching {
    val root = JSONObject(raw)
    val pages = root.optJSONArray("pages")?.let { array ->
        (0 until array.length()).map { array.getJSONArray(it).toKeyList().fitted(HOME_SLOTS) }
    }.orEmpty().ifEmpty { listOf(blank(HOME_SLOTS)) }
    Layout(
        pages = pages,
        dock = root.optJSONArray("dock").toKeyList().fitted(DOCK_SLOTS),
        cover = root.optJSONArray("cover").toKeyList().fitted(COVER_SLOTS),
        flex = root.optJSONArray("flex").toKeyList().fitted(FLEX_SLOTS),
    )
}.getOrNull()

private fun JSONArray?.toKeyList(): List<String?> {
    if (this == null) return emptyList()
    return (0 until length()).map { index ->
        if (isNull(index)) null else optString(index).takeIf { it.isNotEmpty() }
    }
}

/**
 * What a fresh install shows: the everyday apps on the cover screen and in the
 * dock, and every installed app laid out across the inner screen pages.
 */
fun defaultLayout(repository: AppRepository): Layout {
    val apps = repository.apps()
    val phone = repository.resolving(Intent(Intent.ACTION_DIAL))
    val camera = repository.resolving(Intent("android.media.action.STILL_IMAGE_CAMERA"))
    val browser = repository.resolving(
        Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://example.com"))
    )
    val messages = repository.byPackage(
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging",
    )
    val music = repository.byPackage(
        "com.spotify.music",
        "com.google.android.apps.youtube.music",
        "com.sec.android.app.music",
    )
    val maps = repository.byPackage(
        "com.google.android.apps.maps",
        "jp.co.yahoo.android.apps.map",
    )
    val wallet = repository.byPackage(
        "com.google.android.apps.walletnfcrel",
        "jp.edy.edyapp",
        "com.osaifu.keitai",
    )
    val settings = repository.byPackage("com.android.settings")

    // Anything the lookups miss falls back to the installed list, in order, so
    // the first run is never a screen of empty tiles.
    val used = LinkedHashSet<String>()
    fun take(vararg candidates: AppEntry?): String? {
        candidates.filterNotNull().forEach { if (used.add(it.key)) return it.key }
        apps.forEach { if (used.add(it.key)) return it.key }
        return null
    }

    val coverKeys = listOf(
        take(phone), take(messages), take(camera),
        take(music), take(maps), take(wallet),
    ) + List(COVER_SLOTS - COVER_PAGE_SLOTS) { null }

    val dockKeys = List(DOCK_SLOTS) { index ->
        when (index) {
            0 -> phone?.key
            1 -> messages?.key
            2 -> browser?.key
            3 -> camera?.key
            else -> settings?.key
        }
    }

    val flexKeys = List(FLEX_SLOTS) { index -> coverKeys.getOrNull(index) }
        .toMutableList()
        .also {
            it[6] = settings?.key ?: it[6]
            it[7] = browser?.key ?: it[7]
        }

    val pages = apps.map { it.key }
        .chunked(HOME_SLOTS)
        .map { chunk -> List(HOME_SLOTS) { chunk.getOrNull(it) } }
        .ifEmpty { listOf(blank(HOME_SLOTS)) }

    return Layout(pages = pages, dock = dockKeys, cover = coverKeys, flex = flexKeys)
}
