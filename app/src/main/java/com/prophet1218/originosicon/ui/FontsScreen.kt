package com.prophet1218.originosicon.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prophet1218.originosicon.R
import com.prophet1218.originosicon.fonts.FontTools
import com.prophet1218.originosicon.themes.Itz
import com.prophet1218.originosicon.themes.ThemeFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun FontsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fonts by remember { mutableStateOf(FontTools.imported(context)) }
    var current by remember { mutableStateOf(fonts.lastOrNull()) }
    var textSize by remember { mutableFloatStateOf(22f) }
    var busy by remember { mutableStateOf(false) }
    var savedUri by remember { mutableStateOf<Uri?>(null) }

    val typeface = remember(current) { current?.let { FontTools.typeface(it) } }
    val family = remember(typeface) { typeface?.let { FontFamily(it) } }
    val sample = stringResource(R.string.font_sample)

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { FontTools.import(context, uri) } }
            r.onSuccess {
                fonts = FontTools.imported(context)
                current = it.first
            }.onFailure { Toast.makeText(context, R.string.font_unreadable, Toast.LENGTH_LONG).show() }
        }
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Text(
            stringResource(R.string.fonts_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
        )
        Text(
            stringResource(R.string.fonts_intro),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        SectionCard(stringResource(R.string.fonts_library)) {
            Button(onClick = { picker.launch(arrayOf("*/*")) }) { Text(stringResource(R.string.pick_font)) }
            if (fonts.isEmpty()) {
                Text(
                    stringResource(R.string.fonts_empty),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                fonts.forEach { f ->
                    Row {
                        FilterChip(
                            selected = f == current,
                            onClick = { current = f },
                            label = { Text(f.nameWithoutExtension) },
                        )
                    }
                }
            }
        }

        if (current != null && family != null) {
            SectionCard(stringResource(R.string.font_preview)) {
                Text("Aa Áá Őő Űű", fontFamily = family, fontSize = (textSize * 2).sp)
                Text(sample, fontFamily = family, fontSize = textSize.sp, modifier = Modifier.padding(top = 8.dp))
                Text("0123456789  12:45", fontFamily = family, fontSize = (textSize * 1.4f).sp, modifier = Modifier.padding(top = 8.dp))
                Slider(value = textSize, onValueChange = { textSize = it }, valueRange = 12f..40f)
            }

            SectionCard(stringResource(R.string.font_apply_title), stringResource(R.string.font_apply_desc)) {
                Button(
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val file = current ?: return@Button
                        val tf = typeface ?: return@Button
                        busy = true
                        scope.launch {
                            val r = withContext(Dispatchers.Default) {
                                runCatching { exportFont(context, file, tf, sample) }
                            }
                            busy = false
                            r.onSuccess { savedUri = it }.onFailure {
                                Toast.makeText(context, context.getString(R.string.error_generic, it.message), Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                ) { Text(stringResource(R.string.export_font_itz)) }
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        current?.delete()
                        fonts = FontTools.imported(context)
                        current = fonts.lastOrNull()
                    },
                ) { Text(stringResource(R.string.remove_font)) }
            }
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

private fun exportFont(context: android.content.Context, file: File, tf: android.graphics.Typeface, sample: String): Uri {
    val title = file.nameWithoutExtension
    val preview = FontTools.previewBitmap(tf, title, sample)
    return ThemeFiles.saveToDownloads(context, ThemeFiles.safeFileName(title, "itz")) { out ->
        Itz.write(Itz.Kind.FONT, Itz.Content(title = title, fontFile = file, preview = preview), out)
    }
}
