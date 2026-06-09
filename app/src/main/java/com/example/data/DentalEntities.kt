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
    val fotoUrl: String = ""
)
