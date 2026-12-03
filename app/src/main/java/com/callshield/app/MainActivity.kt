package com.callshield.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight

private val Background = Color(0xFF0B1018)
private val CardColor = Color(0xFF151E2B)
private val Accent = Color(0xFF43D9A3)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CallShieldApp() }
    }
}

@Composable
fun CallShieldApp() {
    var selected by remember { mutableIntStateOf(0) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Background,
            surface = CardColor,
            primary = Accent
        )
    ) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                NavigationBar(containerColor = CardColor) {
                    val items = listOf(
                        "Home" to Icons.Default.Home,
                        "Recordings" to Icons.Default.Mic,
                        "Settings" to Icons.Default.Settings,
                        "About" to Icons.Default.Info
                    )
                    items.forEachIndexed { index, item ->
                        NavigationBarItem(
                            selected = selected == index,
                            onClick = { selected = index },
                            icon = { Icon(item.second, contentDescription = item.first) },
                            label = { Text(item.first) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize()
                    .background(Background)
                    .padding(padding)
                    .padding(22.dp)
            ) {
                Text(
                    "CALLSHIELD",
                    color = Accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )
                Spacer(Modifier.height(24.dp))

                when (selected) {
                    0 -> HomeScreen()
                    1 -> InfoScreen("Recordings", "Your saved audio and video recordings will appear here.")
                    2 -> InfoScreen("Settings", "Manage automatic detection, recording notifications and beep preferences.")
                    3 -> InfoScreen("About CallShield", "Created by Tarun Chauhan")
                }
            }
        }
    }
}

@Composable
fun HomeScreen() {
    Text("Your Call Protection", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Text("Smart recording. Clear notifications. Total control.", color = Color.LightGray, fontSize = 14.sp)
    Spacer(Modifier.height(28.dp))

    Card(
        colors = CardDefaults.cardColors(containerColor = CardColor),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Shield, null, tint = Accent, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Text("Protection Status", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                InfoButton("Call protection status will appear here. Recording availability depends on Android and device support.")
            }
            Spacer(Modifier.height(22.dp))
            Text("READY", color = Accent, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("Call detection is not configured yet.", color = Color.LightGray, fontSize = 13.sp)
        }
    }

    Spacer(Modifier.height(18.dp))
    FeatureCard("Automatic Call Detection", "Detect supported incoming and outgoing calls.")
    FeatureCard("Audible Recording Beep", "Notify participants when recording begins.")
    FeatureCard("Universal Updates", "Check for new versions from GitHub.")
}

@Composable
fun FeatureCard(title: String, description: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = CardColor),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(5.dp))
                Text(description, color = Color.LightGray, fontSize = 12.sp)
            }
            InfoButton(description)
        }
    }
}

@Composable
fun InfoButton(message: String) {
    var show by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { show = true }) {
            Icon(Icons.Default.Info, "Information", tint = Accent)
        }
        if (show) {
            AlertDialog(
                onDismissRequest = { show = false },
                title = { Text("Information") },
                text = { Text(message) },
                confirmButton = {
                    TextButton(onClick = { show = false }) {
                        Text("GOT IT")
                    }
                },
                containerColor = CardColor,
                titleContentColor = Color.White,
                textContentColor = Color.LightGray
            )
        }
    }
}

@Composable
fun InfoScreen(title: String, description: String) {
    Text(title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    Text(description, color = Color.LightGray, fontSize = 15.sp)
}
