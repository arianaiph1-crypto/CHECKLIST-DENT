package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class DentalRepository(private val dentalDao: DentalDao) {

    val allEvents: Flow<List<Event>> = dentalDao.getAllEvents()
    val allTreatmentMaterials: Flow<List<TreatmentMaterial>> = dentalDao.getAllTreatmentMaterials()
    val distinctTreatments: Flow<List<String>> = dentalDao.getDistinctTreatments()
    val studentIdentity: Flow<StudentIdentity?> = dentalDao.getStudentIdentity()
    val userPreference: Flow<UserPreference?> = dentalDao.getUserPreference()
    val allChecklistItems: Flow<List<ChecklistItem>> = dentalDao.getAllChecklistItems()

    suspend fun getUserPreferenceOnce(): UserPreference? = dentalDao.getUserPreferenceOnce()

    suspend fun updateUserPreference(preference: UserPreference) {
        dentalDao.insertOrUpdateUserPreference(preference)
    }

    suspend fun getAllEventsList(): List<Event> = dentalDao.getAllEventsList()

    suspend fun getEventById(id: Int): Event? = dentalDao.getEventById(id)

    suspend fun insertEvent(event: Event): Long {
        val eventId = dentalDao.insertEvent(event)
        // Automatically populate checklist items from the clinical treatment materials template
        val templateMaterials = dentalDao.getMaterialsForTreatmentList(event.treatment)
        if (templateMaterials.isNotEmpty()) {
            val items = templateMaterials.map {
                ChecklistItem(
                    eventId = eventId.toInt(),
                    materialName = it.materialName,
                    isCompleted = false
                )
            }
            dentalDao.insertChecklistItems(items)
        }
        return eventId
    }

    suspend fun updateEvent(event: Event) {
        dentalDao.updateEvent(event)
    }

    suspend fun deleteEvent(event: Event) {
        dentalDao.deleteChecklistItemsForEvent(event.id)
        dentalDao.deleteEvent(event)
    }

    suspend fun clearAllEvents() {
        dentalDao.clearAllEvents()
    }

    // --- Materials & Checklists ---

    fun getMaterialsForTreatment(treatmentName: String): Flow<List<TreatmentMaterial>> {
        return dentalDao.getMaterialsForTreatment(treatmentName)
    }

    suspend fun addMaterialToTreatmentPreset(treatmentName: String, materialName: String) {
        dentalDao.insertTreatmentMaterial(
            TreatmentMaterial(treatmentName = treatmentName, materialName = materialName)
        )
    }

    suspend fun removeMaterialFromTreatmentPreset(treatmentName: String, materialName: String) {
        dentalDao.deleteTreatmentMaterial(treatmentName, materialName)
    }

    fun getChecklistForEvent(eventId: Int): Flow<List<ChecklistItem>> {
        return dentalDao.getChecklistForEvent(eventId)
    }

    suspend fun updateChecklistItem(item: ChecklistItem) {
        dentalDao.updateChecklistItem(item)
    }

    suspend fun addMaterialToChecklist(eventId: Int, materialName: String) {
        val newItem = ChecklistItem(eventId = eventId, materialName = materialName, isCompleted = false)
        dentalDao.insertChecklistItem(newItem)
    }

    // --- Identity ---

    suspend fun updateStudentIdentity(identity: StudentIdentity) {
        dentalDao.insertOrUpdateStudentIdentity(identity)
    }

    // --- Patient Records (Citas & Datos de Pacientes) ---
    val allPatientRecords: Flow<List<PatientRecord>> = dentalDao.getAllPatientRecords()

    suspend fun insertPatientRecord(record: PatientRecord): Long = dentalDao.insertPatientRecord(record)

    suspend fun updatePatientRecord(record: PatientRecord) = dentalDao.updatePatientRecord(record)

    suspend fun deletePatientRecord(record: PatientRecord) = dentalDao.deletePatientRecord(record)

    // --- Local Tasks (Tareas Clínicas) ---
    val allLocalTasks: Flow<List<LocalTask>> = dentalDao.getAllLocalTasks()

    suspend fun insertLocalTask(task: LocalTask): Long = dentalDao.insertLocalTask(task)

    suspend fun updateLocalTask(task: LocalTask) = dentalDao.updateLocalTask(task)

    suspend fun deleteLocalTask(task: LocalTask) = dentalDao.deleteLocalTask(task)

    // --- Backup & Restore ---
    suspend fun getAllChecklistItemsList(): List<ChecklistItem> = dentalDao.getAllChecklistItemsList()
    suspend fun getAllTreatmentMaterialsList(): List<TreatmentMaterial> = dentalDao.getAllTreatmentMaterialsList()
    suspend fun getAllPatientRecordsList(): List<PatientRecord> = dentalDao.getAllPatientRecordsList()
    suspend fun getAllLocalTasksList(): List<LocalTask> = dentalDao.getAllLocalTasksList()
    suspend fun getStudentIdentityOnce(): StudentIdentity? = dentalDao.getStudentIdentityOnce(1)

    suspend fun restoreBackup(
        events: List<Event>,
        treatmentMaterials: List<TreatmentMaterial>,
        checklistItems: List<ChecklistItem>,
        identity: StudentIdentity?,
        preferences: UserPreference?,
        patientRecords: List<PatientRecord>,
        localTasks: List<LocalTask>
    ) {
        dentalDao.clearAllEvents()
        dentalDao.clearAllTreatmentMaterials()
        dentalDao.clearAllChecklistItems()
        dentalDao.clearAllPatientRecords()
        dentalDao.clearAllLocalTasks()

        if (events.isNotEmpty()) dentalDao.insertEvents(events)
        if (treatmentMaterials.isNotEmpty()) dentalDao.insertTreatmentMaterials(treatmentMaterials)
        if (checklistItems.isNotEmpty()) dentalDao.insertChecklistItems(checklistItems)
        if (patientRecords.isNotEmpty()) dentalDao.insertPatientRecords(patientRecords)
        if (localTasks.isNotEmpty()) dentalDao.insertLocalTasks(localTasks)
        if (identity != null) dentalDao.insertOrUpdateStudentIdentity(identity)
        if (preferences != null) dentalDao.insertOrUpdateUserPreference(preferences)
    }

    // --- Initial Config Prep / Defaults ---

    suspend fun prepopulateDefaultsIfEmpty() {
        val materials = dentalDao.getDistinctTreatments().firstOrNull() ?: emptyList()
        if (materials.isEmpty()) {
            // Seed common dental treatments with materials
            val defaults = mapOf(
                "Endodoncia" to listOf(
                    "Espejo bucal", "Explorador plástico", "Pinza algodonera", 
                    "Sonda periodontal", "Limas de endodoncia", "Localizador apical", 
                    "Conos de gutapercha", "Isodine", "Cemento sellador", "Gleco"
                ),
                "Ortodoncia" to listOf(
                    "Espejo bucal", "Pinzas posicionadoras", "Arcos de NiTi", 
                    "Brackets", "Elásticos", "Alicate de corte", "Cera de ortodoncia"
                ),
                "Periodoncia" to listOf(
                    "Sonda Carolina del Norte", "Curetas Gracey (1/2, 11/12, 13/14)", 
                    "Ultrasonido cavitador", "Pasta profiláctica", "Copa de goma", "Clorhexidina"
                ),
                "Odontopediatría" to listOf(
                    "Espejo bucal pediátrico", "Eyector infantil", "Flúor en gel", 
                    "Ionómero de vidrio", "Coronas preformadas", "Premio/Juguete"
                ),
                "Cirugía Bucal" to listOf(
                    "Jeringa carpule", "Cartucho de anestesia", "Agujas de anestesia", 
                    "Mango de bisturí", "Periostótomo", "Fórceps 150/151", "Hilado de sutura de seda", "Gasas estériles"
                ),
                "Operatoria" to listOf(
                    "Espejo bucal", "Explorador", "Espátula de resina", 
                    "Ácido grabador", "Adhesivo dental", "Lámpara de fotocurado", 
                    "Resina compuesta A2/A3", "Bandas de matriz"
                )
            )

            for ((treatment, matList) in defaults) {
                for (material in matList) {
                    dentalDao.insertTreatmentMaterial(
                        TreatmentMaterial(treatmentName = treatment, materialName = material)
                    )
                }
            }
        }

        // Check if student identity exists, if not, save a default template
        val currentIdentity = dentalDao.getStudentIdentityOnce(1)
        if (currentIdentity == null) {
            dentalDao.insertOrUpdateStudentIdentity(
                StudentIdentity(
                    id = 1,
                    nombre = "Ariana Pérez",
                    universidad = "Universidad Peruana Cayetano Heredia",
                    codigo = "UPCH-2026-9182",
                    fechaVencimiento = "12/2027",
                    fotoUrl = ""
                )
            )
        }

        // Check if user preferences exist, if not, save a default template
        val currentPrefs = dentalDao.getUserPreferenceOnce(1)
        if (currentPrefs == null) {
            dentalDao.insertOrUpdateUserPreference(
                UserPreference(
                    id = 1,
                    themeMode = "LIGHT",
                    appLanguage = "ES",
                    aiLevel = "Alta",
                    defaultDurationMinutes = 60,
                    lowStockThreshold = 3,
                    connectedGoogleEmail = "",
                    connectedPhone = ""
                )
            )
        }

        // Seed a sample event if calendar is empty
        val currentEvents = dentalDao.getAllEventsList()
        if (currentEvents.isEmpty()) {
            val sampleEvent = Event(
                day = "Lunes",
                time = "08:00 AM",
                treatment = "Endodoncia",
                doctor = "Dra. López",
                sede = "Clínica Odontológica Central UPCH",
                aula = "Laboratorio 302"
            )
            val eventId = dentalDao.insertEvent(sampleEvent)

            // Seed checklists for this event
            val endoMaterials = listOf(
                "Espejo bucal", "Explorador plástico", "Pinza algodonera", 
                "Sonda periodontal", "Limas de endodoncia", "Localizador apical"
            )
            val items = endoMaterials.map {
                ChecklistItem(
                    eventId = eventId.toInt(),
                    materialName = it,
                    isCompleted = false
                )
            }
            dentalDao.insertChecklistItems(items)
        }

        // Seed default patient records if empty
        val currentPatients = dentalDao.getAllPatientRecords().firstOrNull() ?: emptyList()
        if (currentPatients.isEmpty()) {
            val p1 = PatientRecord(
                name = "Juan Gómez",
                phone = "987-654-321",
                treatmentType = "Endodoncia",
                appointmentTime = "Lunes 09:00 AM",
                urgency = "Alta",
                observations = "Presenta dolor agudo en primer molar superior. Requiere aislamiento absoluto."
            )
            val p2 = PatientRecord(
                name = "Clara Montes",
                phone = "911-223-344",
                treatmentType = "Ortodoncia",
                appointmentTime = "Martes 11:30 AM",
                urgency = "Media",
                observations = "Control mensual de brackets metálicos. Ajuste de ligaduras."
            )
            val p3 = PatientRecord(
                name = "Roberto Díaz",
                phone = "955-443-882",
                treatmentType = "Cirugía Bucal",
                appointmentTime = "Jueves 03:00 PM",
                urgency = "Alta",
                observations = "Extracción indicada de terceras molares retenidas. Revisar radiografía panorámica."
            )
            dentalDao.insertPatientRecord(p1)
            dentalDao.insertPatientRecord(p2)
            dentalDao.insertPatientRecord(p3)
        }

        // Seed default local tasks if empty
        val currentTasks = dentalDao.getAllLocalTasks().firstOrNull() ?: emptyList()
        if (currentTasks.isEmpty()) {
            val t1 = LocalTask(title = "Esterilizar el kit de exploración básico", isCompleted = false, dayName = "Lunes")
            val t2 = LocalTask(title = "Confirmar asistencia del paciente Juan Gómez", isCompleted = true, dayName = "Lunes")
            val t3 = LocalTask(title = "Subir notas de operatoria dental a la intranet", isCompleted = false, dayName = "Martes")
            dentalDao.insertLocalTask(t1)
            dentalDao.insertLocalTask(t2)
            dentalDao.insertLocalTask(t3)
        }
    }
}
