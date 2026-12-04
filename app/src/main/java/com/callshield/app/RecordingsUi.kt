package com.callshield.app

import android.content.Context
import android.media.MediaPlayer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

private val RCard = Color(0xFF151E2B)
private val RAccent = Color(0xFF43D9A3)
private val RWarn = Color(0xFFFFB74D)

data class Rec(
    val file: File,
    val title: String,
    val whenText: String,
    val info: String,
    val silent: Boolean
)

private fun fmt(ms: Int): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

private fun loadRecs(ctx: Context, app: String, kind: String): List<Rec> {
    val base = File(ctx.getExternalFilesDir(null), "recordings")
    val dir = if (app == "Calls" && kind == "Audio") base else File(base, "$app/$kind")
    val files = dir.listFiles { f -> f.extension == "m4a" || f.extension == "mp4" }?.sortedByDescending { it.name }
        ?: return emptyList()
    val df = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    return files.map { f ->
        var title = "Unknown number"
        var start = f.lastModified()
        var dur = 0L
        var amp = -1
        var kind = ""
        var sub = ""
        try {
            val jf = File(dir, f.nameWithoutExtension + ".json")
            if (jf.exists()) {
                val j = JSONObject(jf.readText())
                start = j.optLong("start", start)
                dur = j.optLong("durationMs", 0)
                amp = j.optInt("maxAmp", -1)
                val name = j.optString("name")
                val num = j.optString("number")
                if (name.isNotBlank()) { title = name; sub = num }
                else if (num.isNotBlank()) title = num
                kind = when (j.optInt("type", 0)) {
                    1 -> "Incoming"; 2 -> "Outgoing"; 3 -> "Missed"; else -> ""
                }
            }
        } catch (_: Exception) {}
        val parts = listOf(sub, kind, if (dur > 0) fmt(dur.toInt()) else "", "${f.length() / 1024} KB", if (amp >= 0) "level $amp" else "")
            .filter { it.isNotEmpty() }
        Rec(f, title, df.format(Date(start)), parts.joinToString(" • "), amp in 0..199)
    }
}

@Composable
fun RecordingsList(app: String = "Calls", kind: String = "Audio") {
    val ctx = LocalContext.current
    var recs by remember { mutableStateOf(loadRecs(ctx, app, kind)) }
    var playing by remember { mutableStateOf<String?>(null) }
    var pos by remember { mutableIntStateOf(0) }
    var dur by remember { mutableIntStateOf(0) }
    val mp = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(Unit) { onDispose { mp[0]?.release() } }

    LaunchedEffect(playing) {
        while (playing != null) {
            try { mp[0]?.let { pos = it.currentPosition } } catch (_: Exception) {}
            delay(250)
        }
    }

    fun toggle(r: Rec) {
        mp[0]?.release()
        mp[0] = null
        if (playing == r.file.absolutePath) { playing = null; pos = 0; return }
        try {
            val p = MediaPlayer().apply {
                setDataSource(r.file.absolutePath)
                prepare()
                setOnCompletionListener { playing = null; pos = 0 }
                start()
            }
            mp[0] = p
            dur = p.duration
            pos = 0
            playing = r.file.absolutePath
        } catch (e: Exception) {
            playing = null
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Recordings", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        TextButton(onClick = { recs = loadRecs(ctx, app, kind) }) { Text("REFRESH", color = RAccent) }
    }
    Spacer(Modifier.height(12.dp))
    if (recs.isEmpty()) {
        Text("No recordings yet. They appear here after a call.", color = Color.LightGray, fontSize = 15.sp)
    } else {
        LazyColumn(Modifier.fillMaxSize()) {
            items(recs, key = { it.file.name }) { r ->
                val isPlaying = playing == r.file.absolutePath
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    colors = CardDefaults.cardColors(containerColor = RCard),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(r.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                Text(r.whenText, color = Color.LightGray, fontSize = 13.sp)
                                Text(r.info, color = Color.LightGray, fontSize = 12.sp)
                            }
                            TextButton(onClick = { toggle(r) }) {
                                Text(if (isPlaying) "STOP" else "PLAY", color = RAccent)
                            }
                        }
                        if (r.silent) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "No sound captured. The phone blocked the microphone during the call.",
                                color = RWarn, fontSize = 12.sp
                            )
                        }
                        if (isPlaying) {
                            Slider(
                                value = pos.toFloat(),
                                onValueChange = { v -> mp[0]?.seekTo(v.toInt()); pos = v.toInt() },
                                valueRange = 0f..dur.toFloat().coerceAtLeast(1f),
                                colors = SliderDefaults.colors(thumbColor = RAccent, activeTrackColor = RAccent)
                            )
                            Text("${fmt(pos)} / ${fmt(dur)}", color = Color.LightGray, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
