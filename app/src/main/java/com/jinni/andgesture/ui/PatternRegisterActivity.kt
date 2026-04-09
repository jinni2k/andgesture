package com.jinni.andgesture.ui

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.jinni.andgesture.R
import com.jinni.andgesture.engine.PatternRecorder
import com.jinni.andgesture.engine.TapDetector
import com.jinni.andgesture.model.GestureAction
import com.jinni.andgesture.model.GestureProfile
import com.jinni.andgesture.repository.GestureProfileRepository

/**
 * Screen for recording and saving a new gesture profile.
 *
 * Flow:
 *  1. User taps the phone in a rhythm pattern
 *  2. Live tap count and interval preview are shown
 *  3. User names the pattern, picks an action, and saves
 */
class PatternRegisterActivity : AppCompatActivity() {

    private lateinit var tapDetector: TapDetector
    private lateinit var patternRecorder: PatternRecorder
    private lateinit var profileRepository: GestureProfileRepository

    private lateinit var tvInstruction: TextView
    private lateinit var tvTapCount: TextView
    private lateinit var tvIntervals: TextView
    private lateinit var btnFinish: Button
    private lateinit var btnReset: Button
    private lateinit var btnSave: Button
    private lateinit var etProfileName: EditText
    private lateinit var spinnerAction: Spinner

    private val handler = Handler(Looper.getMainLooper())
    private var recordedIntervals: List<Long> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pattern_register)

        profileRepository = GestureProfileRepository(this)
        patternRecorder = PatternRecorder()

        tvInstruction = findViewById(R.id.tv_instruction)
        tvTapCount = findViewById(R.id.tv_tap_count)
        tvIntervals = findViewById(R.id.tv_intervals)
        btnFinish = findViewById(R.id.btn_finish)
        btnReset = findViewById(R.id.btn_reset)
        btnSave = findViewById(R.id.btn_save)
        etProfileName = findViewById(R.id.et_profile_name)
        spinnerAction = findViewById(R.id.spinner_action)

        spinnerAction.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            GestureAction.values().map { it.displayName }
        )

        patternRecorder.onPatternComplete = { intervals ->
            handler.post {
                recordedIntervals = intervals
                val preview = intervals.joinToString(" | ") { "${it}ms" }
                tvIntervals.text = "간격: $preview"
                tvInstruction.text = "✅ 패턴 완료! 저장하거나 다시 두드리세요."
                btnSave.isEnabled = true
            }
        }

        tapDetector = TapDetector(this) { timestampMs ->
            patternRecorder.recordTap(timestampMs)
            handler.post {
                tvTapCount.text = "탭 수: ${patternRecorder.getTapCount()}"
                tvInstruction.text = "두드리는 중... (멈추면 2.5초 후 자동 완료)"
            }
        }
        tapDetector.start()

        btnFinish.setOnClickListener { patternRecorder.finalizePattern() }

        btnReset.setOnClickListener {
            patternRecorder.reset()
            recordedIntervals = emptyList()
            tvTapCount.text = "탭 수: 0"
            tvIntervals.text = ""
            tvInstruction.text = "핸드폰을 두드려 패턴을 입력하세요"
            btnSave.isEnabled = false
        }

        btnSave.setOnClickListener {
            val name = etProfileName.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(this, "패턴 이름을 입력하세요", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (recordedIntervals.isEmpty()) {
                Toast.makeText(this, "패턴을 먼저 두드리세요", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val action = GestureAction.values()[spinnerAction.selectedItemPosition]
            profileRepository.saveProfile(
                GestureProfile(name = name, tapIntervals = recordedIntervals, action = action)
            )
            Toast.makeText(this, "『$name』패턴 저장 완료!", Toast.LENGTH_SHORT).show()
            finish()
        }

        btnSave.isEnabled = false
    }

    override fun onDestroy() {
        tapDetector.stop()
        super.onDestroy()
    }
}
