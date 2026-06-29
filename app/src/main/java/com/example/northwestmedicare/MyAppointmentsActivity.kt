package com.example.northwestmedicare

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Locale

class MyAppointmentsActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private var patientId = -1

    private lateinit var listUpcoming: ListView
    private lateinit var listPrevious: ListView
    private lateinit var tvNoUpcoming: TextView
    private lateinit var tvNoPrevious: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_appointments)

        db        = DatabaseHelper(this)
        patientId = getSharedPreferences("session", MODE_PRIVATE).getInt("patient_id", -1)

        listUpcoming  = findViewById(R.id.listUpcoming)
        listPrevious  = findViewById(R.id.listPrevious)
        tvNoUpcoming  = findViewById(R.id.tvNoUpcoming)
        tvNoPrevious  = findViewById(R.id.tvNoPrevious)

        loadAppointments()
    }

    override fun onResume() {
        super.onResume()
        loadAppointments()
    }

    private fun loadAppointments() {
        val upcoming = db.getUpcomingAppointments(patientId)
        val previous = db.getPreviousAppointments(patientId)

        // Upcoming list
        if (upcoming.isEmpty()) {
            listUpcoming.visibility  = View.GONE
            tvNoUpcoming.visibility  = View.VISIBLE
        } else {
            listUpcoming.visibility  = View.VISIBLE
            tvNoUpcoming.visibility  = View.GONE
            listUpcoming.adapter     = AppointmentAdapter(upcoming, true)
            setListViewHeight(listUpcoming)
        }

        // Previous list
        if (previous.isEmpty()) {
            listPrevious.visibility  = View.GONE
            tvNoPrevious.visibility  = View.VISIBLE
        } else {
            listPrevious.visibility  = View.VISIBLE
            tvNoPrevious.visibility  = View.GONE
            listPrevious.adapter     = AppointmentAdapter(previous, false)
            setListViewHeight(listPrevious)
        }
    }

    // Fix ListView height inside ScrollView
    private fun setListViewHeight(listView: ListView) {
        val adapter = listView.adapter ?: return
        var totalHeight = 0
        for (i in 0 until adapter.count) {
            val item = adapter.getView(i, null, listView)
            item.measure(
                View.MeasureSpec.makeMeasureSpec(listView.width, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.UNSPECIFIED
            )
            totalHeight += item.measuredHeight
        }
        val params = listView.layoutParams
        params.height = totalHeight + (listView.dividerHeight * (adapter.count - 1))
        listView.layoutParams = params
    }

    private fun formatTime(time: String): String {
        return try {
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            val out = SimpleDateFormat("hh:mm a", Locale.getDefault())
            out.format(sdf.parse(time)!!)
        } catch (e: Exception) { time }
    }

    inner class AppointmentAdapter(
        private val appointments: List<Map<String, String>>,
        private val isUpcoming: Boolean
    ) : ArrayAdapter<Map<String, String>>(
        this@MyAppointmentsActivity,
        R.layout.item_appointment,
        appointments
    ) {
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: layoutInflater.inflate(
                R.layout.item_appointment, parent, false
            )
            val appt = appointments[position]

            view.findViewById<TextView>(R.id.tvDoctorName).text    = appt["doctor_name"] ?: ""
            view.findViewById<TextView>(R.id.tvSpecialisation).text = appt["specialisation"] ?: ""
            view.findViewById<TextView>(R.id.tvDate).text          = "Date: ${appt["date"]}"
            view.findViewById<TextView>(R.id.tvTime).text          = formatTime(appt["time"] ?: "")

            val layoutActions = view.findViewById<LinearLayout>(R.id.layoutActions)

            if (isUpcoming) {
                layoutActions.visibility = View.VISIBLE

                view.findViewById<Button>(R.id.btnReschedule).setOnClickListener {
                    startActivity(
                        Intent(this@MyAppointmentsActivity, RescheduleActivity::class.java).apply {
                            putExtra("appointment_id",   appt["id"]?.toInt() ?: -1)
                            putExtra("doctor_name",      appt["doctor_name"])
                            putExtra("appt_date",        appt["date"])
                            putExtra("specialisation",   appt["specialisation"])
                        }
                    )
                }

                view.findViewById<Button>(R.id.btnCancel).setOnClickListener {
                    AlertDialog.Builder(this@MyAppointmentsActivity)
                        .setTitle("Cancel Appointment")
                        .setMessage("Cancel appointment with ${appt["doctor_name"]} on ${appt["date"]}?")
                        .setPositiveButton("Yes") { _, _ ->
                            db.cancelAppointment(appt["id"]?.toInt() ?: -1)
                            Toast.makeText(
                                this@MyAppointmentsActivity,
                                "Appointment cancelled",
                                Toast.LENGTH_SHORT
                            ).show()
                            loadAppointments()
                        }
                        .setNegativeButton("No", null)
                        .show()
                }
            } else {
                layoutActions.visibility = View.GONE
            }

            return view
        }
    }
}