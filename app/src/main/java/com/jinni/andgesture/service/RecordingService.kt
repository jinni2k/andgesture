package com.jinni.andgesture.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.MediaRecorder
import android.os.Environment
import android.os.IBinder
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Foreground service that manages audio recording via [MediaRecorder].
 * Accepts START / STOP / TOGGLE intents from [TriggerEngineService].
 *
 * Output: MP4/AAC files saved to app-specific external Music/AndGesture/ directory.
 */
class RecordingService : Service() {

    companion object {
        const val TAG = "RecordingService"
        const val ACTION_START = "com.jinni.andgesture.RECORDING_START"
        const val ACTION_STOP = "com.jinni.andgesture.RECORDING_STOP"
        const val ACTION_TOGGLE = "com.jinni.andgesture.RECORDING_TOGGLE"
        const val CHANNEL_ID = "recording_channel"
        const val NOTIFICATION_ID = 1002

        @Volatile
        var isRecording = false
            private set
    }

    private var mediaRecorder: MediaRecorder? = null

    // ─── Lifecycle ────────────────────────────────────────────────────────────

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel()
        when (intent?.action) {
            ACTION_START -> if (!isRecording) {
                startForeground(NOTIFICATION_ID, buildNotification("🔴 녹음 준비 중..."))
                startRecording()
            }
            ACTION_STOP -> if (isRecording) stopRecording()
            ACTION_TOGGLE -> if (isRecording) stopRecording() else {
                startForeground(NOTIFICATION_ID, buildNotification("🔴 녹음 준비 중..."))
                startRecording()
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        if (isRecording) stopRecording()
        super.onDestroy()
    }

    // ─── Recording Control ────────────────────────────────────────────────────

    private fun startRecording() {
        try {
            val outputFile = createOutputFile()
            mediaRecorder = MediaRecorder(this).apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(128_000)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            isRecording = true
            Log.d(TAG, "Recording started → ${outputFile.name}")
            updateNotification("🔴 녹음 중: ${outputFile.name}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            isRecording = false
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun stopRecording() {
        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping recorder", e)
        } finally {
            mediaRecorder = null
            isRecording = false
            Log.d(TAG, "Recording stopped")
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private fun createOutputFile(): File {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val dir = File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), "AndGesture")
        dir.mkdirs()
        return File(dir, "REC_$timestamp.m4a")
    }

    private fun ensureNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "녹음 상태", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    private fun buildNotification(text: String): Notification =
        Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("AndGesture 녹음")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()

    private fun updateNotification(text: String) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, buildNotification(text))
    }
}
