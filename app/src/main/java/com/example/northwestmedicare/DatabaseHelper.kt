package com.example.northwestmedicare

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, "northwest_medicare.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE patients (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nic TEXT UNIQUE NOT NULL,
                name TEXT NOT NULL,
                dob TEXT NOT NULL,
                address TEXT NOT NULL,
                phone TEXT NOT NULL,
                email TEXT,
                password TEXT NOT NULL
            )
        """)

        db.execSQL("""
            CREATE TABLE appointments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                patient_id INTEGER NOT NULL,
                doctor_name TEXT NOT NULL,
                doctor_specialisation TEXT NOT NULL,
                appt_date TEXT NOT NULL,
                appt_time TEXT NOT NULL,
                status TEXT DEFAULT 'upcoming'
            )
        """)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS patients")
        db.execSQL("DROP TABLE IF EXISTS appointments")
        onCreate(db)
    }

    // ─────────────────────────────────────────
    // PATIENT CRUD
    // ─────────────────────────────────────────

    fun registerPatient(
        nic: String, name: String, dob: String,
        address: String, phone: String, email: String?, password: String
    ): Boolean {
        return try {
            val cv = ContentValues().apply {
                put("nic", nic)
                put("name", name)
                put("dob", dob)
                put("address", address)
                put("phone", phone)
                put("email", email ?: "")
                put("password", password)
            }
            writableDatabase.insertOrThrow("patients", null, cv)
            true
        } catch (e: Exception) {
            false // NIC already exists
        }
    }

    fun loginPatient(nic: String, password: String): Int {
        // Returns patient id if found, -1 if not
        val cursor = readableDatabase.rawQuery(
            "SELECT id FROM patients WHERE nic=? AND password=?",
            arrayOf(nic, password)
        )
        val id = if (cursor.moveToFirst()) cursor.getInt(0) else -1
        cursor.close()
        return id
    }

    fun getPatient(id: Int): Map<String, String> {
        val cursor = readableDatabase.rawQuery(
            "SELECT id, nic, name, dob, address, phone, email FROM patients WHERE id=?",
            arrayOf(id.toString())
        )
        val map = mutableMapOf<String, String>()
        if (cursor.moveToFirst()) {
            map["id"]      = cursor.getString(0)
            map["nic"]     = cursor.getString(1)
            map["name"]    = cursor.getString(2)
            map["dob"]     = cursor.getString(3)
            map["address"] = cursor.getString(4)
            map["phone"]   = cursor.getString(5)
            map["email"]   = cursor.getString(6)
        }
        cursor.close()
        return map
    }

    fun updatePatient(
        id: Int, name: String, dob: String,
        address: String, phone: String, email: String?
    ) {
        val cv = ContentValues().apply {
            put("name", name)
            put("dob", dob)
            put("address", address)
            put("phone", phone)
            put("email", email ?: "")
        }
        writableDatabase.update("patients", cv, "id=?", arrayOf(id.toString()))
    }

    fun deletePatient(id: Int) {
        writableDatabase.delete("appointments", "patient_id=?", arrayOf(id.toString()))
        writableDatabase.delete("patients", "id=?", arrayOf(id.toString()))
    }

    // ─────────────────────────────────────────
    // APPOINTMENT CRUD
    // ─────────────────────────────────────────

    fun addAppointment(
        patientId: Int, doctorName: String,
        doctorSpecialisation: String, date: String, time: String
    ): Long {
        val cv = ContentValues().apply {
            put("patient_id", patientId)
            put("doctor_name", doctorName)
            put("doctor_specialisation", doctorSpecialisation)
            put("appt_date", date)
            put("appt_time", time)
            put("status", "upcoming")
        }
        return writableDatabase.insert("appointments", null, cv)
    }

    fun getUpcomingAppointments(patientId: Int): List<Map<String, String>> {
        migratePastAppointments()
        val list = mutableListOf<Map<String, String>>()
        val cursor = readableDatabase.rawQuery(
            """SELECT id, doctor_name, doctor_specialisation, appt_date, appt_time
               FROM appointments
               WHERE patient_id=? AND status='upcoming'
               ORDER BY appt_date ASC, appt_time ASC""",
            arrayOf(patientId.toString())
        )
        while (cursor.moveToNext()) {
            list.add(mapOf(
                "id"           to cursor.getString(0),
                "doctor_name"  to cursor.getString(1),
                "specialisation" to cursor.getString(2),
                "date"         to cursor.getString(3),
                "time"         to cursor.getString(4)
            ))
        }
        cursor.close()
        return list
    }

    fun getPreviousAppointments(patientId: Int): List<Map<String, String>> {
        val list = mutableListOf<Map<String, String>>()
        val cursor = readableDatabase.rawQuery(
            """SELECT id, doctor_name, doctor_specialisation, appt_date, appt_time
               FROM appointments
               WHERE patient_id=? AND status='previous'
               ORDER BY appt_date DESC, appt_time DESC""",
            arrayOf(patientId.toString())
        )
        while (cursor.moveToNext()) {
            list.add(mapOf(
                "id"           to cursor.getString(0),
                "doctor_name"  to cursor.getString(1),
                "specialisation" to cursor.getString(2),
                "date"         to cursor.getString(3),
                "time"         to cursor.getString(4)
            ))
        }
        cursor.close()
        return list
    }

    fun updateAppointment(id: Int, newDate: String, newTime: String) {
        val cv = ContentValues().apply {
            put("appt_date", newDate)
            put("appt_time", newTime)
        }
        writableDatabase.update("appointments", cv, "id=?", arrayOf(id.toString()))
    }

    fun cancelAppointment(id: Int) {
        writableDatabase.delete("appointments", "id=?", arrayOf(id.toString()))
    }

    // ─────────────────────────────────────────
    // TIME SLOT LOGIC
    // ─────────────────────────────────────────

    fun getNextAvailableSlot(doctorName: String, date: String): String? {
        val calNow = Calendar.getInstance()
        val todaySdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val isToday = (date == todaySdf.format(calNow.time))

        // Find the last booked slot for this doctor on this date
        val cursor = readableDatabase.rawQuery(
            """SELECT appt_time FROM appointments
           WHERE doctor_name=? AND appt_date=? AND status='upcoming'
           ORDER BY appt_time ASC""",
            arrayOf(doctorName, date)
        )

        var lastTime: String? = null
        while (cursor.moveToNext()) {
            lastTime = cursor.getString(0)
        }
        cursor.close()

        // Determine the starting slot
        var startHour   = 13  // 1:00 PM default
        var startMinute = 0

        if (lastTime != null) {
            // Add 10 minutes to last booked slot
            val parts = lastTime.split(":")
            var h = parts[0].toInt()
            var m = parts[1].toInt() + 10
            if (m >= 60) { h++; m -= 60 }
            startHour   = h
            startMinute = m
        }

        // If today, make sure the slot is strictly ahead of current time
        if (isToday) {
            val currentHour   = calNow.get(Calendar.HOUR_OF_DAY)
            val currentMinute = calNow.get(Calendar.MINUTE)

            // Keep pushing the slot forward until it's past current time
            while (startHour < currentHour ||
                (startHour == currentHour && startMinute <= currentMinute)) {
                startMinute += 10
                if (startMinute >= 60) { startHour++; startMinute -= 60 }
            }
        }

        // Clinic closes at 9:00 PM
        if (startHour >= 21) return null

        return "%02d:%02d".format(startHour, startMinute)
    }

    // ─────────────────────────────────────────
    // MIGRATION: upcoming → previous
    // ─────────────────────────────────────────

    fun migratePastAppointments() {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val now = Calendar.getInstance().time

        val cursor = readableDatabase.rawQuery(
            "SELECT id, appt_date, appt_time FROM appointments WHERE status='upcoming'",
            null
        )

        while (cursor.moveToNext()) {
            val id = cursor.getInt(0)
            val dateTimeStr = "${cursor.getString(1)} ${cursor.getString(2)}"
            val apptTime = sdf.parse(dateTimeStr)
            if (apptTime != null && apptTime.before(now)) {
                val cv = ContentValues().apply { put("status", "previous") }
                writableDatabase.update("appointments", cv, "id=?", arrayOf(id.toString()))
            }
        }
        cursor.close()
    }
}