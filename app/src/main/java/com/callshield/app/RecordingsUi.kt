package com.callshield.app

import android.media.MediaPlayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.List as NoteIcon
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

private val Acc = Color(0xFF43D9A3)
private fun fmt(ms: Int) = "%d:%02d".format(ms / 60000, ms / 1000 % 60)

@Composable
private fun ActBtn(icon: ImageVector, label: String, tint: Color, mod: Modifier, onClick: () -> Unit) {
    Row(
        mod.clip(RoundedCornerShape(12.dp)).background(Color(0xFF1E2B3D))
            .border(1.dp, Color(0xFF2F4560), RoundedCornerShape(12.dp))
            .clickable { onClick() }.padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun RecordingsList(app: String = "Calls", kind: String = "Audio") {
    val ctx = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var favOnly by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Pair<File, String>?>(null) }
    var deleting by remember { mutableStateOf<File?>(null) }
    var playing by remember { mutableStateOf<File?>(null) }
    var pos by remember { mutableIntStateOf(0) }
    var speed by remember { mutableFloatStateOf(1f) }
    val mp = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(Unit) { onDispose { mp[0]?.release(); mp[0] = null } }
    LaunchedEffect(playing) {
        while (playing != null) { pos = mp[0]?.currentPosition ?: 0; delay(300) }
    }

    fun stop() { mp[0]?.release(); mp[0] = null; playing = null; pos = 0 }
    fun play(f: File) {
        stop()
        try {
            mp[0] = MediaPlayer().apply {
                setDataSource(f.absolutePath)
                prepare()
                setOnCompletionListener { stop() }
                playbackParams = playbackParams.setSpeed(speed)
                start()
            }
            playing = f
        } catch (_: Exception) { stop() }
    }

    val df = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }
    val list = remember(version, query, favOnly) {
        val base = Library.root(ctx)
        val dir = if (app == "Calls" && kind == "Audio") base else File(base, "$app/$kind")
        (dir.listFiles { f -> f.extension == "m4a" || f.extension == "mp4" } ?: emptyArray())
            .sortedByDescending { it.name }
            .map { f ->
                val j = Library.meta(f)
                val title = j.optString("title").ifBlank { j.optString("name") }
                    .ifBlank { j.optString("number") }.ifBlank { "Unknown number" }
                val date = df.format(Date(j.optLong("start", f.lastModified())))
                Triple(f, title, date)
            }
            .filter { (f, title, date) ->
                val j = Library.meta(f)
                (!favOnly || j.optBoolean("fav")) &&
                    listOf(title, date, j.optString("number"), j.optString("note"))
                        .any { it.contains(query, ignoreCase = true) }
            }
    }

    OutlinedTextField(query, { query = it }, label = { Text("Search name, number, date") },
        singleLine = true, modifier = Modifier.fillMaxWidth())
    Row(verticalAlignment = Alignment.CenterVertically) {
        FilterChip(selected = favOnly, onClick = { favOnly = !favOnly }, label = { Text("Favourites") })
        Spacer(Modifier.width(8.dp))
        ActBtn(Icons.Filled.Refresh, "REFRESH", Acc, Modifier.width(120.dp)) { version++ }
    }
    if (list.isEmpty()) Text("No recordings found.", modifier = Modifier.padding(top = 12.dp))
    LazyColumn(Modifier.fillMaxSize()) {
        items(list, key = { it.first.absolutePath }) { (f, title, date) ->
            val j = Library.meta(f)
            val fav = j.optBoolean("fav")
            val silent = j.optInt("maxAmp", -1) in 0..199
            val isP = playing == f
            Card(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF151E2B)),
                border = BorderStroke(1.dp, Color(0xFF263A52))
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(50.dp).clip(CircleShape).background(Acc)
                                .clickable { if (isP) stop() else play(f) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isP) Row {
                                Box(Modifier.size(5.dp, 18.dp).background(Color.Black))
                                Spacer(Modifier.width(5.dp))
                                Box(Modifier.size(5.dp, 18.dp).background(Color.Black))
                            } else Icon(Icons.Filled.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(32.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Text("$date • ${f.length() / 1024} KB" + if (silent) " • Silent" else "", fontSize = 12.sp, color = Color.LightGray)
                        }
                        if (fav) Icon(Icons.Filled.Star, null, tint = Color(0xFFFFC107))
                    }
                    val note = j.optString("note")
                    if (note.isNotBlank()) Text("Note: $note", modifier = Modifier.padding(top = 6.dp))
                    if (isP) {
                        val dur = mp[0]?.duration ?: 0
                        Waveform()
                        Slider(
                            value = pos.toFloat().coerceIn(0f, maxOf(1, dur).toFloat()),
                            onValueChange = { pos = it.toInt(); mp[0]?.seekTo(it.toInt()) },
                            valueRange = 0f..maxOf(1, dur).toFloat(),
                            colors = SliderDefaults.colors(thumbColor = Acc, activeTrackColor = Acc)
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(fmt(pos), fontSize = 12.sp, color = Color.LightGray)
                            Text("बाकी " + fmt(maxOf(0, dur - pos)), fontSize = 12.sp, color = Color.LightGray)
                            Text("कुल " + fmt(dur), fontSize = 12.sp, color = Color.LightGray)
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ActBtn(Icons.Filled.PlayArrow, "-10s", Acc, Modifier.weight(1f)) { mp[0]?.let { it.seekTo(maxOf(0, it.currentPosition - 10000)) } }
                            ActBtn(Icons.Filled.PlayArrow, "+10s", Acc, Modifier.weight(1f)) { mp[0]?.let { it.seekTo(minOf(it.duration, it.currentPosition + 10000)) } }
                            ActBtn(Icons.Filled.Refresh, "${speed}x", Acc, Modifier.weight(1f)) {
                                speed = if (speed >= 2f) 1f else speed + 0.5f
                                mp[0]?.let { it.playbackParams = it.playbackParams.setSpeed(speed) }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActBtn(Icons.Filled.Star, if (fav) "UNSTAR" else "STAR", if (fav) Color(0xFFFFC107) else Color.LightGray, Modifier.weight(1f)) { Library.put(f, "fav", !fav); version++ }
                        ActBtn(Icons.Filled.Share, "SHARE", Color(0xFF64B5F6), Modifier.weight(1f)) { Library.share(ctx, f) }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActBtn(Icons.Filled.Create, "RENAME", Acc, Modifier.weight(1f)) { editing = f to "title" }
                        ActBtn(Icons.Filled.NoteIcon, "NOTE", Color(0xFFFFB74D), Modifier.weight(1f)) { editing = f to "note" }
                        ActBtn(Icons.Filled.Delete, "DELETE", Color(0xFFFF6B6B), Modifier.weight(1f)) { deleting = f }
                    }
                }
            }
        }
    }

    editing?.let { (f, key) ->
        var text by remember(f, key) { mutableStateOf(Library.meta(f).optString(key)) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (key == "title") "Rename" else "Note") },
            text = { OutlinedTextField(text, { text = it }) },
            confirmButton = { TextButton(onClick = { Library.put(f, key, text.trim()); editing = null; version++ }) { Text("SAVE") } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("CANCEL") } }
        )
    }
    deleting?.let { f ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete this recording?") },
            confirmButton = { TextButton(onClick = { stop(); Library.delete(f); deleting = null; version++ }) { Text("DELETE") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("CANCEL") } }
        )
    }
}
