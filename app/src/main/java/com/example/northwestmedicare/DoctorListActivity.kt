package com.example.northwestmedicare

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class DoctorListActivity : AppCompatActivity() {

    data class Doctor(val name: String, val specialisation: String, val initial: String)

    private val doctors = listOf(
        Doctor("Dr. Rajapaksha", "Neurologist",  "N"),
        Doctor("Dr. Amantha",   "Cardiologist", "C"),
        Doctor("Dr. Fernando",  "Oncologist",   "O"),
        Doctor("Dr. Santha",    "Paediatrician","P")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_doctor_list)

        val listView = findViewById<ListView>(R.id.listDoctors)

        val adapter = object : ArrayAdapter<Doctor>(this, R.layout.item_doctor, doctors) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = convertView ?: layoutInflater.inflate(R.layout.item_doctor, parent, false)
                val doctor = doctors[position]
                view.findViewById<TextView>(R.id.tvIcon).text           = doctor.initial
                view.findViewById<TextView>(R.id.tvDoctorName).text     = doctor.name
                view.findViewById<TextView>(R.id.tvSpecialisation).text = doctor.specialisation
                return view
            }
        }

        listView.adapter = adapter

        listView.setOnItemClickListener { _, _, position, _ ->
            val doctor = doctors[position]
            startActivity(
                Intent(this, BookAppointmentActivity::class.java).apply {
                    putExtra("doctor_name", doctor.name)
                    putExtra("doctor_specialisation", doctor.specialisation)
                }
            )
        }

        findViewById<Button>(R.id.btnMyAppointments).setOnClickListener {
            startActivity(Intent(this, MyAppointmentsActivity::class.java))
        }
    }
}