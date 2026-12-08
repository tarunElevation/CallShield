package com.callshield.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import rikka.shizuku.Shizuku

private const val PKG = "moe.shizuku.privileged.api"

object ShizukuSetup {
    fun running() = try { Shizuku.pingBinder() } catch (_: Exception) { false }
    fun ready() = try {
        running() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Exception) { false }
    fun allow() { try { Shizuku.requestPermission(7) } catch (_: Exception) {} }
    fun installed(c: Context) = c.packageManager.getLaunchIntentForPackage(PKG) != null
}

@Composable
fun ShizukuGuide(onClose: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1000); tick++ } }
    val installed = remember(tick) { ShizukuSetup.installed(ctx) }
    val running = remember(tick) { ShizukuSetup.running() }
    val ready = remember(tick) { ShizukuSetup.ready() }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Two-way recording setup") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Step 1: Install Shizuku " + if (installed) "(done)" else "")
                if (!installed) Button(onClick = {
                    try {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/")))
                    } catch (_: Exception) {}
                }) { Text("Download Shizuku") }
                Spacer(Modifier.height(12.dp))
                Text("Step 2: Start Shizuku (Android 11+) " + if (running) "(done)" else "")
                Text("1. Connect to Wi-Fi.\n2. Settings > About phone > Software information > tap Build number 7 times.\n3. Open Developer options and turn on Wireless debugging.\n4. In Shizuku, tap Pairing.\n5. In Wireless debugging, tap Pair device with pairing code.\n6. Type that code in the Shizuku notification.\n7. In Shizuku, tap Start.\n\nRepeat Start after a phone restart.")
                if (installed) Button(onClick = {
                    ctx.packageManager.getLaunchIntentForPackage(PKG)?.let { ctx.startActivity(it) }
                }) { Text("Open Shizuku") }
                Spacer(Modifier.height(12.dp))
                Text("Step 3: Allow CallShield " + if (ready) "(done)" else "")
                if (running && !ready) Button(onClick = {
                    try { Shizuku.requestPermission(7) } catch (_: Exception) {}
                }) { Text("Allow") }
                Spacer(Modifier.height(12.dp))
                Text("Note: two-way recording through Shizuku arrives in the next update. Until then, use speaker.")
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } }
    )
}
