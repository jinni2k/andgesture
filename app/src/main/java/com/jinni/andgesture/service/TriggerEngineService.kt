package com.jinni.andgesture.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.jinni.andgesture.engine.DtwMatcher
import com.jinni.andgesture.engine.TapDetector
import com.jinni.andgesture.model.GestureAction
import com.jinni.andgesture.repository.GestureProfileRepository
import com.jinni.andgesture.ui.MainActivity

/**
 * Background foreground service that:
 *  1. Keeps the accelerometer alive via PARTIAL_WAKE_LOCK implicitly through foreground state
 *  2. Buffers recent tap timestamps
 *  3. After [PATTERN_TIMEOUT_MS] of silence, evaluates the buffer against saved profiles via DTW
 *  4. Fires the matched profile's action (start/stop recording)
 */
class TriggerEngineService : Service() {

    companion object {
        const val TAG = "TriggerEngine"
        const val ACTION_START = "com.jinni.andgesture.START_ENGINE"
        const val ACTION_STOP = "com.jinni.andgesture.STOP_ENGINE"
        const val CHANNEL_ID = "trigger_engine_channel"
        const val NOTIFICATION_ID = 1001
        private const val PATTERN_TIMEOUT_MS = 2500L
    }

    private lateinit var tapDetector: TapDetector
    private lateinit var profileRepository: GestureProfileRepository

    private val tapTimestamps = mutableListOf<Long>()
    private val handler = Handler(Looper.getMainLooper())
    private var patternTimeoutRunnable: Runnable? = null

    // ─── Lifecycle ───────────────────────────────────────────────────────────

    override fun onCreate() {
        super.onCreate()
        profileRepository = GestureProfileRepository(this)
        tapDetector = TapDetector(this, ::onTapDetected)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildNotification("대기 중 — 탭 패턴 감지")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        tapDetector.start()
        Log.d(TAG, "Engine started")
        return START_STICKY
    }

    override fun onDestroy() {
        tapDetector.stop()
        patternTimeoutRunnable?.let { handler.removeCallbacks(it) }
        Log.d(TAG, "Engine stopped")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ─── Tap & Pattern Logic ──────────────────────────────────────────────────

    private fun onTapDetected(timestampMs: Long) {
        Log.d(TAG, "Tap #${tapTimestamps.size + 1} at $timestampMs")

        patternTimeoutRunnable?.let { handler.removeCallbacks(it) }
        tapTimestamps.add(timestampMs)

        val runnable = Runnable { evaluatePattern() }
        patternTimeoutRunnable = runnable
        handler.postDelayed(runnable, PATTERN_TIMEOUT_MS)
    }

    private fun evaluatePattern() {
        if (tapTimestamps.size < 2) {
            tapTimestamps.clear()
            return
        }

        val intervals = tapTimestamps.zipWithNext { a, b -> b - a }
        Log.d(TAG, "Evaluating: taps=${tapTimestamps.size}, intervals=$intervals")
        tapTimestamps.clear()

        val matchedProfile = profileRepository.getEnabledProfiles()
            .firstOrNull { profile ->
                DtwMatcher.isMatch(profile.tapIntervals, intervals, profile.tolerancePercent)
            }

        if (matchedProfile != null) {
            Log.d(TAG, "Matched: ${matchedProfile.name} → ${matchedProfile.action}")
            triggerAction(matchedProfile.action)
        } else {
            Log.d(TAG, "No pattern matched")
        }
    }

    private fun triggerAction(action: GestureAction) {
        val recordingIntent = Intent(this, RecordingService::class.java)
        when (action) {
            GestureAction.START_RECORDING -> {
                updateNotification("🔴 녹음 중...")
                startService(recordingIntent.setAction(RecordingService.ACTION_START))
            }
            GestureAction.STOP_RECORDING -> {
                updateNotification("대기 중 — 탭 패턴 감지")
                startService(recordingIntent.setAction(RecordingService.ACTION_STOP))
            }
            GestureAction.TOGGLE_RECORDING -> {
                startService(recordingIntent.setAction(RecordingService.ACTION_TOGGLE))
            }
        }
    }

    // ─── Notification Helpers ─────────────────────────────────────────────────

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "AndGesture 엔진",
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = "탭 패턴 감지 서비스" }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(statusText: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("AndGesture")
            .setContentText(statusText)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(statusText: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(statusText))
    }
}
