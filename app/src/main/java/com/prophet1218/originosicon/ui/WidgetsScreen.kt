package com.prophet1218.originosicon.ui

import android.appwidget.AppWidgetProvider
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.prophet1218.originosicon.App
import com.prophet1218.originosicon.R
import com.prophet1218.originosicon.widgets.AnalogClockWidgetProvider
import com.prophet1218.originosicon.widgets.CalendarWidgetProvider
import com.prophet1218.originosicon.widgets.ClockDateWidgetProvider
import com.prophet1218.originosicon.widgets.DigitalClockWidgetProvider
import com.prophet1218.originosicon.widgets.IconWidgetProvider
import com.prophet1218.originosicon.widgets.WidgetKit
import com.prophet1218.originosicon.widgets.WidgetStyle

private class WidgetDef(
    val cls: Class<out AppWidgetProvider>,
    val name: Int,
    val desc: Int,
    val width: Dp,
    val height: Dp,
    val preview: Boolean = true,
)

@Composable
fun WidgetsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = App.instance.prefs
    var style by remember { mutableStateOf(prefs.widgetStyle) }

    val defs = listOf(
        WidgetDef(ClockDateWidgetProvider::class.java, R.string.widget_clock_date_name, R.string.widget_clock_date_desc, 320.dp, 150.dp),
        WidgetDef(CalendarWidgetProvider::class.java, R.string.widget_calendar_name, R.string.widget_calendar_desc, 160.dp, 160.dp),
        WidgetDef(AnalogClockWidgetProvider::class.java, R.string.widget_analog_name, R.string.widget_analog_desc, 160.dp, 160.dp),
        WidgetDef(DigitalClockWidgetProvider::class.java, R.string.widget_digital_name, R.string.widget_digital_desc, 160.dp, 160.dp),
        WidgetDef(IconWidgetProvider::class.java, R.string.widget_icon_name, R.string.widget_icon_desc, 80.dp, 80.dp, preview = false),
    )

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Text(
            stringResource(R.string.widgets_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
        )
        Text(
            stringResource(R.string.widget_style),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp),
        )
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WidgetStyle.entries.forEach { s ->
                FilterChip(
                    selected = s == style,
                    onClick = {
                        style = s
                        prefs.widgetStyle = s
                        WidgetKit.updateAll(context)
                    },
                    label = { Text(stringResource(s.title)) },
                )
            }
        }

        defs.forEach { d ->
            SectionCard(stringResource(d.name), stringResource(d.desc)) {
                if (d.preview) {
                    // Real RemoteViews preview, re-inflated when the style changes.
                    key(style) {
                        AndroidView(
                            factory = { ctx ->
                                FrameLayout(ctx).apply {
                                    val rv = WidgetKit.build(ctx, d.cls)
                                    addView(rv.apply(ctx, this))
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(d.width)
                                .height(d.height),
                        )
                    }
                }
                FilledTonalButton(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    onClick = {
                        if (!WidgetKit.requestPin(context, d.cls)) {
                            Toast.makeText(context, R.string.widget_pin_manual, Toast.LENGTH_LONG).show()
                        }
                    },
                ) { Text(stringResource(R.string.add_to_home)) }
            }
        }
    }
}
