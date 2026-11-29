package com.prophet1218.originosicon.widgets

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.prophet1218.originosicon.App
import com.prophet1218.originosicon.R
import com.prophet1218.originosicon.icons.AppEntry
import com.prophet1218.originosicon.icons.AppRepository
import com.prophet1218.originosicon.ui.AppTheme
import com.prophet1218.originosicon.ui.StyledAppIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lets the user choose which app a 1×1 icon widget opens. */
class IconWidgetConfigureActivity : ComponentActivity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        widgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(Activity.RESULT_CANCELED, resultIntent())
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val prefs = App.instance.prefs

        setContent {
            AppTheme {
                Surface(Modifier.fillMaxSize()) {
                    val apps by produceState<List<AppEntry>?>(null) {
                        value = withContext(Dispatchers.IO) { AppRepository.launchableApps(this@IconWidgetConfigureActivity) }
                    }
                    Column(Modifier.safeDrawingPadding()) {
                        Text(
                            stringResource(R.string.widget_icon_pick),
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.padding(16.dp),
                        )
                        val list = apps
                        if (list == null) {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else {
                            LazyVerticalGrid(columns = GridCells.Adaptive(84.dp)) {
                                items(list, key = { it.packageName }) { app ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable { choose(app) }.padding(8.dp),
                                    ) {
                                        StyledAppIcon(app, prefs.iconStyle, prefs.iconScale, prefs.iconPack, prefs.overrideVersion)
                                        Text(
                                            app.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun choose(app: AppEntry) {
        App.instance.prefs.setWidgetApp(widgetId, app.packageName)
        val mgr = AppWidgetManager.getInstance(this)
        mgr.updateAppWidget(widgetId, IconWidgetProvider.views(this, widgetId))
        setResult(Activity.RESULT_OK, resultIntent())
        finish()
    }

    private fun resultIntent() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
}
