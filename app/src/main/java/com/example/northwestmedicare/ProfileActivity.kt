package com.example.northwestmedicare

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.util.Calendar

class ProfileActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private var patientId = -1
    private var isEditMode = false

    private lateinit var tvNic: TextView
    private lateinit var etName: EditText
    private lateinit var etDob: EditText
    private lateinit var etAddress: EditText
    private lateinit var etPhone: EditText
    private lateinit var etEmail: EditText
    private lateinit var btnEdit: Button
    private lateinit var btnDelete: Button
    private lateinit var btnAppointments: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        db = DatabaseHelper(this)
        patientId = getSharedPreferences("session", MODE_PRIVATE)
            .getInt("patient_id", -1)

        if (patientId == -1) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        tvNic         = findViewById(R.id.tvNic)
        etName        = findViewById(R.id.etName)
        etDob         = findViewById(R.id.etDob)
        etAddress     = findViewById(R.id.etAddress)
        etPhone       = findViewById(R.id.etPhone)
        etEmail       = findViewById(R.id.etEmail)
        btnEdit       = findViewById(R.id.btnEdit)
        btnDelete     = findViewById(R.id.btnDelete)
        btnAppointments = findViewById(R.id.btnAppointments)

        loadProfile()

        // DOB date picker (only works in edit mode)
        etDob.setOnClickListener {
            if (isEditMode) showDatePicker()
        }

        btnEdit.setOnClickListener {
            if (!isEditMode) {
                // Switch to edit mode
                isEditMode = true
                setFieldsEnabled(true)
                btnEdit.text = "Save Changes"
                btnEdit.backgroundTintList =
                    android.content.res.ColorStateList.valueOf(
                        android.graphics.Color.parseColor("#2E7D32")
                    )
            } else {
                // Save changes
                saveProfile()
            }
        }

        btnDelete.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete Account")
                .setMessage("Are you sure you want to delete your account? This will also cancel all your appointments.")
                .setPositiveButton("Delete") { _, _ ->
                    db.deletePatient(patientId)
                    getSharedPreferences("session", MODE_PRIVATE).edit().clear().apply()
                    Toast.makeText(this, "Account deleted", Toast.LENGTH_SHORT).show()
                    startActivity(
                        Intent(this, LoginActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        btnAppointments.setOnClickListener {
            startActivity(Intent(this, DoctorListActivity::class.java))
        }
    }

    private fun loadProfile() {
        val patient = db.getPatient(patientId)
        tvNic.text     = patient["nic"] ?: ""
        etName.setText(patient["name"] ?: "")
        etDob.setText(patient["dob"] ?: "")
        etAddress.setText(patient["address"] ?: "")
        etPhone.setText(patient["phone"] ?: "")
        etEmail.setText(patient["email"] ?: "")
    }

    private fun saveProfile() {
        val name    = etName.text.toString().trim()
        val dob     = etDob.text.toString().trim()
        val address = etAddress.text.toString().trim()
        val phone   = etPhone.text.toString().trim()
        val email   = etEmail.text.toString().trim()

        if (name.isEmpty() || dob.isEmpty() || address.isEmpty() || phone.isEmpty()) {
            Toast.makeText(this, "Please fill in all required fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (!phone.all { it.isDigit() }) {
            Toast.makeText(this, "Phone number must contain digits only", Toast.LENGTH_SHORT).show()
            return
        }

        if (email.isNotEmpty() && !email.contains("@")) {
            Toast.makeText(this, "Please enter a valid email", Toast.LENGTH_SHORT).show()
            return
        }

        db.updatePatient(patientId, name, dob, address, phone, email.ifEmpty { null })

        // Switch back to view mode
        isEditMode = false
        setFieldsEnabled(false)
        btnEdit.text = "Edit Profile"
        btnEdit.backgroundTintList =
            android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("#1565C0")
            )

        Toast.makeText(this, "Profile updated!", Toast.LENGTH_SHORT).show()
    }

    private fun setFieldsEnabled(enabled: Boolean) {
        etName.isEnabled    = enabled
        etAddress.isEnabled = enabled
        etPhone.isEnabled   = enabled
        etEmail.isEnabled   = enabled
        etDob.isEnabled     = enabled
    }

    private fun showDatePicker() {
        val cal = Calendar.getInstance()
        DatePickerDialog(this, { _, year, month, day ->
            etDob.setText("%04d-%02d-%02d".format(year, month + 1, day))
        }, cal.get(Calendar.YEAR) - 20,
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }
}