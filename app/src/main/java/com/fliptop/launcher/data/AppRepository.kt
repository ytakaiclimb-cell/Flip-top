package com.fliptop.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.text.Collator
import java.util.Locale

/** One launchable activity on the device. [key] is what a layout stores. */
data class AppEntry(
    val label: String,
    val packageName: String,
    val className: String,
) {
    val key: String get() = "$packageName/$className"
}

/** Reads the installed apps, caches their icons, and starts them. */
class AppRepository(private val context: Context) {

    private var cached: List<AppEntry>? = null
    private val byKey = HashMap<String, AppEntry>()
    private val iconCache = HashMap<String, ImageBitmap?>()

    fun apps(): List<AppEntry> = cached ?: load().also { loaded ->
        cached = loaded
        byKey.clear()
        loaded.forEach { byKey[it.key] = it }
    }

    /** Re-reads the package list, e.g. after an install or an uninstall. */
    fun refresh() {
        cached = null
        iconCache.clear()
    }

    private fun load(): List<AppEntry> {
        val pm = context.packageManager
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val collator = Collator.getInstance(Locale.JAPAN)
        return pm.queryIntentActivities(main, 0)
            .mapNotNull { resolved ->
                val activity = resolved.activityInfo ?: return@mapNotNull null
                if (activity.packageName == context.packageName) return@mapNotNull null
                AppEntry(
                    label = resolved.loadLabel(pm).toString(),
                    packageName = activity.packageName,
                    className = activity.name,
                )
            }
            .distinctBy { it.key }
            .sortedWith(Comparator { a, b -> collator.compare(a.label, b.label) })
    }

    /**
     * Re-reads the package list and reports whether it changed, so a resume
     * after an install or an uninstall does not throw away the icon cache.
     */
    fun syncInstalled(): Boolean {
        val fresh = load()
        val current = cached
        if (current != null && current.map { it.key } == fresh.map { it.key }) return false
        cached = fresh
        byKey.clear()
        fresh.forEach { byKey[it.key] = it }
        iconCache.keys.retainAll(byKey.keys)
        return true
    }

    fun byKey(key: String?): AppEntry? {
        if (key == null) return null
        apps()
        return byKey[key]
    }

    /** The first installed app among [packages], in the order given. */
    fun byPackage(vararg packages: String): AppEntry? {
        val loaded = apps()
        for (name in packages) {
            loaded.firstOrNull { it.packageName == name }?.let { return it }
        }
        return null
    }

    /** Whatever activity handles [intent], looked up in the launchable list. */
    fun resolving(intent: Intent): AppEntry? {
        val resolved = context.packageManager.queryIntentActivities(intent, 0)
            .firstOrNull { it.activityInfo != null && it.activityInfo.packageName != "android" }
            ?: return null
        return byPackage(resolved.activityInfo.packageName)
    }

    fun icon(entry: AppEntry): ImageBitmap? = iconCache.getOrPut(entry.key) {
        runCatching {
            context.packageManager
                .getActivityIcon(ComponentName(entry.packageName, entry.className))
                .toImageBitmap(ICON_PX)
        }.getOrNull()
    }

    fun launch(entry: AppEntry) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(entry.packageName, entry.className))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        runCatching { context.startActivity(intent) }
    }

    fun launch(key: String?) {
        byKey(key)?.let { launch(it) }
    }

    /** The system "App info" page for [entry]. */
    fun openAppInfo(entry: AppEntry) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.fromParts("package", entry.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun requestUninstall(entry: AppEntry) {
        val intent = Intent(Intent.ACTION_DELETE)
            .setData(Uri.fromParts("package", entry.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /** Settings > Apps > Default apps, where FLIP TOP is set as the home app. */
    fun openHomeSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private companion object {
        const val ICON_PX = 168
    }
}

private fun Drawable.toImageBitmap(sizePx: Int): ImageBitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    setBounds(0, 0, sizePx, sizePx)
    draw(Canvas(bitmap))
    return bitmap.asImageBitmap()
}
