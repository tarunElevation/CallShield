package com.callshield.app

import android.Manifest
import android.app.*
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.CallLog
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Suppress("DEPRECATION")
class RecordingService : Service() {
    private var recorder: MediaRecorder? = null
    private var szActive = false
    private fun isRec() = recorder != null || szActive
    private var tm: TelephonyManager? = null
    private var registered = false
    private var modernCb: Any? = null

    private var currentFile: File? = null
    private var startWall = 0L
    private var startElapsed = 0L
    private var maxAmp = 0
    private val handler = Handler(Looper.getMainLooper())
    private val poll = object : Runnable {
        override fun run() {
            try { recorder?.let { maxAmp = maxOf(maxAmp, it.maxAmplitude) } } catch (_: Exception) {}
            if (isRec()) handler.postDelayed(this, 500)
        }
    }

    private var voip: String? = null
    private var usedSrc = 6
    private var cellActive = false
    private val watch = object : Runnable {
        override fun run() {
            val inComm = getSystemService(AudioManager::class.java).mode == AudioManager.MODE_IN_COMMUNICATION
            if (!cellActive && inComm && !isRec()) startRecording(CallAccessibilityService.lastApp)
            else if (voip != null && !inComm) stopRecording()
            handler.postDelayed(this, 1000)
        }
    }

    private val legacyCb by lazy {
        object : PhoneStateListener() {
            override fun onCallStateChanged(state: Int, phoneNumber: String?) = handleState(state)
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private inner class ModernCb : TelephonyCallback(), TelephonyCallback.CallStateListener {
        override fun onCallStateChanged(state: Int) = handleState(state)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val note = buildNotification("Listening for calls")
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
                startForeground(NOTIF_ID, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            else startForeground(NOTIF_ID, note)
        } catch (e: Exception) {
            e.printStackTrace()
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent?.action == ACTION_STOP) {
            PreferenceManager(this).isAutoDetectEnabled = false
            stopRecording()
            unregister()
            stopSelf()
            return START_NOT_STICKY
        }
        register()
        handler.removeCallbacks(watch)
        handler.post(watch)
        return START_STICKY
    }

    private fun register() {
        if (registered) return
        tm = getSystemService(TELEPHONY_SERVICE) as TelephonyManager
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val cb = ModernCb()
                modernCb = cb
                tm?.registerTelephonyCallback(mainExecutor, cb)
            } else {
                tm?.listen(legacyCb, PhoneStateListener.LISTEN_CALL_STATE)
            }
            registered = true
        } catch (e: SecurityException) {
            e.printStackTrace()
            stopSelf()
        }
    }

    private fun unregister() {
        if (!registered) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (modernCb as? TelephonyCallback)?.let { tm?.unregisterTelephonyCallback(it) }
            } else {
                tm?.listen(legacyCb, PhoneStateListener.LISTEN_NONE)
            }
        } catch (_: Exception) {}
        registered = false
    }

    private fun handleState(state: Int) {
        cellActive = state != TelephonyManager.CALL_STATE_IDLE
        when (state) {
            TelephonyManager.CALL_STATE_OFFHOOK -> {
                if (voip != null) stopRecording()
                if (!isRec()) startRecording()
            }
            TelephonyManager.CALL_STATE_IDLE -> if (voip == null) stopRecording()
        }
    }

    private fun startRecording(app: String? = null) {
        if (PreferenceManager(this).isBeepEnabled) BeepPlayer.play(this)
        try {
            val root = File(getExternalFilesDir(null), "recordings")
            // Cellular recordings use the root directory too; create it before
            // opening the output file or every recorder backend fails with ENOENT.
            if (!root.exists() && !root.mkdirs()) {
                throw IllegalStateException("Cannot create recordings folder")
            }
            val dir = if (app == null) root else File(root, "$app/Audio").apply {
                if (!exists() && !mkdirs()) throw IllegalStateException("Cannot create app recordings folder")
            }
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(dir, "call_$ts.m4a")
            val szBad = getSharedPreferences("CallShieldPrefs", android.content.Context.MODE_PRIVATE).getBoolean("sz_bad", false)
            if (app == null && !szBad && ShizukuRec.ready()) {
                var pfd: android.os.ParcelFileDescriptor? = null
                var ok = false
                try {
                    pfd = android.os.ParcelFileDescriptor.open(file, android.os.ParcelFileDescriptor.MODE_READ_WRITE or android.os.ParcelFileDescriptor.MODE_CREATE or android.os.ParcelFileDescriptor.MODE_TRUNCATE)
                    ok = ShizukuRec.start(pfd)
                } catch (_: Throwable) {}
                try { pfd?.close() } catch (_: Throwable) {}
                if (ok) {
                    szActive = true
                    usedSrc = 4
                    voip = null
                    currentFile = file
                    startWall = System.currentTimeMillis()
                    startElapsed = SystemClock.elapsedRealtime()
                    maxAmp = 0
                    handler.postDelayed(poll, 500)
                    updateNotification("Recording in progress (two-way)")
                    return
                }
            }
            var made: MediaRecorder? = null
            for (src in listOf(PreferenceManager(this).audioSource, 6, 1, 7).distinct()) {
                val m = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this) else MediaRecorder()
                try {
                    m.setAudioSource(src)
                    m.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    m.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    m.setAudioEncodingBitRate(96000)
                    m.setAudioSamplingRate(44100)
                    m.setOutputFile(file.absolutePath)
                    m.prepare()
                    m.start()
                    made = m
                    usedSrc = src
                    break
                } catch (e: Exception) { m.release() }
            }
            val r = made ?: throw IllegalStateException("no audio source")
            voip = app
            recorder = r
            currentFile = file
            startWall = System.currentTimeMillis()
            startElapsed = SystemClock.elapsedRealtime()
            maxAmp = 0
            handler.postDelayed(poll, 500)
            updateNotification("Recording in progress")
        } catch (e: Exception) {
            e.printStackTrace()
            try { recorder?.release() } catch (_: Exception) {}
            recorder = null
            updateNotification("Recording failed")
        }
    }

    private fun stopRecording() {
        if (szActive) {
            szActive = false
            handler.removeCallbacks(poll)
            maxAmp = maxOf(maxAmp, ShizukuRec.stop())
            recorder = null
            finishRec()
            return
        }
        val r = recorder ?: return
        handler.removeCallbacks(poll)
        try { maxAmp = maxOf(maxAmp, r.maxAmplitude) } catch (_: Exception) {}
        try { r.stop() } catch (_: Exception) {}
        try { r.release() } catch (_: Exception) {}
        recorder = null
        finishRec()
    }

    private fun finishRec() {
        val app = voip
        voip = null
        val file = currentFile
        val start = startWall
        val dur = SystemClock.elapsedRealtime() - startElapsed
        val amp = maxAmp
        if (usedSrc == 4 && dur > 8000) getSharedPreferences("CallShieldPrefs", android.content.Context.MODE_PRIVATE).edit().putBoolean("sz_bad", amp < 200).apply()
        if (dur > 8000 && usedSrc != 4) PreferenceManager(this).saveLevel(usedSrc, amp)
        updateNotification("Listening for calls")
        if (file != null) {
            Thread {
                Thread.sleep(1500)
                saveMeta(file, start, dur, amp, app)
            }.start()
        }
    }

    private fun saveMeta(file: File, start: Long, dur: Long, amp: Int, app: String?) {
        val j = JSONObject().put("start", start).put("durationMs", dur).put("maxAmp", amp)
        try {
            if (app != null) j.put("name", "$app call")
            if (app == null && ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG)
                == PackageManager.PERMISSION_GRANTED
            ) {
                contentResolver.query(
                    CallLog.Calls.CONTENT_URI,
                    arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE, CallLog.Calls.DATE),
                    null, null, "${CallLog.Calls.DATE} DESC"
                )?.use { c ->
                    if (c.moveToFirst() && c.getLong(3) >= start - 120_000) {
                        j.put("number", c.getString(0) ?: "")
                        j.put("name", c.getString(1) ?: "")
                        j.put("type", c.getInt(2))
                    }
                }
            }
            val meta = File(file.parentFile, file.nameWithoutExtension + ".json")
            if (Library.isExcluded(this, j.optString("number"))) file.delete()
            else meta.writeText(j.toString())
            Library.cleanOld(this)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(watch)
        stopRecording()
        unregister()
        super.onDestroy()
    }

    private fun updateNotification(text: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID, buildNotification(text))
    }

    private fun buildNotification(text: String): Notification {
        val stopIntent = PendingIntent.getService(
            this, 0,
            Intent(this, RecordingService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("CallShield")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "CallShield", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    companion object {
        const val CHANNEL_ID = "callshield_rec"
        const val NOTIF_ID = 1001
        const val ACTION_STOP = "com.callshield.STOP"
    }
}
