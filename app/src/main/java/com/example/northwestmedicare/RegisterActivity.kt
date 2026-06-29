package com.example.northwestmedicare

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Calendar

class RegisterActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        db = DatabaseHelper(this)

        val etNic             = findViewById<EditText>(R.id.etNic)
        val etName            = findViewById<EditText>(R.id.etName)
        val etDob             = findViewById<EditText>(R.id.etDob)
        val etAddress         = findViewById<EditText>(R.id.etAddress)
        val etPhone           = findViewById<EditText>(R.id.etPhone)
        val etEmail           = findViewById<EditText>(R.id.etEmail)
        val etPassword        = findViewById<EditText>(R.id.etPassword)
        val etConfirmPassword = findViewById<EditText>(R.id.etConfirmPassword)
        val btnRegister       = findViewById<Button>(R.id.btnRegister)
        val tvLogin           = findViewById<TextView>(R.id.tvLogin)

        // Date picker for DOB
        etDob.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(this, { _, year, month, day ->
                etDob.setText("%04d-%02d-%02d".format(year, month + 1, day))
            }, cal.get(Calendar.YEAR) - 20, cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        btnRegister.setOnClickListener {
            val nic             = etNic.text.toString().trim()
            val name            = etName.text.toString().trim()
            val dob             = etDob.text.toString().trim()
            val address         = etAddress.text.toString().trim()
            val phone           = etPhone.text.toString().trim()
            val email           = etEmail.text.toString().trim()
            val password        = etPassword.text.toString().trim()
            val confirmPassword = etConfirmPassword.text.toString().trim()

            // Validation
            if (nic.isEmpty() || name.isEmpty() || dob.isEmpty() ||
                address.isEmpty() || phone.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill in all required fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!phone.all { it.isDigit() }) {
                Toast.makeText(this, "Phone number must contain digits only", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (email.isNotEmpty() && !email.contains("@")) {
                Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password.length < 4) {
                Toast.makeText(this, "Password must be at least 4 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password != confirmPassword) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val success = db.registerPatient(
                nic, name, dob, address, phone,
                email.ifEmpty { null }, password
            )

            if (success) {
                Toast.makeText(this, "Account created! Please log in.", Toast.LENGTH_LONG).show()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "NIC already registered. Please log in.", Toast.LENGTH_SHORT).show()
            }
        }

        tvLogin.setOnClickListener { finish() }
    }
}