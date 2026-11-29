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
    /** All launchable apps, sorted by label. One entry per package (first launcher activity). */
    fun launchableApps(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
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

    fun find(context: Context, pkg: String): AppEntry? = launchableApps(context).firstOrNull { it.packageName == pkg }
}
