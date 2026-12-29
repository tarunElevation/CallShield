package com.callshield.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.io.File

private val Background = Color(0xFF0B1018)
private val CardColor = Color(0xFF151E2B)
private val Accent = Color(0xFF43D9A3)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CallShieldTheme { if (locked) LockScreen { unlock() } else { CallShieldApp(); UpdatePopup() } } }
        Library.cleanOld(this)
        locked = PreferenceManager(this).appLock
        if (locked) unlock()
    }

    private var locked by mutableStateOf(false)
    private var asking = false

    override fun onStop() {
        super.onStop()
        if (!asking && PreferenceManager(this).appLock) locked = true
    }

    @Suppress("DEPRECATION")
    private fun unlock() {
        val km = getSystemService(android.app.KeyguardManager::class.java)
        if (!km.isDeviceSecure) { locked = false; return }
        if (asking) return
        asking = true
        if (Build.VERSION.SDK_INT >= 30) {
            val auth = android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK or
                android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
            android.hardware.biometrics.BiometricPrompt.Builder(this)
                .setTitle("Unlock CallShield").setAllowedAuthenticators(auth).build()
                .authenticate(android.os.CancellationSignal(), mainExecutor,
                    object : android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(r: android.hardware.biometrics.BiometricPrompt.AuthenticationResult?) {
                            asking = false; locked = false
                        }
                        override fun onAuthenticationError(code: Int, msg: CharSequence?) { asking = false }
                    })
        } else {
            startActivityForResult(km.createConfirmDeviceCredentialIntent("Unlock CallShield", null), 7)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 7) { asking = false; if (resultCode == RESULT_OK) locked = false }
    }
}

private fun requiredPerms(): Array<String> =
    arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_PHONE_STATE)

private fun permissionRequestList(): Array<String> {
    val l = requiredPerms().toMutableList()
    // These improve notifications and recording labels, but must not block call detection.
    l.add(Manifest.permission.READ_CALL_LOG)
    if (Build.VERSION.SDK_INT >= 33) l.add(Manifest.permission.POST_NOTIFICATIONS)
    return l.distinct().toTypedArray()
}

private fun hasPerms(ctx: Context) = requiredPerms().all {
    ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED
}

private fun startMonitor(ctx: Context) {
    ContextCompat.startForegroundService(ctx, Intent(ctx, RecordingService::class.java))
}

private fun stopMonitor(ctx: Context) {
    ctx.startService(Intent(ctx, RecordingService::class.java).setAction(RecordingService.ACTION_STOP))
}

@Composable
fun CallShieldApp() {
    var selected by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    BackHandler(enabled = showSettings) { showSettings = false }
    val ctx0 = LocalContext.current
    val sp0 = remember { ctx0.getSharedPreferences("CallShieldPrefs", Context.MODE_PRIVATE) }
    var firstGuide by remember { mutableStateOf(!sp0.getBoolean("seen_guide", false)) }
    if (firstGuide) TwoWayGuide { sp0.edit().putBoolean("seen_guide", true).apply(); firstGuide = false }
    MaterialTheme(colorScheme = darkColorScheme(background = Background, surface = CardColor, primary = Accent)) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                NavigationBar(containerColor = CardColor) {
                    val items = listOf(
                        "Home" to Icons.Default.Home,
                        "Recordings" to Icons.Default.Mic,
                        "Settings" to Icons.Default.Settings
                    )
                    items.forEachIndexed { index, item ->
                        NavigationBarItem(
                            selected = selected == index,
                            onClick = { selected = index; showSettings = false },
                            icon = { Icon(item.second, contentDescription = item.first) },
                            label = { Text(item.first) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = Accent.copy(alpha = 0.45f),
                                selectedIconColor = Accent, selectedTextColor = Accent,
                                unselectedIconColor = Color.Gray, unselectedTextColor = Color.Gray)
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF12203A), Background))).padding(padding).padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("CALLSHIELD", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(24.dp))
                when (selected) {
                    0 -> Column(Modifier.verticalScroll(rememberScrollState())) { HomeScreen() }
                    1 -> RecordingsTabs()
                    2 -> SettingsPanel()
                }
            }
        }
    }
}

@Composable
fun HomeScreen() {
    val ctx = LocalContext.current
    val prefs = remember { PreferenceManager(ctx) }
    var autoDetect by remember { mutableStateOf(prefs.isAutoDetectEnabled) }
    var beep by remember { mutableStateOf(prefs.isBeepEnabled) }
    var granted by remember { mutableStateOf(hasPerms(ctx)) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        // RECORD_AUDIO + READ_PHONE_STATE are essential. Call-log and notification
        // access are optional and must not disable the recording monitor.
        granted = hasPerms(ctx)
        if (granted && autoDetect) startMonitor(ctx)
        if (!granted) {
            autoDetect = false
            prefs.isAutoDetectEnabled = false
        }
    }

    LaunchedEffect(Unit) {
        if (granted && autoDetect) startMonitor(ctx)
        while (true) { ShizukuRec.bind(ctx); kotlinx.coroutines.delay(3000) }
    }

    val (status, detail) = when {
        !granted -> "SETUP NEEDED" to "Tap the Automatic Call Detection switch and allow permissions."
        autoDetect -> "ACTIVE" to "Listening for calls. Recording starts automatically."
        else -> "OFF" to "Call detection is turned off."
    }

    Text("Your Call Protection", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Text("Smart recording. Clear notifications. Total control.", color = Color.LightGray, fontSize = 14.sp)
    Spacer(Modifier.height(16.dp))
    TwoWayCard()
    Spacer(Modifier.height(28.dp))

    Card(
        colors = CardDefaults.cardColors(containerColor = CardColor),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, Accent.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.background(Brush.linearGradient(listOf(Color(0xFF1D3350), CardColor))).padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Shield, null, tint = Accent, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Text("Protection Status", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                InfoButton("Recording availability depends on Android and device support. Many phones record only your own voice unless speaker is on.")
            }
            Spacer(Modifier.height(22.dp))
            Text(status, color = if (status == "ACTIVE") Accent else Color(0xFFFFB74D), fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text(detail, color = Color.LightGray, fontSize = 13.sp)
        }
    }

    Spacer(Modifier.height(18.dp))
    var showGuide by remember { mutableStateOf(false) }
    if (showGuide) TwoWayGuide { showGuide = false }
    SwitchCard("Automatic Call Detection", "Detect incoming and outgoing calls.", autoDetect && granted) { on ->
        if (on) {
            if (!ShizukuSetup.ready()) showGuide = true
            autoDetect = true
            prefs.isAutoDetectEnabled = true
            if (hasPerms(ctx)) { granted = true; startMonitor(ctx) } else launcher.launch(permissionRequestList())
        } else {
            autoDetect = false
            prefs.isAutoDetectEnabled = false
            stopMonitor(ctx)
        }
    }
}

@Composable
fun SwitchCard(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = CardColor),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color(0xFF263A52))
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(5.dp))
                Text(description, color = Color.LightGray, fontSize = 12.sp)
            }
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(checkedTrackColor = Accent)
            )
        }
    }
}

@Composable
fun FeatureCard(title: String, description: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = CardColor),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color(0xFF263A52))
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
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
fun OldRecordingsUnused() {
    val ctx = LocalContext.current
    fun load(): List<File> =
        File(ctx.getExternalFilesDir(null), "recordings").listFiles()
            ?.sortedByDescending { it.lastModified() } ?: emptyList()

    var files by remember { mutableStateOf(load()) }
    var playing by remember { mutableStateOf<String?>(null) }
    val player = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(Unit) { onDispose { player[0]?.release() } }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Recordings", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        TextButton(onClick = { files = load() }) { Text("REFRESH", color = Accent) }
    }
    Spacer(Modifier.height(12.dp))
    if (files.isEmpty()) {
        Text("No recordings yet. They appear here after a call.", color = Color.LightGray, fontSize = 15.sp)
    } else {
        LazyColumn(Modifier.fillMaxSize()) {
            items(files) { f ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    colors = CardDefaults.cardColors(containerColor = CardColor),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(f.name, color = Color.White, fontSize = 14.sp)
                            Text("${f.length() / 1024} KB", color = Color.LightGray, fontSize = 12.sp)
                        }
                        TextButton(onClick = {
                            player[0]?.release()
                            player[0] = null
                            if (playing == f.name) {
                                playing = null
                            } else {
                                try {
                                    player[0] = MediaPlayer().apply {
                                        setDataSource(f.absolutePath)
                                        prepare()
                                        setOnCompletionListener { playing = null }
                                        start()
                                    }
                                    playing = f.name
                                } catch (e: Exception) { playing = null }
                            }
                        }) { Text(if (playing == f.name) "STOP" else "PLAY", color = Accent) }
                    }
                }
            }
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
                confirmButton = { TextButton(onClick = { show = false }) { Text("GOT IT") } },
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

@Composable
fun SettingsPanel() {
    val ctx = LocalContext.current
    val prefs = remember { PreferenceManager(ctx) }
    var beep by remember { mutableStateOf(prefs.isBeepEnabled) }
    var showGuide by remember { mutableStateOf(false) }
    if (showGuide) TwoWayGuide { showGuide = false }
    Column {
        Text("⚙️ Settings", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        SwitchCard("🔔 Audible Recording Beep", "Notify participants when recording begins.", beep) { on ->
            beep = on
            prefs.isBeepEnabled = on
        }
        TwoWayCard()
        SettingsScreen()
    }
}

@Composable
fun CallShieldTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(background = Background, surface = CardColor, primary = Accent),
        content = content
    )
}

@Composable
fun TwoWayCard() {
    var info by remember { mutableStateOf(false) }
    var guide by remember { mutableStateOf(false) }
    if (guide) TwoWayGuide { guide = false }
    if (info) AlertDialog(
        onDismissRequest = { info = false },
        title = { Text("Two-way recording setup", fontWeight = FontWeight.Bold) },
        text = { Text("1. Play Store से Shizuku इंस्टॉल करें\n2. Developer options में Wireless debugging चालू करें\n3. Shizuku खोलें, Pairing करें, फिर Start दबाएँ\n4. CallShield में Shizuku की permission Allow करें\n5. Automatic Call Detection चालू रखें\n\nध्यान: Shizuku से दोनों तरफ़ की रिकॉर्डिंग अगले अपडेट में आएगी। तब तक स्पीकर ऑन रखें या Phone टैब इस्तेमाल करें।", fontWeight = FontWeight.Bold) },
        confirmButton = { TextButton(onClick = { info = false; guide = true }) { Text("पूरी गाइड", color = Accent) } },
        dismissButton = { TextButton(onClick = { info = false }) { Text("GOT IT", color = Accent) } },
        containerColor = CardColor, titleContentColor = Color.White, textContentColor = Color.White
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = Accent.copy(alpha = 0.14f)),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(2.dp, Accent),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable { guide = true }
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("🎙️ Two-way recording setup", color = Color.White, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                Text("रिकॉर्डिंग नहीं हो रही? पहले यह करें", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { info = true }) { Icon(Icons.Default.Info, "Info", tint = Accent) }
        }
    }
}
