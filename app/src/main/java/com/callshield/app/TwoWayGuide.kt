package com.callshield.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
    ) { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun Step(icon: String, title: String, sub: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = GCard),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 24.sp)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(sub, color = Color.LightGray, fontSize = 11.sp)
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
            border = BorderStroke(1.dp, GAccent),
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                Text("🎙️ Two-way recording setup", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = GAccent.copy(alpha = 0.14f)),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "⭐ सबसे आसान: फ़ोन के डायलर में Auto record चालू करें, फिर CallShield के Phone टैब में फ़ोल्डर चुनें। इसमें Developer options नहीं चाहिए।",
                        color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text("Shizuku: " + (if (installed) "✅ installed" else "❌ not installed") + "  " + (if (running) "✅ running" else "❌ not running") + "  " + (if (ready) "✅ allowed" else "❌ not allowed"), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                if (running && !ready) GBtn("✅ CallShield को Allow करें") { ShizukuSetup.allow() }
                Spacer(Modifier.height(6.dp))
                Text("ℹ️ Shizuku से दोनों तरफ़ की रिकॉर्डिंग अगले अपडेट में आएगी। तब तक स्पीकर ऑन रखें या Phone टैब इस्तेमाल करें।", color = Color(0xFFFFB74D), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.height(IntrinsicSize.Min)) {
                    Column(Modifier.weight(1f)) {
                        Text("A  सीधे सेटिंग खोलें", color = GAccent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(6.dp))
                        GBtn("ℹ️ About phone") { go(ctx, listOf(Intent(Settings.ACTION_DEVICE_INFO_SETTINGS))) }
                        GBtn("🛠️ Developer options") { go(ctx, listOf(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS), Intent(Settings.ACTION_SETTINGS))) }
                        GBtn("📶 Wireless debugging") { go(ctx, listOf(Intent("android.settings.WIRELESS_DEBUGGING_SETTINGS"), Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))) }
                        GBtn("🔗 Shizuku खोलें / इंस्टॉल") {
                            go(ctx, listOfNotNull(
                                ctx.packageManager.getLaunchIntentForPackage(SHIZUKU),
                                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$SHIZUKU")),
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$SHIZUKU"))
                            ))
                        }
                    }
                    Box(Modifier.padding(horizontal = 8.dp).fillMaxHeight().width(1.dp).background(GAccent))
                    Column(Modifier.weight(1f)) {
                        Text("B  चित्र गाइड", color = GAccent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(6.dp))
                        Step("📱", "1. About phone", "Build number 7 बार दबाएँ")
                        Step("🛠️", "2. Developer options", "Wireless debugging चालू करें")
                        Step("🔗", "3. Shizuku", "Pairing code से pair करें")
                        Step("▶️", "4. Shizuku", "Start दबाएँ")
                        Step("✅", "5. CallShield", "Permission Allow करें")
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) { Text("बंद करें", color = GAccent) }
            }
        }
    }
}
