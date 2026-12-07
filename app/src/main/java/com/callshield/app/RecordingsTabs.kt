package com.callshield.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

private val TAccent = Color(0xFF43D9A3)
private val TCard = Color(0xFF151E2B)
private val order = listOf("WhatsApp", "Telegram", "Instagram")

private fun hasRecs(d: File): Boolean =
    d.listFiles()?.any { it.isFile && (it.extension == "m4a" || it.extension == "mp4") } == true

@Composable
private fun AppChip(name: String, sel: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }.padding(end = 16.dp)
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(if (sel) TAccent else TCard),
            contentAlignment = Alignment.Center
        ) {
            val c = if (sel) Color.Black else Color.White
            if (name == "Calls") Icon(Icons.Filled.Call, null, tint = c)
            else Text(name.take(1), color = c, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        Text(name, color = if (sel) TAccent else Color.LightGray, fontSize = 12.sp)
    }
}

@Composable
fun RecordingsTabs() {
    val ctx = LocalContext.current
    val root = File(ctx.getExternalFilesDir(null), "recordings")
    val apps = remember {
        val found = root.listFiles()?.filter {
            it.isDirectory && it.name != "Calls" && (hasRecs(File(it, "Audio")) || hasRecs(File(it, "Video")))
        }?.map { it.name } ?: emptyList()
        listOf("Calls", "Phone") + found.sortedBy { n -> order.indexOf(n).let { if (it < 0) 99 else it } }
    }
    var app by remember { mutableStateOf("Calls") }
    var kind by remember { mutableStateOf("Audio") }
    val kinds = if (app == "Phone") listOf("Audio") else listOf("Audio", "Video").filter {
        hasRecs(File(root, "$app/$it")) || (app == "Calls" && it == "Audio")
    }
    val k = if (kind in kinds) kind else kinds.first()

    Column {
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            apps.forEach { a -> AppChip(a, a == app) { app = a } }
        }
        Row {
            kinds.forEach { x ->
                TextButton(onClick = { kind = x }) {
                    Text(x, color = if (x == k) TAccent else Color.LightGray,
                        fontWeight = if (x == k) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        if (app == "Phone") PhoneRecordings() else key(app, k) { RecordingsList(app, k) }
    }
}
