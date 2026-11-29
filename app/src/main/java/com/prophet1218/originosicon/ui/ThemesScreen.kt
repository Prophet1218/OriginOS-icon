package com.prophet1218.originosicon.ui

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.prophet1218.originosicon.App
import com.prophet1218.originosicon.R
import com.prophet1218.originosicon.fonts.FontTools
import com.prophet1218.originosicon.icons.AppRepository
import com.prophet1218.originosicon.themes.Itz
import com.prophet1218.originosicon.themes.ThemeFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ThemesScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var importedUri by remember { mutableStateOf<Uri?>(null) }
    var info by remember { mutableStateOf<Itz.Info?>(null) }

    var title by remember { mutableStateOf("") }
    var wallpaperUri by remember { mutableStateOf<Uri?>(null) }
    var lockUri by remember { mutableStateOf<Uri?>(null) }
    var includeIcons by remember { mutableStateOf(true) }
    var fontFile by remember { mutableStateOf<File?>(null) }
    var busy by remember { mutableStateOf(false) }
    var savedUri by remember { mutableStateOf<Uri?>(null) }

    val itzPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importedUri = uri
            scope.launch {
                info = withContext(Dispatchers.IO) { runCatching { Itz.inspect(context, uri) }.getOrNull() }
                if (info == null) Toast.makeText(context, R.string.itz_unreadable, Toast.LENGTH_LONG).show()
            }
        }
    }
    val wallPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { wallpaperUri = it ?: wallpaperUri }
    val lockPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { lockUri = it ?: lockUri }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { FontTools.import(context, uri) } }
            r.onSuccess { fontFile = it.first }
                .onFailure { Toast.makeText(context, R.string.font_unreadable, Toast.LENGTH_LONG).show() }
        }
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Text(
            stringResource(R.string.themes_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
        )
        Text(
            stringResource(R.string.themes_experimental),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        // ---- Import
        SectionCard(stringResource(R.string.itz_import_title), stringResource(R.string.itz_import_desc)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { itzPicker.launch(arrayOf("*/*")) }) { Text(stringResource(R.string.pick_itz)) }
                OutlinedButton(onClick = {
                    if (!ThemeFiles.launchThemesApp(context)) {
                        Toast.makeText(context, R.string.themes_app_missing, Toast.LENGTH_LONG).show()
                    }
                }) { Text(stringResource(R.string.open_themes_app)) }
            }
            info?.let { i ->
                Column(Modifier.padding(top = 12.dp)) {
                    i.preview?.let {
                        Image(
                            it.asImageBitmap(), null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                        )
                    }
                    Text(i.title ?: stringResource(R.string.unknown), style = MaterialTheme.typography.titleMedium)
                    i.author?.let { Text(stringResource(R.string.itz_author, it), style = MaterialTheme.typography.bodySmall) }
                    Text(
                        stringResource(R.string.itz_summary, i.entryCount, i.iconCount),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    val parts = buildList {
                        if (i.iconCount > 0) add(context.getString(R.string.part_icons))
                        if (i.hasWallpaper) add(context.getString(R.string.part_wallpaper))
                        if (i.hasLockscreen) add(context.getString(R.string.part_lockscreen))
                        if (i.fonts.isNotEmpty()) add(context.getString(R.string.part_font) + " (" + i.fonts.joinToString() + ")")
                    }
                    if (parts.isNotEmpty()) Text(parts.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                    Text(
                        stringResource(R.string.itz_components, i.components.joinToString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        FilledTonalButton(onClick = { importedUri?.let { ThemeFiles.openInThemes(context, it) } }) {
                            Text(stringResource(R.string.open_in_themes))
                        }
                        TextButton(onClick = { importedUri?.let { ThemeFiles.share(context, it) } }) {
                            Text(stringResource(R.string.share))
                        }
                    }
                }
            }
        }

        // ---- Builder
        SectionCard(stringResource(R.string.builder_title), stringResource(R.string.builder_desc)) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.theme_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.include_icons), modifier = Modifier.weight(1f))
                Switch(checked = includeIcons, onCheckedChange = { includeIcons = it })
            }
            PickRow(
                label = stringResource(R.string.home_wallpaper),
                value = if (wallpaperUri != null) stringResource(R.string.chosen) else stringResource(R.string.not_chosen),
                onPick = { wallPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            )
            PickRow(
                label = stringResource(R.string.lock_wallpaper),
                value = if (lockUri != null) stringResource(R.string.chosen) else stringResource(R.string.same_as_home),
                onPick = { lockPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            )
            PickRow(
                label = stringResource(R.string.part_font),
                value = fontFile?.name ?: stringResource(R.string.not_chosen),
                onPick = { fontPicker.launch(arrayOf("*/*")) },
            )
            Button(
                enabled = !busy && (includeIcons || wallpaperUri != null || fontFile != null),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                onClick = {
                    busy = true
                    scope.launch {
                        val name = title.ifBlank { context.getString(R.string.default_theme_name) }
                        val result = withContext(Dispatchers.Default) {
                            runCatching {
                                buildFullTheme(context, name, includeIcons, wallpaperUri, lockUri, fontFile)
                            }
                        }
                        busy = false
                        result.onSuccess { savedUri = it }.onFailure {
                            Toast.makeText(context, context.getString(R.string.error_generic, it.message), Toast.LENGTH_LONG).show()
                        }
                    }
                },
            ) { Text(stringResource(R.string.build_theme)) }
        }
    }

    if (busy) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            title = { Text(stringResource(R.string.exporting)) },
            text = { CircularProgressIndicator() },
        )
    }
    savedUri?.let { SavedFileDialog(it) { savedUri = null } }
}

@Composable
private fun PickRow(label: String, value: String, onPick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label)
            Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        OutlinedButton(onClick = onPick) { Text(stringResource(R.string.choose)) }
    }
}

private fun buildFullTheme(
    context: android.content.Context,
    title: String,
    includeIcons: Boolean,
    wallpaper: Uri?,
    lock: Uri?,
    font: File?,
): Uri {
    val icons = LinkedHashMap<String, Bitmap>()
    if (includeIcons) {
        val engine = App.instance.iconEngine
        AppRepository.launchableApps(context).forEach { a ->
            runCatching {
                val bmp = engine.render(a, size = 192)
                com.prophet1218.originosicon.icons.VivoAliases.iconNames(a).forEach { icons.putIfAbsent(it, bmp) }
            }
        }
    }
    val wall = wallpaper?.let { ThemeFiles.loadBitmap(context, it) }
    val lockBmp = lock?.let { ThemeFiles.loadBitmap(context, it) }
    val preview = wall ?: previewGrid(icons.values.take(24))
    return ThemeFiles.saveToDownloads(context, ThemeFiles.safeFileName(title, "itz")) { out ->
        Itz.write(
            Itz.Kind.FULL_THEME,
            Itz.Content(
                title = title,
                icons = icons,
                wallpaper = wall,
                lockWallpaper = lockBmp,
                fontFile = font,
                preview = preview,
            ),
            out,
        )
    }
}
