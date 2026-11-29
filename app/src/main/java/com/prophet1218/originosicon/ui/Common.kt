package com.prophet1218.originosicon.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.prophet1218.originosicon.App
import com.prophet1218.originosicon.icons.AppEntry
import com.prophet1218.originosicon.icons.IconStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Renders an app icon off the main thread. Re-renders when any of the keys change. */
@Composable
fun StyledAppIcon(
    app: AppEntry,
    style: IconStyle,
    scale: Int,
    pack: String?,
    version: Int,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
) {
    val bitmap by produceState<Bitmap?>(null, app.packageName, style, scale, pack, version) {
        value = withContext(Dispatchers.Default) {
            runCatching { App.instance.iconEngine.render(app, style, scale, pack) }.getOrNull()
        }
    }
    Box(modifier.size(size)) {
        bitmap?.let { Image(it.asImageBitmap(), contentDescription = app.label, modifier = Modifier.size(size)) }
    }
}

@Composable
fun SectionCard(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                )
            }
            content()
        }
    }
}
