package com.prophet1218.originosicon.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.prophet1218.originosicon.R
import com.prophet1218.originosicon.icons.AppEntry
import com.prophet1218.originosicon.icons.BgMode
import com.prophet1218.originosicon.icons.ColorSource
import com.prophet1218.originosicon.icons.GlyphMode
import com.prophet1218.originosicon.icons.IconConfig
import com.prophet1218.originosicon.icons.IconShape

/**
 * Full icon look editor. Changes are previewed live on [samples]; [onDone] receives the result.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IconEditorSheet(
    initial: IconConfig,
    samples: List<AppEntry>,
    pack: String?,
    version: Int,
    onSaveLook: (String, IconConfig) -> Unit,
    onDone: (IconConfig) -> Unit,
) {
    var cfg by remember { mutableStateOf(initial) }
    var naming by remember { mutableStateOf(false) }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = { onDone(cfg) }, sheetState = sheet) {
        // Live preview on a wallpaper-like gradient so transparency is visible.
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1B2A4A), Color(0xFF5B7DB8), Color(0xFF2E5E4E))))
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                samples.take(5).forEach { StyledAppIcon(it, cfg, pack, version, size = 56.dp) }
            }
        }

        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            // ---------------- shape
            Section(stringResource(R.string.ed_shape))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconShape.entries.forEach { s ->
                    FilterChip(selected = cfg.shape == s, onClick = { cfg = cfg.copy(shape = s) }, label = { Text(stringResource(s.title)) })
                }
            }
            if (cfg.shape == IconShape.ROUNDED) {
                LabeledSlider(stringResource(R.string.ed_corner), cfg.corner, 0..100) { cfg = cfg.copy(corner = it) }
            }
            LabeledSlider(stringResource(R.string.ed_theme_size), cfg.themeSize, 80..115, suffix = "%") { cfg = cfg.copy(themeSize = it) }

            // ---------------- background
            Section(stringResource(R.string.ed_background))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BgMode.entries.forEach { m ->
                    FilterChip(selected = cfg.bg == m, onClick = { cfg = cfg.copy(bg = m) }, label = { Text(stringResource(m.title)) })
                }
            }
            if (cfg.bg in listOf(BgMode.SOLID, BgMode.GRADIENT, BgMode.GLASS)) {
                SourceChips(cfg.bgSource) { cfg = cfg.copy(bgSource = it) }
                if (cfg.bgSource == ColorSource.CUSTOM) {
                    ColorPicker(stringResource(R.string.ed_color), cfg.bgColor) { cfg = cfg.copy(bgColor = it) }
                    if (cfg.bg == BgMode.GRADIENT) {
                        ColorPicker(stringResource(R.string.ed_color2), cfg.bgColor2) { cfg = cfg.copy(bgColor2 = it) }
                    }
                }
            }
            if (cfg.bg != BgMode.NONE) {
                LabeledSlider(stringResource(R.string.ed_opacity), cfg.bgOpacity, 0..100, suffix = "%") { cfg = cfg.copy(bgOpacity = it) }
            }

            // ---------------- glyph
            Section(stringResource(R.string.ed_icon))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlyphMode.entries.forEach { m ->
                    FilterChip(selected = cfg.glyph == m, onClick = { cfg = cfg.copy(glyph = m) }, label = { Text(stringResource(m.title)) })
                }
            }
            if (cfg.glyph == GlyphMode.MONO || cfg.glyph == GlyphMode.DOT_MATRIX) {
                SourceChips(cfg.glyphSource) { cfg = cfg.copy(glyphSource = it) }
                if (cfg.glyphSource == ColorSource.CUSTOM) {
                    ColorPicker(stringResource(R.string.ed_color), cfg.glyphColor) { cfg = cfg.copy(glyphColor = it) }
                }
            }
            if (cfg.glyph == GlyphMode.DOT_MATRIX) {
                LabeledSlider(stringResource(R.string.ed_dot_grid), cfg.dotGrid, 14..44) { cfg = cfg.copy(dotGrid = it) }
                SwitchRow(stringResource(R.string.ed_dot_indicator), cfg.dotIndicator) { cfg = cfg.copy(dotIndicator = it) }
            }
            LabeledSlider(stringResource(R.string.ed_glyph_size), cfg.glyphScale, 50..150, suffix = "%") { cfg = cfg.copy(glyphScale = it) }
            if (cfg.bg != BgMode.ORIGINAL) {
                SwitchRow(stringResource(R.string.ed_strip_plate), cfg.stripPlate, stringResource(R.string.ed_strip_plate_desc)) {
                    cfg = cfg.copy(stripPlate = it)
                }
            }

            // ---------------- effects
            Section(stringResource(R.string.ed_effects))
            LabeledSlider(stringResource(R.string.ed_rim), cfg.rim, 0..100, suffix = "%") { cfg = cfg.copy(rim = it) }
            LabeledSlider(stringResource(R.string.ed_highlight), cfg.highlight, 0..100, suffix = "%") { cfg = cfg.copy(highlight = it) }
            LabeledSlider(stringResource(R.string.ed_shadow), cfg.shadow, 0..100, suffix = "%") { cfg = cfg.copy(shadow = it) }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { naming = true }) { Text(stringResource(R.string.ed_save_look)) }
                Button(onClick = { onDone(cfg) }) { Text(stringResource(R.string.done)) }
            }
        }
    }

    if (naming) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { naming = false },
            title = { Text(stringResource(R.string.ed_save_look)) },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text(stringResource(R.string.theme_name)) })
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = { onSaveLook(name.trim(), cfg); naming = false }) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = { TextButton(onClick = { naming = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun Section(title: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceChips(value: ColorSource, onChange: (ColorSource) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
        ColorSource.entries.forEach { s ->
            FilterChip(selected = value == s, onClick = { onChange(s) }, label = { Text(stringResource(s.title)) })
        }
    }
}

@Composable
fun LabeledSlider(label: String, value: Int, range: IntRange, suffix: String = "", onChange: (Int) -> Unit) {
    // Local state keeps dragging smooth; the value is committed when the finger lifts.
    var local by remember(value) { mutableStateOf(value.toFloat()) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text("$label: ${local.toInt()}$suffix", modifier = Modifier.width(150.dp), style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = local,
            onValueChange = { local = it },
            onValueChangeFinished = { onChange(local.toInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
        )
    }
}

@Composable
private fun SwitchRow(label: String, value: Boolean, desc: String? = null, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.weight(1f)) {
            Text(label)
            if (desc != null) Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = value, onCheckedChange = onChange)
    }
}

private val SWATCHES = listOf(
    0xFFFFFFFF, 0xFFE8E8EC, 0xFF9AA0A6, 0xFF3C4043, 0xFF0D0D0D, 0xFF000000,
    0xFFEF5350, 0xFFFF8A65, 0xFFFFCA28, 0xFF9CCC65, 0xFF26A69A, 0xFF29B6F6,
    0xFF5C6BC0, 0xFF7E57C2, 0xFFEC407A, 0xFF8D6E63, 0xFF6F8FD8, 0xFF2B3A67,
).map { it.toInt() }

/** Swatches + hue / saturation / brightness sliders. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPicker(label: String, color: Int, onChange: (Int) -> Unit) {
    var custom by remember { mutableStateOf(false) }
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SWATCHES.forEach { sw ->
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(sw))
                    .border(
                        if (sw == color) 3.dp else 1.dp,
                        if (sw == color) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        CircleShape,
                    )
                    .clickable { onChange(sw) },
            )
        }
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)))
                .clickable { custom = !custom },
        )
    }
    if (custom) {
        val hsv = remember(color) { FloatArray(3).also { android.graphics.Color.colorToHSV(color, it) } }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(Color(color)))
            Column(Modifier.padding(start = 8.dp)) {
                LabeledSlider(stringResource(R.string.ed_hue), hsv[0].toInt(), 0..360) {
                    onChange(android.graphics.Color.HSVToColor(floatArrayOf(it.toFloat(), hsv[1], hsv[2])))
                }
                LabeledSlider(stringResource(R.string.ed_saturation), (hsv[1] * 100).toInt(), 0..100, "%") {
                    onChange(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], it / 100f, hsv[2])))
                }
                LabeledSlider(stringResource(R.string.ed_brightness), (hsv[2] * 100).toInt(), 0..100, "%") {
                    onChange(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], hsv[1], it / 100f)))
                }
            }
        }
    }
    Box(Modifier.height(4.dp))
}
