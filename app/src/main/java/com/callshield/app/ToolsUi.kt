package com.callshield.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun LockScreen(onUnlock: () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center) { Button(onClick = onUnlock) { Text("UNLOCK CALLSHIELD") } }
        }
    }
}

@Composable
fun ToolsCard() {
    val ctx = LocalContext.current
    val prefs = remember { PreferenceManager(ctx) }
    var lock by remember { mutableStateOf(prefs.appLock) }
    var days by remember { mutableIntStateOf(prefs.keepDays) }
    var numbers by remember { mutableStateOf(prefs.excluded) }
    var msg by remember { mutableStateOf("") }
    val mb = remember { Library.all(ctx).sumOf { it.length() } / 1048576.0 }

    SwitchCard("App lock", "Use fingerprint or screen lock.", lock) { lock = it; prefs.appLock = it }
    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFF151E2B)), border = androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFF43D9A3))) {
        Column(Modifier.padding(16.dp)) {
            Text("Auto delete (favourites are kept)")
            Row {
                listOf(0 to "Never", 30 to "30 days", 90 to "90 days").forEach { (d, label) ->
                    FilterChip(selected = days == d, onClick = { days = d; prefs.keepDays = d },
                        label = { Text(label) }, modifier = Modifier.padding(end = 8.dp))
                }
            }
            OutlinedTextField(numbers, { numbers = it; prefs.excluded = it },
                label = { Text("Do not keep calls from (comma separated)") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Text("Storage used: %.1f MB".format(mb))
            TextButton(onClick = { msg = Library.export(ctx) }) { Text("EXPORT ALL TO DOWNLOADS") }
            if (msg.isNotEmpty()) Text(msg)
        }
    }
}
