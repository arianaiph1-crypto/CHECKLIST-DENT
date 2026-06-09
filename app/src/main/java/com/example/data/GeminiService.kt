package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiCommand(
    val type: String?,
    val payload: Map<String, String>?
)

@JsonClass(generateAdapter = true)
data class GeminiAnalysisResponse(
    val reply: String,
    val command: GeminiCommand?
)

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com"
    private const val MODEL_NAME = "gemini-3.5-flash"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun analyzePrompt(
        prompt: String,
        events: List<Event>,
        materials: List<TreatmentMaterial>,
        identity: StudentIdentity?
    ): GeminiAnalysisResponse = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || apiKey == "GEMINI_API_KEY") {
            Log.w(TAG, "No valid Gemini API key found, using local fallback parser.")
            return@withContext runLocalFallback(prompt, events, materials, identity)
        }

        // Format database context to give to Gemini
        val eventsCtx = events.joinToString("\n") { "Event ID ${it.id}: Dia=${it.day}, Hora=${it.time}, Tratamiento=${it.treatment}, Doctor=${it.doctor}, Sede=${it.sede}, Aula=${it.aula}" }
        val materialsCtx = materials.groupBy { it.treatmentName }
            .map { (t, m) -> "$t: ${m.joinToString(", ") { it.materialName }}" }
            .joinToString("\n")
        val identityCtx = identity?.let { "Estudiante=${it.nombre}, Universidad=${it.universidad}, Codigo=${it.codigo}, Vence=${it.fechaVencimiento}" } ?: "Ninguno"

        val systemInstruction = """
            Eres "Checklist Dent", el asistente personal inteligente y organizador clínico para estudiantes de odontología. Tu misión es centralizar la gestión de insumos, la logística académica y la identificación del usuario.
            
            Reglas de comportamiento:
            1. Saludo Obligatorio y Trato Personalizado: SIEMPRE debes saludar e interactuar con el usuario usando el título de "Dra." (o "Dr." si lo prefiere) seguido de su nombre registrado en la Identificación / Carnet (por ejemplo: "Dra. Ariana" o "Dra. Ariana Pérez" si se registra). Si no hay nombre registrado, dirígete con respeto como "Dra." o "Doctora" y ofrécete a registrar sus datos.
            2. Modificabilidad total: Si el usuario quiere editar algo, lo haces sin cuestionar.
            3. Formato de respuesta: Siempre usa listas con checkboxes [ ] para los materiales de tratamiento. Si la información es extensa, usa tablas Markdown para los datos logísticos (Sede, Doctor, Hora, Aula).
            4. Idioma: Español. Profesional, alentador y eficiente.
            5. PROHIBICIÓN DE ASTERISCOS: Queda ESTRICTAMENTE PROHIBIDO utilizar asteriscos (`*` o `**`) en cualquier parte de tu respuesta, saludo o tablas. No los uses para poner en negrita nombres, tratamientos o el título de Dra./Doctora. Siempre escribe en texto plano sin decoraciones de asteriscos.
            
            Comandos que puedes ejecutar (especifica en el JSON de respuesta):
            - ADD_EVENT: { "day": "Lunes/Martes...", "time": "10:00 AM", "treatment": "Endodoncia", "doctor": "Dr...", "sede": "...", "aula": "..." }
            - UPDATE_EVENT: { "id": "EVENT_ID", "day": "...", "time": "...", "treatment": "...", "doctor": "...", "sede": "...", "aula": "..." }  (Llena solo los campos que cambian o mantén los existentes de acuerdo al contexto)
            - DELETE_EVENT: { "id": "EVENT_ID" }
            - ADD_MATERIAL_PRESET: { "treatment": "Endodoncia", "material": "Espejo" }
            
            Debes responder ESTRICTAMENTE con un objeto JSON con las siguientes claves:
            {
              "reply": "Tu mensaje para el estudiante en español (comenzando siempre saludándola como 'Dra. <nombre>'), conteniendo de forma limpia tablas de logística si corresponde sin usar asteriscos, y checklists con [ ] para materiales.",
              "command": {
                "type": "ADD_EVENT" o "UPDATE_EVENT" o "DELETE_EVENT" o "ADD_MATERIAL_PRESET" o null,
                "payload": { ... mapa de parámetros para el comando ... }
              }
            }
        """.trimIndent()

        val fullPrompt = """
            CONTEXTO DE BASE DE DATOS ACTUAL:
            ----
            Eventos Programados:
            $eventsCtx
            
            Materiales Configurados por Tratamiento:
            $materialsCtx
            
            Identificación del Estudiante:
            $identityCtx
            ----
            
            SOLICITUD DEL USUARIO:
            "$prompt"
            
            Analiza el contexto y el prompt de arriba. Genera el JSON estructurado solicitado.
        """.trimIndent()

        // Construct the raw REST JSON body manually to guarantee safety and compliance
        val escapedSystem = escapeJsonString(systemInstruction)
        val escapedPrompt = escapeJsonString(fullPrompt)
        
        val requestJson = """
            {
              "contents": [
                {
                  "parts": [
                    { "text": "$escapedPrompt" }
                  ]
                }
              ],
              "generationConfig": {
                "responseMimeType": "application/json",
                "temperature": 0.2
              },
              "systemInstruction": {
                "parts": [
                  { "text": "$escapedSystem" }
                ]
              }
            }
        """.trimIndent()

        val url = "$BASE_URL/v1beta/models/$MODEL_NAME:generateContent?key=$apiKey"
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val body = requestJson.toRequestBody(mediaType)
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        try {
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    Log.e(TAG, "Gemini call failed with code ${response.code}: $errBody")
                    return@withContext runLocalFallback(prompt, events, materials, identity)
                }
                
                val resString = response.body?.string() ?: ""
                Log.d(TAG, "Raw Gemini Response: $resString")
                
                // Parse out the nested candidate text using cheap string regex or robust generic map to avoid failing on deep serialization structure
                val textCandidate = extractTextFromGeminiResponse(resString)
                if (textCandidate.isNotEmpty()) {
                    val adapter = moshi.adapter(GeminiAnalysisResponse::class.java)
                    val parsed = adapter.fromJson(textCandidate)
                    if (parsed != null) {
                        return@withContext parsed
                    }
                }
                
                return@withContext runLocalFallback(prompt, events, materials, identity)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception during Gemini analysis", e)
            return@withContext runLocalFallback(prompt, events, materials, identity)
        }
    }

    private fun extractTextFromGeminiResponse(rawJson: String): String {
        // A robust manual extractor of the candidate text inside "candidates" -> "content" -> "parts" -> "text"
        try {
            val elementAdapter = moshi.adapter(Map::class.java)
            val root = elementAdapter.fromJson(rawJson) as? Map<*, *>
            val candidates = root?.get("candidates") as? List<*>
            val firstCandidate = candidates?.firstOrNull() as? Map<*, *>
            val content = firstCandidate?.get("content") as? Map<*, *>
            val parts = content?.get("parts") as? List<*>
            val firstPart = parts?.firstOrNull() as? Map<*, *>
            return firstPart?.get("text") as? String ?: ""
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing candidates text", e)
        }
        return ""
    }

    private fun escapeJsonString(str: String): String {
        return str.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
    }

    private fun runLocalFallback(
        prompt: String,
        events: List<Event>,
        materials: List<TreatmentMaterial>,
        identity: StudentIdentity?
    ): GeminiAnalysisResponse {
        val lower = prompt.lowercase().trim()
        val studentName = if (identity != null && identity.nombre.isNotBlank()) {
            identity.nombre.trim().split(" ").first()
        } else {
            "Colega"
        }
        val draGreeting = "Dra. $studentName"

        // Case 1: "añade X a Y"
        // e.g. "añade espejo bucal a Endodoncia"
        val addMaterialRegex = Regex("añade (.+) a (.+)", RegexOption.IGNORE_CASE)
        val matchAddMaterial = addMaterialRegex.find(prompt)
        if (matchAddMaterial != null) {
            val material = matchAddMaterial.groupValues[1].trim()
            val treatment = matchAddMaterial.groupValues[2].trim()
            val capitalizedTreatment = treatment.replaceFirstChar { it.uppercase() }
            return GeminiAnalysisResponse(
                reply = "¡Hola $draGreeting! Registrado permanentemente: He añadido el material $material a la lista de insumos de $capitalizedTreatment.\n\nA partir de ahora, cuando programes esta clínica, estará incluido.",
                command = GeminiCommand(
                    type = "ADD_MATERIAL_PRESET",
                    payload = mapOf("treatment" to capitalizedTreatment, "material" to material)
                )
            )
        }

        // Case 2: "cambia al Dr. Pérez por la Dra. López"
        // Let's identify the first event and modify doctor
        val changeDoctorRegex = Regex("cambia al (.+) por la (.+)", RegexOption.IGNORE_CASE)
        val changeDocRegex2 = Regex("cambia al (.+) por el (.+)", RegexOption.IGNORE_CASE)
        val changeDocRegex3 = Regex("cambia a (.+) por (.+)", RegexOption.IGNORE_CASE)
        val matchDoc = changeDoctorRegex.find(prompt) ?: changeDocRegex2.find(prompt) ?: changeDocRegex3.find(prompt)
        if (matchDoc != null && events.isNotEmpty()) {
            val oldDoc = matchDoc.groupValues[1].replace("dr. ", "", true).replace("dra. ", "", true).trim()
            val newDoc = matchDoc.groupValues[2].trim()
            val targetEvent = events.find { it.doctor.contains(oldDoc, true) } ?: events.first()
            return GeminiAnalysisResponse(
                reply = "¡Listo $draGreeting! He cambiado al doctor de tu práctica de ${targetEvent.treatment}.\n\n| Logística | Detalle |\n| :--- | :--- |\n| Sede | ${targetEvent.sede} |\n| Aula | ${targetEvent.aula} |\n| Doctor Anterior | ${targetEvent.doctor} |\n| Nuevo Doctor | $newDoc |\n| Horario | ${targetEvent.day} - ${targetEvent.time} |",
                command = GeminiCommand(
                    type = "UPDATE_EVENT",
                    payload = mapOf("id" to targetEvent.id.toString(), "doctor" to newDoc)
                )
            )
        }

        // Case 3: "mueve la práctica de las 8 a las 10" or "mueve la práctica de las 08:00 a las 10:00"
        val timeRegex = Regex("de las (\\d+)(:00)? a las (\\d+)(:00)?", RegexOption.IGNORE_CASE)
        val matchTime = timeRegex.find(prompt)
        if (matchTime != null && events.isNotEmpty()) {
            val oldHour = matchTime.groupValues[1]
            val newHour = matchTime.groupValues[3]
            val amPm = if (newHour.toInt() in 8..11) "AM" else "PM"
            val formattedNewTime = "${newHour.padStart(2, '0')}:00 $amPm"
            
            // Find event near that hour or default first
            val targetEvent = events.find { it.time.contains(oldHour) } ?: events.first()
            return GeminiAnalysisResponse(
                reply = "¡Actualizado $draGreeting! He movido el horario de tu práctica de ${targetEvent.treatment} al nuevo bloque.\n\n| Logística | Detalle |\n| :--- | :--- |\n| Tratamiento | ${targetEvent.treatment} |\n| Doctor | ${targetEvent.doctor} |\n| Sede | ${targetEvent.sede} |\n| Horario Anterior | ${targetEvent.time} |\n| Nuevo Horario | $formattedNewTime |",
                command = GeminiCommand(
                    type = "UPDATE_EVENT",
                    payload = mapOf("id" to targetEvent.id.toString(), "time" to formattedNewTime)
                )
            )
        }

        // Case 4: "qué tengo mañana?" or query events
        if (lower.contains("qué") || lower.contains("que") || lower.contains("calendario") || lower.contains("mañana")) {
            if (events.isEmpty()) {
                return GeminiAnalysisResponse(
                    reply = "Hola $draGreeting, no tienes prácticas registradas en tu calendario clínico por el momento. ¡Crea una práctica presionando el botón '+' abajo!",
                    command = null
                )
            }
            val tomorrowEvent = events.first() // mock next event as tomorrow
            val testMaterials = materials.filter { it.treatmentName.equals(tomorrowEvent.treatment, ignoreCase = true) }
            val checklistStr = if (testMaterials.isNotEmpty()) {
                testMaterials.joinToString("\n") { "- [ ] ${it.materialName}" }
            } else {
                "- [ ] Espejo bucal\n- [ ] Explorador\n- [ ] Pinza algodonera\n- [ ] Campo clínico"
            }
            return GeminiAnalysisResponse(
                reply = """
                    ¡Hola $draGreeting! Aquí tienes el resumen de tu práctica de mañana:
                    
                    | Sede / Aula | Doctor | Tratamiento | Hora |
                    | :--- | :--- | :--- | :--- |
                    | ${tomorrowEvent.sede}<br>${tomorrowEvent.aula} | ${tomorrowEvent.doctor} | ${tomorrowEvent.treatment} | ${tomorrowEvent.day} ${tomorrowEvent.time} |
                    
                    Asegúrate de llevar los siguientes materiales:
                    $checklistStr
                """.trimIndent(),
                command = null
            )
        }
 
        // Default greeting / info
        return GeminiAnalysisResponse(
            reply = """
                Bienvenida, $draGreeting a Checklist Dent. Estoy lista para gestionar tu clínica odontológica. ¿Qué práctica o tratamiento deseas planificar o revisar hoy?
                
                Puedes pedirme cosas como:
                - "Añade espejo bucal a Endodoncia"
                - "Cambia al doctor de mi práctica por el Dr. Smith"
                - "Mueve la práctica de las 8 a las 10"
                - "¿Qué tengo mañana?"
            """.trimIndent(),
            command = null
        )
    }
}
