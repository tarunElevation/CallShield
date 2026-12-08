package com.callshield.app

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.media.MediaRecorder
import android.os.IBinder
import android.os.ParcelFileDescriptor
import rikka.shizuku.Shizuku

@androidx.annotation.Keep
class RecUserService() : IRecService.Stub() {
    constructor(c: Context) : this()
    private var rec: MediaRecorder? = null

    override fun destroy() { stop(); System.exit(0) }

    override fun start(out: ParcelFileDescriptor, source: Int): Boolean {
        var m: MediaRecorder? = null
        return try {
            m = MediaRecorder()
            m.setAudioSource(source)
            m.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            m.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            m.setAudioEncodingBitRate(96000)
            m.setAudioSamplingRate(44100)
            m.setOutputFile(out.fileDescriptor)
            m.prepare()
            m.start()
            rec = m
            true
        } catch (e: Throwable) {
            try { m?.release() } catch (_: Throwable) {}
            rec = null
            false
        }
    }

    override fun stop(): Int {
        val m = rec ?: return 0
        var amp = 0
        try { amp = m.maxAmplitude } catch (_: Throwable) {}
        try { m.stop() } catch (_: Throwable) {}
        try { m.release() } catch (_: Throwable) {}
        rec = null
        return amp
    }
}

object ShizukuRec {
    private var svc: IRecService? = null
    private var binding = false
    private val conn = object : ServiceConnection {
        override fun onServiceConnected(n: ComponentName?, b: IBinder?) {
            svc = IRecService.Stub.asInterface(b); binding = false
        }
        override fun onServiceDisconnected(n: ComponentName?) { svc = null }
    }

    fun bind(ctx: Context) {
        if (svc != null || binding || !ShizukuSetup.ready()) return
        try {
            binding = true
            val args = Shizuku.UserServiceArgs(ComponentName(ctx.packageName, RecUserService::class.java.name))
                .daemon(false).processNameSuffix("rec").debuggable(false).version(1)
            Shizuku.bindUserService(args, conn)
        } catch (_: Throwable) { binding = false }
    }

    fun ready() = svc != null
    fun start(pfd: ParcelFileDescriptor): Boolean = try { svc?.start(pfd, 4) ?: false } catch (_: Throwable) { false }
    fun stop(): Int = try { svc?.stop() ?: 0 } catch (_: Throwable) { 0 }
}
