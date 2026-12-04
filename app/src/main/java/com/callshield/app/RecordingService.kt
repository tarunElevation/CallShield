package com.callshield.app

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Suppress("DEPRECATION")
class RecordingService : Service() {
    private var recorder: MediaRecorder? = null
    private var tm: TelephonyManager? = null
    private var registered = false
    private var modernCb: Any? = null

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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            startForeground(NOTIF_ID, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        else
            startForeground(NOTIF_ID, note)

        if (intent?.action == ACTION_STOP) {
            PreferenceManager(this).isAutoDetectEnabled = false
            stopRecording()
            unregister()
            stopSelf()
            return START_NOT_STICKY
        }
        register()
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
        when (state) {
            TelephonyManager.CALL_STATE_OFFHOOK -> if (recorder == null) startRecording()
            TelephonyManager.CALL_STATE_IDLE -> stopRecording()
        }
    }

    private fun startRecording() {
        if (PreferenceManager(this).isBeepEnabled) BeepPlayer.play(this)
        try {
            val dir = File(getExternalFilesDir(null), "recordings").apply { mkdirs() }
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(dir, "call_$ts.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this)
            else MediaRecorder()
            r.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = r
            updateNotification("Recording in progress")
        } catch (e: Exception) {
            e.printStackTrace()
            try { recorder?.release() } catch (_: Exception) {}
            recorder = null
            updateNotification("Recording failed")
        }
    }

    private fun stopRecording() {
        val r = recorder ?: return
        try { r.stop() } catch (_: Exception) {}
        try { r.release() } catch (_: Exception) {}
        recorder = null
        updateNotification("Listening for calls")
    }

    override fun onDestroy() {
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
