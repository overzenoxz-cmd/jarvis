package com.jarvis.assistant

import ai.picovoice.porcupine.Porcupine
import ai.picovoice.porcupine.PorcupineException
import ai.picovoice.porcupine.PorcupineManager
import ai.picovoice.porcupine.PorcupineManagerCallback
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.pm.ServiceInfo
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.core.app.NotificationCompat

/**
 * Service latar depan yang hanya mendengarkan kata kunci "Jarvis" (offline, via Porcupine).
 * Setelah kata kunci terdeteksi: tampil overlay -> dengar perintah -> jalankan -> ucapkan balasan.
 */
class JarvisService : Service() {

    companion object {
        @Volatile
        var running = false
        const val CHANNEL = "jarvis_channel"
        const val ACTION_STOP = "com.jarvis.assistant.STOP"
    }

    private val handler = Handler(Looper.getMainLooper())
    private var porcupine: PorcupineManager? = null
    private var recognizer: SpeechRecognizer? = null
    private lateinit var tts: TtsManager
    private lateinit var overlay: OverlayView

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        tts = TtsManager(this)
        overlay = OverlayView(this)
        val channel = NotificationChannel(CHANNEL, "Jarvis", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(1, notification)
        }
        running = true
        startWakeWord()
        return START_STICKY
    }

    private fun buildNotification() = run {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, JarvisService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
        )
        NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Jarvis aktif")
            .setContentText("Menunggu kata kunci \"Jarvis\"")
            .setOngoing(true)
            .setContentIntent(open)
            .addAction(0, "Matikan", stop)
            .build()
    }

    private fun startWakeWord() {
        porcupine?.let {
            try {
                it.start()
            } catch (_: PorcupineException) {
            }
            return
        }
        val key = Prefs.accessKey(this)
        if (key.isBlank()) {
            Toast.makeText(this, R.string.access_key_needed, Toast.LENGTH_LONG).show()
            stopSelf()
            return
        }
        try {
            porcupine = PorcupineManager.Builder()
                .setAccessKey(key)
                .setKeyword(Porcupine.BuiltInKeyword.JARVIS)
                .build(this, PorcupineManagerCallback { handler.post { onWakeWord() } })
            porcupine?.start()
        } catch (e: PorcupineException) {
            Toast.makeText(this, "Porcupine: ${e.message}", Toast.LENGTH_LONG).show()
            stopSelf()
        }
    }

    private fun onWakeWord() {
        try {
            porcupine?.stop()
        } catch (_: PorcupineException) {
        }
        overlay.show("Jarvis: ya, saya mendengarkan…")
        tts.speak("Ya?") { handler.post { listen() } }
    }

    private fun listen() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            finishCycle("Pengenalan suara tidak tersedia di perangkat ini.")
            return
        }
        recognizer?.destroy()
        val r = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull().orEmpty()
                handleSpeech(text)
            }

            override fun onError(error: Int) {
                finishCycle(null)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val t = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!t.isNullOrBlank()) overlay.show("“$t”")
            }

            override fun onReadyForSpeech(params: Bundle?) {
                overlay.show("Mendengarkan…")
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        r.startListening(i)
    }

    private fun handleSpeech(text: String) {
        val reply = CommandProcessor.handle(this, text)
        overlay.show(reply)
        tts.speak(reply) { handler.post { finishCycle(null) } }
    }

    private fun finishCycle(message: String?) {
        if (message != null) overlay.show(message)
        handler.postDelayed({
            overlay.hide()
            recognizer?.destroy()
            recognizer = null
            if (running) startWakeWord()
        }, 900)
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        try {
            porcupine?.stop()
            porcupine?.delete()
        } catch (_: Exception) {
        }
        porcupine = null
        recognizer?.destroy()
        recognizer = null
        tts.shutdown()
        overlay.hide()
        super.onDestroy()
    }
}
