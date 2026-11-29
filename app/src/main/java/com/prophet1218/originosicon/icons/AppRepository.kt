package com.prophet1218.originosicon.icons

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

data class AppEntry(
    val packageName: String,
    val component: ComponentName,
    val label: String,
) {
    /** Stable id: one app can have several launcher entries (e.g. Phone + Contacts). */
    val id: String get() = component.flattenToShortString()

    fun loadIcon(context: Context): Drawable = try {
        context.packageManager.getActivityIcon(component)
    } catch (e: PackageManager.NameNotFoundException) {
        context.packageManager.defaultActivityIcon
    }

    fun launchIntent(): Intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setComponent(component)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
}

object AppRepository {
    /** Every launcher entry on the phone (system apps included), sorted by label. */
    fun launchableApps(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName + "/" + it.activityInfo.name }
            .map {
                AppEntry(
                    packageName = it.activityInfo.packageName,
                    component = ComponentName(it.activityInfo.packageName, it.activityInfo.name),
                    label = it.loadLabel(pm).toString(),
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun find(context: Context, id: String): AppEntry? {
        val all = launchableApps(context)
        return all.firstOrNull { it.id == id } ?: all.firstOrNull { it.packageName == id }
    }
}

/**
 * OriginOS looks icons up by several names for its own apps (vivo, AOSP and older BBK
 * package names). Writing the icon under every alias makes system apps pick it up too.
 */
object VivoAliases {
    private val FAMILIES: List<List<String>> = listOf(
        listOf("com.android.calendar", "com.bbk.calendar", "com.vivo.calendar"),
        listOf("com.vivo.camera", "com.android.camera"),
        listOf("com.vivo.clock", "com.android.deskclock", "com.android.BBKClock", "com.BBK.Crontab"),
        listOf("com.android.calculator2", "com.android.bbkcalculator", "com.vivo.calculator"),
        listOf("com.android.fileexplorer", "com.android.filemanager", "com.vivo.filemanager"),
        listOf("com.android.gallery3d", "com.vivo.gallery"),
        listOf("com.vivo.dialer", "com.android.dialer", "com.android.incallui", "com.android.contacts.activities.TwelveKeyDialer"),
        listOf("com.android.contacts", "com.vivo.simcontacts"),
        listOf("com.android.mms", "com.vivo.message"),
        listOf("com.android.browser", "com.vivo.browser"),
        listOf("com.vivo.email", "com.android.email"),
        listOf("com.android.notes", "com.vivo.notes"),
        listOf("com.vivo.weather.provider", "com.vivo.weather"),
        listOf("com.android.fmradio", "com.vivo.FMRadio"),
        listOf("com.vivo.soundrecorder", "com.android.soundrecorder", "com.android.BBKSoundRecorder"),
        listOf("com.android.compass", "com.vivo.compass"),
        listOf("com.android.settings", "com.vivo.settings"),
        listOf("com.android.bbkmusic", "com.vivo.music"),
        listOf("com.android.VideoPlayer", "com.vivo.video"),
        listOf("com.vivo.appstore", "com.bbk.appstore"),
        listOf("com.vivo.theme", "com.bbk.theme"),
        listOf("com.vivo.imanager", "com.iqoo.secure"),
        listOf("com.vivo.scanner"),
        listOf("com.vivo.space"),
        listOf("com.vivo.Tips"),
        listOf("com.vivo.health"),
        listOf("com.vivo.wallet"),
        listOf("com.vivo.easyshare"),
        listOf("com.vivo.remotecontrol", "com.vivo.smartremote"),
        listOf("com.vivo.vhome"),
        listOf("com.vivo.symmetry"),
        listOf("com.vivo.ai.copilot"),
        listOf("com.vivo.game", "com.vivo.minigamecenter"),
        listOf("com.bbk.cloud"),
        listOf("com.vivo.feedback", "com.bbk.iqoo.feedback"),
        listOf("com.vivo.childrenmode"),
        listOf("com.vivo.translator"),
        listOf("com.vivo.walkietalkie"),
        listOf("com.vivo.vivotws"),
        listOf("com.android.bbk.lockscreen", "com.android.bbk.lockscreen3"),
    )

    private val byName: Map<String, List<String>> = buildMap {
        FAMILIES.forEach { fam -> fam.forEach { put(it, fam) } }
    }

    /**
     * File names (without .png) this launcher entry should be saved under in an OriginOS icon theme.
     */
    fun iconNames(app: AppEntry): List<String> {
        val pkg = app.packageName
        val cls = app.component.className
        val names = linkedSetOf("$pkg#$cls")
        if (cls.startsWith("$pkg.")) names += "$pkg#${cls.removePrefix(pkg)}"
        // The class itself can be a family key (e.g. the Phone activity inside the Contacts app).
        val fam = byName[cls] ?: byName[pkg]
        fam?.forEach { alias ->
            names += alias
            if (alias.contains('.') && byName[cls] != null) names += "$pkg#$alias"
        }
        if (byName[cls] == null) names += pkg
        return names.toList()
    }
}
