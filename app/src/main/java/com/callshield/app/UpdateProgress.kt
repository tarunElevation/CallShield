package com.callshield.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun UpdateProgress(msg: String, color: Color = Color.Unspecified) {
    val pct = if (msg.startsWith("Downloading "))
        msg.removePrefix("Downloading ").removeSuffix("%").toIntOrNull() else null
    if (pct == null) {
        Text(msg, color = color)
        return
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(20) { i ->
                Box(Modifier.weight(1f).height(18.dp)
                    .background(if (pct >= (i + 1) * 5) Color(0xFF43D9A3) else Color(0x55888888)))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("$pct% downloaded, ${100 - pct}% remaining", color = color)
    }
}
