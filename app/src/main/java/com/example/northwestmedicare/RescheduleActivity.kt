package com.example.northwestmedicare

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class RescheduleActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private var appointmentId = -1
    private var doctorName    = ""
    private var currentDate   = ""
    private var selectedDate  = ""
    private var selectedTime  = ""

    private lateinit var tvNewTime: TextView
    private lateinit var btnUpdate: Button
    private val dateButtons = mutableListOf<Button>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reschedule)

        db            = DatabaseHelper(this)
        appointmentId = intent.getIntExtra("appointment_id", -1)
        doctorName    = intent.getStringExtra("doctor_name") ?: ""
        currentDate   = intent.getStringExtra("appt_date") ?: ""
        val spec      = intent.getStringExtra("specialisation") ?: ""

        // Show current appointment info
        findViewById<TextView>(R.id.tvCurrentDoctor).text   = doctorName
        findViewById<TextView>(R.id.tvCurrentDateTime).text = "Date: $currentDate"

        tvNewTime = findViewById(R.id.tvNewTime)
        btnUpdate = findViewById(R.id.btnUpdate)

        // Set up date buttons
        val btnIds = listOf(
            R.id.btnDate0, R.id.btnDate1, R.id.btnDate2, R.id.btnDate3,
            R.id.btnDate4, R.id.btnDate5, R.id.btnDate6
        )

        val sdf     = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val display = SimpleDateFormat("EEE\nMMM dd", Locale.getDefault())

        btnIds.forEachIndexed { index, id ->
            val btn = findViewById<Button>(id)
            dateButtons.add(btn)

            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, index)
            val dateStr    = sdf.format(cal.time)
            val displayStr = when (index) {
                0 -> "Today\n${SimpleDateFormat("MMM dd", Locale.getDefault()).format(cal.time)}"
                1 -> "Tomorrow\n${SimpleDateFormat("MMM dd", Locale.getDefault()).format(cal.time)}"
                else -> display.format(cal.time)
            }

            btn.text = displayStr

            btn.setOnClickListener {
                selectedDate = dateStr
                highlightSelected(btn)
                updateTimeSlot()
            }
        }

        btnUpdate.setOnClickListener {
            if (selectedDate.isEmpty() || selectedTime.isEmpty()) {
                Toast.makeText(this, "Please select a date", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            db.updateAppointment(appointmentId, selectedDate, selectedTime)
            Toast.makeText(this, "Appointment updated!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun highlightSelected(selected: Button) {
        dateButtons.forEach { btn ->
            btn.backgroundTintList = android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("#E3F2FD")
            )
            btn.setTextColor(android.graphics.Color.parseColor("#1565C0"))
        }
        selected.backgroundTintList = android.content.res.ColorStateList.valueOf(
            android.graphics.Color.parseColor("#1565C0")
        )
        selected.setTextColor(android.graphics.Color.WHITE)
    }

    private fun updateTimeSlot() {
        val slot = db.getNextAvailableSlot(doctorName, selectedDate)
        if (slot == null) {
            tvNewTime.text    = "No slots available"
            btnUpdate.isEnabled = false
            btnUpdate.backgroundTintList = android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("#BBBBBB")
            )
        } else {
            val sdf     = SimpleDateFormat("HH:mm", Locale.getDefault())
            val out     = SimpleDateFormat("hh:mm a", Locale.getDefault())
            val display = try { out.format(sdf.parse(slot)!!) } catch (e: Exception) { slot }
            tvNewTime.text      = display
            selectedTime        = slot
            btnUpdate.isEnabled = true
            btnUpdate.backgroundTintList = android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("#F57C00")
            )
        }
    }
}