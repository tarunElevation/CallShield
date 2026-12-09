package com.callshield.app

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SCard = Color(0xFF151E2B)
private val SAccent = Color(0xFF43D9A3)

private fun accessibilityOn(ctx: Context): Boolean {
    val s = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        ?: return false
    return s.contains(ctx.packageName)
}

@Composable
fun SettingsScreen() {
  Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(accessibilityOn(ctx)) }

    Text("Settings", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    UpdateCard()
    ToolsCard()
    SourceCard()
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = SCard),
        shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFF43D9A3))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Call audio access", color = Color.White, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(5.dp))
            Text(
                "Some phones silence the microphone during calls. Turning on CallShield in Accessibility may let it record sound.",
                color = Color.LightGray, fontSize = 12.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (on) "Status: ON" else "Status: OFF",
                color = if (on) SAccent else Color(0xFFFFB74D), fontSize = 13.sp
            )
            Row {
                TextButton(onClick = {
                    ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }) { Text("OPEN SETTINGS", color = SAccent) }
                TextButton(onClick = { on = accessibilityOn(ctx) }) { Text("REFRESH", color = SAccent) }
            }
        }
    }
    AboutCard()
  }
}
