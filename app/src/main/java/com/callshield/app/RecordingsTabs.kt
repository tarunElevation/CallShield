package com.callshield.app

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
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
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.foundation.border
import java.io.File

private val TAccent = Color(0xFF43D9A3)
private val TCard = Color(0xFF151E2B)
private val BR = mapOf("WhatsApp" to Color(0xFF25D366), "Telegram" to Color(0xFF229ED9), "Instagram" to Color(0xFFE1306C))
private val order = listOf("WhatsApp", "Telegram", "Instagram")

private fun hasRecs(d: File): Boolean =
    d.listFiles()?.any { it.isFile && (it.extension == "m4a" || it.extension == "mp4") } == true

@Composable
private fun AppChip(name: String, sel: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }.padding(end = 16.dp)
    ) {
        val ctx = LocalContext.current
        val pk = mapOf("WhatsApp" to "com.whatsapp", "Telegram" to "org.telegram.messenger", "Instagram" to "com.instagram.android")
        val bmp = remember(name) { pk[name]?.let { try { ctx.packageManager.getApplicationIcon(it).toBitmap(96, 96).asImageBitmap() } catch (_: Exception) { null } } }
        val em = mapOf("Calls" to "📞", "Phone" to "📱", "WhatsApp" to "💬", "Telegram" to "✈️", "Instagram" to "📸")
        Box(
            Modifier.size(52.dp).clip(CircleShape).background(if (sel) TAccent else (BR[name] ?: TCard)).border(if (sel) 3.dp else 0.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (bmp != null) Image(bmp, null, Modifier.size(46.dp).clip(CircleShape))
            else if (name == "Calls") Icon(Icons.Filled.Call, null, tint = Color.White, modifier = Modifier.size(28.dp)) else Text(em[name] ?: name.take(1), fontSize = 22.sp)
        }
        Text(name, color = if (sel) TAccent else Color.LightGray, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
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
        listOf("Calls") + (order + found).distinct().sortedBy { n -> order.indexOf(n).let { if (it < 0) 99 else it } }
    }
    var app by remember { mutableStateOf("Calls") }
    var kind by remember { mutableStateOf("Audio") }
    val kinds = if (app == "Phone") listOf("Audio") else listOf("Audio", "Video").filter {
        true
    }
    val k = if (kind in kinds) kind else (kinds.firstOrNull() ?: "Audio")

    val silentLatest = remember {
        Library.root(ctx).listFiles { f -> f.extension == "m4a" || f.extension == "mp4" }
            ?.maxByOrNull { it.name }?.let { Library.meta(it).optInt("maxAmp", -1) in 0..199 } == true
    }
    Column {
        if (silentLatest && app != "Phone") Card(
            colors = CardDefaults.cardColors(containerColor = Color(0x33FFB74D)),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFB74D)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("⚠️ इस फ़ोन में माइक कॉल की आवाज़ नहीं पकड़ रहा।", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("फ़ोन की अपनी रिकॉर्डिंग दिखाने के लिए Phone टैब चालू करें।", color = Color.LightGray, fontSize = 12.sp)
                Button(
                    onClick = { app = "Phone" },
                    colors = ButtonDefaults.buttonColors(containerColor = TAccent, contentColor = Color.Black)
                ) { Text("📱 Phone टैब चालू करें", fontWeight = FontWeight.Bold) }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            apps.forEach { a -> AppChip(a, a == app) { app = a } }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).background(TCard).padding(3.dp)) {
            kinds.forEach { x ->
                Box(
                    Modifier.weight(1f).clip(androidx.compose.foundation.shape.RoundedCornerShape(11.dp))
                        .background(if (x == k) TAccent else Color.Transparent)
                        .clickable { kind = x }.padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(x, color = if (x == k) Color.Black else Color.LightGray, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
        AdBanner()
        if (app == "Phone") PhoneRecordings() else key(app, k) { RecordingsList(app, k) }
    }
}
