package com.prophet1218.originosicon.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import com.prophet1218.originosicon.App
import com.prophet1218.originosicon.R
import com.prophet1218.originosicon.icons.AppEntry
import com.prophet1218.originosicon.icons.AppRepository
import com.prophet1218.originosicon.icons.IconPackInfo
import com.prophet1218.originosicon.icons.IconPackRepository
import com.prophet1218.originosicon.icons.IconStyle
import com.prophet1218.originosicon.themes.Itz
import com.prophet1218.originosicon.themes.ThemeFiles
import com.prophet1218.originosicon.themes.VivoThemeInstaller
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.prophet1218.originosicon.widgets.WidgetKit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun IconsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val app = App.instance
    val prefs = app.prefs
    val scope = rememberCoroutineScope()

    var style by remember { mutableStateOf(prefs.iconStyle) }
    var scale by remember { mutableIntStateOf(prefs.iconScale) }
    var pack by remember { mutableStateOf(prefs.iconPack) }
    var version by remember { mutableIntStateOf(prefs.overrideVersion) }

    val apps by produceState<List<AppEntry>?>(null) {
        value = withContext(Dispatchers.IO) { AppRepository.launchableApps(context) }
    }
    val packs by produceState<List<IconPackInfo>>(emptyList()) {
        value = withContext(Dispatchers.IO) { IconPackRepository.installedPacks(context) }
    }

    var sheetApp by remember { mutableStateOf<AppEntry?>(null) }
    var pickerFor by remember { mutableStateOf<AppEntry?>(null) }
    var selecting by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<AppEntry>() }
    val queue = remember { mutableStateListOf<AppEntry>() }
    var queueIndex by remember { mutableIntStateOf(0) }
    var exporting by remember { mutableStateOf(false) }
    var exportedUri by remember { mutableStateOf<Uri?>(null) }
    var askAccess by remember { mutableStateOf(false) }
    var errorLog by remember { mutableStateOf<String?>(null) }

    fun settingsChanged() {
        version = prefs.overrideVersion
        WidgetKit.updateAll(context)
    }

    fun pin(entry: AppEntry) {
        if (!app.iconEngine.pinShortcut(entry)) {
            Toast.makeText(context, R.string.pin_not_supported, Toast.LENGTH_LONG).show()
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = sheetApp
        if (uri != null && target != null) {
            scope.launch {
                withContext(Dispatchers.IO) {
                    val bmp = ThemeFiles.loadBitmap(context, uri, 512)
                    app.iconEngine.saveCustomImage(target.packageName, bmp)
                }
                settingsChanged()
            }
        }
    }

    val sampleApp = apps?.firstOrNull { it.packageName == "com.android.settings" } ?: apps?.firstOrNull()

    Box(modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(84.dp),
            contentPadding = PaddingValues(bottom = 96.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text(
                        stringResource(R.string.icons_title),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
                    )
                    Text(
                        stringResource(R.string.icons_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                    // Style picker
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(IconStyle.entries) { s ->
                            val isSel = s == style
                            OutlinedCard(
                                onClick = {
                                    style = s; prefs.iconStyle = s; settingsChanged()
                                },
                                border = BorderStroke(
                                    if (isSel) 2.dp else 1.dp,
                                    if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier.width(104.dp),
                            ) {
                                Column(
                                    Modifier.padding(10.dp).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    if (sampleApp != null) {
                                        StyledAppIcon(sampleApp, s, scale, pack, version, size = 52.dp)
                                    } else {
                                        Spacer(Modifier.size(52.dp))
                                    }
                                    Text(
                                        stringResource(s.title),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 2,
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        stringResource(style.description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    // Size
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.icon_size, scale), modifier = Modifier.width(110.dp))
                        Slider(
                            value = scale.toFloat(),
                            onValueChange = { scale = it.toInt() },
                            onValueChangeFinished = { prefs.iconScale = scale; settingsChanged() },
                            valueRange = 85f..130f,
                            steps = 8,
                        )
                    }
                    // Icon pack + actions
                    Row(
                        Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        var open by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(onClick = { open = true }) {
                                Text(
                                    packs.firstOrNull { it.packageName == pack }?.label
                                        ?: stringResource(R.string.icon_pack_none),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.icon_pack_none)) },
                                    onClick = { pack = null; prefs.iconPack = null; open = false; settingsChanged() },
                                )
                                packs.forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text(p.label) },
                                        onClick = { pack = p.packageName; prefs.iconPack = p.packageName; open = false; settingsChanged() },
                                    )
                                }
                                if (packs.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.icon_pack_empty)) },
                                        onClick = { open = false },
                                        enabled = false,
                                    )
                                }
                            }
                        }
                        FilledTonalButton(onClick = {
                            selecting = !selecting
                            if (!selecting) selected.clear()
                        }) {
                            Text(stringResource(if (selecting) R.string.cancel else R.string.select_apps))
                        }
                    }
                    Button(
                        enabled = apps != null && !exporting,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        onClick = {
                            val list = apps ?: return@Button
                            if (!VivoThemeInstaller.hasAllFilesAccess()) {
                                askAccess = true
                                return@Button
                            }
                            exporting = true
                            scope.launch {
                                val log = StringBuilder()
                                val result = runCatching {
                                    val staged = withContext(Dispatchers.Default) { stageForThemes(context, list, style, log) }
                                    VivoThemeInstaller.openIconsPreview(context, staged, log)
                                }
                                exporting = false
                                result.onSuccess {
                                    Toast.makeText(context, R.string.apply_tap_hint, Toast.LENGTH_LONG).show()
                                }.onFailure {
                                    log.appendLine("ERROR: ${it.javaClass.name}: ${it.message}")
                                    it.cause?.let { c -> log.appendLine("cause: ${c.javaClass.name}: ${c.message}") }
                                    errorLog = log.toString()
                                }
                            }
                        },
                    ) { Text(stringResource(R.string.apply_icons)) }
                    Row(Modifier.padding(horizontal = 16.dp)) {
                        TextButton(
                            enabled = apps != null && !exporting,
                            onClick = {
                                val list = apps ?: return@TextButton
                                exporting = true
                                scope.launch {
                                    val result = withContext(Dispatchers.Default) {
                                        runCatching { exportIconTheme(context, list, style) }
                                    }
                                    exporting = false
                                    result.onSuccess { exportedUri = it }.onFailure {
                                        Toast.makeText(context, context.getString(R.string.error_generic, it.message), Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                        ) { Text(stringResource(R.string.export_icon_itz)) }
                    }
                }
            }

            if (apps == null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            items(apps ?: emptyList(), key = { it.packageName }) { entry ->
                val isSel = entry in selected
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .padding(4.dp)
                        .combinedClickable(
                            onClick = {
                                if (selecting) {
                                    if (isSel) selected.remove(entry) else selected.add(entry)
                                } else {
                                    sheetApp = entry
                                }
                            },
                            onLongClick = {
                                selecting = true
                                if (!isSel) selected.add(entry)
                            },
                        )
                        .padding(vertical = 8.dp),
                ) {
                    Box {
                        StyledAppIcon(entry, style, scale, pack, version)
                        if (isSel) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.align(Alignment.TopEnd).size(20.dp),
                            )
                        }
                    }
                    Text(
                        entry.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp),
                    )
                }
            }
        }

        // Batch add: Android shows one confirmation per shortcut, so we go one by one.
        if (selecting && selected.isNotEmpty() && queue.isEmpty()) {
            Button(
                onClick = {
                    queue.clear(); queue.addAll(selected); queueIndex = 0
                    selecting = false; selected.clear()
                    pin(queue[0]); queueIndex = 1
                    if (queueIndex >= queue.size) queue.clear()
                },
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
            ) { Text(stringResource(R.string.add_selected, selected.size)) }
        }
        if (queue.isNotEmpty()) {
            Surface(
                tonalElevation = 6.dp,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
            ) {
                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = {
                        pin(queue[queueIndex]); queueIndex++
                        if (queueIndex >= queue.size) queue.clear()
                    }) {
                        Text(stringResource(R.string.add_next, queue[queueIndex].label, queueIndex + 1, queue.size))
                    }
                    TextButton(onClick = { queue.clear() }) { Text(stringResource(R.string.cancel)) }
                }
            }
        }
    }

    // Per-app sheet
    sheetApp?.let { entry ->
        ModalBottomSheet(onDismissRequest = { sheetApp = null }) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                StyledAppIcon(entry, style, scale, pack, version, size = 96.dp)
                Text(entry.label, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(16.dp))
                Button(onClick = { pin(entry) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.add_to_home))
                }
                Text(
                    stringResource(R.string.add_to_home_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                FilledTonalButton(
                    onClick = { pickerFor = entry },
                    enabled = packs.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.replace_from_pack)) }
                FilledTonalButton(
                    onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.replace_from_image)) }
                if (prefs.override(entry.packageName) != null) {
                    TextButton(onClick = {
                        prefs.setOverride(entry.packageName, null); settingsChanged()
                    }) { Text(stringResource(R.string.reset_icon)) }
                }
            }
        }
    }

    pickerFor?.let { entry ->
        PackIconPicker(
            packs = packs,
            initialPack = pack ?: packs.firstOrNull()?.packageName,
            onDismiss = { pickerFor = null },
            onPicked = { packPkg, name ->
                prefs.setOverride(entry.packageName, "pack:$packPkg:$name")
                pickerFor = null
                settingsChanged()
            },
        )
    }

    if (exporting) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            title = { Text(stringResource(R.string.exporting)) },
            text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } },
        )
    }

    exportedUri?.let { uri -> SavedFileDialog(uri) { exportedUri = null } }

    if (askAccess) {
        AlertDialog(
            onDismissRequest = { askAccess = false },
            title = { Text(stringResource(R.string.access_title)) },
            text = { Text(stringResource(R.string.access_text)) },
            confirmButton = {
                TextButton(onClick = { askAccess = false; VivoThemeInstaller.requestAllFilesAccess(context) }) {
                    Text(stringResource(R.string.access_open_settings))
                }
            },
            dismissButton = { TextButton(onClick = { askAccess = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    errorLog?.let { log ->
        val clipboard = LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = { errorLog = null },
            title = { Text(stringResource(R.string.apply_failed)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.apply_failed_text))
                    Text(log, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
            },
            confirmButton = {
                TextButton(onClick = { clipboard.setText(AnnotatedString(log)); errorLog = null }) {
                    Text(stringResource(R.string.copy_log))
                }
            },
            dismissButton = { TextButton(onClick = { errorLog = null }) { Text(stringResource(R.string.close)) } },
        )
    }
}

/** Renders every app at 240 px and writes the unpacked theme folder for the Themes app. */
private fun stageForThemes(
    context: android.content.Context,
    apps: List<AppEntry>,
    style: IconStyle,
    log: StringBuilder,
): VivoThemeInstaller.Staged {
    val engine = App.instance.iconEngine
    val icons = LinkedHashMap<String, Pair<List<String>, Bitmap>>()
    apps.forEach { a ->
        runCatching {
            icons[a.packageName] = listOf(a.component.className) to
                VivoThemeInstaller.onCanvas(engine.render(a, size = VivoThemeInstaller.ICON))
        }
    }
    log.appendLine("rendered ${icons.size}/${apps.size} icons, style $style")
    val title = "OriginOS Icon • " + context.getString(style.title)
    return VivoThemeInstaller.stageIcons(title, icons, previewGrid(icons.values.take(24).map { it.second }), log)
}

/** Renders every app with the current settings and writes an icon .itz to Downloads. */
private fun exportIconTheme(context: android.content.Context, apps: List<AppEntry>, style: IconStyle): Uri {
    val engine = App.instance.iconEngine
    val icons = LinkedHashMap<String, Bitmap>()
    apps.forEach { a -> runCatching { icons[a.packageName] = engine.render(a, size = 192) } }
    val title = "OriginOS-icon " + context.getString(style.title)
    val preview = previewGrid(icons.values.take(24))
    return ThemeFiles.saveToDownloads(context, ThemeFiles.safeFileName(title, "itz")) { out ->
        Itz.write(Itz.Kind.ICONS, Itz.Content(title = title, icons = icons, preview = preview), out)
    }
}

fun previewGrid(icons: List<Bitmap>): Bitmap {
    val cols = 4
    val cell = 240
    val rows = ((icons.size + cols - 1) / cols).coerceAtLeast(1)
    val bmp = createBitmap(cols * cell + 120, rows * cell + 240)
    val c = Canvas(bmp)
    c.drawColor(Color.rgb(28, 30, 38))
    icons.forEachIndexed { i, icon ->
        val x = 60 + (i % cols) * cell + 24
        val y = 120 + (i / cols) * cell + 24
        c.drawBitmap(icon, null, android.graphics.Rect(x, y, x + 192, y + 192), null)
    }
    return bmp
}

@Composable
fun SavedFileDialog(uri: Uri, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.saved_title)) },
        text = { Text(stringResource(R.string.saved_text, ThemeFiles.FOLDER)) },
        confirmButton = {
            TextButton(onClick = { ThemeFiles.openInThemes(context, uri); onDismiss() }) {
                Text(stringResource(R.string.open_in_themes))
            }
        },
        dismissButton = {
            TextButton(onClick = { ThemeFiles.share(context, uri); onDismiss() }) {
                Text(stringResource(R.string.share))
            }
        },
    )
}

@Composable
private fun PackIconPicker(
    packs: List<IconPackInfo>,
    initialPack: String?,
    onDismiss: () -> Unit,
    onPicked: (String, String) -> Unit,
) {
    val context = LocalContext.current
    var packPkg by remember { mutableStateOf(initialPack) }
    var query by remember { mutableStateOf("") }
    val names by produceState(emptyList<String>(), packPkg) {
        value = withContext(Dispatchers.IO) {
            packPkg?.let { IconPackRepository.load(context, it)?.allIcons } ?: emptyList()
        }
    }
    val filtered = remember(names, query) {
        if (query.isBlank()) names else names.filter { it.contains(query.trim(), ignoreCase = true) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        title = { Text(stringResource(R.string.replace_from_pack)) },
        text = {
            Column {
                if (packs.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(packs) { p ->
                            val sel = p.packageName == packPkg
                            OutlinedButton(
                                onClick = { packPkg = p.packageName },
                                border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                            ) { Text(p.label, maxLines = 1) }
                        }
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                )
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(64.dp),
                    modifier = Modifier.height(360.dp),
                ) {
                    items(filtered, key = { it }) { name ->
                        val p = packPkg ?: return@items
                        val bmp by produceState<Bitmap?>(null, p, name) {
                            value = withContext(Dispatchers.IO) {
                                IconPackRepository.load(context, p)?.drawable(name)?.toBitmap(128, 128)
                            }
                        }
                        Box(
                            Modifier.size(64.dp).padding(4.dp).clickable { onPicked(p, name) },
                            contentAlignment = Alignment.Center,
                        ) {
                            bmp?.let { Image(it.asImageBitmap(), contentDescription = name) }
                        }
                    }
                }
            }
        },
    )
}
