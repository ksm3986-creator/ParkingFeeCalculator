package com.example.parkingfee

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.parkingfee.databinding.ActivityMainBinding
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // 주차 중인 차량 한 대의 정보
    private data class ParkedCar(
        val id: Long,
        val plate: String,
        val entryTime: Long,
        val elapsedView: TextView
    )

    private val parkedCars = mutableListOf<ParkedCar>()
    private val handler = Handler(Looper.getMainLooper())
    private var tickingRunnable: Runnable? = null

    // 직접 입력 모드 상태
    private val manualStartCal: Calendar = Calendar.getInstance()
    private val manualEndCal: Calendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupModeToggle()
        setupTimerMode()
        setupManualMode()
        updateEmptyState()
    }

    // ---------- 모드 전환 ----------

    private fun setupModeToggle() {
        binding.radioGroupMode.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == binding.radioTimerMode.id) {
                binding.layoutTimerMode.visibility = View.VISIBLE
                binding.layoutManualMode.visibility = View.GONE
            } else {
                binding.layoutTimerMode.visibility = View.GONE
                binding.layoutManualMode.visibility = View.VISIBLE
            }
        }
    }

    // ---------- 타이머 모드 (다중 차량) ----------

    private fun setupTimerMode() {
        binding.btnAddCar.setOnClickListener {
            val plate = binding.etPlateNumber.text.toString().trim()
            if (plate.isEmpty()) {
                Toast.makeText(this, "차량번호를 입력해주세요", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (parkedCars.any { it.plate == plate }) {
                Toast.makeText(this, "이미 주차 중인 차량번호입니다", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            addParkedCar(plate)
            binding.etPlateNumber.text?.clear()
            updateEmptyState()
            ensureTicking()
        }
    }

    private fun addParkedCar(plate: String) {
        val entryTime = System.currentTimeMillis()
        val id = entryTime

        // 행 전체 컨테이너
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_row)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }

        // 차량번호 + 입차시각 + 경과시간 텍스트
        val infoContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        val plateView = TextView(this).apply {
            text = plate
            textSize = 15f
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_primary))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

        val elapsedView = TextView(this).apply {
            text = "입차 ${formatClock(entryTime)} · 경과 00:00:00"
            textSize = 13f
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_secondary))
        }

        infoContainer.addView(plateView)
        infoContainer.addView(elapsedView)

        // 출차 버튼
        val exitButton = MaterialButton(this).apply {
            text = "출차"
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        row.addView(infoContainer)
        row.addView(exitButton)

        val car = ParkedCar(id = id, plate = plate, entryTime = entryTime, elapsedView = elapsedView)
        parkedCars.add(car)

        exitButton.setOnClickListener {
            exitCar(car, row)
        }

        binding.llParkedCars.addView(row)
    }

    private fun exitCar(car: ParkedCar, rowView: View) {
        val elapsedMillis = System.currentTimeMillis() - car.entryTime
        val minutes = ceil(elapsedMillis / 60000.0).toInt().coerceAtLeast(0)

        showResult(minutes, car.plate, binding.tvResultTimer)

        parkedCars.remove(car)
        binding.llParkedCars.removeView(rowView)
        updateEmptyState()

        if (parkedCars.isEmpty()) {
            stopTicking()
        }
    }

    private fun ensureTicking() {
        if (tickingRunnable == null) {
            startTicking()
        }
    }

    private fun startTicking() {
        tickingRunnable = object : Runnable {
            override fun run() {
                val now = System.currentTimeMillis()
                for (car in parkedCars) {
                    val elapsed = now - car.entryTime
                    car.elapsedView.text = "입차 ${formatClock(car.entryTime)} · 경과 ${formatElapsed(elapsed)}"
                }
                handler.postDelayed(this, 1000)
            }
        }
        handler.post(tickingRunnable!!)
    }

    private fun stopTicking() {
        tickingRunnable?.let { handler.removeCallbacks(it) }
        tickingRunnable = null
    }

    private fun updateEmptyState() {
        binding.tvEmptyState.visibility = if (parkedCars.isEmpty()) View.VISIBLE else View.GONE
    }

    // ---------- 직접 입력 모드 ----------

    private fun setupManualMode() {
        updateManualLabels()

        binding.btnStartDate.setOnClickListener { pickDate(manualStartCal) }
        binding.btnStartTime.setOnClickListener { pickTime(manualStartCal) }
        binding.btnEndDate.setOnClickListener { pickDate(manualEndCal) }
        binding.btnEndTime.setOnClickListener { pickTime(manualEndCal) }

        binding.btnCalculateManual.setOnClickListener {
            val diffMillis = manualEndCal.timeInMillis - manualStartCal.timeInMillis
            if (diffMillis <= 0) {
                Toast.makeText(this, "종료 시각이 시작 시각보다 나중이어야 합니다", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val minutes = ceil(diffMillis / 60000.0).toInt()
            val plate = binding.etPlateNumber.text.toString().trim()
            showResult(minutes, plate, binding.tvResultManual)
        }
    }

    private fun pickDate(cal: Calendar) {
        DatePickerDialog(
            this,
            { _, year, month, day ->
                cal.set(Calendar.YEAR, year)
                cal.set(Calendar.MONTH, month)
                cal.set(Calendar.DAY_OF_MONTH, day)
                updateManualLabels()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun pickTime(cal: Calendar) {
        TimePickerDialog(
            this,
            { _, hour, minute ->
                cal.set(Calendar.HOUR_OF_DAY, hour)
                cal.set(Calendar.MINUTE, minute)
                cal.set(Calendar.SECOND, 0)
                updateManualLabels()
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            true
        ).show()
    }

    private fun updateManualLabels() {
        val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.KOREA)
        val sdfTime = SimpleDateFormat("HH:mm", Locale.KOREA)
        binding.btnStartDate.text = sdfDate.format(manualStartCal.time)
        binding.btnStartTime.text = sdfTime.format(manualStartCal.time)
        binding.btnEndDate.text = sdfDate.format(manualEndCal.time)
        binding.btnEndTime.text = sdfTime.format(manualEndCal.time)
    }

    // ---------- 공통: 요금 계산 ----------

    private fun showResult(totalMinutes: Int, plate: String, resultView: TextView) {
        val baseFee = binding.etBaseFee.text.toString().toIntOrNull() ?: 0
        val baseMinutes = binding.etBaseMinutes.text.toString().toIntOrNull() ?: 0
        val unitMinutes = binding.etUnitMinutes.text.toString().toIntOrNull() ?: 10
        val unitFee = binding.etUnitFee.text.toString().toIntOrNull() ?: 0

        val extraMinutes = (totalMinutes - baseMinutes).coerceAtLeast(0)
        val units = if (unitMinutes > 0) ceil(extraMinutes / unitMinutes.toDouble()).toInt() else 0
        val totalFee = baseFee + units * unitFee

        val hours = totalMinutes / 60
        val mins = totalMinutes % 60

        val plateLine = if (plate.isNotEmpty()) "차량번호: $plate\n" else ""

        resultView.text = "${plateLine}주차 시간: ${hours}시간 ${mins}분\n주차 요금: ${formatWon(totalFee)}원"
        resultView.visibility = View.VISIBLE
    }

    private fun formatWon(amount: Int): String {
        return String.format(Locale.KOREA, "%,d", amount)
    }

    private fun formatClock(millis: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.KOREA)
        return sdf.format(Date(millis))
    }

    private fun formatElapsed(millis: Long): String {
        val totalSeconds = millis / 1000
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return String.format(Locale.KOREA, "%02d:%02d:%02d", h, m, s)
    }

    private fun dp(value: Int): Int {
        val density = resources.displayMetrics.density
        return (value * density).toInt()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopTicking()
    }
}
