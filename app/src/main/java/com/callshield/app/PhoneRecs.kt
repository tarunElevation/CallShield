package com.callshield.app

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.*

private class PRec(val uri: Uri, val name: String, val time: Long, val size: Long)

private val okExt = setOf("m4a", "mp3", "amr", "wav", "aac", "3gp", "mp4", "ogg", "opus")

private fun scan(ctx: Context, tree: Uri): List<PRec> {
    val out = ArrayList<PRec>()
    try {
        val id = DocumentsContract.getTreeDocumentId(tree)
        val kids = DocumentsContract.buildChildDocumentsUriUsingTree(tree, id)
        val cols = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        ctx.contentResolver.query(kids, cols, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(1) ?: continue
                val mime = c.getString(4) ?: ""
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                if (name.substringAfterLast('.', "").lowercase() !in okExt) continue
                out.add(PRec(DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0)), name, c.getLong(2), c.getLong(3)))
            }
        }
    } catch (_: Exception) {}
    return out.sortedByDescending { it.time }
}

@Composable
fun PhoneRecordings() {
    val ctx = LocalContext.current
    val sp = remember { ctx.getSharedPreferences("CallShieldPrefs", Context.MODE_PRIVATE) }
    var tree by remember { mutableStateOf(sp.getString("phone_tree", null)?.let { Uri.parse(it) }) }
    var version by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var playing by remember { mutableStateOf<Uri?>(null) }
    val mp = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(Unit) { onDispose { mp[0]?.release(); mp[0] = null } }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { u ->
        if (u != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            sp.edit().putString("phone_tree", u.toString()).apply()
            tree = u
            version++
        }
    }

    fun stop() { mp[0]?.release(); mp[0] = null; playing = null }
    fun play(u: Uri) {
        stop()
        try {
            mp[0] = MediaPlayer().apply {
                setDataSource(ctx, u)
                prepare()
                setOnCompletionListener { stop() }
                start()
            }
            playing = u
        } catch (_: Exception) { stop() }
    }

    val df = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }
    val list = remember(tree, version, query) {
        tree?.let { t -> scan(ctx, t).filter { it.name.contains(query, ignoreCase = true) } } ?: emptyList()
    }

    Column {
        Row {
            Button(onClick = { pick.launch(null) }) { Text(if (tree == null) "Recording folder चुनें" else "Folder बदलें") }
            TextButton(onClick = { version++ }) { Text("🔄 REFRESH") }
        }
        if (tree != null) {
            OutlinedTextField(query, { query = it }, label = { Text("Search") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        if (tree != null && list.isEmpty()) Text("No recordings found.")
        LazyColumn(Modifier.fillMaxSize()) {
            items(list, key = { it.uri.toString() }) { r ->
                Card(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFF151E2B)),
                border = androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFF263A52))
            ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(r.name, style = MaterialTheme.typography.titleMedium)
                        Text("${df.format(Date(r.time))} • ${r.size / 1024} KB")
                        Row {
                            TextButton(onClick = { if (playing == r.uri) stop() else play(r.uri) }) {
                                Text(if (playing == r.uri) "⏹️ STOP" else "▶️ PLAY")
                            }
                            TextButton(onClick = {
                                val s = Intent(Intent.ACTION_SEND).setType("audio/*")
                                    .putExtra(Intent.EXTRA_STREAM, r.uri)
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                ctx.startActivity(Intent.createChooser(s, "Share recording"))
                            }) { Text("📤 SHARE") }
                        }
                    }
                }
            }
        }
    }
}
