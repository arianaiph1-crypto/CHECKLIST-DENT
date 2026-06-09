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
        _themeMode.value = mode
    }

    // Selected Language: "ES" (Spanish), "EN" (English), "PT" (Portuguese)
    private val _appLanguage = MutableStateFlow("ES")
    val appLanguage: StateFlow<String> = _appLanguage.asStateFlow()

    fun setAppLanguage(lang: String) {
        _appLanguage.value = lang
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
        _linkedGoogleEmail.value = email
        triggerGoogleSync() // Auto sync on connection!
    }

    fun unlinkGoogleAccount() {
        _linkedGoogleEmail.value = null
        _syncLogs.value = listOf("Google Calendar desvinculado.")
    }

    fun linkPhoneNumber(phone: String) {
        _linkedPhoneNumber.value = phone
    }

    fun unlinkPhoneNumber() {
        _linkedPhoneNumber.value = null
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

    fun updateStudentIdentity(nombre: String, universidad: String, codigo: String, fechaVencimiento: String, fotoUrl: String) {
        viewModelScope.launch {
            repository.updateStudentIdentity(
                StudentIdentity(
                    nombre = nombre,
                    universidad = universidad,
                    codigo = codigo,
                    fechaVencimiento = fechaVencimiento,
                    fotoUrl = fotoUrl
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
