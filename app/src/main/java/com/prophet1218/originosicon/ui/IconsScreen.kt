package com.prophet1218.originosicon.ui

import android.content.Context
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
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import com.prophet1218.originosicon.App
import com.prophet1218.originosicon.R
import com.prophet1218.originosicon.icons.AppEntry
import com.prophet1218.originosicon.icons.AppRepository
import com.prophet1218.originosicon.icons.IconConfig
import com.prophet1218.originosicon.icons.IconPackInfo
import com.prophet1218.originosicon.icons.IconPackRepository
import com.prophet1218.originosicon.icons.IconPresets
import com.prophet1218.originosicon.icons.VivoAliases
import com.prophet1218.originosicon.themes.Itz
import com.prophet1218.originosicon.themes.ThemeFiles
import com.prophet1218.originosicon.themes.VivoThemeInstaller
import com.prophet1218.originosicon.widgets.WidgetKit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class Look(val name: String, val config: IconConfig, val saved: Boolean)

private val PreviewBg = Brush.linearGradient(
    listOf(androidx.compose.ui.graphics.Color(0xFF223355), androidx.compose.ui.graphics.Color(0xFF6A8CC7)),
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun IconsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val app = App.instance
    val prefs = app.prefs
    val engine = app.iconEngine
    val scope = rememberCoroutineScope()

    var cfg by remember { mutableStateOf(prefs.iconConfig) }
    var pack by remember { mutableStateOf(prefs.iconPack) }
    var version by remember { mutableIntStateOf(prefs.overrideVersion) }
    var saved by remember { mutableStateOf(prefs.savedLooks) }

    val apps by produceState<List<AppEntry>?>(null) {
        value = withContext(Dispatchers.IO) { AppRepository.launchableApps(context) }
    }
    val packs by produceState<List<IconPackInfo>>(emptyList()) {
        value = withContext(Dispatchers.IO) { IconPackRepository.installedPacks(context) }
    }

    var editing by remember { mutableStateOf(false) }
    var sheetApp by remember { mutableStateOf<AppEntry?>(null) }
    var pickerFor by remember { mutableStateOf<AppEntry?>(null) }
    var selecting by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<AppEntry>() }
    val queue = remember { mutableStateListOf<AppEntry>() }
    var queueIndex by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var exportedUri by remember { mutableStateOf<Uri?>(null) }
    var askAccess by remember { mutableStateOf(false) }
    var errorLog by remember { mutableStateOf<String?>(null) }
    var deleteLook by remember { mutableStateOf<Look?>(null) }

    fun changed() {
        version = prefs.overrideVersion
        WidgetKit.updateAll(context)
    }

    fun setConfig(c: IconConfig) {
        cfg = c; prefs.iconConfig = c; changed()
    }

    fun pin(entry: AppEntry) {
        if (!engine.pinShortcut(entry)) Toast.makeText(context, R.string.pin_not_supported, Toast.LENGTH_LONG).show()
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = sheetApp
        if (uri != null && target != null) {
            scope.launch {
                withContext(Dispatchers.IO) { engine.saveCustomImage(target, ThemeFiles.loadBitmap(context, uri, 512)) }
                changed()
            }
        }
    }

    val samples = remember(apps) {
        val list = apps ?: emptyList()
        val wanted = listOf("com.android.settings", "com.android.chrome", "com.google.android.youtube", "com.google.android.gm", "com.whatsapp", "com.android.vending")
        (wanted.mapNotNull { w -> list.firstOrNull { it.packageName == w } } + list).distinct().take(5)
    }
    val looks = IconPresets.all.map { Look(context.getString(it.title), it.config, false) } +
        saved.map { Look(it.first, it.second, true) }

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
                    // Looks: built-in presets + the user's saved ones (long-press a saved one to delete).
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(looks, key = { (if (it.saved) "s:" else "p:") + it.name }) { look ->
                            val isSel = look.config == cfg
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(
                                    if (isSel) 2.dp else 1.dp,
                                    if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .width(104.dp)
                                    .clip(CardDefaults.shape)
                                    .combinedClickable(
                                        onClick = { setConfig(look.config) },
                                        onLongClick = { if (look.saved) deleteLook = look },
                                    ),
                            ) {
                                Column(Modifier.padding(10.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        Modifier.size(60.dp).clip(RoundedCornerShape(14.dp)).background(PreviewBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        samples.firstOrNull()?.let { StyledAppIcon(it, look.config, pack, version, size = 48.dp) }
                                    }
                                    Text(look.name, style = MaterialTheme.typography.labelMedium, maxLines = 2, modifier = Modifier.padding(top = 6.dp))
                                }
                            }
                        }
                    }
                    Row(
                        Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalButton(onClick = { editing = true }) {
                            Icon(Icons.Outlined.Tune, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.customize))
                        }
                        var open by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(onClick = { open = true }) {
                                Text(
                                    packs.firstOrNull { it.packageName == pack }?.label ?: stringResource(R.string.icon_pack_none),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.icon_pack_none)) },
                                    onClick = { pack = null; prefs.iconPack = null; open = false; changed() },
                                )
                                packs.forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text(p.label) },
                                        onClick = { pack = p.packageName; prefs.iconPack = p.packageName; open = false; changed() },
                                    )
                                }
                                if (packs.isEmpty()) {
                                    DropdownMenuItem(text = { Text(stringResource(R.string.icon_pack_empty)) }, onClick = { open = false }, enabled = false)
                                }
                            }
                        }
                    }
                    Button(
                        enabled = apps != null && !busy,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        onClick = {
                            val list = apps ?: return@Button
                            if (!VivoThemeInstaller.hasAllFilesAccess()) {
                                askAccess = true
                                return@Button
                            }
                            busy = true
                            scope.launch {
                                val log = StringBuilder()
                                val result = runCatching {
                                    val staged = withContext(Dispatchers.Default) { stageForThemes(context, list, cfg, log) }
                                    VivoThemeInstaller.openIconsPreview(context, staged, log)
                                }
                                busy = false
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
                    Row(Modifier.padding(horizontal = 8.dp)) {
                        TextButton(
                            enabled = apps != null && !busy,
                            onClick = {
                                val list = apps ?: return@TextButton
                                busy = true
                                scope.launch {
                                    val result = withContext(Dispatchers.Default) { runCatching { exportIconTheme(context, list, cfg) } }
                                    busy = false
                                    result.onSuccess { exportedUri = it }.onFailure {
                                        Toast.makeText(context, context.getString(R.string.error_generic, it.message), Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                        ) { Text(stringResource(R.string.export_icon_itz)) }
                        TextButton(onClick = {
                            selecting = !selecting
                            if (!selecting) selected.clear()
                        }) { Text(stringResource(if (selecting) R.string.cancel else R.string.select_apps)) }
                    }
                    apps?.let {
                        Text(
                            stringResource(R.string.apps_count, it.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (apps == null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
            }

            items(apps ?: emptyList(), key = { it.id }) { entry ->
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
                        StyledAppIcon(entry, cfg, pack, version)
                        if (isSel) {
                            Icon(
                                Icons.Filled.CheckCircle, null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.align(Alignment.TopEnd).size(20.dp),
                            )
                        }
                    }
                    Text(
                        entry.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp),
                    )
                }
            }
        }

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
                    }) { Text(stringResource(R.string.add_next, queue[queueIndex].label, queueIndex + 1, queue.size)) }
                    TextButton(onClick = { queue.clear() }) { Text(stringResource(R.string.cancel)) }
                }
            }
        }
    }

    if (editing) {
        IconEditorSheet(
            initial = cfg,
            samples = samples,
            pack = pack,
            version = version,
            onSaveLook = { name, c ->
                val list = prefs.savedLooks.filter { it.first != name } + (name to c)
                prefs.savedLooks = list
                saved = list
            },
            onDone = { c ->
                editing = false
                setConfig(c)
            },
        )
    }

    sheetApp?.let { entry ->
        ModalBottomSheet(onDismissRequest = { sheetApp = null }) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                StyledAppIcon(entry, cfg, pack, version, size = 96.dp)
                Text(entry.label, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
                Text(
                    entry.component.flattenToShortString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = { pin(entry) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.add_to_home)) }
                Text(
                    stringResource(R.string.add_to_home_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                FilledTonalButton(onClick = { pickerFor = entry }, enabled = packs.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.replace_from_pack))
                }
                FilledTonalButton(
                    onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.replace_from_image)) }
                if (engine.hasOverride(entry)) {
                    TextButton(onClick = {
                        engine.resetOverride(entry)
                        changed()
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
                engine.setPackOverride(entry, packPkg, name)
                pickerFor = null
                changed()
            },
        )
    }

    deleteLook?.let { look ->
        AlertDialog(
            onDismissRequest = { deleteLook = null },
            title = { Text(look.name) },
            text = { Text(stringResource(R.string.delete_look_q)) },
            confirmButton = {
                TextButton(onClick = {
                    val list = prefs.savedLooks.filter { it.first != look.name }
                    prefs.savedLooks = list
                    saved = list
                    deleteLook = null
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { deleteLook = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (busy) {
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
                TextButton(onClick = {
                    askAccess = false
                    VivoThemeInstaller.requestAllFilesAccess(context)
                }) { Text(stringResource(R.string.access_open_settings)) }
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
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(log))
                    errorLog = null
                }) { Text(stringResource(R.string.copy_log)) }
            },
            dismissButton = { TextButton(onClick = { errorLog = null }) { Text(stringResource(R.string.close)) } },
        )
    }
}

/** Renders every launcher entry and writes the unpacked theme folder for the Themes app. */
private fun stageForThemes(context: Context, apps: List<AppEntry>, cfg: IconConfig, log: StringBuilder): VivoThemeInstaller.Staged {
    val engine = App.instance.iconEngine
    val icons = LinkedHashMap<String, Bitmap>()
    val previews = ArrayList<Bitmap>()
    var failed = 0
    apps.forEach { a ->
        try {
            val bmp = VivoThemeInstaller.onCanvas(engine.render(a, cfg, size = 192), cfg)
            VivoAliases.iconNames(a).forEach { name -> icons.putIfAbsent(name, bmp) }
            if (previews.size < 24) previews += bmp
        } catch (e: Exception) {
            failed++
        }
    }
    log.appendLine("rendered ${apps.size - failed}/${apps.size} entries -> ${icons.size} icon files")
    val title = context.getString(R.string.app_name) + " • " + context.getString(R.string.custom_look)
    return VivoThemeInstaller.stageIcons(title, icons, cfg, previewGrid(previews), log)
}

/** Renders every app with the current look and writes an icon .itz to Downloads. */
private fun exportIconTheme(context: Context, apps: List<AppEntry>, cfg: IconConfig): Uri {
    val engine = App.instance.iconEngine
    val icons = LinkedHashMap<String, Bitmap>()
    apps.forEach { a ->
        runCatching {
            val bmp = engine.render(a, cfg, size = 192)
            VivoAliases.iconNames(a).forEach { icons.putIfAbsent(it, bmp) }
        }
    }
    val title = "OriginOS-icon"
    val preview = previewGrid(icons.values.distinct().take(24))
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
        val x = 60 + (i % cols) * cell
        val y = 120 + (i / cols) * cell
        c.drawBitmap(icon, null, android.graphics.Rect(x, y, x + cell, y + cell), null)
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
            TextButton(onClick = {
                ThemeFiles.openInThemes(context, uri)
                onDismiss()
            }) { Text(stringResource(R.string.open_in_themes)) }
        },
        dismissButton = {
            TextButton(onClick = {
                ThemeFiles.share(context, uri)
                onDismiss()
            }) { Text(stringResource(R.string.share)) }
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
        value = withContext(Dispatchers.IO) { packPkg?.let { IconPackRepository.load(context, it)?.allIcons } ?: emptyList() }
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
                                border = BorderStroke(
                                    if (sel) 2.dp else 1.dp,
                                    if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                ),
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
                LazyVerticalGrid(columns = GridCells.Adaptive(64.dp), modifier = Modifier.height(360.dp)) {
                    items(filtered, key = { it }) { name ->
                        val p = packPkg ?: return@items
                        val bmp by produceState<Bitmap?>(null, p, name) {
                            value = withContext(Dispatchers.IO) { IconPackRepository.load(context, p)?.drawable(name)?.toBitmap(128, 128) }
                        }
                        Box(Modifier.size(64.dp).padding(4.dp).clickable { onPicked(p, name) }, contentAlignment = Alignment.Center) {
                            bmp?.let { Image(it.asImageBitmap(), contentDescription = name) }
                        }
                    }
                }
            }
        },
    )
}
