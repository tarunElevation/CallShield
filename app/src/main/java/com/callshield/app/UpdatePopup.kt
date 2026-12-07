package com.callshield.app

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun UpdatePopup() {
    val ctx = LocalContext.current
    val prefs = remember { PreferenceManager(ctx) }
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("Install it now?") }

    LaunchedEffect(Unit) {
        if (prefs.isUpdatesEnabled) {
            val r = withContext(Dispatchers.IO) { UpdateChecker.check(ctx) }
            if (r.newer) { title = "New update available (${r.tag})"; url = r.url }
        }
    }

    val link = url
    if (link != null) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text(title) },
            text = { UpdateProgress(msg) },
            confirmButton = {
                TextButton(onClick = { scope.launch { ApkUpdater.install(ctx, link) { msg = it } } }) { Text("UPDATE") }
            },
            dismissButton = { TextButton(onClick = { url = null }) { Text("LATER") } }
        )
    }
}
