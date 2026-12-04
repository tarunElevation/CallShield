package com.callshield.app

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun UpdatePopup() {
    val ctx = LocalContext.current
    val prefs = remember { PreferenceManager(ctx) }
    var tag by remember { mutableStateOf("") }
    var url by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (prefs.isUpdatesEnabled) {
            val r = withContext(Dispatchers.IO) { UpdateChecker.check(ctx) }
            if (r.newer) { tag = r.tag; url = r.url }
        }
    }

    val link = url
    if (link != null) {
        AlertDialog(
            onDismissRequest = { url = null },
            title = { Text("नया अपडेट आया है ($tag)") },
            text = { Text("अभी अपडेट करें?") },
            confirmButton = {
                TextButton(onClick = {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    url = null
                }) { Text("UPDATE") }
            },
            dismissButton = { TextButton(onClick = { url = null }) { Text("बाद में") } }
        )
    }
}
