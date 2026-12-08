package com.callshield.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val UCard = Color(0xFF151E2B)
private val UAccent = Color(0xFF43D9A3)

@Composable
fun UpdateCard() {
    val ctx = LocalContext.current
    val prefs = remember { PreferenceManager(ctx) }
    var auto by remember { mutableStateOf(prefs.isUpdatesEnabled) }
    var msg by remember { mutableStateOf("Installed version ${UpdateChecker.currentName(ctx)}") }
    var url by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun runCheck() {
        if (busy) return
        busy = true
        msg = "Checking..."
        scope.launch {
            val r = withContext(Dispatchers.IO) { UpdateChecker.check(ctx) }
            busy = false
            when {
                r.error != null -> { msg = "Could not check: ${r.error}"; url = null }
                r.newer -> { msg = "New version available (${r.tag})"; url = r.url }
                else -> { msg = "You are up to date (${UpdateChecker.currentName(ctx)})"; url = null }
            }
        }
    }

    LaunchedEffect(Unit) { if (auto) runCheck() }

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = UCard),
        shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFF43D9A3))
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Universal Updates", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(5.dp))
                    Text("Check for new versions from GitHub.", color = Color.LightGray, fontSize = 12.sp)
                }
                Switch(
                    checked = auto,
                    onCheckedChange = { auto = it; prefs.isUpdatesEnabled = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = UAccent)
                )
            }
            Spacer(Modifier.height(10.dp))
            UpdateProgress(msg, Color.LightGray)
            Row {
                TextButton(onClick = { runCheck() }) { Text("CHECK NOW", color = UAccent) }
                val link = url
                if (link != null) {
                    TextButton(onClick = {
                        scope.launch { ApkUpdater.install(ctx, link) { msg = it } }
                    }) { Text("INSTALL", color = UAccent) }
                }
            }
        }
    }
}
