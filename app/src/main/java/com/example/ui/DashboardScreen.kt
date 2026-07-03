package com.example.ui

import android.widget.Toast

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.launch
import com.example.R
import com.example.ui.theme.PoppinsFamily
import com.example.ui.theme.InterFamily
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import com.example.data.ChecklistItem
import com.example.data.Event
import com.example.data.StudentIdentity
import com.example.data.PatientRecord
import com.example.data.LocalTask

// Inventory custom item struct for Pantalla 5
data class InventoryItem(
    val id: Int,
    val name: String,
    var quantity: Int,
    val criticalThreshold: Int = 3
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DentalViewModel,
    modifier: Modifier = Modifier
) {
    // Current active screen: 1 (Login), 2 (Dashboard/Home), 3 (Calendario), 4 (Citas/Pacientes), 5 (Inventario), 6 (Sugerencias/Soporte)
    var currentScreen by remember { mutableIntStateOf(1) }
    
    // Auth fields
    var loginUsername by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isRegisterMode by remember { mutableStateOf(false) }
    
    // Register Form Fields
    var regName by remember { mutableStateOf("") }
    var regUniversity by remember { mutableStateOf("") }
    var regStudentCode by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regExpiry by remember { mutableStateOf("12/2027") }

    // Dialog & Feedback States
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            coroutineScope.launch {
                try {
                    val jsonData = viewModel.exportBackupJson()
                    context.contentResolver.openOutputStream(it)?.use { outputStream ->
                        outputStream.write(jsonData.toByteArray())
                    }
                    Toast.makeText(context, "¡Copia de seguridad exportada correctamente!", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Error al escribir el archivo: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            try {
                context.contentResolver.openInputStream(it)?.use { inputStream ->
                    val content = inputStream.bufferedReader().use { reader -> reader.readText() }
                    coroutineScope.launch {
                        val success = viewModel.importBackupJson(content)
                        if (success) {
                            Toast.makeText(context, "¡Copia de seguridad restaurada correctamente!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "Error al restaurar: Formato de archivo inválido o corrupto", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error al abrir el archivo de copia de seguridad: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    
    // Collect Room States
    val studentIdentity by viewModel.studentIdentity.collectAsStateWithLifecycle()
    val allEvents by viewModel.allEvents.collectAsStateWithLifecycle()
    val allChecklistItems by viewModel.allChecklistItems.collectAsStateWithLifecycle()
    val distinctTreatments by viewModel.distinctTreatments.collectAsStateWithLifecycle()
    val selectedEventId by viewModel.selectedEventId.collectAsStateWithLifecycle()
    val selectedEvent by viewModel.selectedEvent.collectAsStateWithLifecycle()
    val checklistItems by viewModel.checklistItems.collectAsStateWithLifecycle()
    val assistantChat by viewModel.assistantChat.collectAsStateWithLifecycle()
    val isAnalyzing by viewModel.isAnalyzing.collectAsStateWithLifecycle()
    val tomorrowSummary by viewModel.tomorrowSummary.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val aiLevel by viewModel.aiLevel.collectAsStateWithLifecycle()
    val defaultDurationMinutes by viewModel.defaultDurationMinutes.collectAsStateWithLifecycle()
    val lowStockThreshold by viewModel.lowStockThreshold.collectAsStateWithLifecycle()

    val isGoogleSyncing by viewModel.isGoogleSyncing.collectAsStateWithLifecycle()
    val syncLogs by viewModel.syncLogs.collectAsStateWithLifecycle()
    val calendarScale by viewModel.calendarScale.collectAsStateWithLifecycle()
    val linkedGoogleEmail by viewModel.linkedGoogleEmail.collectAsStateWithLifecycle()

    // Screen 3 Calendar state variables
    var calendarSelectedDay by remember { mutableIntStateOf(29) } // Default selected day 29 of May
    var activeCalendarPresetTreatment by remember { mutableStateOf("Endodoncia") }
    var showAddEventFormDialog by remember { mutableStateOf(false) }
    var newEventDay by remember { mutableStateOf("Lunes") }
    var newEventTime by remember { mutableStateOf("09:00 AM") }
    var newEventTreatment by remember { mutableStateOf("Endodoncia") }
    var newEventDoctor by remember { mutableStateOf("") }
    var newEventSede by remember { mutableStateOf("") }
    var newEventAula by remember { mutableStateOf("") }
    var newEventPriority by remember { mutableStateOf("Media") }
    var newEventType by remember { mutableStateOf("Clase") } // "Clase", "Entrega de Trabajo", "Práctica"
    var newEventRecurrence by remember { mutableStateOf("Único") } // "Único", "Recurrente"
    var newEventDateIso by remember { mutableStateOf("2026-06-09") }

    // Screen 4 Patient & Citas collected from Room database via ViewModel
    val localTasks by viewModel.localTasks.collectAsStateWithLifecycle()
    var newTaskTitle by remember { mutableStateOf("") }

    val patientRecords by viewModel.patientRecords.collectAsStateWithLifecycle()
    
    var showAddPatientDialog by remember { mutableStateOf(false) }
    var newPatientName by remember { mutableStateOf("") }
    var newPatientPhone by remember { mutableStateOf("") }
    var newPatientTreatment by remember { mutableStateOf("Endodoncia") }
    var newPatientTime by remember { mutableStateOf("Viernes 10:00 AM") }
    var newPatientUrgency by remember { mutableStateOf("Media") }
    var newPatientNotes by remember { mutableStateOf("") }

    var selectedPatientForNotesId by remember { mutableIntStateOf(1) }
    var activePatientNotesText by remember { mutableStateOf("Presenta dolor agudo en primer molar superior. Requiere aislamiento absoluto.") }

    // Screen 5 Inventory UI states
    val inventoryItems = remember {
        mutableStateListOf(
            InventoryItem(1, "Carpules de Anestesia", 12, 3),
            InventoryItem(2, "Limas de Endodoncia K-File #15-40", 2, 3),
            InventoryItem(3, "Brackets Metálicos Roth (.022)", 8, 3),
            InventoryItem(4, "Eyectores Clínicos de Saliva", 20, 5),
            InventoryItem(5, "Curetas Gracey de Periodoncia", 1, 3),
            InventoryItem(6, "Jeringas de Ácido Grabador", 0, 2),
            InventoryItem(7, "Suturas seda negra trenzada 3-0", 5, 2)
        )
    }
    var activeInventoryPlanTreatment by remember { mutableStateOf("Endodoncia") }
    var showScanLowItemsAlert by remember { mutableStateOf(false) }

    // Screen 6 Suggestion / settings states
    var customRatingStars by remember { mutableIntStateOf(5) }
    var suggestionCommentsText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            if (currentScreen > 1) {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Checklist Dent",
                                fontWeight = FontWeight.Black,
                                fontFamily = PoppinsFamily,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 21.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("🦷", fontSize = 18.sp)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        if (currentScreen != 2) {
                            IconButton(onClick = { currentScreen = 2 }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Volver al MenúPrincipal", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    },
                    actions = {
                        // Quick theme toggle icon
                        IconButton(
                            onClick = {
                                val nextMode = when (themeMode) {
                                    "LIGHT" -> "DARK"
                                    "DARK" -> "SYSTEM"
                                    else -> "LIGHT"
                                }
                                viewModel.setThemeMode(nextMode)
                            }
                        ) {
                            val emoji = when (themeMode) {
                                "LIGHT" -> "☀️"
                                "DARK" -> "🌙"
                                else -> "🌓"
                            }
                            Text(emoji, fontSize = 20.sp)
                        }
                        
                        // Close Session Top trigger
                        IconButton(
                            onClick = {
                                loginUsername = ""
                                loginPassword = ""
                                currentScreen = 1
                                Toast.makeText(context, "Sesión cerrada correctamente", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Default.ExitToApp, contentDescription = "Cerrar Sesión", tint = androidx.compose.ui.graphics.Color.Red.copy(alpha = 0.8f))
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (currentScreen > 1) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    NavigationBarItem(
                        selected = currentScreen == 2,
                        onClick = { currentScreen = 2 },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
                        label = { Text("Inicio", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                    NavigationBarItem(
                        selected = currentScreen == 3,
                        onClick = { currentScreen = 3 },
                        icon = { Icon(Icons.Default.DateRange, contentDescription = "Calendarios") },
                        label = { Text("Calendario", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                    NavigationBarItem(
                        selected = currentScreen == 4,
                        onClick = { currentScreen = 4 },
                        icon = { Icon(Icons.Default.AccountBox, contentDescription = "Citas") },
                        label = { Text("Citas", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                    NavigationBarItem(
                        selected = currentScreen == 5,
                        onClick = { currentScreen = 5 },
                        icon = { Icon(Icons.Default.List, contentDescription = "Stock") },
                        label = { Text("Inventario", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                    NavigationBarItem(
                        selected = currentScreen == 6,
                        onClick = { currentScreen = 6 },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Soporte") },
                        label = { Text("Soporte", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                },
                label = "screen_navigation"
            ) { screenIdx ->
                when (screenIdx) {
                    1 -> Screen1Login(
                        usernameValue = loginUsername,
                        onUsernameChange = { loginUsername = it },
                        passwordValue = loginPassword,
                        onPasswordChange = { loginPassword = it },
                        passwordVisible = passwordVisible,
                        onPasswordVisibleToggle = { passwordVisible = !passwordVisible },
                        isRegisterMode = isRegisterMode,
                        onToggleRegisterMode = { isRegisterMode = it },
                        onLoginClick = {
                            if (loginUsername.isBlank()) {
                                Toast.makeText(context, "Ingresa un usuario válido o corre electrónico", Toast.LENGTH_SHORT).show()
                            } else {
                                currentScreen = 2
                                Toast.makeText(context, "¡Ingreso correcto con email $loginUsername!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onForgotPasswordClick = { showForgotPasswordDialog = true },
                        regName = regName,
                        regUniversity = regUniversity,
                        regStudentCode = regStudentCode,
                        regEmail = regEmail,
                        regPassword = regPassword,
                        regExpiry = regExpiry,
                        onRegNameChange = { regName = it },
                        onRegUniversityChange = { regUniversity = it },
                        onRegStudentCodeChange = { regStudentCode = it },
                        onRegEmailChange = { regEmail = it },
                        onRegPasswordChange = { regPassword = it },
                        onRegExpiryChange = { regExpiry = it },
                        onCompleteRegistration = {
                            if (regEmail.isBlank() || regName.isBlank() || regPassword.isBlank()) {
                                Toast.makeText(context, "Por favor completa los campos principales de registro.", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.updateStudentIdentity(regName, regUniversity, regStudentCode, regExpiry, "")
                                loginUsername = regEmail
                                loginPassword = regPassword
                                isRegisterMode = false
                                currentScreen = 2
                                Toast.makeText(context, "¡Cuenta clínica dental creada con éxito para ${regName}!", Toast.LENGTH_LONG).show()
                            }
                        }
                    )
                    2 -> Screen2Dashboard(
                        identity = studentIdentity,
                        tomorrowSummary = tomorrowSummary,
                        chatHistory = assistantChat,
                        isAnalyzing = isAnalyzing,
                        events = allEvents,
                        allChecklistItems = allChecklistItems,
                        patients = patientRecords,
                        onSendMessage = { viewModel.sendAssistantMessage(it) },
                        onNavigate = { currentScreen = it }
                    )
                    3 -> Screen3Calendar(
                        selectedDay = calendarSelectedDay,
                        onDayChange = { dayNum ->
                            calendarSelectedDay = dayNum
                            val mappedDay = when (dayNum) {
                                25, 1, 8 -> "Lunes"
                                26, 2, 9 -> "Martes"
                                27, 3, 10 -> "Miércoles"
                                28, 4, 11 -> "Jueves"
                                29, 5, 12 -> "Viernes"
                                30, 6, 13 -> "Sábado"
                                31, 7, 14 -> "Domingo"
                                else -> "Lunes"
                            }
                            val mappedDate = when (dayNum) {
                                25 -> "2026-05-25"
                                26 -> "2026-05-26"
                                27 -> "2026-05-27"
                                28 -> "2026-05-28"
                                29 -> "2026-05-29"
                                30 -> "2026-05-30"
                                31 -> "2026-05-31"
                                1 -> "2026-06-01"
                                2 -> "2026-06-02"
                                3 -> "2026-06-03"
                                4 -> "2026-06-04"
                                5 -> "2026-06-05"
                                6 -> "2026-06-06"
                                7 -> "2026-06-07"
                                8 -> "2026-06-08"
                                9 -> "2026-06-09"
                                10 -> "2026-06-10"
                                11 -> "2026-06-11"
                                12 -> "2026-06-12"
                                13 -> "2026-06-13"
                                14 -> "2026-06-14"
                                else -> "2026-06-01"
                            }
                            newEventDay = mappedDay
                            newEventDateIso = mappedDate
                        },
                        events = allEvents,
                        activeClinicPresetType = activeCalendarPresetTreatment,
                        onClinicPresetChange = { activeCalendarPresetTreatment = it },
                        showAddForm = showAddEventFormDialog,
                        onToggleAddForm = { showAddEventFormDialog = it },
                        newEventDay = newEventDay,
                        onNewEventDayChange = { newEventDay = it },
                        newEventTime = newEventTime,
                        onNewEventTimeChange = { newEventTime = it },
                        newEventTreatment = newEventTreatment,
                        onNewEventTreatmentChange = { newEventTreatment = it },
                        newEventDoctor = newEventDoctor,
                        onNewEventDoctorChange = { newEventDoctor = it },
                        newEventSede = newEventSede,
                        onNewEventSedeChange = { newEventSede = it },
                        newEventAula = newEventAula,
                        onNewEventAulaChange = { newEventAula = it },
                        newEventPriority = newEventPriority,
                        onNewEventPriorityChange = { newEventPriority = it },
                        newEventType = newEventType,
                        onNewEventTypeChange = { newEventType = it },
                        newEventRecurrence = newEventRecurrence,
                        onNewEventRecurrenceChange = { newEventRecurrence = it },
                        newEventDateIso = newEventDateIso,
                        onNewEventDateIsoChange = { newEventDateIso = it },
                        calendarScale = calendarScale,
                        onCalendarScaleChange = { viewModel.setCalendarScale(it) },
                        linkedGoogleEmail = linkedGoogleEmail,
                        onLinkGoogle = { viewModel.linkGoogleAccount(it) },
                        onUnlinkGoogle = { viewModel.unlinkGoogleAccount() },
                        isGoogleSyncing = isGoogleSyncing,
                        syncLogs = syncLogs,
                        onTriggerGoogleSync = { viewModel.triggerGoogleSync() },
                        onSimulateWebhook = { viewModel.simulateIncomingWebhook() },
                        onSaveNewEvent = {
                            viewModel.createEvent(
                                day = newEventDay,
                                time = newEventTime,
                                treatment = newEventTreatment,
                                doctor = newEventDoctor.ifBlank { "Dr. Smith Pasante" },
                                sede = newEventSede.ifBlank { "Sede de Odontología" },
                                aula = newEventAula.ifBlank { "Laboratorio Central" },
                                eventType = newEventType,
                                recurrence = newEventRecurrence,
                                dateIso = newEventDateIso
                            )
                            showAddEventFormDialog = false
                            Toast.makeText(context, "¡Información guardada! Agenda de ${newEventTreatment} programada y exportada.", Toast.LENGTH_SHORT).show()
                        },
                        onBackToMenu = { currentScreen = 2 },
                        onDeleteEvent = {
                            viewModel.deleteSelectedEvent()
                            Toast.makeText(context, "Práctica/Curso eliminado de la agenda", Toast.LENGTH_SHORT).show()
                        },
                        selectedEventId = selectedEventId,
                        onSelectEvent = { viewModel.selectEvent(it) },
                        patientRecords = patientRecords,
                        localTasks = localTasks,
                        onUpdatePatientRecord = { viewModel.updatePatientRecord(it) },
                        onUpdateLocalTask = { viewModel.updateLocalTask(it) },
                        checklistItems = checklistItems,
                        onToggleChecklistItem = { viewModel.toggleChecklistItem(it) },
                        onAddChecklistItem = { viewModel.addMaterialToCurrentEvent(it) }
                    )
                    4 -> Screen4PatientsAndTasks(
                        localTasks = localTasks,
                        newTaskTitle = newTaskTitle,
                        onNewTaskTitleChange = { newTaskTitle = it },
                        onAddTask = {
                            if (newTaskTitle.isNotBlank()) {
                                val activeDayName = when (calendarSelectedDay) {
                                    25, 1, 8 -> "Lunes"
                                    26, 2, 9 -> "Martes"
                                    27, 3, 10 -> "Miércoles"
                                    28, 4, 11 -> "Jueves"
                                    29, 5, 12 -> "Viernes"
                                    30, 6, 13 -> "Sábado"
                                    31, 7, 14 -> "Domingo"
                                    else -> "Lunes"
                                }
                                viewModel.addLocalTask(LocalTask(title = newTaskTitle, isCompleted = false, dayName = activeDayName))
                                newTaskTitle = ""
                                Toast.makeText(context, "Tarea añadida", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onToggleTask = { task ->
                            viewModel.updateLocalTask(task.copy(isCompleted = !task.isCompleted))
                        },
                        onDeleteTask = { task ->
                            viewModel.deleteLocalTask(task)
                        },
                        patientRecords = patientRecords,
                        showAddPatientDialog = showAddPatientDialog,
                        onToggleAddPatientDialog = { showAddPatientDialog = it },
                        newPatientName = newPatientName,
                        onNewPatientNameChange = { newPatientName = it },
                        newPatientPhone = newPatientPhone,
                        onNewPatientPhoneChange = { newPatientPhone = it },
                        newPatientTreatment = newPatientTreatment,
                        onNewPatientTreatmentChange = { newPatientTreatment = it },
                        newPatientTime = newPatientTime,
                        onNewPatientTimeChange = { newPatientTime = it },
                        newPatientUrgency = newPatientUrgency,
                        onNewPatientUrgencyChange = { newPatientUrgency = it },
                        newPatientNotes = newPatientNotes,
                        onNewPatientNotesChange = { newPatientNotes = it },
                        onSaveNewPatient = {
                            if (newPatientName.isNotBlank() && newPatientPhone.isNotBlank()) {
                                val inputTime = newPatientTime.lowercase()
                                val parsedDay = when {
                                    inputTime.contains("lun") -> "Lunes"
                                    inputTime.contains("mar") -> "Martes"
                                    inputTime.contains("mié") || inputTime.contains("mie") -> "Miércoles"
                                    inputTime.contains("jue") -> "Jueves"
                                    inputTime.contains("vie") -> "Viernes"
                                    inputTime.contains("sáb") || inputTime.contains("sab") -> "Sábado"
                                    inputTime.contains("dom") -> "Domingo"
                                    else -> "Lunes"
                                }
                                val parsedDateIso = when (parsedDay) {
                                    "Lunes" -> "2026-06-01"
                                    "Martes" -> "2026-06-02"
                                    "Miércoles" -> "2026-06-03"
                                    "Jueves" -> "2026-06-04"
                                    "Viernes" -> "2026-06-05"
                                    "Sábado" -> "2026-06-06"
                                    "Domingo" -> "2026-06-07"
                                    else -> "2026-06-01"
                                }
                                var parsedTime = newPatientTime.replace(parsedDay, "").replace(parsedDay.lowercase(), "").replace("-", "").replace(",", "").trim()
                                if (parsedTime.isBlank()) {
                                    parsedTime = "10:00 AM"
                                }

                                viewModel.addPatientRecord(
                                    PatientRecord(
                                        name = newPatientName,
                                        phone = newPatientPhone,
                                        treatmentType = newPatientTreatment,
                                        appointmentTime = newPatientTime,
                                        urgency = newPatientUrgency,
                                        observations = newPatientNotes
                                    )
                                )
                                
                                // Automatically save to the clinical SQLite Calendar as well!
                                viewModel.createEvent(
                                    day = parsedDay,
                                    time = parsedTime,
                                    treatment = "Atención: $newPatientTreatment ($newPatientName)",
                                    doctor = "Gravedad: $newPatientUrgency",
                                    sede = "Clínica Dental Principal",
                                    aula = "Pac: $newPatientPhone",
                                    eventType = "Práctica",
                                    recurrence = "Único",
                                    dateIso = parsedDateIso
                                )

                                showAddPatientDialog = false
                                newPatientName = ""
                                newPatientPhone = ""
                                newPatientNotes = ""
                                Toast.makeText(context, "¡Cita registrada y guardada automáticamente en tu calendario local!", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, "Completa Nombre y Celular del paciente", Toast.LENGTH_SHORT).show()
                            }
                        },
                        selectedPatientForNotesId = selectedPatientForNotesId,
                        onSelectPatientForNotes = { patientId ->
                            selectedPatientForNotesId = patientId
                            val patient = patientRecords.find { it.id == patientId }
                            activePatientNotesText = patient?.observations ?: ""
                        },
                        activePatientNotesText = activePatientNotesText,
                        onActivePatientNotesChange = { newText ->
                            activePatientNotesText = newText
                            val patient = patientRecords.find { it.id == selectedPatientForNotesId }
                            if (patient != null) {
                                viewModel.updatePatientRecord(patient.copy(observations = newText))
                            }
                        },
                        onSavePatientNotes = {
                            val patient = patientRecords.find { it.id == selectedPatientForNotesId }
                            if (patient != null) {
                                viewModel.updatePatientRecord(patient.copy(observations = activePatientNotesText))
                                Toast.makeText(context, "Observaciones guardadas con éxito y guardadas automáticamente en la base de datos local.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onBackToMenu = { currentScreen = 2 }
                    )
                    5 -> Screen5InventoryAndTreatments(
                        inventoryItems = inventoryItems,
                        onIncrementStock = { idx ->
                            val item = inventoryItems[idx]
                            inventoryItems[idx] = item.copy(quantity = item.quantity + 1)
                        },
                        onDecrementStock = { idx ->
                            val item = inventoryItems[idx]
                            if (item.quantity > 0) {
                                inventoryItems[idx] = item.copy(quantity = item.quantity - 1)
                            }
                        },
                        activePresetPlan = activeInventoryPlanTreatment,
                        onPresetPlanChange = { activeInventoryPlanTreatment = it },
                        showLowStockAlert = showScanLowItemsAlert,
                        onToggleLowStockAlert = { showScanLowItemsAlert = it },
                        onBackToMenu = { currentScreen = 2 }
                    )
                    6 -> Screen6SuggestionsAndSupport(
                        rating = customRatingStars,
                        onRatingChange = { customRatingStars = it },
                        suggestionText = suggestionCommentsText,
                        onSuggestionTextChange = { suggestionCommentsText = it },
                        onSubmitSuggestion = {
                            Toast.makeText(context, "¡Gracias! Tu puntuación de ${customRatingStars} estrellas y sugerencias fueron enviadas a soporte.", Toast.LENGTH_LONG).show()
                            suggestionCommentsText = ""
                        },
                        identity = studentIdentity,
                        onUpdateIdentity = { nombre, universidad, rol, codigo, vencimiento, fotoUrl ->
                            viewModel.updateStudentIdentity(nombre, universidad, codigo, vencimiento, fotoUrl, rol)
                        },
                        themeMode = themeMode,
                        onThemeModeChange = { viewModel.setThemeMode(it) },
                        aiLevel = aiLevel,
                        onAiLevelChange = { viewModel.setAiLevel(it) },
                        defaultDurationMinutes = defaultDurationMinutes,
                        onDefaultDurationMinutesChange = { viewModel.setDefaultDurationMinutes(it) },
                        lowStockThreshold = lowStockThreshold,
                        onLowStockThresholdChange = { viewModel.setLowStockThreshold(it) },
                        onExportBackup = { createDocumentLauncher.launch("checklist_dent_backup.json") },
                        onImportBackup = { openDocumentLauncher.launch(arrayOf("application/json")) },
                        onBackToMenu = { currentScreen = 2 }
                    )
                }
            }

            // Forgot Password dialog helper
            if (showForgotPasswordDialog) {
                AlertDialog(
                    onDismissRequest = { showForgotPasswordDialog = false },
                    title = { Text("Recuperar Acceso Clínico", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Introduce tu correo electrónico clínico para restablecer tu contraseña de inmediato:")
                            var recoveryEmail by remember { mutableStateOf("") }
                            OutlinedTextField(
                                value = recoveryEmail,
                                onValueChange = { recoveryEmail = it },
                                label = { Text("Correo clínico / Estudiante") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showForgotPasswordDialog = false
                                Toast.makeText(context, "Se envió el enlace de restablecimiento a tu correo", Toast.LENGTH_LONG).show()
                            }
                        ) {
                            Text("Enviar código")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showForgotPasswordDialog = false }) {
                            Text("Cancelar")
                        }
                    }
                )
            }
        }
    }
}
}

// ==================== SCREEN 1: LOGIN & REGISTER WORKSPACE ====================
@Composable
fun Screen1Login(
    usernameValue: String,
    onUsernameChange: (String) -> Unit,
    passwordValue: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onPasswordVisibleToggle: () -> Unit,
    isRegisterMode: Boolean,
    onToggleRegisterMode: (Boolean) -> Unit,
    onLoginClick: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    regName: String,
    regUniversity: String,
    regStudentCode: String,
    regEmail: String,
    regPassword: String,
    regExpiry: String,
    onRegNameChange: (String) -> Unit,
    onRegUniversityChange: (String) -> Unit,
    onRegStudentCodeChange: (String) -> Unit,
    onRegEmailChange: (String) -> Unit,
    onRegPasswordChange: (String) -> Unit,
    onRegExpiryChange: (String) -> Unit,
    onCompleteRegistration: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(24.dp)
                )
                .border(
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Dental Icon Logo (Beautiful Vector Canvas Representation)
            DentalLogo(modifier = Modifier.size(100.dp))

            Text(
                "Checklist Dent",
                fontWeight = FontWeight.Black,
                fontFamily = PoppinsFamily,
                fontSize = 28.sp,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                if (isRegisterMode) "Registro de Nuevo Colega Odontólogo" else "Sistema de Control de Insumos Clínicos",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            if (!isRegisterMode) {
                // LOGIN FLOW FIELDS
                OutlinedTextField(
                    value = usernameValue,
                    onValueChange = onUsernameChange,
                    label = { Text("Ingrese su Usuario / Correo") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.fillMaxWidth().testTag("login_username_field"),
                    placeholder = { Text("dra.ariana@gmail.com") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = passwordValue,
                    onValueChange = onPasswordChange,
                    label = { Text("Ingrese su Contraseña") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    trailingIcon = {
                        IconButton(onClick = onPasswordVisibleToggle) {
                            val visibilityIcon = if (passwordVisible) Icons.Default.Check else Icons.Default.Search
                            Icon(visibilityIcon, contentDescription = "Ver Contraseña")
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth().testTag("login_password_field"),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onForgotPasswordClick) {
                        Text(
                            "¿Olvidó su contraseña?",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    TextButton(onClick = { onToggleRegisterMode(true) }) {
                        Text(
                            "Crear cuenta",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Button(
                    onClick = onLoginClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("login_action_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Ingresar al Portal", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                // Demo account reminder to log in easily
                Text(
                    "Usuario Demo rápido: Ingresa cualquier correo electrónico e introduce cualquier contraseña.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 16.sp
                )
            } else {
                // REGISTER FLOW FIELDS
                OutlinedTextField(
                    value = regName,
                    onValueChange = onRegNameChange,
                    label = { Text("Nombre Completo o Especialidad") },
                    placeholder = { Text("Dra. Ariana Pérez") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = regUniversity,
                    onValueChange = onRegUniversityChange,
                    label = { Text("Universidad / Clínica") },
                    placeholder = { Text("Universidad Peruana Cayetano Heredia") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = regStudentCode,
                        onValueChange = onRegStudentCodeChange,
                        label = { Text("Código / Matrícula") },
                        placeholder = { Text("UPCH-9182") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = regExpiry,
                        onValueChange = onRegExpiryChange,
                        label = { Text("Vence") },
                        placeholder = { Text("12/2027") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = regEmail,
                    onValueChange = onRegEmailChange,
                    label = { Text("Correo Electrónico") },
                    placeholder = { Text("dra.ariana@gmail.com") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = regPassword,
                    onValueChange = onRegPasswordChange,
                    label = { Text("Crear Contraseña") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Button(
                    onClick = onCompleteRegistration,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Completar Registro", fontWeight = FontWeight.Bold)
                }

                TextButton(onClick = { onToggleRegisterMode(false) }) {
                    Text("¿Ya tienes una cuenta? Regresa al Login", fontSize = 12.sp)
                }
            }
        }
    }
}

// ==================== SCREEN 2: BIENVENIDA Y MENÚ PRINCIPAL ====================
@Composable
fun Screen2Dashboard(
    identity: StudentIdentity?,
    tomorrowSummary: String,
    chatHistory: List<ChatMessage>,
    isAnalyzing: Boolean,
    events: List<Event>,
    allChecklistItems: List<ChecklistItem>,
    patients: List<PatientRecord>,
    onSendMessage: (String) -> Unit,
    onNavigate: (Int) -> Unit
) {
    val scrollState = rememberScrollState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Dynamic Customer Greeting (Corta pero más dinámica y para estudiantes)
        // --- HEADER CARD DE PRESENTACIÓN CLÍNICA (Requirement 3 & 4) ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Background Hero Banner (Requirement 3)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner_1782968985492),
                        contentDescription = "Clínica Dental Banner",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    // Semi-transparent overlay for a sleek premium look
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f))
                    )
                }

                // Profile overlapping and Info section
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Profile Photo (Requirement 4)
                    val fotoUrl = identity?.fotoUrl
                    val hasUrl = !fotoUrl.isNullOrBlank() && (fotoUrl.startsWith("http://") || fotoUrl.startsWith("https://"))
                    val isLocalGenerated = !fotoUrl.isNullOrBlank() && (fotoUrl.contains("img_profile_avatar") || fotoUrl == "img_profile_avatar_1782968998129")

                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape) // Ring border
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasUrl) {
                            coil.compose.AsyncImage(
                                model = fotoUrl,
                                contentDescription = "Foto de perfil",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else if (isLocalGenerated || fotoUrl == "img_profile_avatar_1782968998129") {
                            Image(
                                painter = painterResource(id = R.drawable.img_profile_avatar_1782968998129),
                                contentDescription = "Foto de perfil",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            // Falling back to clinical emoji
                            Text(if (identity?.rol == "Doctora") "👩‍⚕️" else "🎓", fontSize = 34.sp)
                        }
                    }

                    // Identity Texts
                    val doctorGreeting = identity?.nombre ?: "Doctora de Odontología"
                    val clinicLabel = identity?.universidad ?: "Facultad de Odontología"
                    val isDoctor = identity?.rol == "Doctora"
                    val greetingPrefix = if (isDoctor) "Dra. " else "Estudiante "
                    val academicLabel = if (isDoctor) "Profesional Graduada 👩‍⚕️" else "Clínica en formación 🎓"

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$greetingPrefix$doctorGreeting",
                            fontWeight = FontWeight.Black,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$clinicLabel • $academicLabel",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // --- RECORDATORIOS AUTOMÁTICOS ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f)
            ),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("⏰", fontSize = 16.sp)
                    Text("Recordatorios Automáticos", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                }
                
                Text(
                    tomorrowSummary.ifBlank { "Mañana no hay prácticas agendadas. ¡Prepárate para nuevas experiencias clínicas!" },
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // --- PANEL DE RENDIMIENTO Y PROGRESO CLÍNICO ---
        val checklistItemsByEvent = allChecklistItems.groupBy { it.eventId }
        var completedChecklistsCount = 0
        var totalChecklistsWithItems = 0
        events.forEach { event ->
            val items = checklistItemsByEvent[event.id] ?: emptyList()
            if (items.isNotEmpty()) {
                totalChecklistsWithItems++
                if (items.all { it.isCompleted }) {
                    completedChecklistsCount++
                }
            }
        }
        val checklistPercentage = if (totalChecklistsWithItems > 0) {
            (completedChecklistsCount.toFloat() / totalChecklistsWithItems * 100).toInt()
        } else {
            0
        }

        val totalPatients = patients.size
        val completedPatients = patients.count { it.isCompleted }
        val pendingPatients = patients.filter { !it.isCompleted }
        val patientCompletionPercentage = if (totalPatients > 0) {
            (completedPatients.toFloat() / totalPatients * 100).toInt()
        } else {
            0
        }

        Card(
            modifier = Modifier.fillMaxWidth().testTag("performance_dashboard_card"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header of Dashboard Section (Title: 20-24sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("📊", fontSize = 24.sp)
                    Text(
                        text = "Rendimiento y Progreso",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF212121), // high-contrast black
                        letterSpacing = 0.15.sp
                    )
                }

                Text(
                    text = "Monitorea tus listas de cotejo de instrumental y el cumplimiento de las citas odontológicas programadas.",
                    fontSize = 14.sp,
                    color = Color(0xFF555555),
                    lineHeight = 18.sp
                )

                // Grid of 2 progress cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left Card: Clinical Checklists (Listas de Cotejo)
                    Card(
                        modifier = Modifier.weight(1f).testTag("checklist_progress_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Listas de Cotejo",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.align(Alignment.Start)
                            )

                            // Circular Progress with percentage text in center
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(72.dp).padding(4.dp)
                            ) {
                                CircularProgressIndicator(
                                    progress = { checklistPercentage.toFloat() / 100f },
                                    modifier = Modifier.fillMaxSize(),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 6.dp,
                                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                )
                                Text(
                                    text = "$checklistPercentage%",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF212121)
                                )
                            }

                            Text(
                                text = "$completedChecklistsCount de $totalChecklistsWithItems listas listas",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF555555),
                                textAlign = TextAlign.Center
                            )

                            Button(
                                onClick = { onNavigate(3) }, // Go to Calendar
                                modifier = Modifier.fillMaxWidth().height(36.dp).testTag("go_to_checklists_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(0.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Ver Listas", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Right Card: Patients / Appointments
                    Card(
                        modifier = Modifier.weight(1f).testTag("appointments_progress_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.15f)),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Citas Completadas",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.align(Alignment.Start)
                            )

                            // Circular Progress with percentage text in center
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(72.dp).padding(4.dp)
                            ) {
                                CircularProgressIndicator(
                                    progress = { patientCompletionPercentage.toFloat() / 100f },
                                    modifier = Modifier.fillMaxSize(),
                                    color = MaterialTheme.colorScheme.secondary,
                                    strokeWidth = 6.dp,
                                    trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                                )
                                Text(
                                    text = "$patientCompletionPercentage%",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF212121)
                                )
                            }

                            Text(
                                text = "$completedPatients de $totalPatients atendidos",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF555555),
                                textAlign = TextAlign.Center
                            )

                            Button(
                                onClick = { onNavigate(4) }, // Go to Patients
                                modifier = Modifier.fillMaxWidth().height(36.dp).testTag("go_to_appointments_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                contentPadding = PaddingValues(0.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Ver Pacientes", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Upcoming Appointments Section (Subtitle: 16-18sp)
                Text(
                    text = "Próximas Citas Médicas",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF212121),
                    modifier = Modifier.padding(top = 4.dp)
                )

                if (pendingPatients.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFFEEEEEE))
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🎉 ¡No tienes citas pendientes! Buen trabajo hoy.",
                                fontSize = 14.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pendingPatients.take(3).forEach { patient ->
                            Card(
                                modifier = Modifier.fillMaxWidth().testTag("upcoming_patient_item_${patient.id}"),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
                                border = BorderStroke(1.dp, Color(0xFFEEEEEE)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = patient.name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF212121)
                                        )
                                        Text(
                                            text = "${patient.treatmentType} • ${patient.phone}",
                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(
                                                    when (patient.urgency) {
                                                        "Alta" -> Color(0xFFFFEBEE)
                                                        "Media" -> Color(0xFFFFF3E0)
                                                        else -> Color(0xFFE8F5E9)
                                                    }
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = patient.urgency,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = when (patient.urgency) {
                                                    "Alta" -> Color(0xFFC62828)
                                                    "Media" -> Color(0xFFEF6C00)
                                                    else -> Color(0xFF2E7D32)
                                                }
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        Text(
                                            text = patient.appointmentTime,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- CHECKLIST DENT AI ASSISTANT (AGRADAR LA PANTALLA) ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(15.dp)
        ) {
            Column {
                // Header of Assistant
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("🤖", fontSize = 18.sp)
                        Column {
                            Text("Checklist Dent AI Assistant", fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color.White)
                            Text("Asistente Clínico Inteligente Activo", fontSize = 10.sp, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                    if (isAnalyzing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color.Green))
                    }
                }

                // Scrolling Chat Container
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f))
                        .padding(8.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chatHistory.takeLast(4).forEach { msg ->
                        val isUser = msg.sender == "user"
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 12.dp,
                                            topEnd = 12.dp,
                                            bottomStart = if (isUser) 12.dp else 0.dp,
                                            bottomEnd = if (isUser) 0.dp else 12.dp
                                        )
                                    )
                                    .background(
                                        if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .padding(vertical = 6.dp, horizontal = 12.dp)
                            ) {
                                Text(
                                    msg.text,
                                    fontSize = 11.5.sp,
                                    color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Interactive Quick AI Messages Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val quickPrompts = listOf(
                        "¿Qué materiales necesito para Endodoncia?",
                        "Añade espejo bucal a Endodoncia",
                        "¿Qué tengo programado mañana?",
                        "Recomiéndame instrumental para odontopediatría"
                    )
                    quickPrompts.forEach { pText ->
                        SuggestionChip(
                            onClick = { onSendMessage(pText) },
                            label = { Text(pText, fontSize = 10.sp) }
                        )
                    }
                }

                // Chat Input Field
                var chatInputText by remember { mutableStateOf("") }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = chatInputText,
                        onValueChange = { chatInputText = it },
                        placeholder = { Text("Pregúntame sobre instrumental dental...", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )
                    Button(
                        onClick = {
                            if (chatInputText.isNotBlank()) {
                                onSendMessage(chatInputText)
                                chatInputText = ""
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Text("Enviar", fontSize = 11.sp)
                    }
                }
            }
        }

        // --- TAREAS PENDIENTES METRICS PANEL ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("💡", fontSize = 20.sp)
                    Column {
                        Text("Tareas Pendientes", fontWeight = FontWeight.Medium, fontSize = 11.sp)
                        Text("3 Registradas", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("📦", fontSize = 20.sp)
                    Column {
                        Text("Stock Crítico", fontWeight = FontWeight.Medium, fontSize = 11.sp)
                        Text("2 Materiales", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = androidx.compose.ui.graphics.Color.Red.copy(alpha = 0.8f))
                    }
                }
            }
        }
    }
}

// ==================== SCREEN 3: CALENDARIO DE ACTIVIDADES & PROTOCOLOS ====================
@Composable
fun Screen3Calendar(
    selectedDay: Int,
    onDayChange: (Int) -> Unit,
    events: List<Event>,
    activeClinicPresetType: String,
    onClinicPresetChange: (String) -> Unit,
    showAddForm: Boolean,
    onToggleAddForm: (Boolean) -> Unit,
    newEventDay: String,
    onNewEventDayChange: (String) -> Unit,
    newEventTime: String,
    onNewEventTimeChange: (String) -> Unit,
    newEventTreatment: String,
    onNewEventTreatmentChange: (String) -> Unit,
    newEventDoctor: String,
    onNewEventDoctorChange: (String) -> Unit,
    newEventSede: String,
    onNewEventSedeChange: (String) -> Unit,
    newEventAula: String,
    onNewEventAulaChange: (String) -> Unit,
    newEventPriority: String,
    onNewEventPriorityChange: (String) -> Unit,
    newEventType: String,
    onNewEventTypeChange: (String) -> Unit,
    newEventRecurrence: String,
    onNewEventRecurrenceChange: (String) -> Unit,
    newEventDateIso: String,
    onNewEventDateIsoChange: (String) -> Unit,
    calendarScale: String,
    onCalendarScaleChange: (String) -> Unit,
    linkedGoogleEmail: String?,
    onLinkGoogle: (String) -> Unit,
    onUnlinkGoogle: () -> Unit,
    isGoogleSyncing: Boolean,
    syncLogs: List<String>,
    onTriggerGoogleSync: () -> Unit,
    onSimulateWebhook: () -> Unit,
    onSaveNewEvent: () -> Unit,
    onBackToMenu: () -> Unit,
    onDeleteEvent: () -> Unit,
    selectedEventId: Int?,
    onSelectEvent: (Int) -> Unit,
    patientRecords: List<PatientRecord>,
    localTasks: List<LocalTask>,
    onUpdatePatientRecord: (PatientRecord) -> Unit,
    onUpdateLocalTask: (LocalTask) -> Unit,
    checklistItems: List<ChecklistItem>,
    onToggleChecklistItem: (ChecklistItem) -> Unit,
    onAddChecklistItem: (String) -> Unit
) {
    var googleAccountInputText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Return back button Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "CALENDARIO DE ACTIVIDADES",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(onClick = onBackToMenu) {
                Text("← Volver al Menú", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }



        // ==========================================
        // SCALE SELECTOR (Día, Semana, Mes, Año)
        // ==========================================
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Text("Escala de Tiempo:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Día", "Semana", "Mes", "Año").forEach { scale ->
                        val isSelected = calendarScale == scale
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { onCalendarScaleChange(scale) }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                scale,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // RENDER ACTIVE SCALE CALENDAR BOARD
        // ==========================================
        if (calendarScale == "Día") {
            val getWeekdayForDay = { dayNum: Int ->
                when (dayNum) {
                    25, 1, 8 -> "Lunes"
                    26, 2, 9 -> "Martes"
                    27, 3, 10 -> "Miércoles"
                    28, 4, 11 -> "Jueves"
                    29, 5, 12 -> "Viernes"
                    30, 6, 13 -> "Sábado"
                    31, 7, 14 -> "Domingo"
                    else -> "Lunes"
                }
            }
            val getDateIsoForDay = { dayNum: Int ->
                when (dayNum) {
                    25 -> "2026-05-25"
                    26 -> "2026-05-26"
                    27 -> "2026-05-27"
                    28 -> "2026-05-28"
                    29 -> "2026-05-29"
                    30 -> "2026-05-30"
                    31 -> "2026-05-31"
                    1 -> "2026-06-01"
                    2 -> "2026-06-02"
                    3 -> "2026-06-03"
                    4 -> "2026-06-04"
                    5 -> "2026-06-05"
                    6 -> "2026-06-06"
                    7 -> "2026-06-07"
                    8 -> "2026-06-08"
                    9 -> "2026-06-09"
                    10 -> "2026-06-10"
                    11 -> "2026-06-11"
                    12 -> "2026-06-12"
                    13 -> "2026-06-13"
                    14 -> "2026-06-14"
                    else -> "2026-06-01"
                }
            }

            val selectedDayName = getWeekdayForDay(selectedDay)
            val selectedDateIso = getDateIsoForDay(selectedDay)

            Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Agenda del Día: $selectedDayName ($selectedDay de ${if (selectedDay >= 25) "Mayo" else "Junio"} 2026)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    val hours = listOf("08:00 AM", "10:00 AM", "12:00 PM", "02:00 PM", "04:00 PM")
                    hours.forEach { hour ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(hour, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(68.dp))
                            
                            val matchedEvents = events.filter { ev ->
                                val matchesHour = ev.time.contains(hour.substring(0, 5)) || 
                                                 (hour.contains("08") && ev.time.contains("08")) || 
                                                 (hour.contains("10") && ev.time.contains("10")) ||
                                                 (hour.contains("12") && ev.time.contains("12")) ||
                                                 (hour.contains("02") && ev.time.contains("02")) ||
                                                 (hour.contains("04") && ev.time.contains("04"))
                                
                                val matchesDay = ev.day.equals(selectedDayName, ignoreCase = true) || 
                                                 (ev.dateIso.isNotBlank() && ev.dateIso == selectedDateIso)
                                
                                matchesHour && matchesDay
                            }
                            if (matchedEvents.isNotEmpty()) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    matchedEvents.forEach { ev ->
                                        val isClass = ev.eventType.contains("Clase", ignoreCase = true)
                                        val isHomework = ev.eventType.contains("Entrega", ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (isClass) Color(0xFFE3F2FD) else if (isHomework) Color(0xFFFFF3E0) else Color(0xFFE8F5E9),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .border(1.dp, if (isClass) Color(0xFF90CAF9) else if (isHomework) Color(0xFFFFCC80) else Color(0xFFA5D6A7), RoundedCornerShape(8.dp))
                                                .clickable { onSelectEvent(ev.id) }
                                                .padding(8.dp)
                                        ) {
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(if (isClass) "📚" else if (isHomework) "📝" else "🦷", fontSize = 13.sp)
                                                    Text(
                                                        text = ev.treatment,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = if (isClass) Color(0xFF0D47A1) else if (isHomework) Color(0xFFE65100) else Color(0xFF1B5E20)
                                                    )
                                                }
                                                Text("Docente: ${ev.doctor} • Sede: ${ev.sede} • Aula: ${ev.aula}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                                                if (ev.isSynced) {
                                                    Text("⚡ Sincronizado en Google Calendar", fontSize = 11.sp, color = Color(0xFF1967D2), fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // --- SECCIÓN: CITAS DE PACIENTES PROGRAMADAS DIRECTAMENTE EN EL CALENDARIO ---
            Text(
                text = "📋 Citas de Pacientes ($selectedDayName)",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary
            )

            val dayPatients = patientRecords.filter { p ->
                p.appointmentTime.contains(selectedDayName, ignoreCase = true)
            }

            var expandedPatientId by remember { mutableStateOf<Int?>(null) }

            if (dayPatients.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Text(
                        "No hay citas de pacientes programadas para este día.",
                        modifier = Modifier.padding(14.dp),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dayPatients.forEach { patient ->
                        val isExpanded = expandedPatientId == patient.id
                        val badgeColor = when (patient.urgency) {
                            "Alta" -> Color(0xFFD32F2F)
                            "Media" -> Color(0xFFF57C00)
                            else -> Color(0xFF388E3C)
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    // Clicking opens annotations automatically (Requirement 6)
                                    expandedPatientId = if (isExpanded) null else patient.id 
                                },
                            border = BorderStroke(1.dp, if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("👤", fontSize = 16.sp)
                                        Column {
                                            Text(patient.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Text("Tel: ${patient.phone}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                    
                                    // Urgency badge
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(badgeColor.copy(alpha = 0.15f))
                                            .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            "Urgencia: ${patient.urgency}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("🦷", fontSize = 13.sp)
                                    Text("Tratamiento: ${patient.treatmentType} • Hora: ${patient.appointmentTime}", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }

                                // Visualización de anotaciones directamente en el calendario (Requirement 1)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                        .padding(8.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "📝 Anotaciones / Notas Clínicas:",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                if (isExpanded) "Ocultar editor ▲" else "Seleccionar para editar ▼",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.secondary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            patient.observations.ifBlank { "Sin anotaciones clínicas registradas." },
                                            fontSize = 13.sp,
                                            lineHeight = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                // Interactive expanded notes editor that autosaves (Requirement 2 & 6)
                                if (isExpanded) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = patient.observations,
                                        onValueChange = { newText ->
                                            // Auto-save: edit is saved automatically to DB
                                            onUpdatePatientRecord(patient.copy(observations = newText))
                                        },
                                        label = { Text("Editar notas clínicas (Guardado automático ⚡)") },
                                        textStyle = TextStyle(fontSize = 12.sp),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // --- SECCIÓN: TAREAS CLÍNICAS JUNTO CON CITAS (Requirement 5) ---
            Text(
                text = "📌 Tareas Clínicas ($selectedDayName)",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary
            )

            val dayTasks = localTasks.filter { t ->
                t.dayName.equals(selectedDayName, ignoreCase = true)
            }

            var expandedTaskId by remember { mutableStateOf<Int?>(null) }

            if (dayTasks.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Text(
                        "No hay tareas clínicas asignadas para este día.",
                        modifier = Modifier.padding(14.dp),
                        fontSize = 11.5.sp,
                        color = Color.Gray
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dayTasks.forEach { task ->
                        val isTaskExpanded = expandedTaskId == task.id
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    // Clicking opens annotations automatically (Requirement 6)
                                    expandedTaskId = if (isTaskExpanded) null else task.id 
                                },
                            border = BorderStroke(1.dp, if (isTaskExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Checkbox(
                                            checked = task.isCompleted,
                                            onCheckedChange = { isChecked ->
                                                onUpdateLocalTask(task.copy(isCompleted = isChecked))
                                            }
                                        )
                                        Text(
                                            task.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurface,
                                            textDecoration = if (task.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                                        )
                                    }
                                    Text(
                                        if (isTaskExpanded) "Ocultar anotaciones ▲" else "Ver/Editar anotaciones ▼",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Visualización de anotaciones de tareas directamente (Requirement 1/5)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                        .padding(8.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "🗒️ Notas de la tarea:",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            task.notes.ifBlank { "Sin notas específicas." },
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                // Task Notes Editor (Requirement 6) with Autosave (Requirement 2)
                                if (isTaskExpanded) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = task.notes,
                                        onValueChange = { newText ->
                                            onUpdateLocalTask(task.copy(notes = newText))
                                        },
                                        label = { Text("Notas de la tarea (Guardado automático ⚡)") },
                                        textStyle = TextStyle(fontSize = 12.sp),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (calendarScale == "Semana") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Vista Semanal de Disponibilidad", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    
                    val weekdays = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes")
                    weekdays.forEach { dayName ->
                        val dayEvents = events.filter { it.day.equals(dayName, ignoreCase = true) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Text(dayName, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.primary)
                            if (dayEvents.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    dayEvents.forEach { ev ->
                                        val isClass = ev.eventType.contains("Clase", ignoreCase = true)
                                        val isHomework = ev.eventType.contains("Entrega", ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    if (isClass) Color(0xFFE3F2FD) else if (isHomework) Color(0xFFFFF3E0) else Color(0xFFE8F5E9),
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .border(1.dp, if (isClass) Color(0xFF90CAF9) else if (isHomework) Color(0xFFFFCC80) else Color(0xFFA5D6A7), RoundedCornerShape(6.dp))
                                                .padding(6.dp)
                                                .clickable { onSelectEvent(ev.id) }
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(if (isClass) "📚" else if (isHomework) "📝" else "🦷", fontSize = 10.sp)
                                                Text("${ev.treatment} (${ev.time})", fontSize = 9.5.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text("Sin compromisos agendados.", fontSize = 9.5.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        } else if (calendarScale == "Mes") {
            // --- GOOGLE MAPS STYLE VISUAL MONTHLY BOARD ---
            Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    // Calendar header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mayo / Junio 2026", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFE2F1FD), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Asignación Académica Activa", fontSize = 10.sp, color = Color(0xFF0D47A1), fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Days grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val days = listOf("L", "M", "M", "J", "V", "S", "D")
                        days.forEach { d ->
                            Text(d, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.Gray, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val customMonthDays = listOf(
                        listOf(25, 26, 27, 28, 29, 30, 31),
                        listOf(1, 2, 3, 4, 5, 6, 7),
                        listOf(8, 9, 10, 11, 12, 13, 14)
                    )

                    customMonthDays.forEach { rowDays ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            rowDays.forEach { dayNumber ->
                                val isSelected = selectedDay == dayNumber
                                
                                val targetWeekday = when (dayNumber) {
                                    25, 1, 8 -> "Lunes"
                                    26, 2, 9 -> "Martes"
                                    27, 3, 10 -> "Miércoles"
                                    28, 4, 11 -> "Jueves"
                                    29, 5, 12 -> "Viernes"
                                    30, 6, 13 -> "Sábado"
                                    31, 7, 14 -> "Domingo"
                                    else -> "Lunes"
                                }
                                val targetDateIso = when (dayNumber) {
                                    25 -> "2026-05-25"
                                    26 -> "2026-05-26"
                                    27 -> "2026-05-27"
                                    28 -> "2026-05-28"
                                    29 -> "2026-05-29"
                                    30 -> "2026-05-30"
                                    31 -> "2026-05-31"
                                    1 -> "2026-06-01"
                                    2 -> "2026-06-02"
                                    3 -> "2026-06-03"
                                    4 -> "2026-06-04"
                                    5 -> "2026-06-05"
                                    6 -> "2026-06-06"
                                    7 -> "2026-06-07"
                                    8 -> "2026-06-08"
                                    9 -> "2026-06-09"
                                    10 -> "2026-06-10"
                                    11 -> "2026-06-11"
                                    12 -> "2026-06-12"
                                    13 -> "2026-06-13"
                                    14 -> "2026-06-14"
                                    else -> "2026-06-01"
                                }
                                
                                val dayEvents = events.filter { ev ->
                                    ev.day.equals(targetWeekday, ignoreCase = true) || 
                                    (ev.dateIso.isNotBlank() && ev.dateIso == targetDateIso)
                                }
                                
                                val isClassDay = dayEvents.any { it.eventType.contains("Clase", ignoreCase = true) }
                                val isHomeworkDay = dayEvents.any { it.eventType.contains("Entrega", ignoreCase = true) }
                                val isPracticeDay = dayEvents.any { it.eventType.contains("Práctica", ignoreCase = true) }
                                
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary 
                                            else if (isClassDay) Color(0xFFE3F2FD)
                                            else if (isHomeworkDay) Color(0xFFFFF3E0)
                                            else if (isPracticeDay) Color(0xFFE8F5E9)
                                            else Color.Transparent
                                        )
                                        .clickable { onDayChange(dayNumber) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            dayNumber.toString(),
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected || isClassDay || isHomeworkDay || isPracticeDay) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                        // Specific dots representing types:
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(1.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (isClassDay) {
                                                Box(modifier = Modifier.size(3.5.dp).clip(CircleShape).background(Color(0xFF1976D2)))
                                            }
                                            if (isHomeworkDay) {
                                                Box(modifier = Modifier.size(3.5.dp).clip(CircleShape).background(Color(0xFFF57C00)))
                                            }
                                            if (isPracticeDay) {
                                                Box(modifier = Modifier.size(3.5.dp).clip(CircleShape).background(Color(0xFF388E3C)))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // ANNO VIEW
            Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Vista Anual de Carga Académica (2026)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    
                    val months = listOf("Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre")
                    val gridRange = (0 until 12 step 3)
                    gridRange.forEach { startIdx ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (offset in 0..2) {
                                val monthName = months[startIdx + offset]
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(Color(0xFFFAFAFA), RoundedCornerShape(8.dp))
                                        .border(0.5.dp, Color.LightGray, RoundedCornerShape(8.dp))
                                        .padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(monthName, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    
                                    val isHighWorkload = monthName == "Mayo" || monthName == "Junio"
                                    Text(
                                        text = if (isHighWorkload) "📚 4 Clases\n📝 2 Entregas" else "Relajado 🏖️",
                                        fontSize = 8.sp,
                                        lineHeight = 10.sp,
                                        textAlign = TextAlign.Center,
                                        color = if (isHighWorkload) Color.Red else Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // KEY / LEYENDA para Diferenciar Items
        // ==========================================
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Leyenda Informativa de Calendario:", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFE3F2FD)))
                        Text("Horas de Clase 📚 (Azul)", fontSize = 9.5.sp, color = Color.DarkGray)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFFFF3E0)))
                        Text("Entrega de Trabajo 📝 (Naranja)", fontSize = 9.5.sp, color = Color.DarkGray)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFE8F5E9)))
                        Text("Prácticas Clínicas 🦷 (Verde)", fontSize = 9.5.sp, color = Color.DarkGray)
                    }
                }
            }
        }

        // --- CONTROL DE ATENCIONES ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Planes Recurrentes & Automatización", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("• Cursos asignados a un día crean automáticamente sesiones recurrentes en tu Google Calendar.", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("• Cambios en el cel se sincronizan al instante vía webhooks automáticos.", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // --- LISTA DE MATERIALES DE PROTOCOLOS ESTABLECIDOS ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Protocolos de Materiales", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                    Text("Establecido ✔", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00796B))
                }

                // Preset selector buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = listOf("Endodoncia", "Ortodoncia", "Periodoncia", "Cirugía Bucal", "Operatoria")
                    presets.forEach { pr ->
                        val isSelected = activeClinicPresetType.equals(pr, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { onClinicPresetChange(pr) },
                            label = { Text(pr, fontSize = 11.sp) }
                        )
                    }
                }

                // Render materials of selected standard protocol
                val protocolMaterials = when(activeClinicPresetType.lowercase()) {
                    "endodoncia" -> listOf("Espejo bucal", "Sonda periodontal", "Limas de endodoncia", "Gutapercha cones", "Cemento sellador")
                    "ortodoncia" -> listOf("Brackets Roth", "Arcos de Niti", "Cera protectora", "Alicate posicionador")
                    "periodoncia" -> listOf("Sonda periodontal Carolina del Norte", "Curetas Gracey", "Limpiador ultrasonido")
                    "cirugía bucal" -> listOf("Jeringa carpule", "Hojas bisturí", "Fórceps 150", "Hilado de suturas")
                    else -> listOf("Espejo bucal", "Grabador ácido", "Adhesivo dental", "Lámpara fotocurado")
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Materiales sugeridos para $activeClinicPresetType:", fontSize = 10.5.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    protocolMaterials.forEach { mat ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("🛡️", fontSize = 12.sp)
                            Text(mat, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }

        // Add Practice Button Trigger
        Button(
            onClick = { onToggleAddForm(true) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Programar Horario / Curso / Entrega", fontWeight = FontWeight.Bold)
        }

        // Active appointments lists from SQLite DB via viewmodel
        if (events.isNotEmpty()) {
            Text("Eventos y Horarios (Base de Datos):", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                events.forEach { ev ->
                    val isSelected = selectedEventId == ev.id
                    val isClass = ev.eventType.contains("Clase", ignoreCase = true)
                    val isHomework = ev.eventType.contains("Entrega", ignoreCase = true)
                    
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectEvent(ev.id) }
                            .border(
                                1.5.dp, 
                                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent, 
                                RoundedCornerShape(12.dp)
                            ),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(if (isClass) "📚" else if (isHomework) "📝" else "🦷", fontSize = 14.sp)
                                    Text(
                                        text = ev.treatment,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isClass) Color(0xFF1976D2) else if (isHomework) Color(0xFFE91E63) else MaterialTheme.colorScheme.primary,
                                        fontSize = 13.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (ev.eventType.contains("Clase", ignoreCase = true)) Color(0xFFE3F2FD) else if (ev.eventType.contains("Entrega", ignoreCase = true)) Color(0xFFFFF3E0) else Color(0xFFE8F5E9),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = ev.eventType,
                                        fontSize = 11.sp,
                                        color = if (isClass) Color(0xFF0D47A1) else if (isHomework) Color(0xFFE65100) else Color(0xFF1B5E20),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text("Frecuencia: ${ev.recurrence} • Fecha: ${ev.dateIso.ifBlank { "2026-06" }}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
                            Text("Docente/Evaluador: ${ev.doctor} • Aula: ${ev.aula}", fontSize = 13.sp)
                            Text("Día: ${ev.day} • Hora: ${ev.time} • ${ev.sede}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            
                            if (isSelected) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("📋 Lista de Materiales Requeridos:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                if (checklistItems.isEmpty()) {
                                    Text("No hay materiales añadidos aún. Escribe abajo para añadir uno.", fontSize = 11.sp, color = Color.Gray, modifier = Modifier.padding(vertical = 4.dp))
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                                        checklistItems.forEach { item ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onToggleChecklistItem(item) }
                                                    .padding(vertical = 2.dp)
                                            ) {
                                                Checkbox(
                                                    checked = item.isCompleted,
                                                    onCheckedChange = { onToggleChecklistItem(item) },
                                                    modifier = Modifier.size(36.dp)
                                                )
                                                Text(
                                                    text = item.materialName,
                                                    fontSize = 12.sp,
                                                    color = if (item.isCompleted) Color.Gray else Color.Unspecified,
                                                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else null
                                                )
                                            }
                                        }
                                    }
                                }
                                
                                var newMaterialName by remember(ev.id) { mutableStateOf("") }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = newMaterialName,
                                        onValueChange = { newMaterialName = it },
                                        label = { Text("Añadir material...", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f).height(50.dp),
                                        textStyle = TextStyle(fontSize = 12.sp),
                                        singleLine = true
                                    )
                                    Button(
                                        onClick = {
                                            if (newMaterialName.isNotBlank()) {
                                                onAddChecklistItem(newMaterialName)
                                                newMaterialName = ""
                                            }
                                        },
                                        modifier = Modifier.height(50.dp)
                                    ) {
                                        Text("+", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                if (ev.isSynced) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("⚡", fontSize = 12.sp)
                                        Text("Sincronizado con Google Calendar", fontSize = 12.sp, color = Color(0xFF1967D2), fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("⏳", fontSize = 12.sp)
                                        Text("Local (Haz clic en Sincronizar)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                if (isSelected) {
                                    Button(
                                        onClick = { onDeleteEvent() },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.8f)),
                                        modifier = Modifier.height(30.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Text("Eliminar de la Agenda", fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- ADD CLINICAL TASK / EVENT DIALOG FORM WITH SAVING TO DATABASE ---
        if (showAddForm) {
            AlertDialog(
                onDismissRequest = { onToggleAddForm(false) },
                title = { Text("Agregar Nueva Actividad / Horario", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // TIPO DE EVENTO SELECTOR
                        Text("Tipo de Actividad:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val types = listOf("Clase", "Entrega de Trabajo", "Práctica")
                            types.forEach { tp ->
                                val active = newEventType == tp
                                FilterChip(
                                    selected = active,
                                    onClick = { onNewEventTypeChange(tp) },
                                    label = {
                                        Text(
                                            text = if (tp == "Clase") "Clase 📚" else if (tp == "Entrega de Trabajo") "Entrega 📝" else "Práctica 🦷",
                                            fontSize = 10.sp
                                        )
                                    }
                                )
                            }
                        }

                        // RECURRENCIA SELECTOR
                        Text("Recurrencia (Google Calendar):", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val recs = listOf("Único", "Recurrente (Se repite)")
                            recs.forEach { rc ->
                                val active = newEventRecurrence == rc
                                FilterChip(
                                    selected = active,
                                    onClick = { onNewEventRecurrenceChange(rc) },
                                    label = { Text(rc, fontSize = 11.sp) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = newEventTreatment,
                            onValueChange = onNewEventTreatmentChange,
                            label = { Text("Nombre del Curso / Tema de Entrega") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = newEventDoctor,
                            onValueChange = onNewEventDoctorChange,
                            label = { Text("Docente / Evaluador") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newEventDay,
                                onValueChange = onNewEventDayChange,
                                label = { Text("Día (e.g. Lunes)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = newEventTime,
                                onValueChange = onNewEventTimeChange,
                                label = { Text("Hora (e.g. 08:30 AM)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }

                        OutlinedTextField(
                            value = newEventDateIso,
                            onValueChange = onNewEventDateIsoChange,
                            label = { Text("Fecha Específica (YYYY-MM-DD)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = newEventSede,
                            onValueChange = onNewEventSedeChange,
                            label = { Text("Sede (e.g. Campus Central)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = newEventAula,
                            onValueChange = onNewEventAulaChange,
                            label = { Text("Laboratorio / Aula") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // PRIORIDAD SELECTOR
                        Text("Nivel de Prioridad:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val levels = listOf("Alta", "Media", "Baja")
                            levels.forEach { lv ->
                                val active = newEventPriority == lv
                                FilterChip(
                                    selected = active,
                                    onClick = { onNewEventPriorityChange(lv) },
                                    label = {
                                        Text(
                                            text = if (lv == "Alta") "Alta 🔴" else if (lv == "Media") "Media 🟡" else "Baja 🟢",
                                            fontSize = 11.sp
                                        )
                                    }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = onSaveNewEvent) {
                        Text("Guardar y Sincronizar 💾")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onToggleAddForm(false) }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

// ==================== SCREEN 4: GESTIÓN DE CITAS & PACIENTES ====================
@Composable
fun Screen4PatientsAndTasks(
    localTasks: List<LocalTask>,
    newTaskTitle: String,
    onNewTaskTitleChange: (String) -> Unit,
    onAddTask: () -> Unit,
    onToggleTask: (LocalTask) -> Unit,
    onDeleteTask: (LocalTask) -> Unit,
    patientRecords: List<PatientRecord>,
    showAddPatientDialog: Boolean,
    onToggleAddPatientDialog: (Boolean) -> Unit,
    newPatientName: String,
    onNewPatientNameChange: (String) -> Unit,
    newPatientPhone: String,
    onNewPatientPhoneChange: (String) -> Unit,
    newPatientTreatment: String,
    onNewPatientTreatmentChange: (String) -> Unit,
    newPatientTime: String,
    onNewPatientTimeChange: (String) -> Unit,
    newPatientUrgency: String,
    onNewPatientUrgencyChange: (String) -> Unit,
    newPatientNotes: String,
    onNewPatientNotesChange: (String) -> Unit,
    onSaveNewPatient: () -> Unit,
    selectedPatientForNotesId: Int,
    onSelectPatientForNotes: (Int) -> Unit,
    activePatientNotesText: String,
    onActivePatientNotesChange: (String) -> Unit,
    onSavePatientNotes: () -> Unit,
    onBackToMenu: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Toolbar back button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "CITAS Y PACIENTES",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(onClick = onBackToMenu) {
                Text("← Volver al Menú", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        // --- I. GESTIÓN DE TAREAS PENDIENTES ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Gestión de Tareas Clínicas", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                
                // Add Quick Task Input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newTaskTitle,
                        onValueChange = onNewTaskTitleChange,
                        placeholder = { Text("Ej: Conseguir alcoholis...", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(onClick = onAddTask, contentPadding = PaddingValues(horizontal = 12.dp)) {
                        Text("Añadir", fontSize = 11.sp)
                    }
                }

                // Render local tasks
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    localTasks.forEach { t ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                                .padding(vertical = 4.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Checkbox(
                                    checked = t.isCompleted,
                                    onCheckedChange = { onToggleTask(t) }
                                )
                                Text(
                                    t.title,
                                    fontSize = 11.5.sp,
                                    style = androidx.compose.ui.text.TextStyle(
                                        textDecoration = if (t.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (t.isCompleted) Color.Gray else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(onClick = { onDeleteTask(t) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar tarea", tint = Color.LightGray, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // STAT COUNTERS OF RESOLVED TASKS
                val resolvedCount = localTasks.count { it.isCompleted }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFE8F5E9), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Text("✅ Tareas Completadas: $resolvedCount de ${localTasks.size}", fontSize = 11.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                }
            }
        }

        // --- II. LISTA DE PACIENTES ---
        Text("Lista de Pacientes Programados", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            patientRecords.forEach { p ->
                val isSelectedForNotes = selectedPatientForNotesId == p.id
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectPatientForNotes(p.id) }
                        .border(
                            1.5.dp, 
                            if (isSelectedForNotes) MaterialTheme.colorScheme.primary else Color.Transparent, 
                            RoundedCornerShape(12.dp)
                        ),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("👤", fontSize = 18.sp)
                        }
                        
                        Column(modifier = Modifier.weight(1f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(p.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Box(
                                    modifier = Modifier
                                        .background(if (p.urgency == "Alta") Color(0xFFFFEBEE) else Color(0xFFFFF3E0), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text(p.urgency, fontSize = 11.sp, color = if (p.urgency == "Alta") Color.Red else Color.DarkGray, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text("Celular: ${p.phone} • Tratamiento: ${p.treatmentType}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                            Text("Cita: ${p.appointmentTime}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // Add Patient Trigger Button
        Button(
            onClick = { onToggleAddPatientDialog(true) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Programar Cita / Registrar Paciente")
        }

        // --- III. OBSERVACIONES CLINICAS DEL PACIENTE SELECCIONADO ---
        val patientInFocusName = patientRecords.find { it.id == selectedPatientForNotesId }?.name ?: "Ninguno"
        Card(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Observaciones y Anotaciones para: $patientInFocusName", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                
                OutlinedTextField(
                    value = activePatientNotesText,
                    onValueChange = onActivePatientNotesChange,
                    modifier = Modifier.fillMaxWidth().height(80.dp),
                    placeholder = { Text("Escribe notas clínicas sobre el tratamiento de este paciente...", fontSize = 11.sp) }
                )
                
                Button(
                    onClick = onSavePatientNotes,
                    modifier = Modifier.align(Alignment.End),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Text("Guardar Observaciones", fontSize = 11.sp)
                }
            }
        }

        // --- IV. RECORDATORIO DE CITAS ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.15f))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("🔔", fontSize = 18.sp)
                Column {
                    Text("Alerta de Citación Próxima", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    Text("Se le notificará al paciente vía WhatsApp 30 minutos antes.", fontSize = 10.sp, color = Color.Gray)
                }
            }
        }

        // PROGRAMAR CITA POP-UP FORM
        if (showAddPatientDialog) {
            AlertDialog(
                onDismissRequest = { onToggleAddPatientDialog(false) },
                title = { Text("Agendar Nueva Consulta", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = newPatientName,
                            onValueChange = onNewPatientNameChange,
                            label = { Text("Nombre Paciente") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = newPatientPhone,
                            onValueChange = onNewPatientPhoneChange,
                            label = { Text("Número Celular") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = newPatientTime,
                            onValueChange = onNewPatientTimeChange,
                            label = { Text("Fecha y Horario") },
                            placeholder = { Text("Viernes 10:00 AM") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Text("Especialidad:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val spec = listOf("Endodoncia", "Ortodoncia", "Periodoncia", "Cirugía", "Odontopediatría")
                            spec.forEach { sp ->
                                val active = newPatientTreatment == sp
                                FilterChip(
                                    selected = active,
                                    onClick = { onNewPatientTreatmentChange(sp) },
                                    label = { Text(sp) }
                                )
                            }
                        }

                        Text("Gravedad/Urgencia:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val urgencies = listOf("Alta", "Media", "Baja")
                            urgencies.forEach { ug ->
                                val active = newPatientUrgency == ug
                                FilterChip(
                                    selected = active,
                                    onClick = { onNewPatientUrgencyChange(ug) },
                                    label = { Text(ug) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = newPatientNotes,
                            onValueChange = onNewPatientNotesChange,
                            label = { Text("Notas iniciales del paciente") },
                            modifier = Modifier.fillMaxWidth().height(60.dp)
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = onSaveNewPatient) {
                        Text("Registrar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onToggleAddPatientDialog(false) }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

// ==================== SCREEN 5: INVENTARIO DE MATERIALES & TRATAMIENTOS ====================
@Composable
fun Screen5InventoryAndTreatments(
    inventoryItems: List<InventoryItem>,
    onIncrementStock: (Int) -> Unit,
    onDecrementStock: (Int) -> Unit,
    activePresetPlan: String,
    onPresetPlanChange: (String) -> Unit,
    showLowStockAlert: Boolean,
    onToggleLowStockAlert: (Boolean) -> Unit,
    onBackToMenu: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Toolbar header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "INVENTARIO Y STOCK",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(onClick = onBackToMenu) {
                Text("← Volver al Menú", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        // --- I. AUDITORÍA / MONITOR DE INVENTARIO ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Econos de Stock Clínico Odontológico", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                
                // Item details
                inventoryItems.forEachIndexed { index, item ->
                    val isCritical = item.quantity <= item.criticalThreshold
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isCritical) androidx.compose.ui.graphics.Color.Red.copy(alpha = 0.05f) 
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                            )
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                if (isCritical) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFFFFEBEE), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text("REBASTECER", fontSize = 7.5.sp, color = Color.Red, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text("Punto de alarma: ≤ ${item.criticalThreshold} unidades", fontSize = 10.sp, color = Color.Gray)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Minus Button
                            OutlinedButton(
                                onClick = { onDecrementStock(index) },
                                modifier = Modifier.size(32.dp),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("-", fontWeight = FontWeight.Bold)
                            }
                            
                            // Stock count
                            Text(
                                item.quantity.toString(),
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                color = if (isCritical) Color.Red else MaterialTheme.colorScheme.primary
                            )

                            // Plus Button
                            OutlinedButton(
                                onClick = { onIncrementStock(index) },
                                modifier = Modifier.size(32.dp),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("+", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // --- II. DETECTAR PENDIENTES BUTTON (ALERTA DE STOCK CRÍTICO) ---
        Button(
            onClick = { onToggleLowStockAlert(true) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
        ) {
            Text("🔍 Detectar Pendientes de Compra", fontWeight = FontWeight.Bold)
        }

        if (showLowStockAlert) {
            val emptyInsumos = inventoryItems.filter { it.quantity <= it.criticalThreshold }
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                border = BorderStroke(1.5.dp, Color(0xFFFF9800)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("⚠️", fontSize = 18.sp)
                        Text(
                            "¡ALERTA: INSUMOS PENDIENTES DETECTADOS!", 
                            fontWeight = FontWeight.Black, 
                            fontSize = 12.sp, 
                            color = Color(0xFFE65100)
                        )
                    }
                    
                    if (emptyInsumos.isNotEmpty()) {
                        Text("Los siguientes insumos de tus prácticas están agotados o bajo el stock mínimo de seguridad:", fontSize = 11.sp)
                        emptyInsumos.forEach { item ->
                            Text("• ${item.name} (${item.quantity} unidades restantes)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text("¡Felicidades! Todos tus materiales odontológicos se encuentran abastecidos y autorizados.", fontSize = 11.sp)
                    }
                    
                    TextButton(
                        onClick = { onToggleLowStockAlert(false) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Entendido", fontWeight = FontWeight.Bold, color = Color(0xFFE65100))
                    }
                }
            }
        }

        // --- III. PLANES DE TRATAMIENTO (PASO A PASO) ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Plan de Tratamiento Protocolizado", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                
                // Tabs for treatment plan steps
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val listPlan = listOf("Endodoncia", "Ortodoncia", "Operatoria")
                    listPlan.forEach { planName ->
                        val active = activePresetPlan.equals(planName, ignoreCase = true)
                        FilterChip(
                            selected = active,
                            onClick = { onPresetPlanChange(planName) },
                            label = { Text(planName) }
                        )
                    }
                }

                // Render clinical steps based on selections
                val treatmentSteps = when(activePresetPlan.lowercase()) {
                    "endodoncia" -> listOf(
                        "1. Diagnóstico por radiografía y pruebas pulpares.",
                        "2. Aislamiento absoluto con Dique de Goma.",
                        "3. Apertura de la cámara pulpar mediante fresas.",
                        "4. Conductometría y limado químico-mecánico.",
                        "5. Obturación de conductos radiculares con Conos."
                    )
                    "ortodoncia" -> listOf(
                        "1. Estudio ortodóncico completo con fotos y moldes.",
                        "2. Profilaxis integral de piezas dentarias.",
                        "3. Cementado indirecto de brackets.",
                        "4. Colocación de arcos iniciales de NiTi.",
                        "5. Ajuste regular de elásticos y ligaduras."
                    )
                    else -> listOf(
                        "1. Elección del color de la resina dental.",
                        "2. Anestesia local infiltrativa si es profunda.",
                        "3. Remoción de tejido cariado e infectado.",
                        "4. Grabado ácido del esmalte y dentina (15s).",
                        "5. Aplicación del adhesivo y fotocurado de resina."
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    treatmentSteps.forEach { stepText ->
                        Text(stepText, fontSize = 11.5.sp, lineHeight = 16.sp)
                    }
                }
            }
        }

        // --- IV. ACTIVIDADES COMPLETADAS INDICATOR ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFE8F5E9), RoundedCornerShape(8.dp))
                .padding(10.dp)
        ) {
            Column {
                Text("✔ Auditoría de Caja Dental finalizada", fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32), fontSize = 11.5.sp)
                Text("Se han verificado los 7 materiales básicos requeridos para rotar clínicamente.", color = Color.Gray, fontSize = 10.sp)
            }
        }
    }
}

// ==================== SCREEN 6: SUGERENCIAS Y PUNTUACIONES (AJUSTES & SOPORTE) ====================
@Composable
fun Screen6SuggestionsAndSupport(
    rating: Int,
    onRatingChange: (Int) -> Unit,
    suggestionText: String,
    onSuggestionTextChange: (String) -> Unit,
    onSubmitSuggestion: () -> Unit,
    identity: StudentIdentity?,
    onUpdateIdentity: (nombre: String, universidad: String, rol: String, codigo: String, fechaVencimiento: String, fotoUrl: String) -> Unit,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    aiLevel: String,
    onAiLevelChange: (String) -> Unit,
    defaultDurationMinutes: Int,
    onDefaultDurationMinutesChange: (Int) -> Unit,
    lowStockThreshold: Int,
    onLowStockThresholdChange: (Int) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onBackToMenu: () -> Unit
) {
    val context = LocalContext.current
    
    // Local remember states for identity modification
    var editNombre by remember(identity) { mutableStateOf(identity?.nombre ?: "") }
    var editUniversidad by remember(identity) { mutableStateOf(identity?.universidad ?: "") }
    var editRol by remember(identity) { mutableStateOf(identity?.rol ?: "Estudiante") }
    var editFotoUrl by remember(identity) { mutableStateOf(identity?.fotoUrl ?: "") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Toolbar bar heading
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "AJUSTES Y SOPORTE",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(onClick = onBackToMenu) {
                Text("← Volver al Menú", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        // --- SECCIÓN: MI PERFIL PROFESIONAL (ESTUDIANTE / DOCTORA) ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("👤", fontSize = 20.sp)
                    Text(
                        "Mi Perfil Profesional",
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Text(
                    "Gestiona tu identidad clínica. Puedes cambiar tu nombre, universidad de procedencia y tu rol actual (estudiante o doctora graduada).",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    lineHeight = 14.sp
                )

                Spacer(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))

                // Nombre
                OutlinedTextField(
                    value = editNombre,
                    onValueChange = { editNombre = it },
                    label = { Text("Nombre Completo") },
                    textStyle = TextStyle(fontSize = 13.sp),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                // Universidad
                OutlinedTextField(
                    value = editUniversidad,
                    onValueChange = { editUniversidad = it },
                    label = { Text("Universidad / Sede") },
                    textStyle = TextStyle(fontSize = 13.sp),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                // Rol (si está estudiando o si ya es doctora)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Rol / Estado actual:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Estudiante" to "🎓 Estudiante", "Doctora" to "👩‍⚕️ Doctora").forEach { (code, label) ->
                            val isSelected = editRol == code
                            Button(
                                onClick = { editRol = code },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                Text(
                                    label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Fotografía de Perfil (Requirement 4)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Fotografía de Perfil:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Profile preview circle
                        val hasUrl = editFotoUrl.isNotBlank() && (editFotoUrl.startsWith("http://") || editFotoUrl.startsWith("https://"))
                        val isLocalGenerated = editFotoUrl.contains("img_profile_avatar") || editFotoUrl == "img_profile_avatar_1782968998129"

                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .border(2.dp, MaterialTheme.colorScheme.secondary, CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (hasUrl) {
                                coil.compose.AsyncImage(
                                    model = editFotoUrl,
                                    contentDescription = "Vista previa de foto",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else if (isLocalGenerated) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_profile_avatar_1782968998129),
                                    contentDescription = "Dra. Ilustración",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text(if (editRol == "Doctora") "👩‍⚕️" else "🎓", fontSize = 28.sp)
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Carga tu foto pegando un enlace URL o elige nuestro avatar profesional:", fontSize = 10.sp, color = Color.Gray)
                            
                            // Horizontal scroll of pre-set avatars
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Thumbnail 1: Premium Generated Dentist Vector
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .border(
                                            2.dp, 
                                            if (editFotoUrl == "img_profile_avatar_1782968998129" || editFotoUrl.contains("img_profile_avatar")) MaterialTheme.colorScheme.secondary else Color.Transparent, 
                                            CircleShape
                                        )
                                        .clickable { editFotoUrl = "img_profile_avatar_1782968998129" }
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_profile_avatar_1782968998129),
                                        contentDescription = "Avatar Ilustración",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }

                                // Reset to standard emoji Student
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
                                        .border(
                                            2.dp, 
                                            if (editFotoUrl.isBlank() && editRol == "Estudiante") MaterialTheme.colorScheme.secondary else Color.Transparent, 
                                            CircleShape
                                        )
                                        .clickable { editFotoUrl = "" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🎓", fontSize = 18.sp)
                                }

                                // Reset to standard emoji Doctor
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
                                        .border(
                                            2.dp, 
                                            if (editFotoUrl.isBlank() && editRol == "Doctora") MaterialTheme.colorScheme.secondary else Color.Transparent, 
                                            CircleShape
                                        )
                                        .clickable { editFotoUrl = "" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("👩‍⚕️", fontSize = 18.sp)
                                }
                            }
                        }
                    }

                    // Input for pasting arbitrary image URL
                    OutlinedTextField(
                        value = editFotoUrl,
                        onValueChange = { editFotoUrl = it },
                        label = { Text("O pega una dirección URL de tu foto") },
                        textStyle = TextStyle(fontSize = 11.sp),
                        placeholder = { Text("https://example.com/mi-foto.jpg", fontSize = 10.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        singleLine = true
                    )
                }

                Button(
                    onClick = {
                        if (editNombre.isNotBlank() && editUniversidad.isNotBlank()) {
                            onUpdateIdentity(editNombre, editUniversidad, editRol, identity?.codigo ?: "2026-REG", identity?.fechaVencimiento ?: "12/2028", editFotoUrl)
                            Toast.makeText(context, "¡Perfil actualizado guardado con éxito!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Por favor completa tu Nombre y Universidad.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Guardar Cambios de Perfil", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // --- SECCIÓN: CONFIGURACIONES DE BIG DATA CLÍNICO (SQLite / Room) ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("⚙️", fontSize = 20.sp)
                    Text(
                        "Configuración",
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    "Personaliza los parámetros de tu base de datos clínica. Las opciones se sincronizan instantáneamente en tu almacenamiento local SQLite.",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    lineHeight = 14.sp
                )

                Spacer(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))

                // 2. Tema
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🎨 Modo de Tema:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        val themeText = when (themeMode) {
                            "LIGHT" -> "Claro"
                            "DARK" -> "Oscuro"
                            else -> "Sistema"
                        }
                        Text(themeText, fontWeight = FontWeight.Black, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("LIGHT" to "☀️ Claro", "DARK" to "🌙 Oscuro", "SYSTEM" to "🌓 Sistema").forEach { (code, label) ->
                            val isSelected = themeMode == code
                            Button(
                                onClick = { onThemeModeChange(code) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                Text(
                                    label,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))

                // 3. AI Assistant Level (Gemini Mode)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🤖 Nivel de Asistente IA:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(aiLevel, fontWeight = FontWeight.Black, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Alta", "Media", "Desactivado").forEach { level ->
                            val isSelected = aiLevel == level
                            Button(
                                onClick = { onAiLevelChange(level) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                Text(
                                    level,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))

                // 4. Duración de citas
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("⏰ Duración de Citas por Defecto:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("$defaultDurationMinutes min", fontWeight = FontWeight.Black, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(30, 60, 120).forEach { mins ->
                            val isSelected = defaultDurationMinutes == mins
                            val label = when (mins) {
                                30 -> "30 min"
                                60 -> "60 min"
                                else -> "120 min"
                            }
                            Button(
                                onClick = { onDefaultDurationMinutesChange(mins) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                Text(
                                    label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))

                // 5. Alerta de Stock Bajo
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🚨 Umbral Alerta Stock Bajo:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("< $lowStockThreshold unidades", fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color.Red)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(2, 3, 5, 10).forEach { limit ->
                            val isSelected = lowStockThreshold == limit
                            Button(
                                onClick = { onLowStockThresholdChange(limit) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                Text(
                                    "$limit unid",
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- SECCIÓN: COPIA DE SEGURIDAD (BACKUP & RESTORE JSON) ---
        Card(
            modifier = Modifier.fillMaxWidth().testTag("backup_restore_card"),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("💾", fontSize = 20.sp)
                    Text(
                        "Copia de Seguridad y Restauración",
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Text(
                    "Exporta o importa tus datos de Checklist Dent como un archivo JSON. Esto te permite respaldar tus agendas, checklists, pacientes registrados, tareas locales y preferencias de configuración para restaurarlos en cualquier momento.",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    lineHeight = 14.sp
                )

                Spacer(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Export Button
                    Button(
                        onClick = onExportBackup,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).testTag("export_backup_button")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share, 
                                contentDescription = "Exportar",
                                modifier = Modifier.size(16.dp)
                            )
                            Text("Exportar JSON", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Import Button
                    Button(
                        onClick = onImportBackup,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).testTag("import_backup_button")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh, 
                                contentDescription = "Importar",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "Importar JSON", 
                                fontSize = 11.sp, 
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        // --- SUGERENCIAS Y PUNTUACIONES ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Califique Checklist Dent ⭐",
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                
                Text(
                    "Tu valoración nos ayuda a perfeccionar los algoritmos de detección automática de insumos clínicos.",
                    fontSize = 11.5.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    lineHeight = 15.sp
                )

                // 5-Star Interactive Rating stars Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..5) {
                        val isStarred = i <= rating
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Estrella de calificación $i",
                            tint = if (isStarred) Color(0xFFFFC107) else Color.LightGray,
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { onRatingChange(i) }
                        )
                    }
                }

                OutlinedTextField(
                    value = suggestionText,
                    onValueChange = onSuggestionTextChange,
                    label = { Text("Escriba su sugerencia o reporte de soporte...") },
                    modifier = Modifier.fillMaxWidth().height(90.dp),
                    placeholder = { Text("Ej: Añadir plantillas para ortodoncia lingual o soporte de radiografías...") }
                )

                Button(
                    onClick = onSubmitSuggestion,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Enviar Puntuación y Comentarios", fontWeight = FontWeight.Bold)
                }
            }
        }

        // --- SOPORTE Y AYUDA INTERACTIVA (FAQ) ---
        Text("Dudas Frecuentes y Ayuda", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)

        val faqList = listOf(
            "¿Cómo se sincroniza con los materiales de Room?" to "La aplicación lee los insumos clínicos definidos en base de datos. Si agrega una nueva clase o tratamiento, los materiales básicos se generan de inmediato en la agenda.",
            "¿Cómo funciona Checklist Dent AI Assistant?" to "Utiliza modelos inteligentes Gemini para comprender solicitudes clínicas en lenguaje plano, estructurar logística y añadir materiales a sus de listas de manera automática sin digitar manual.",
            "¿Puedo usar la aplicación sin conexión/inventario?" to "Sí, al basarse en una base de datos local SQLite y Room, todos tus pacientes, citas, tareas y stock quedan salvados permanentemente de manera segura en tu celular."
        )

        faqList.forEach { (q, a) ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                var expandedFaq by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier
                        .clickable { expandedFaq = !expandedFaq }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(q, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Text(if (expandedFaq) "▼" else "▶", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    if (expandedFaq) {
                        Text(a, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 14.sp)
                    }
                }
            }
        }

        // Direct Clinical Support triggers
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("¿Aún necesitas apoyo técnico?", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                Text("Escríbenos directamente a soporte@checklistdent.edu o presiona abajo para simular reporte prioritario.", fontSize = 11.sp)
                
                Button(
                    onClick = { Toast.makeText(context, "Soporte prioritario alertado. Te contactaremos pronto.", Toast.LENGTH_LONG).show() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Llamar Central de Soporte", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun DentalLogo(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            
            // Draw a beautiful tooth shape using Bezier curves
            val path = androidx.compose.ui.graphics.Path().apply {
                // Top left crown cusp
                moveTo(width * 0.3f, height * 0.15f)
                cubicTo(width * 0.15f, height * 0.1f, width * 0.1f, height * 0.35f, width * 0.2f, height * 0.55f)
                // Left root
                cubicTo(width * 0.25f, height * 0.7f, width * 0.3f, height * 0.9f, width * 0.35f, height * 0.9f)
                cubicTo(width * 0.4f, height * 0.9f, width * 0.42f, height * 0.75f, width * 0.5f, height * 0.6f)
                // Right root
                cubicTo(width * 0.58f, height * 0.75f, width * 0.6f, height * 0.9f, width * 0.65f, height * 0.9f)
                cubicTo(width * 0.7f, height * 0.9f, width * 0.75f, height * 0.7f, width * 0.8f, height * 0.55f)
                // Top right crown cusp
                cubicTo(width * 0.9f, height * 0.35f, width * 0.85f, height * 0.1f, width * 0.7f, height * 0.15f)
                // Middle groove indent
                cubicTo(width * 0.6f, height * 0.22f, width * 0.40f, height * 0.22f, width * 0.3f, height * 0.15f)
                close()
            }
            
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF64B5F6), // Sky blue
                        Color(0xFF2196F3)  // Deep blue
                    )
                )
            )
            
            // Draw tooth highlight shine
            val highlightPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(width * 0.25f, height * 0.25f)
                cubicTo(width * 0.22f, height * 0.2f, width * 0.3f, height * 0.3f, width * 0.35f, height * 0.35f)
                cubicTo(width * 0.32f, height * 0.38f, width * 0.24f, height * 0.28f, width * 0.25f, height * 0.25f)
                close()
            }
            drawPath(
                path = highlightPath,
                color = Color.White.copy(alpha = 0.6f)
            )
            
            // Draw an overlay green "checkmark" on the bottom right corner representing "Checklist"
            // Let's draw checkmark badge circle
            drawCircle(
                color = Color(0xFF4CAF50),
                radius = width * 0.18f,
                center = Offset(width * 0.8f, height * 0.8f)
            )
            
            // Draw checkmark lines
            val checkPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(width * 0.72f, height * 0.8f)
                lineTo(width * 0.78f, height * 0.86f)
                lineTo(width * 0.88f, height * 0.72f)
            }
            drawPath(
                path = checkPath,
                color = Color.White,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = width * 0.05f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    join = androidx.compose.ui.graphics.StrokeJoin.Round
                )
            )
        }
    }
}

