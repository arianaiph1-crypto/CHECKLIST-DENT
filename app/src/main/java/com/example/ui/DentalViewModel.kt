package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ChatMessage(
    val sender: String, // "user" or "assistant"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

class DentalViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DentalRepository

    val allEvents: StateFlow<List<Event>>
    val distinctTreatments: StateFlow<List<String>>
    val studentIdentity: StateFlow<StudentIdentity?>
    val patientRecords: StateFlow<List<PatientRecord>>
    val localTasks: StateFlow<List<LocalTask>>
    val allChecklistItems: StateFlow<List<ChecklistItem>>

    private val _selectedEventId = MutableStateFlow<Int?>(null)
    val selectedEventId: StateFlow<Int?> = _selectedEventId.asStateFlow()

    private val _selectedEvent = MutableStateFlow<Event?>(null)
    val selectedEvent: StateFlow<Event?> = _selectedEvent.asStateFlow()

    private val _checklistItems = MutableStateFlow<List<ChecklistItem>>(emptyList())
    val checklistItems: StateFlow<List<ChecklistItem>> = _checklistItems.asStateFlow()

    // Conversational assistant state
    private val _assistantChat = MutableStateFlow<List<ChatMessage>>(emptyList())
    val assistantChat: StateFlow<List<ChatMessage>> = _assistantChat.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    // 8:00 PM Tomorrow's Preparation Summary (simulado o generado en base al calendario)
    private val _tomorrowSummary = MutableStateFlow<String>("")
    val tomorrowSummary: StateFlow<String> = _tomorrowSummary.asStateFlow()

    // Theme Mode setting: "SYSTEM", "LIGHT", "DARK"
    private val _themeMode = MutableStateFlow("LIGHT") // Start with Light or System
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            val current = repository.getUserPreferenceOnce() ?: UserPreference()
            repository.updateUserPreference(current.copy(themeMode = mode))
        }
    }

    // Selected Language: "ES" (Spanish), "EN" (English), "PT" (Portuguese)
    private val _appLanguage = MutableStateFlow("ES")
    val appLanguage: StateFlow<String> = _appLanguage.asStateFlow()

    fun setAppLanguage(lang: String) {
        viewModelScope.launch {
            val current = repository.getUserPreferenceOnce() ?: UserPreference()
            repository.updateUserPreference(current.copy(appLanguage = lang))
        }
    }

    // New database-backed configurations (Big Data local)
    private val _aiLevel = MutableStateFlow("Alta") // "Alta", "Media", "Desactivado"
    val aiLevel: StateFlow<String> = _aiLevel.asStateFlow()

    fun setAiLevel(level: String) {
        viewModelScope.launch {
            val current = repository.getUserPreferenceOnce() ?: UserPreference()
            repository.updateUserPreference(current.copy(aiLevel = level))
        }
    }

    private val _defaultDurationMinutes = MutableStateFlow(60)
    val defaultDurationMinutes: StateFlow<Int> = _defaultDurationMinutes.asStateFlow()

    fun setDefaultDurationMinutes(minutes: Int) {
        viewModelScope.launch {
            val current = repository.getUserPreferenceOnce() ?: UserPreference()
            repository.updateUserPreference(current.copy(defaultDurationMinutes = minutes))
        }
    }

    private val _lowStockThreshold = MutableStateFlow(3)
    val lowStockThreshold: StateFlow<Int> = _lowStockThreshold.asStateFlow()

    fun setLowStockThreshold(units: Int) {
        viewModelScope.launch {
            val current = repository.getUserPreferenceOnce() ?: UserPreference()
            repository.updateUserPreference(current.copy(lowStockThreshold = units))
        }
    }

    // Linked accounts configuration
    private val _linkedGoogleEmail = MutableStateFlow<String?>(null)
    val linkedGoogleEmail: StateFlow<String?> = _linkedGoogleEmail.asStateFlow()

    private val _linkedPhoneNumber = MutableStateFlow<String?>(null)
    val linkedPhoneNumber: StateFlow<String?> = _linkedPhoneNumber.asStateFlow()

    // Google Calendar Sync states
    private val _isGoogleSyncing = MutableStateFlow(false)
    val isGoogleSyncing: StateFlow<Boolean> = _isGoogleSyncing.asStateFlow()

    private val _syncLogs = MutableStateFlow<List<String>>(
        listOf("Sincronización de calendario lista en segundo plano.")
    )
    val syncLogs: StateFlow<List<String>> = _syncLogs.asStateFlow()

    private val _calendarScale = MutableStateFlow("Mes") // "Día", "Semana", "Mes", "Año"
    val calendarScale: StateFlow<String> = _calendarScale.asStateFlow()

    fun setCalendarScale(scale: String) {
        _calendarScale.value = scale
    }

    fun linkGoogleAccount(email: String) {
        viewModelScope.launch {
            val current = repository.getUserPreferenceOnce() ?: UserPreference()
            repository.updateUserPreference(current.copy(connectedGoogleEmail = email))
            triggerGoogleSync() // Auto sync on connection!
        }
    }

    fun unlinkGoogleAccount() {
        viewModelScope.launch {
            val current = repository.getUserPreferenceOnce() ?: UserPreference()
            repository.updateUserPreference(current.copy(connectedGoogleEmail = ""))
            _syncLogs.value = listOf("Google Calendar desvinculado de Room.")
        }
    }

    fun linkPhoneNumber(phone: String) {
        viewModelScope.launch {
            val current = repository.getUserPreferenceOnce() ?: UserPreference()
            repository.updateUserPreference(current.copy(connectedPhone = phone))
        }
    }

    fun unlinkPhoneNumber() {
        viewModelScope.launch {
            val current = repository.getUserPreferenceOnce() ?: UserPreference()
            repository.updateUserPreference(current.copy(connectedPhone = ""))
        }
    }

    fun triggerGoogleSync() {
        if (_linkedGoogleEmail.value == null) return
        viewModelScope.launch {
            _isGoogleSyncing.value = true
            _syncLogs.value = _syncLogs.value + "Iniciando exportación bidireccional..."
            kotlinx.coroutines.delay(1000)
            
            // Mark all local unsynced events as synced
            val allLocal = repository.allEvents.first()
            _syncLogs.value = _syncLogs.value + "Sincronizando ${allLocal.size} eventos con Google Calendar API"
            
            allLocal.forEach { ev ->
                if (!ev.isSynced) {
                    repository.updateEvent(ev.copy(isSynced = true))
                }
            }
            
            kotlinx.coroutines.delay(500)
            _syncLogs.value = _syncLogs.value + "Sincronización bidireccional finalizada con éxito ✔"
            _isGoogleSyncing.value = false
            generateProactiveSummary()
        }
    }

    fun simulateIncomingWebhook() {
        _syncLogs.value = _syncLogs.value + "🔔 [Webhook] Solicitud de cambio desde Google Calendar (móvil)..."
        viewModelScope.launch {
            _isGoogleSyncing.value = true
            kotlinx.coroutines.delay(1200)
            
            val newEvent = Event(
                day = "Lunes",
                time = "10:30 AM",
                treatment = "Examen Clínico Oral", 
                doctor = "Dra. Andrea Morales",
                sede = "Sede Principal (Clínica)",
                aula = "Clínica B - Box 12",
                eventType = "Clase",
                isSynced = true,
                recurrence = "Recurrente",
                dateIso = "2026-06-15"
            )
            val newId = repository.insertEvent(newEvent)
            selectEvent(newId.toInt())
            
            _syncLogs.value = _syncLogs.value + "✔ [Webhook] Sincronizado: '${newEvent.treatment}' añadido automáticamente desde Google."
            _isGoogleSyncing.value = false
            generateProactiveSummary()
        }
    }

    init {
        val database = DentalDatabase.getDatabase(application)
        repository = DentalRepository(database.dentalDao())

        allEvents = repository.allEvents
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        distinctTreatments = repository.distinctTreatments
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        studentIdentity = repository.studentIdentity
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

        patientRecords = repository.allPatientRecords
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        localTasks = repository.allLocalTasks
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        allChecklistItems = repository.allChecklistItems
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        // Collect local user configurations / preferences from database
        viewModelScope.launch {
            repository.userPreference.collect { prefs ->
                if (prefs != null) {
                    _themeMode.value = prefs.themeMode
                    _appLanguage.value = prefs.appLanguage
                    _aiLevel.value = prefs.aiLevel
                    _defaultDurationMinutes.value = prefs.defaultDurationMinutes
                    _lowStockThreshold.value = prefs.lowStockThreshold
                    _linkedGoogleEmail.value = if (prefs.connectedGoogleEmail.isBlank()) null else prefs.connectedGoogleEmail
                    _linkedPhoneNumber.value = if (prefs.connectedPhone.isBlank()) null else prefs.connectedPhone
                }
            }
        }

        // Initialize defaults in database background thread
        viewModelScope.launch {
            repository.prepopulateDefaultsIfEmpty()
            
            // Set the first event as default selected if exists
            val events = repository.allEvents.first()
            if (events.isNotEmpty()) {
                selectEvent(events.first().id)
            }
            
            generateProactiveSummary()
            
            // Initial greeting message in spanish as required by prompt
            _assistantChat.value = listOf(
                ChatMessage(
                    sender = "assistant",
                    text = "¡Bienvenido a Checklist Dent! 🦷 Estoy listo para gestionar tu clínica.\n\n¿Qué tratamiento deseas programar hoy o quieres que revise la lista de materiales de alguna práctica?"
                )
            )
        }

        // Collect checklist items for current selected event
        viewModelScope.launch {
            _selectedEventId.collectLatest { eventId ->
                if (eventId != null) {
                    repository.getChecklistForEvent(eventId).collect { items ->
                        _checklistItems.value = items
                    }
                } else {
                    _checklistItems.value = emptyList()
                }
            }
        }
    }

    fun selectEvent(eventId: Int) {
        _selectedEventId.value = eventId
        viewModelScope.launch {
            _selectedEvent.value = repository.getEventById(eventId)
        }
    }

    fun createEvent(
        day: String,
        time: String,
        treatment: String,
        doctor: String,
        sede: String,
        aula: String,
        eventType: String = "Práctica",
        recurrence: String = "Único",
        dateIso: String = ""
    ) {
        viewModelScope.launch {
            val syncActive = _linkedGoogleEmail.value != null
            val event = Event(
                day = day,
                time = time,
                treatment = treatment,
                doctor = doctor,
                sede = sede,
                aula = aula,
                eventType = eventType,
                recurrence = recurrence,
                dateIso = dateIso,
                isSynced = syncActive
            )
            val newId = repository.insertEvent(event)
            selectEvent(newId.toInt())
            
            if (syncActive) {
                _syncLogs.value = _syncLogs.value + "[AutoSync] Evento '${treatment}' sincronizado con Google Calendar."
            }
            generateProactiveSummary()
        }
    }

    fun editEvent(
        id: Int,
        day: String,
        time: String,
        treatment: String,
        doctor: String,
        sede: String,
        aula: String,
        eventType: String = "Práctica",
        recurrence: String = "Único",
        dateIso: String = ""
    ) {
        viewModelScope.launch {
            val syncActive = _linkedGoogleEmail.value != null
            val updated = Event(
                id = id,
                day = day,
                time = time,
                treatment = treatment,
                doctor = doctor,
                sede = sede,
                aula = aula,
                eventType = eventType,
                recurrence = recurrence,
                dateIso = dateIso,
                isSynced = syncActive
            )
            repository.updateEvent(updated)
            if (_selectedEventId.value == id) {
                _selectedEvent.value = updated
            }
            if (syncActive) {
                _syncLogs.value = _syncLogs.value + "[AutoSync] Modificación de '${treatment}' sincronizada en Google Calendar."
            }
            generateProactiveSummary()
        }
    }

    fun deleteSelectedEvent() {
        val currentId = _selectedEventId.value
        if (currentId != null) {
            viewModelScope.launch {
                val eventToDelete = repository.getEventById(currentId)
                if (eventToDelete != null) {
                    repository.deleteEvent(eventToDelete)
                    val remaining = repository.allEvents.first()
                    if (remaining.isNotEmpty()) {
                        selectEvent(remaining.first().id)
                    } else {
                        _selectedEventId.value = null
                        _selectedEvent.value = null
                    }
                    generateProactiveSummary()
                }
            }
        }
    }

    // --- Material Items Checked Action ---

    fun toggleChecklistItem(item: ChecklistItem) {
        viewModelScope.launch {
            repository.updateChecklistItem(item.copy(isCompleted = !item.isCompleted))
            generateProactiveSummary()
        }
    }

    fun addMaterialToCurrentEvent(materialName: String) {
        val eventId = _selectedEventId.value
        if (eventId != null) {
            viewModelScope.launch {
                repository.addMaterialToChecklist(eventId, materialName)
            }
        }
    }

    fun addMaterialPreset(treatmentName: String, materialName: String) {
        viewModelScope.launch {
            repository.addMaterialToTreatmentPreset(treatmentName, materialName)
        }
    }

    // --- Student ID Profile Update ---

    fun updateStudentIdentity(nombre: String, universidad: String, codigo: String, fechaVencimiento: String, fotoUrl: String, rol: String = "Estudiante") {
        viewModelScope.launch {
            repository.updateStudentIdentity(
                StudentIdentity(
                    nombre = nombre,
                    universidad = universidad,
                    codigo = codigo,
                    fechaVencimiento = fechaVencimiento,
                    fotoUrl = fotoUrl,
                    rol = rol
                )
            )
        }
    }

    // --- Chat assistant & Gemini execution ---

    fun sendAssistantMessage(text: String) {
        if (text.isBlank()) return
        
        val userMsg = ChatMessage(sender = "user", text = text)
        _assistantChat.value = _assistantChat.value + userMsg
        _isAnalyzing.value = true

        viewModelScope.launch {
            try {
                // Fetch context
                val events = repository.allEvents.first()
                val materials = repository.allTreatmentMaterials.first()
                val identity = repository.studentIdentity.first()

                val result = GeminiClient.analyzePrompt(text, events, materials, identity)
                
                // Execute command if recommended
                result.command?.let { cmd ->
                    executeDatabaseAction(cmd)
                }

                val cleanedReply = result.reply.replace("*", "")
                _assistantChat.value = _assistantChat.value + ChatMessage(sender = "assistant", text = cleanedReply)
            } catch (e: Exception) {
                Log.e("DentalViewModel", "Error while processing chat prompt", e)
                _assistantChat.value = _assistantChat.value + ChatMessage(
                    sender = "assistant",
                    text = "Ups, encontré un percance procesando tu solicitud clínico. Por favor, inténtalo de nuevo."
                )
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    private suspend fun executeDatabaseAction(command: GeminiCommand) {
        val payload = command.payload ?: return
        try {
            when (command.type) {
                "ADD_EVENT" -> {
                    val day = payload["day"] ?: "Lunes"
                    val time = payload["time"] ?: "08:00 AM"
                    val treatment = payload["treatment"]?.replaceFirstChar { it.uppercase() } ?: "Consulta"
                    val doctor = payload["doctor"] ?: "Dr. Sin Asignar"
                    val sede = payload["sede"] ?: "Sede Principal"
                    val aula = payload["aula"] ?: "Servicio General"
                    
                    val event = Event(
                        day = day,
                        time = time,
                        treatment = treatment,
                        doctor = doctor,
                        sede = sede,
                        aula = aula
                    )
                    val newId = repository.insertEvent(event)
                    selectEvent(newId.toInt())
                }
                "UPDATE_EVENT" -> {
                    val eventId = payload["id"]?.toIntOrNull() ?: _selectedEventId.value ?: return
                    val current = repository.getEventById(eventId) ?: return
                    
                    val updated = current.copy(
                        day = payload["day"] ?: current.day,
                        time = payload["time"] ?: current.time,
                        treatment = payload["treatment"] ?: current.treatment,
                        doctor = payload["doctor"] ?: current.doctor,
                        sede = payload["sede"] ?: current.sede,
                        aula = payload["aula"] ?: current.aula
                    )
                    repository.updateEvent(updated)
                    if (_selectedEventId.value == eventId) {
                        _selectedEvent.value = updated
                    }
                }
                "DELETE_EVENT" -> {
                    val eventId = payload["id"]?.toIntOrNull() ?: _selectedEventId.value ?: return
                    val event = repository.getEventById(eventId) ?: return
                    repository.deleteEvent(event)
                    val remaining = repository.allEvents.first()
                    if (remaining.isNotEmpty()) {
                        selectEvent(remaining.first().id)
                    } else {
                        _selectedEventId.value = null
                        _selectedEvent.value = null
                    }
                }
                "ADD_MATERIAL_PRESET" -> {
                    val treatment = payload["treatment"]?.replaceFirstChar { it.uppercase() } ?: return
                    val material = payload["material"] ?: return
                    repository.addMaterialToTreatmentPreset(treatment, material)
                    
                    // If current visual event shares this treatment, also append to active checklist live!
                    val selected = _selectedEvent.value
                    if (selected != null && selected.treatment.equals(treatment, ignoreCase = true)) {
                        repository.addMaterialToChecklist(selected.id, material)
                    }
                }
                "UPDATE_IDENTITY" -> {
                    val current = studentIdentity.value
                    val nombre = payload["nombre"] ?: current?.nombre ?: "Ariana Pérez"
                    val universidad = payload["universidad"] ?: current?.universidad ?: "Universidad Cayetano"
                    val codigo = payload["codigo"] ?: current?.codigo ?: "UPCH-981"
                    val fecha = payload["fechaVencimiento"] ?: current?.fechaVencimiento ?: "12/2026"
                    
                    repository.updateStudentIdentity(
                        StudentIdentity(
                            nombre = nombre,
                            universidad = universidad,
                            codigo = codigo,
                            fechaVencimiento = fecha
                        )
                    )
                }
            }
            generateProactiveSummary()
        } catch (e: Exception) {
            Log.e("DentalViewModel", "Error executing database command from assistant", e)
        }
    }

    // --- Card Simulated OCR Scan ---
    fun simulateCardOcrScan(universityPreset: String) {
        _isAnalyzing.value = true
        viewModelScope.launch {
            kotlinx.coroutines.delay(2000) // simulated cool scanning delay
            
            val identity = when (universityPreset) {
                "cayetano" -> StudentIdentity(
                    nombre = "Ariana Isabella Pérez",
                    universidad = "Univ. Peruana Cayetano Heredia (UPCH)",
                    codigo = "UPCH-102558-F",
                    fechaVencimiento = "11/2028",
                    fotoUrl = "1"
                )
                "unmsm" -> StudentIdentity(
                    nombre = "Carlos Daniel Mendoza",
                    universidad = "Universidad Nacional Mayor de San Marcos",
                    codigo = "UNMSM-2417032-O",
                    fechaVencimiento = "04/2029",
                    fotoUrl = "2"
                )
                "usmp" -> StudentIdentity(
                    nombre = "María Fernanda Rojas",
                    universidad = "Univ. de San Martín de Porres (USMP)",
                    codigo = "USMP-471209-D",
                    fechaVencimiento = "08/2027",
                    fotoUrl = "3"
                )
                else -> StudentIdentity(
                    nombre = "Ariana Pérez",
                    universidad = "Universidad Dental Metropolitana",
                    codigo = "UDM-2026-X19",
                    fechaVencimiento = "12/2027",
                    fotoUrl = ""
                )
            }
            repository.updateStudentIdentity(identity)
            
            _assistantChat.value = _assistantChat.value + ChatMessage(
                sender = "assistant",
                text = "📁 [OCR SCAN COMPLETED]\nHe detectado con éxito el carnet universitario correspondiente a ${identity.nombre} de la ${identity.universidad}.\nTu plantilla digital ha sido actualizada automáticamente."
            )
            _isAnalyzing.value = false
            generateProactiveSummary()
        }
    }

    // --- Tomorrow's Clinical Proactive Summary (8:00 PM Notification Alert) ---
    private fun generateProactiveSummary() {
        viewModelScope.launch {
            val events = repository.allEvents.first()
            if (events.isEmpty()) {
                _tomorrowSummary.value = "🗓️ No tienes prácticas clínicas programadas para mañana. ¡Relájate o agenda un horario nuevo!"
                return@launch
            }
            
            // Get first event to act as soonest or tomorrow schedule
            val mainEvent = events.first()
            
            val formattedText = "Mañana tienes práctica de ${mainEvent.treatment} con el/la ${mainEvent.doctor} en la ${mainEvent.sede} (Aula/Lab: ${mainEvent.aula})."
            _tomorrowSummary.value = formattedText
        }
    }
    // --- Patient Records (Citas & Datos de Pacientes) ---
    fun addPatientRecord(record: PatientRecord) {
        viewModelScope.launch {
            repository.insertPatientRecord(record)
        }
    }

    fun updatePatientRecord(record: PatientRecord) {
        viewModelScope.launch {
            repository.updatePatientRecord(record)
        }
    }

    fun deletePatientRecord(record: PatientRecord) {
        viewModelScope.launch {
            repository.deletePatientRecord(record)
        }
    }

    // --- Local Tasks (Tareas Clínicas) ---
    fun addLocalTask(task: LocalTask) {
        viewModelScope.launch {
            repository.insertLocalTask(task)
        }
    }

    fun updateLocalTask(task: LocalTask) {
        viewModelScope.launch {
            repository.updateLocalTask(task)
        }
    }

    fun deleteLocalTask(task: LocalTask) {
        viewModelScope.launch {
            repository.deleteLocalTask(task)
        }
    }

    // --- Export & Import Backup Logic ---
    suspend fun exportBackupJson(): String {
        val json = org.json.JSONObject()

        // 1. Events
        val events = repository.getAllEventsList()
        val eventsArray = org.json.JSONArray()
        for (e in events) {
            val obj = org.json.JSONObject()
            obj.put("id", e.id)
            obj.put("day", e.day)
            obj.put("time", e.time)
            obj.put("treatment", e.treatment)
            obj.put("doctor", e.doctor)
            obj.put("sede", e.sede)
            obj.put("aula", e.aula)
            obj.put("eventType", e.eventType)
            obj.put("isSynced", e.isSynced)
            obj.put("recurrence", e.recurrence)
            obj.put("dateIso", e.dateIso)
            eventsArray.put(obj)
        }
        json.put("events", eventsArray)

        // 2. Treatment Materials
        val materials = repository.getAllTreatmentMaterialsList()
        val materialsArray = org.json.JSONArray()
        for (m in materials) {
            val obj = org.json.JSONObject()
            obj.put("id", m.id)
            obj.put("treatmentName", m.treatmentName)
            obj.put("materialName", m.materialName)
            materialsArray.put(obj)
        }
        json.put("treatment_materials", materialsArray)

        // 3. Checklist Items
        val checklistItems = repository.getAllChecklistItemsList()
        val checklistArray = org.json.JSONArray()
        for (c in checklistItems) {
            val obj = org.json.JSONObject()
            obj.put("id", c.id)
            obj.put("eventId", c.eventId)
            obj.put("materialName", c.materialName)
            obj.put("isCompleted", c.isCompleted)
            checklistArray.put(obj)
        }
        json.put("checklist_items", checklistArray)

        // 4. Student Identity
        val identity = repository.getStudentIdentityOnce()
        if (identity != null) {
            val obj = org.json.JSONObject()
            obj.put("id", identity.id)
            obj.put("nombre", identity.nombre)
            obj.put("universidad", identity.universidad)
            obj.put("codigo", identity.codigo)
            obj.put("fechaVencimiento", identity.fechaVencimiento)
            obj.put("fotoUrl", identity.fotoUrl)
            obj.put("rol", identity.rol)
            json.put("student_identity", obj)
        }

        // 5. User Preferences
        val prefs = repository.getUserPreferenceOnce()
        if (prefs != null) {
            val obj = org.json.JSONObject()
            obj.put("id", prefs.id)
            obj.put("themeMode", prefs.themeMode)
            obj.put("appLanguage", prefs.appLanguage)
            obj.put("aiLevel", prefs.aiLevel)
            obj.put("defaultDurationMinutes", prefs.defaultDurationMinutes)
            obj.put("lowStockThreshold", prefs.lowStockThreshold)
            obj.put("connectedGoogleEmail", prefs.connectedGoogleEmail)
            obj.put("connectedPhone", prefs.connectedPhone)
            obj.put("lastSyncTimestamp", prefs.lastSyncTimestamp)
            json.put("user_preference", obj)
        }

        // 6. Patient Records
        val patients = repository.getAllPatientRecordsList()
        val patientsArray = org.json.JSONArray()
        for (p in patients) {
            val obj = org.json.JSONObject()
            obj.put("id", p.id)
            obj.put("name", p.name)
            obj.put("phone", p.phone)
            obj.put("treatmentType", p.treatmentType)
            obj.put("appointmentTime", p.appointmentTime)
            obj.put("urgency", p.urgency)
            obj.put("observations", p.observations)
            obj.put("isCompleted", p.isCompleted)
            patientsArray.put(obj)
        }
        json.put("patient_records", patientsArray)

        // 7. Local Tasks
        val tasks = repository.getAllLocalTasksList()
        val tasksArray = org.json.JSONArray()
        for (t in tasks) {
            val obj = org.json.JSONObject()
            obj.put("id", t.id)
            obj.put("title", t.title)
            obj.put("isCompleted", t.isCompleted)
            obj.put("dayName", t.dayName)
            obj.put("notes", t.notes)
            tasksArray.put(obj)
        }
        json.put("local_tasks", tasksArray)

        return json.toString(4)
    }

    suspend fun importBackupJson(jsonString: String): Boolean {
        return try {
            val json = org.json.JSONObject(jsonString)

            // 1. Events
            val events = mutableListOf<Event>()
            val eventsArray = json.optJSONArray("events")
            if (eventsArray != null) {
                for (i in 0 until eventsArray.length()) {
                    val obj = eventsArray.getJSONObject(i)
                    events.add(
                        Event(
                            id = obj.optInt("id", 0),
                            day = obj.optString("day", ""),
                            time = obj.optString("time", ""),
                            treatment = obj.optString("treatment", ""),
                            doctor = obj.optString("doctor", ""),
                            sede = obj.optString("sede", ""),
                            aula = obj.optString("aula", ""),
                            eventType = obj.optString("eventType", "Práctica"),
                            isSynced = obj.optBoolean("isSynced", false),
                            recurrence = obj.optString("recurrence", "Único"),
                            dateIso = obj.optString("dateIso", "")
                        )
                    )
                }
            }

            // 2. Treatment Materials
            val treatmentMaterials = mutableListOf<TreatmentMaterial>()
            val tmArray = json.optJSONArray("treatment_materials")
            if (tmArray != null) {
                for (i in 0 until tmArray.length()) {
                    val obj = tmArray.getJSONObject(i)
                    treatmentMaterials.add(
                        TreatmentMaterial(
                            id = obj.optInt("id", 0),
                            treatmentName = obj.optString("treatmentName", ""),
                            materialName = obj.optString("materialName", "")
                        )
                    )
                }
            }

            // 3. Checklist Items
            val checklistItems = mutableListOf<ChecklistItem>()
            val ciArray = json.optJSONArray("checklist_items")
            if (ciArray != null) {
                for (i in 0 until ciArray.length()) {
                    val obj = ciArray.getJSONObject(i)
                    checklistItems.add(
                        ChecklistItem(
                            id = obj.optInt("id", 0),
                            eventId = obj.optInt("eventId", 0),
                            materialName = obj.optString("materialName", ""),
                            isCompleted = obj.optBoolean("isCompleted", false)
                        )
                    )
                }
            }

            // 4. Student Identity
            var identity: StudentIdentity? = null
            val idObj = json.optJSONObject("student_identity")
            if (idObj != null) {
                identity = StudentIdentity(
                    id = idObj.optInt("id", 1),
                    nombre = idObj.optString("nombre", ""),
                    universidad = idObj.optString("universidad", ""),
                    codigo = idObj.optString("codigo", ""),
                    fechaVencimiento = idObj.optString("fechaVencimiento", ""),
                    fotoUrl = idObj.optString("fotoUrl", ""),
                    rol = idObj.optString("rol", "Estudiante")
                )
            }

            // 5. User Preferences
            var preferences: UserPreference? = null
            val prefObj = json.optJSONObject("user_preference")
            if (prefObj != null) {
                preferences = UserPreference(
                    id = prefObj.optInt("id", 1),
                    themeMode = prefObj.optString("themeMode", "LIGHT"),
                    appLanguage = prefObj.optString("appLanguage", "ES"),
                    aiLevel = prefObj.optString("aiLevel", "Alta"),
                    defaultDurationMinutes = prefObj.optInt("defaultDurationMinutes", 60),
                    lowStockThreshold = prefObj.optInt("lowStockThreshold", 3),
                    connectedGoogleEmail = prefObj.optString("connectedGoogleEmail", ""),
                    connectedPhone = prefObj.optString("connectedPhone", ""),
                    lastSyncTimestamp = prefObj.optLong("lastSyncTimestamp", 0L)
                )
            }

            // 6. Patient Records
            val patientRecords = mutableListOf<PatientRecord>()
            val prArray = json.optJSONArray("patient_records")
            if (prArray != null) {
                for (i in 0 until prArray.length()) {
                    val obj = prArray.getJSONObject(i)
                    patientRecords.add(
                        PatientRecord(
                            id = obj.optInt("id", 0),
                            name = obj.optString("name", ""),
                            phone = obj.optString("phone", ""),
                            treatmentType = obj.optString("treatmentType", ""),
                            appointmentTime = obj.optString("appointmentTime", ""),
                            urgency = obj.optString("urgency", "Media"),
                            observations = obj.optString("observations", ""),
                            isCompleted = obj.optBoolean("isCompleted", false)
                        )
                    )
                }
            }

            // 7. Local Tasks
            val localTasks = mutableListOf<LocalTask>()
            val ltArray = json.optJSONArray("local_tasks")
            if (ltArray != null) {
                for (i in 0 until ltArray.length()) {
                    val obj = ltArray.getJSONObject(i)
                    localTasks.add(
                        LocalTask(
                            id = obj.optInt("id", 0),
                            title = obj.optString("title", ""),
                            isCompleted = obj.optBoolean("isCompleted", false),
                            dayName = obj.optString("dayName", ""),
                            notes = obj.optString("notes", "")
                        )
                    )
                }
            }

            repository.restoreBackup(
                events = events,
                treatmentMaterials = treatmentMaterials,
                checklistItems = checklistItems,
                identity = identity,
                preferences = preferences,
                patientRecords = patientRecords,
                localTasks = localTasks
            )
            
            if (events.isNotEmpty()) {
                selectEvent(events.first().id)
            } else {
                _selectedEventId.value = null
                _selectedEvent.value = null
            }

            true
        } catch (e: Exception) {
            Log.e("DentalViewModel", "Error restoring backup: ${e.message}", e)
            false
        }
    }
}

class DentalViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DentalViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DentalViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
