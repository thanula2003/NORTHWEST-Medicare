package com.example.northwestmedicare

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.telephony.SmsManager
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.*

class BookAppointmentActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private var patientId    = -1
    private var doctorName   = ""
    private var doctorSpec   = ""
    private var selectedDate = ""
    private var selectedTime = ""

    private lateinit var tvAssignedTime: TextView
    private lateinit var btnBook: Button
    private val dateButtons = mutableListOf<Button>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_book_appointment)

        db          = DatabaseHelper(this)
        patientId   = getSharedPreferences("session", MODE_PRIVATE).getInt("patient_id", -1)
        doctorName  = intent.getStringExtra("doctor_name") ?: ""
        doctorSpec  = intent.getStringExtra("doctor_specialisation") ?: ""

        findViewById<TextView>(R.id.tvDoctorName).text     = doctorName
        findViewById<TextView>(R.id.tvSpecialisation).text = doctorSpec

        tvAssignedTime = findViewById(R.id.tvAssignedTime)
        btnBook        = findViewById(R.id.btnBook)

        // Set up date buttons
        val btnIds = listOf(
            R.id.btnDate0, R.id.btnDate1, R.id.btnDate2, R.id.btnDate3,
            R.id.btnDate4, R.id.btnDate5, R.id.btnDate6
        )

        val sdf      = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val display  = SimpleDateFormat("EEE\nMMM dd", Locale.getDefault())
        val calendar = Calendar.getInstance()

        btnIds.forEachIndexed { index, id ->
            val btn = findViewById<Button>(id)
            dateButtons.add(btn)

            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, index)
            val dateStr    = sdf.format(cal.time)
            val displayStr = if (index == 0) "Today\n${
                SimpleDateFormat("MMM dd", Locale.getDefault()).format(cal.time)
            }" else if (index == 1) "Tomorrow\n${
                SimpleDateFormat("MMM dd", Locale.getDefault()).format(cal.time)
            }" else display.format(cal.time)

            btn.text = displayStr

            btn.setOnClickListener {
                selectedDate = dateStr
                highlightSelected(btn)
                updateTimeSlot()
            }
        }

        btnBook.setOnClickListener {
            if (selectedDate.isEmpty() || selectedTime.isEmpty()) {
                Toast.makeText(this, "Please select a date", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            bookAppointment()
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
            tvAssignedTime.text = "No slots available"
            btnBook.isEnabled = false
            btnBook.backgroundTintList = android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("#BBBBBB")
            )
        } else {
            // Convert 24hr to 12hr for display
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            val out = SimpleDateFormat("hh:mm a", Locale.getDefault())
            val display = try { out.format(sdf.parse(slot)!!) } catch (e: Exception) { slot }
            tvAssignedTime.text = display
            selectedTime = slot
            btnBook.isEnabled = true
            btnBook.backgroundTintList = android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("#1565C0")
            )
        }
    }

    private fun bookAppointment() {
        db.addAppointment(patientId, doctorName, doctorSpec, selectedDate, selectedTime)

        // Get patient phone for SMS
        val patient = db.getPatient(patientId)
        val phone   = patient["phone"] ?: ""
        val name    = patient["name"] ?: ""

        val sdf     = SimpleDateFormat("HH:mm", Locale.getDefault())
        val out     = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val timeDisplay = try { out.format(sdf.parse(selectedTime)!!) } catch (e: Exception) { selectedTime }

        val msg = "Dear $name, your appointment with $doctorName ($doctorSpec) is confirmed for $selectedDate at $timeDisplay. - NORTHWEST Medicare"

        sendSms(phone, msg)

        Toast.makeText(this, "Appointment booked for $selectedDate at $timeDisplay", Toast.LENGTH_LONG).show()
        finish()
    }

    private fun sendSms(phone: String, message: String) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.SEND_SMS), 100
            )
            return
        }
        try {
            SmsManager.getDefault().sendTextMessage(phone, null, message, null, null)
            Toast.makeText(this, "SMS sent!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "SMS failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}