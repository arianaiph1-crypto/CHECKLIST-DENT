package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class DentalRepository(private val dentalDao: DentalDao) {

    val allEvents: Flow<List<Event>> = dentalDao.getAllEvents()
    val allTreatmentMaterials: Flow<List<TreatmentMaterial>> = dentalDao.getAllTreatmentMaterials()
    val distinctTreatments: Flow<List<String>> = dentalDao.getDistinctTreatments()
    val studentIdentity: Flow<StudentIdentity?> = dentalDao.getStudentIdentity()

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
    }
}
