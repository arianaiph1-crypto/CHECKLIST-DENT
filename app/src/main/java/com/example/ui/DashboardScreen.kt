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
import com.example.data.ChecklistItem
import com.example.data.Event
import com.example.data.StudentIdentity

// Patient custom struct for Pantalla 4 persistence
data class PatientRecord(
    val id: Int,
    val name: String,
    val phone: String,
    val treatmentType: String,
    val appointmentTime: String,
    val urgency: String, // "Alta", "Media", "Baja"
    var observations: String,
    val isCompleted: Boolean = false
)

// Inventory custom item struct for Pantalla 5
data class InventoryItem(
    val id: Int,
    val name: String,
    var quantity: Int,
    val criticalThreshold: Int = 3
)

// Custom task struct for local to-dos
data class LocalTask(
    val id: Int,
    val title: String,
    val isCompleted: Boolean = false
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
    
    // Collect Room States
    val studentIdentity by viewModel.studentIdentity.collectAsStateWithLifecycle()
    val allEvents by viewModel.allEvents.collectAsStateWithLifecycle()
    val distinctTreatments by viewModel.distinctTreatments.collectAsStateWithLifecycle()
    val selectedEventId by viewModel.selectedEventId.collectAsStateWithLifecycle()
    val selectedEvent by viewModel.selectedEvent.collectAsStateWithLifecycle()
    val checklistItems by viewModel.checklistItems.collectAsStateWithLifecycle()
    val assistantChat by viewModel.assistantChat.collectAsStateWithLifecycle()
    val isAnalyzing by viewModel.isAnalyzing.collectAsStateWithLifecycle()
    val tomorrowSummary by viewModel.tomorrowSummary.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()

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

    // Screen 4 Patient & Citas custom UI states
    val localTasks = remember {
        mutableStateListOf(
            LocalTask(1, "Esterilizar el kit de exploración básico", false),
            LocalTask(2, "Confirmar asistencia del paciente Juan Gómez", true),
            LocalTask(3, "Subir notas de operatoria dental a la intranet", false)
        )
    }
    var newTaskTitle by remember { mutableStateOf("") }

    val patientRecords = remember {
        mutableStateListOf(
            PatientRecord(1, "Juan Gómez", "987-654-321", "Endodoncia", "Lunes 09:00 AM", "Alta", "Presenta dolor agudo en primer molar superior. Requiere aislamiento absoluto."),
            PatientRecord(2, "Clara Montes", "911-223-344", "Ortodoncia", "Martes 11:30 AM", "Media", "Control mensual de brackets metálicos. Ajuste de ligaduras."),
            PatientRecord(3, "Roberto Díaz", "955-443-882", "Cirugía Bucal", "Jueves 03:00 PM", "Alta", "Extracción indicada de terceras molares retenidas. Revisar radiografía panorámica.")
        )
    }
    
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
                                fontFamily = FontFamily.SansSerif,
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
                .background(MaterialTheme.colorScheme.background)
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
                        onSendMessage = { viewModel.sendAssistantMessage(it) },
                        onNavigate = { currentScreen = it }
                    )
                    3 -> Screen3Calendar(
                        selectedDay = calendarSelectedDay,
                        onDayChange = { calendarSelectedDay = it },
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
                        onSelectEvent = { viewModel.selectEvent(it) }
                    )
                    4 -> Screen4PatientsAndTasks(
                        localTasks = localTasks,
                        newTaskTitle = newTaskTitle,
                        onNewTaskTitleChange = { newTaskTitle = it },
                        onAddTask = {
                            if (newTaskTitle.isNotBlank()) {
                                localTasks.add(LocalTask(localTasks.size + 1, newTaskTitle, false))
                                newTaskTitle = ""
                                Toast.makeText(context, "Tarea añadida", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onToggleTask = { taskIdx ->
                            val currentTask = localTasks[taskIdx]
                            localTasks[taskIdx] = currentTask.copy(isCompleted = !currentTask.isCompleted)
                        },
                        onDeleteTask = { taskIdx ->
                            localTasks.removeAt(taskIdx)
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
                                patientRecords.add(
                                    PatientRecord(
                                        id = patientRecords.size + 1,
                                        name = newPatientName,
                                        phone = newPatientPhone,
                                        treatmentType = newPatientTreatment,
                                        appointmentTime = newPatientTime,
                                        urgency = newPatientUrgency,
                                        observations = newPatientNotes
                                    )
                                )
                                showAddPatientDialog = false
                                newPatientName = ""
                                newPatientPhone = ""
                                newPatientNotes = ""
                                Toast.makeText(context, "¡Cita y Paciente programados con éxito!", Toast.LENGTH_SHORT).show()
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
                        onActivePatientNotesChange = { activePatientNotesText = it },
                        onSavePatientNotes = {
                            val idx = patientRecords.indexOfFirst { it.id == selectedPatientForNotesId }
                            if (idx != -1) {
                                val currentPatient = patientRecords[idx]
                                patientRecords[idx] = currentPatient.copy(observations = activePatientNotesText)
                                Toast.makeText(context, "Observaciones guardadas con éxito", Toast.LENGTH_SHORT).show()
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
            // Dental Icon Logo
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text("🦷", fontSize = 32.sp)
            }

            Text(
                "Checklist Dent",
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif,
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
                    fontSize = 10.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Light,
                    lineHeight = 14.sp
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
        val doctorGreeting = identity?.nombre ?: "Doctora de Odontología"
        val clinicLabel = identity?.universidad ?: "Facultad de Odontología"
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text("👩‍⚕️", fontSize = 28.sp)
                }
                
                Column {
                    Text(
                        "¡Llegó la hora, Dra. $doctorGreeting!",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "$clinicLabel • Estudiante del Futuro 🚀",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

        // --- MENÚ PRINCIPAL NAVIDAD ---
        Text(
            "MENÚ PRINCIPAL",
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 4.dp)
        )

        // Menu buttons
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuNavigationItem(
                title = "1. Calendario de Prácticas",
                subtitle = "Control de clases, tratamientos del día y lista de instrumental por protocolo.",
                iconText = "🗓️",
                targetScreen = 3,
                onNavigate = onNavigate
            )

            MenuNavigationItem(
                title = "2. Gestión de Citas y Pacientes",
                subtitle = "Lista de pacientes atendidos, citas agendadas, observaciones y tareas pendientes.",
                iconText = "👥",
                targetScreen = 4,
                onNavigate = onNavigate
            )

            MenuNavigationItem(
                title = "3. Inventario de Materiales",
                subtitle = "Auditoría de insumos clínicos, plan de tratamiento y detección de stock crítico.",
                iconText = "📦",
                targetScreen = 5,
                onNavigate = onNavigate
            )

            MenuNavigationItem(
                title = "4. Soporte, Sugerencias y Puntuaciones",
                subtitle = "Valore nuestra app, deje recomendaciones y resuelva dudas odontológicas.",
                iconText = "⚙️",
                targetScreen = 6,
                onNavigate = onNavigate
            )
        }
    }
}

@Composable
fun MenuNavigationItem(
    title: String,
    subtitle: String,
    iconText: String,
    targetScreen: Int,
    onNavigate: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onNavigate(targetScreen) },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(iconText, fontSize = 20.sp)
            }
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    subtitle,
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 14.sp
                )
            }
            
            Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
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
    onSelectEvent: (Int) -> Unit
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
                Text("Escala de Tiempo:", fontSize = 10.5.sp, color = Color.Gray, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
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
            Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Agenda del Día Seleccionado (Lunes)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    
                    val hours = listOf("08:00 AM", "10:00 AM", "12:00 PM", "02:00 PM", "04:00 PM")
                    hours.forEach { hour ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(hour, fontSize = 9.5.sp, color = Color.Gray, modifier = Modifier.width(55.dp))
                            
                            val matchedEvents = events.filter { it.time.contains(hour.substring(0, 5)) || (hour.contains("08") && it.time.contains("08")) || (hour.contains("10") && it.time.contains("10")) }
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
                                                    Text(if (isClass) "📚" else if (isHomework) "📝" else "🦷", fontSize = 11.sp)
                                                    Text(
                                                        text = ev.treatment,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        color = if (isClass) Color(0xFF0D47A1) else if (isHomework) Color(0xFFE65100) else Color(0xFF1B5E20)
                                                    )
                                                }
                                                Text("Docente: ${ev.doctor} • Sede: ${ev.sede} • Aula: ${ev.aula}", fontSize = 9.sp, color = Color.DarkGray)
                                                if (ev.isSynced) {
                                                    Text("⚡ Sincronizado en Google Calendar", fontSize = 8.sp, color = Color(0xFF1967D2), fontWeight = FontWeight.Bold)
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
                                
                                // Highlight specific days manually to showcase contrast (classes, deliveries, practices)
                                val isClassDay = dayNumber == 1 // Clase
                                val isHomeworkDay = dayNumber == 9 // Entrega
                                val isPracticeDay = dayNumber == 29 || dayNumber == 2 || dayNumber == 5 // Práctica
                                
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
                                        fontSize = 9.sp,
                                        color = if (isClass) Color(0xFF0D47A1) else if (isHomework) Color(0xFFE65100) else Color(0xFF1B5E20),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text("Frecuencia: ${ev.recurrence} • Fecha: ${ev.dateIso.ifBlank { "2026-06" }}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
                            Text("Docente/Evaluador: ${ev.doctor} • Aula: ${ev.aula}", fontSize = 11.sp)
                            Text("Día: ${ev.day} • Hora: ${ev.time} • ${ev.sede}", fontSize = 11.sp, color = Color.Gray)
                            
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                if (ev.isSynced) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("⚡", fontSize = 10.sp)
                                        Text("Sincronizado con Google Calendar", fontSize = 9.sp, color = Color(0xFF1967D2), fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("⏳", fontSize = 10.sp)
                                        Text("Local (Haz clic en Sincronizar)", fontSize = 9.sp, color = Color.Gray)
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
    onToggleTask: (Int) -> Unit,
    onDeleteTask: (Int) -> Unit,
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
                    localTasks.forEachIndexed { idx, t ->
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
                                    onCheckedChange = { onToggleTask(idx) }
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
                            IconButton(onClick = { onDeleteTask(idx) }, modifier = Modifier.size(24.dp)) {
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
                                Text(p.name, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                Box(
                                    modifier = Modifier
                                        .background(if (p.urgency == "Alta") Color(0xFFFFEBEE) else Color(0xFFFFF3E0), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text(p.urgency, fontSize = 8.sp, color = if (p.urgency == "Alta") Color.Red else Color.DarkGray, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text("Celular: ${p.phone} • Tratamiento: ${p.treatmentType}", fontSize = 11.sp, color = Color.Gray)
                            Text("Cita: ${p.appointmentTime}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.accentColor)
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
    onBackToMenu: () -> Unit
) {
    val context = LocalContext.current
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

// Custom theme extension property color
val ColorScheme.accentColor: Color
    get() = Color(0xFF00BFA5)
