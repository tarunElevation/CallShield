package com.callshield.app

import androidx.compose.foundation.clickable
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

private val QCard = Color(0xFF151E2B)
private val QAccent = Color(0xFF43D9A3)

@Composable
fun SourceCard() {
    val ctx = LocalContext.current
    val prefs = remember { PreferenceManager(ctx) }
    var sel by remember { mutableIntStateOf(prefs.audioSource) }
    val opts = listOf(
        "Microphone" to 1,
        "Camcorder" to 5,
        "Voice recognition" to 6,
        "Voice communication" to 7,
        "Unprocessed" to 9
    )
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = QCard),
        shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFF43D9A3))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Recording source", color = Color.White, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(5.dp))
            Text(
                "If recordings are silent, pick another source and test with a speaker call. Applies from the next call.",
                color = Color.LightGray, fontSize = 12.sp
            )
            Spacer(Modifier.height(6.dp))
            val rec = prefs.recommended()
            if (opts.all { prefs.level(it.second) in 0..199 }) {
                Text("All sources were silent. This phone may block call recording.",
                    color = Color(0xFFFFB74D), fontSize = 12.sp)
            }
            opts.forEach { (label, v) ->
                val level = prefs.level(v)
                val tag = when {
                    level in 0..199 -> "  (Silent)"
                    v == rec && level >= 200 -> "  (Recommended)"
                    v == rec -> "  (Recommended to try)"
                    else -> ""
                }
                Row(
                    Modifier.fillMaxWidth().clickable { sel = v; prefs.audioSource = v },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = sel == v,
                        onClick = { sel = v; prefs.audioSource = v },
                        colors = RadioButtonDefaults.colors(selectedColor = QAccent)
                    )
                    Text(label + tag, color = if (v == rec) QAccent else Color.White, fontSize = 14.sp)
                }
            }
        }
    }
}
