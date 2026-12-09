package com.callshield.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private val GAccent = Color(0xFF43D9A3)
private val GCard = Color(0xFF151E2B)
private const val SHIZUKU = "moe.shizuku.privileged.api"

private fun go(ctx: Context, intents: List<Intent>) {
    for (i in intents) {
        try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return } catch (_: Exception) {}
    }
}

@Composable
private fun GBtn(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = GAccent, contentColor = Color.Black),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
    ) { Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun StatusChip(label: String, ok: Boolean) {
    val c = if (ok) GAccent else Color(0xFFFF6B6B)
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(c.copy(alpha = 0.15f))
            .border(1.dp, c, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(c))
        Spacer(Modifier.width(6.dp))
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StepCard(n: String, title: String, sub: String, btn: String? = null, onClick: () -> Unit = {}) {
    Card(
        colors = CardDefaults.cardColors(containerColor = GCard),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFF263A52)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(GAccent), contentAlignment = Alignment.Center) {
                    Text(n, color = Color.Black, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(sub, color = Color.LightGray, fontSize = 12.sp)
                }
            }
            if (btn != null) {
                Spacer(Modifier.height(10.dp))
                GBtn(btn, onClick)
            }
        }
    }
}

@Composable
fun TwoWayGuide(onClose: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(1000); tick++ } }
    val installed = remember(tick) { ShizukuSetup.installed(ctx) }
    val running = remember(tick) { ShizukuSetup.running() }
    val ready = remember(tick) { ShizukuSetup.ready() }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1018)),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, GAccent.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(56.dp).clip(CircleShape).background(GAccent.copy(alpha = 0.15f)).border(2.dp, GAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Text("🛡️", fontSize = 28.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("CALLSHIELD", color = GAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                        Text("Two-way recording setup", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text("दोनों तरफ़ की रिकॉर्डिंग सेटअप", color = Color.LightGray, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = GAccent.copy(alpha = 0.14f)),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "⭐ सबसे आसान / Easiest: फ़ोन के डायलर में Auto record चालू करें, फिर CallShield के Phone टैब में फ़ोल्डर चुनें। Developer options नहीं चाहिए।",
                        color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text("SHIZUKU STATUS", color = GAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusChip("Installed", installed)
                    StatusChip("Running", running)
                    StatusChip("Allowed", ready)
                }
                if (running && !ready) {
                    Spacer(Modifier.height(10.dp))
                    GBtn("✅ CallShield को Allow करें") { ShizukuSetup.allow() }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "ℹ️ Shizuku से दोनों तरफ़ की रिकॉर्डिंग। तब तक स्पीकर ऑन रखें या Phone टैब इस्तेमाल करें।",
                    color = Color(0xFFFFB74D), fontSize = 12.sp, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(14.dp))
                Text("SETUP STEPS", color = GAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    "आसान भाषा में: फ़ोन की Settings → About phone में जाएँ और Build number पर 7 बार टैप करें। इससे Developer options खुल जाएगा। उसमें Wireless debugging चालू करें और ADB से जोड़ें (pair करें)। फिर Shizuku चालू करने पर CallShield दोनों तरफ़ की आवाज़ रिकॉर्ड कर पाएगा।",
                    color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp)
                )
                StepCard("1", "About phone", "Settings → About phone → Build number 7 बार टैप / tap 7 times")
                StepCard("2", "Developer options", "Wireless debugging चालू करें / Turn on Wireless debugging", "🛠️ Developer options खोलें") {
                    go(ctx, listOf(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS), Intent(Settings.ACTION_SETTINGS)))
                }
                StepCard("3", "Pairing", "Wireless debugging में Pair with code / Pair using code", "📶 Wireless debugging खोलें") {
                    go(ctx, listOf(Intent("android.settings.WIRELESS_DEBUGGING_SETTINGS"), Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)))
                }
                StepCard("4", "Shizuku", "Start दबाएँ / Press Start", "🔗 Shizuku खोलें / इंस्टॉल") {
                    go(ctx, listOfNotNull(
                        ctx.packageManager.getLaunchIntentForPackage(SHIZUKU),
                        Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$SHIZUKU")),
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$SHIZUKU"))
                    ))
                }
                StepCard("5", "CallShield", "Permission Allow करें / Allow permission")
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) { Text("बंद करें / Close", color = GAccent) }
            }
        }
    }
}
