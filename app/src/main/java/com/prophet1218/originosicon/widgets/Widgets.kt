package com.prophet1218.originosicon.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.widget.RemoteViews
import androidx.annotation.StringRes
import com.prophet1218.originosicon.App
import com.prophet1218.originosicon.R
import com.prophet1218.originosicon.icons.AppRepository

enum class WidgetStyle(@StringRes val title: Int, val background: Int) {
    MATERIAL_YOU(R.string.widget_style_you, R.drawable.widget_bg_you),
    GLASS(R.string.widget_style_glass, R.drawable.widget_bg_glass),
    AMOLED(R.string.widget_style_amoled, R.drawable.widget_bg_amoled),
}

/** Shared helpers for the home-screen widgets. */
object WidgetKit {

    val clockProviders = listOf(
        ClockDateWidgetProvider::class.java,
        CalendarWidgetProvider::class.java,
        AnalogClockWidgetProvider::class.java,
        DigitalClockWidgetProvider::class.java,
    )

    /** Applies background + text colours of the selected style to the given text views. */
    fun style(context: Context, rv: RemoteViews, textIds: List<Int>, secondaryIds: List<Int> = emptyList()) {
        val style = App.instance.prefs.widgetStyle
        rv.setInt(R.id.widget_root, "setBackgroundResource", style.background)
        if (style == WidgetStyle.MATERIAL_YOU) {
            textIds.forEach { rv.setColorStateList(it, "setTextColor", R.color.widget_text_you) }
            secondaryIds.forEach { rv.setColorStateList(it, "setTextColor", R.color.widget_text_secondary_you) }
        } else {
            textIds.forEach { rv.setTextColor(it, Color.WHITE) }
            secondaryIds.forEach { rv.setTextColor(it, 0xCCFFFFFF.toInt()) }
        }
    }

    fun activityIntent(context: Context, requestCode: Int, intent: Intent): PendingIntent =
        PendingIntent.getActivity(
            context, requestCode, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    fun clockIntent(context: Context) = activityIntent(context, 1, Intent(AlarmClock.ACTION_SHOW_ALARMS))

    fun calendarIntent(context: Context): PendingIntent {
        val uri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
            .appendPath(System.currentTimeMillis().toString()).build()
        return activityIntent(context, 2, Intent(Intent.ACTION_VIEW, uri))
    }

    /** Re-renders every widget of this app (after a style / icon change). */
    fun updateAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        (clockProviders + IconWidgetProvider::class.java).forEach { cls ->
            val ids = mgr.getAppWidgetIds(ComponentName(context, cls))
            if (ids.isNotEmpty()) {
                context.sendBroadcast(
                    Intent(context, cls)
                        .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids),
                )
            }
        }
    }

    /** Asks the launcher to place a widget. Returns false if the launcher can't. */
    fun requestPin(context: Context, cls: Class<out AppWidgetProvider>): Boolean {
        val mgr = AppWidgetManager.getInstance(context)
        if (!mgr.isRequestPinAppWidgetSupported) return false
        return mgr.requestPinAppWidget(ComponentName(context, cls), null, null)
    }

    /** Builds the RemoteViews of a widget class (also used for in-app previews). */
    fun build(context: Context, cls: Class<*>, widgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID): RemoteViews =
        when (cls) {
            ClockDateWidgetProvider::class.java -> ClockDateWidgetProvider.views(context)
            CalendarWidgetProvider::class.java -> CalendarWidgetProvider.views(context)
            AnalogClockWidgetProvider::class.java -> AnalogClockWidgetProvider.views(context)
            DigitalClockWidgetProvider::class.java -> DigitalClockWidgetProvider.views(context)
            else -> IconWidgetProvider.views(context, widgetId)
        }
}

abstract class SimpleWidgetProvider : AppWidgetProvider() {
    abstract fun create(context: Context, widgetId: Int): RemoteViews

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, create(context, it)) }
    }
}

/** 4×2 — time with the date underneath. */
class ClockDateWidgetProvider : SimpleWidgetProvider() {
    override fun create(context: Context, widgetId: Int) = views(context)

    companion object {
        fun views(context: Context) = RemoteViews(context.packageName, R.layout.widget_clock_date).apply {
            WidgetKit.style(context, this, listOf(R.id.clock_time), listOf(R.id.clock_date))
            setOnClickPendingIntent(R.id.widget_root, WidgetKit.clockIntent(context))
        }
    }
}

/** 2×2 — weekday, big day number, month. */
class CalendarWidgetProvider : SimpleWidgetProvider() {
    override fun create(context: Context, widgetId: Int) = views(context)

    companion object {
        fun views(context: Context) = RemoteViews(context.packageName, R.layout.widget_calendar).apply {
            WidgetKit.style(context, this, listOf(R.id.cal_day), listOf(R.id.cal_weekday, R.id.cal_month))
            setOnClickPendingIntent(R.id.widget_root, WidgetKit.calendarIntent(context))
        }
    }
}

/** 2×2 — classic analog clock. */
class AnalogClockWidgetProvider : SimpleWidgetProvider() {
    override fun create(context: Context, widgetId: Int) = views(context)

    companion object {
        fun views(context: Context): RemoteViews {
            val light = App.instance.prefs.widgetStyle != WidgetStyle.MATERIAL_YOU
            val layout = if (light) R.layout.widget_analog_light else R.layout.widget_analog
            return RemoteViews(context.packageName, layout).apply {
                WidgetKit.style(context, this, emptyList())
                setOnClickPendingIntent(R.id.widget_root, WidgetKit.clockIntent(context))
            }
        }
    }
}

/** 2×2 — stacked hours over minutes. */
class DigitalClockWidgetProvider : SimpleWidgetProvider() {
    override fun create(context: Context, widgetId: Int) = views(context)

    companion object {
        fun views(context: Context) = RemoteViews(context.packageName, R.layout.widget_digital).apply {
            WidgetKit.style(context, this, listOf(R.id.digital_hours), listOf(R.id.digital_minutes))
            setOnClickPendingIntent(R.id.widget_root, WidgetKit.clockIntent(context))
        }
    }
}

/** 1×1 — one app icon in the current icon style, no shortcut badge. */
class IconWidgetProvider : SimpleWidgetProvider() {
    override fun create(context: Context, widgetId: Int) = views(context, widgetId)

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { App.instance.prefs.setWidgetApp(it, null) }
    }

    companion object {
        fun views(context: Context, widgetId: Int): RemoteViews {
            val rv = RemoteViews(context.packageName, R.layout.widget_icon)
            val pkg = App.instance.prefs.widgetApp(widgetId)
            val app = pkg?.let { AppRepository.find(context, it) }
            if (app == null) {
                rv.setImageViewResource(R.id.icon_image, R.mipmap.ic_launcher)
                rv.setTextViewText(R.id.icon_label, context.getString(R.string.widget_icon_pick))
                return rv
            }
            rv.setImageViewBitmap(R.id.icon_image, App.instance.iconEngine.render(app))
            rv.setTextViewText(R.id.icon_label, app.label)
            rv.setOnClickPendingIntent(
                R.id.icon_image,
                WidgetKit.activityIntent(context, 1000 + widgetId, app.launchIntent()),
            )
            return rv
        }
    }
}
