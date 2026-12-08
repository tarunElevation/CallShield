package com.callshield.app

import android.media.MediaPlayer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

private fun fmt(ms: Int) = "%d:%02d".format(ms / 60000, ms / 1000 % 60)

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
    Row {
        FilterChip(selected = favOnly, onClick = { favOnly = !favOnly }, label = { Text("Favourites") })
        TextButton(onClick = { version++ }) { Text("🔄 REFRESH") }
    }
    if (list.isEmpty()) Text("No recordings found.")
    LazyColumn(Modifier.fillMaxSize()) {
        items(list, key = { it.first.absolutePath }) { (f, title, date) ->
            val j = Library.meta(f)
            val fav = j.optBoolean("fav")
            val silent = j.optInt("maxAmp", -1) in 0..199
            Card(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFF151E2B)),
                border = androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFF263A52))
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        FilledIconButton(
                            onClick = { if (playing == f) stop() else play(f) },
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF43D9A3), contentColor = androidx.compose.ui.graphics.Color.Black)
                        ) { Text(if (playing == f) "⏹" else "▶", fontSize = 18.sp) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text((if (fav) "⭐ " else "") + title, style = MaterialTheme.typography.titleMedium)
                            Text("$date • ${f.length() / 1024} KB" + if (silent) " • Silent" else "", fontSize = 12.sp, color = androidx.compose.ui.graphics.Color.LightGray)
                        }
                    }
                    val note = j.optString("note")
                    if (note.isNotBlank()) Text("Note: $note")
                    Row {
                        TextButton(onClick = { if (playing == f) stop() else play(f) }) { Text(if (playing == f) "⏹️ STOP" else "▶️ PLAY") }
                        TextButton(onClick = { Library.put(f, "fav", !fav); version++ }) { Text(if (fav) "☆ UNSTAR" else "⭐ STAR") }
                        TextButton(onClick = { Library.share(ctx, f) }) { Text("📤 SHARE") }
                    }
                    Row {
                        TextButton(onClick = { editing = f to "title" }) { Text("✏️ RENAME") }
                        TextButton(onClick = { editing = f to "note" }) { Text("📝 NOTE") }
                        TextButton(onClick = { deleting = f }) { Text("🗑️ DELETE") }
                    }
                    if (playing == f) {
                        Row {
                            TextButton(onClick = { mp[0]?.let { it.seekTo(maxOf(0, it.currentPosition - 10000)) } }) { Text("-10s") }
                            TextButton(onClick = { mp[0]?.let { it.seekTo(minOf(it.duration, it.currentPosition + 10000)) } }) { Text("+10s") }
                            TextButton(onClick = {
                                speed = if (speed >= 2f) 1f else speed + 0.5f
                                mp[0]?.let { it.playbackParams = it.playbackParams.setSpeed(speed) }
                            }) { Text("${speed}x") }
                        }
                        Text("${fmt(pos)} / ${fmt(mp[0]?.duration ?: 0)}")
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
            confirmButton = { TextButton(onClick = { Library.put(f, key, text.trim()); editing = null; version++ }) { Text("✅ SAVE") } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("❌ CANCEL") } }
        )
    }
    deleting?.let { f ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete this recording?") },
            confirmButton = { TextButton(onClick = { stop(); Library.delete(f); deleting = null; version++ }) { Text("🗑️ DELETE") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("❌ CANCEL") } }
        )
    }
}
