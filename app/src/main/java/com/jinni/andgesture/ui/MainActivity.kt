package com.jinni.andgesture.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.jinni.andgesture.R
import com.jinni.andgesture.repository.GestureProfileRepository
import com.jinni.andgesture.service.TriggerEngineService

class MainActivity : AppCompatActivity() {

    private lateinit var profileRepository: GestureProfileRepository
    private lateinit var tvStatus: TextView
    private lateinit var tvProfileCount: TextView
    private lateinit var tvLog: TextView
    private lateinit var btnToggleEngine: Button
    private lateinit var btnAddProfile: Button

    private var isEngineRunning = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.all { it }) startEngine()
        else tvStatus.text = "❌ 권한이 거부되었습니다."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        profileRepository = GestureProfileRepository(this)

        tvStatus = findViewById(R.id.tv_status)
        tvProfileCount = findViewById(R.id.tv_profile_count)
        tvLog = findViewById(R.id.tv_log)
        btnToggleEngine = findViewById(R.id.btn_toggle_engine)
        btnAddProfile = findViewById(R.id.btn_add_profile)

        btnToggleEngine.setOnClickListener {
            if (isEngineRunning) stopEngine() else requestPermissionsAndStart()
        }

        btnAddProfile.setOnClickListener {
            startActivity(Intent(this, PatternRegisterActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        refreshProfileCount()
    }

    private fun requestPermissionsAndStart() {
        val required = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            required.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val denied = required.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (denied.isEmpty()) startEngine()
        else permissionLauncher.launch(denied.toTypedArray())
    }

    private fun startEngine() {
        startForegroundService(
            Intent(this, TriggerEngineService::class.java)
                .setAction(TriggerEngineService.ACTION_START)
        )
        isEngineRunning = true
        tvStatus.text = "✅ 엔진 실행 중"
        btnToggleEngine.text = "엔진 중지"
        appendLog("▶ 엔진 시작됨")
    }

    private fun stopEngine() {
        stopService(Intent(this, TriggerEngineService::class.java))
        isEngineRunning = false
        tvStatus.text = "⏸ 엔진 중지됨"
        btnToggleEngine.text = "엔진 시작"
        appendLog("■ 엔진 중지됨")
    }

    private fun refreshProfileCount() {
        val count = profileRepository.getProfiles().size
        tvProfileCount.text = "등록된 패턴: $count 개"
    }

    private fun appendLog(line: String) {
        tvLog.text = "${tvLog.text}\n$line".takeLast(800)
    }
}
