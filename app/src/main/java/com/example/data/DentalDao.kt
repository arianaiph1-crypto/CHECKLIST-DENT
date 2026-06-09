package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DentalDao {
    // --- Events (Calendario) ---
    @Query("SELECT * FROM events ORDER BY id DESC")
    fun getAllEvents(): Flow<List<Event>>

    @Query("SELECT * FROM events")
    suspend fun getAllEventsList(): List<Event>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getEventById(id: Int): Event?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: Event): Long

    @Update
    suspend fun updateEvent(event: Event)

    @Delete
    suspend fun deleteEvent(event: Event)

    @Query("DELETE FROM events")
    suspend fun clearAllEvents()

    // --- Treatment Materials (Insumos por Defecto/Plantilla) ---
    @Query("SELECT * FROM treatment_materials WHERE UPPER(treatmentName) = UPPER(:treatmentName)")
    fun getMaterialsForTreatment(treatmentName: String): Flow<List<TreatmentMaterial>>

    @Query("SELECT * FROM treatment_materials WHERE UPPER(treatmentName) = UPPER(:treatmentName)")
    suspend fun getMaterialsForTreatmentList(treatmentName: String): List<TreatmentMaterial>

    @Query("SELECT * FROM treatment_materials")
    fun getAllTreatmentMaterials(): Flow<List<TreatmentMaterial>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTreatmentMaterial(material: TreatmentMaterial): Long

    @Query("DELETE FROM treatment_materials WHERE UPPER(treatmentName) = UPPER(:treatmentName) AND UPPER(materialName) = UPPER(:materialName)")
    suspend fun deleteTreatmentMaterial(treatmentName: String, materialName: String)

    @Query("SELECT DISTINCT treatmentName FROM treatment_materials")
    fun getDistinctTreatments(): Flow<List<String>>

    // --- Checklist Items (Insumos Asignados a un Evento Real) ---
    @Query("SELECT * FROM checklist_items WHERE eventId = :eventId ORDER BY id ASC")
    fun getChecklistForEvent(eventId: Int): Flow<List<ChecklistItem>>

    @Query("SELECT * FROM checklist_items WHERE eventId = :eventId ORDER BY id ASC")
    suspend fun getChecklistForEventList(eventId: Int): List<ChecklistItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItem(item: ChecklistItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItems(items: List<ChecklistItem>)

    @Update
    suspend fun updateChecklistItem(item: ChecklistItem)

    @Query("DELETE FROM checklist_items WHERE eventId = :eventId")
    suspend fun deleteChecklistItemsForEvent(eventId: Int)

    // --- Student Identity (Carnet Digital) ---
    @Query("SELECT * FROM student_identities WHERE id = :id")
    fun getStudentIdentity(id: Int = 1): Flow<StudentIdentity?>

    @Query("SELECT * FROM student_identities WHERE id = :id")
    suspend fun getStudentIdentityOnce(id: Int = 1): StudentIdentity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateStudentIdentity(identity: StudentIdentity)
}
