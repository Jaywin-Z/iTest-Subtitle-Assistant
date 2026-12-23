package com.example.itestsubtitle

import android.app.*
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.media.projection.MediaProjection.Callback
import android.os.Handler
import android.os.Looper
import android.os.Build
import android.os.IBinder
import android.util.Log
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import kotlin.concurrent.thread

class CaptureService : Service() {
    private var recorder: AudioRecord? = null
    private var worker: Thread? = null
    private var projection: MediaProjection? = null
    @Volatile private var running = false
    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private var translationEngine: TranslationEngine? = null
    private val projectionCallback = object : Callback() { override fun onStop() { stopSelf() } }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val notification = Notification.Builder(this, "capture")
            .setContentTitle("iTest 听力字幕正在运行")
            .setContentText("系统音频捕获已由用户启动；点击应用可停止。")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        startForeground(7, notification)
        val code = intent?.getIntExtra("resultCode", Activity.RESULT_CANCELED) ?: return START_NOT_STICKY
        val data: Intent = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra("projectionData", Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra("projectionData")
        } ?: return START_NOT_STICKY
        if (code != Activity.RESULT_OK) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = mgr.getMediaProjection(code, data)
            projection?.registerCallback(projectionCallback, Handler(Looper.getMainLooper()))
            beginCapture()
        } catch (e: Exception) {
            Log.e("iTestSubtitle", "Unable to start MediaProjection", e)
            OverlayService.update("系统音频授权启动失败，请返回应用重新授权。")
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun beginCapture() {
        val modelDir = File(getExternalFilesDir(null), "vosk-model-en")
        if (!File(modelDir, "am").exists()) {
            OverlayService.update("缺少英语模型：请按 README 放入 vosk-model-small-en-us-0.15")
            stopSelf()
            return
        }
        try {
            model = Model(modelDir.absolutePath)
            recognizer = Recognizer(model, 16000.0f)
            val config = AudioPlaybackCaptureConfiguration.Builder(projection!!)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(16000)
                .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                .build()
            val min = AudioRecord.getMinBufferSize(16000,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            if (min <= 0) error("设备不支持 16kHz 单声道音频捕获（错误码 $min）")
            recorder = AudioRecord.Builder().setAudioFormat(format)
                .setBufferSizeInBytes(maxOf(min, 8192))
                .setAudioPlaybackCaptureConfig(config).build()
            if (recorder?.state != AudioRecord.STATE_INITIALIZED) {
                error("系统音频录制器初始化失败")
            }
            recorder?.startRecording()
            if (recorder?.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                error("系统音频录制器未进入录音状态")
            }
            running = true
            worker = thread(name = "PlaybackCaption") {
                val buffer = ByteArray(4096)
                while (running) {
                    val activeRecorder = recorder ?: break
                    val n = activeRecorder.read(buffer, 0, buffer.size)
                    if (n == AudioRecord.ERROR_DEAD_OBJECT || n == AudioRecord.ERROR_INVALID_OPERATION) {
                        Log.e("iTestSubtitle", "AudioRecord stopped unexpectedly: $n")
                        OverlayService.update("系统音频捕获已中断，请重新开始监听。")
                        running = false
                        Handler(Looper.getMainLooper()).post { stopSelf() }
                        break
                    }
                    if (n > 0) {
                        val r = recognizer
                        if (r != null && r.acceptWaveForm(buffer, n)) {
                            val text = JSONObject(r.result).optString("text")
                            if (text.isNotBlank()) {
                                SubtitleStore.add(this@CaptureService, text)
                                if (getSharedPreferences("ui", MODE_PRIVATE).getBoolean("bilingual", true)) {
                                    if (translationEngine == null) translationEngine = TranslationEngine()
                                    OverlayService.updateFinal(text, "正在翻译…")
                                    val online = getSharedPreferences("translation", MODE_PRIVATE).getBoolean("online_enabled", false)
                                    if (online) {
                                        translationEngine?.translateOnline(this@CaptureService, text) { translated ->
                                            OverlayService.updateFinal(text, translated ?: "在线翻译暂不可用；英文字幕仍已保存。")
                                        }
                                    } else {
                                        translationEngine?.translateLocal(this@CaptureService, text) { translated ->
                                            OverlayService.updateFinal(text, translated ?: "本地翻译暂不可用；英文字幕仍已保存。")
                                        }
                                    }
                                } else OverlayService.updateFinal(text, "")
                            }
                        } else if (r != null) {
                            val partial = JSONObject(r.partialResult).optString("partial")
                            if (partial.isNotBlank()) OverlayService.updatePreview(partial)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("iTestSubtitle", "Capture failed", e)
            OverlayService.update("无法捕获此应用音频：" + (e.message ?: "未知错误"))
            stopSelf()
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(
                "capture", "系统声音字幕", NotificationManager.IMPORTANCE_LOW))
        }
    }

    override fun onDestroy() {
        running = false
        try { recorder?.stop() } catch (_: Exception) {}
        try { worker?.join(500) } catch (_: InterruptedException) { Thread.currentThread().interrupt() }
        worker = null
        try { recorder?.release() } catch (_: Exception) {}
        recorder = null
        recognizer?.close()
        translationEngine?.close()
        model?.close()
        try { projection?.unregisterCallback(projectionCallback) } catch (_: Exception) {}
        projection?.stop()
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
