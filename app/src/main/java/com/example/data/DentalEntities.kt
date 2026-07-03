package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "events")
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val day: String = "",         // e.g. "Lunes", "Martes", or "29" for day-number
    val time: String = "",        // e.g. "09:00 AM"
    val treatment: String = "",   // This acts as Title (treatment / course name / homework task)
    val doctor: String = "",      // Course Teacher or Dentist Evaluator
    val sede: String = "",        // Clinic/Sede Location
    val aula: String = "",        // Classroom or Lab
    val eventType: String = "Práctica", // "Clase", "Entrega de Trabajo" (Entrega), "Práctica"
    val isSynced: Boolean = false,
    val recurrence: String = "Único", // "Único", "Recurrente" (e.g. Weekly)
    val dateIso: String = ""      // e.g. "2026-06-09"
)

@Entity(tableName = "treatment_materials")
data class TreatmentMaterial(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val treatmentName: String = "",
    val materialName: String = ""
)

@Entity(tableName = "checklist_items")
data class ChecklistItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val eventId: Int = 0,
    val materialName: String = "",
    val isCompleted: Boolean = false
)

@Entity(tableName = "student_identities")
data class StudentIdentity(
    @PrimaryKey val id: Int = 1,
    val nombre: String = "",
    val universidad: String = "",
    val codigo: String = "",
    val fechaVencimiento: String = "",
    val fotoUrl: String = "",
    val rol: String = "Estudiante" // "Estudiante" o "Doctora"
)

@Entity(tableName = "user_preferences")
data class UserPreference(
    @PrimaryKey val id: Int = 1,
    val themeMode: String = "LIGHT",
    val appLanguage: String = "ES",
    val aiLevel: String = "Alta", // Alta, Media, Desactivado
    val defaultDurationMinutes: Int = 60,
    val lowStockThreshold: Int = 3,
    val connectedGoogleEmail: String = "",
    val connectedPhone: String = "",
    val lastSyncTimestamp: Long = 0L
)

@Entity(tableName = "patient_records")
data class PatientRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String = "",
    val phone: String = "",
    val treatmentType: String = "",
    val appointmentTime: String = "",
    val urgency: String = "Media", // "Alta", "Media", "Baja"
    val observations: String = "",
    val isCompleted: Boolean = false
)

@Entity(tableName = "local_tasks")
data class LocalTask(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String = "",
    val isCompleted: Boolean = false,
    val dayName: String = "", // "Lunes", "Martes", etc. to associate with calendar day!
    val notes: String = ""
)
