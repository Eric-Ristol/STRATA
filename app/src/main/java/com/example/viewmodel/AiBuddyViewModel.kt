package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiBuddyService
import com.example.ai.AiChatMessage
import com.example.ai.AiDietPlan
import com.example.ai.AiInsightReport
import com.example.ai.AiTaskState
import com.example.ai.AiWorkoutPlan
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.pick
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.util.UUID

/**
 * Manages Firebase AI Logic inference for the IronMetric AI Buddy:
 * - Workout & Diet history insight extraction
 * - Simple, actionable Diet & Workout plan generation
 * - Multi-turn streaming Coach Chat grounded in live user telemetry
 */
class AiBuddyViewModel(
    private val service: AiBuddyService
) : ViewModel() {

    constructor() : this(AiBuddyService())

    private val _workoutInsights = MutableStateFlow<AiTaskState<AiInsightReport>>(AiTaskState.Idle)
    val workoutInsights: StateFlow<AiTaskState<AiInsightReport>> = _workoutInsights.asStateFlow()

    private val _dietInsights = MutableStateFlow<AiTaskState<AiInsightReport>>(AiTaskState.Idle)
    val dietInsights: StateFlow<AiTaskState<AiInsightReport>> = _dietInsights.asStateFlow()

    private val _dietPlan = MutableStateFlow<AiTaskState<AiDietPlan>>(AiTaskState.Idle)
    val dietPlan: StateFlow<AiTaskState<AiDietPlan>> = _dietPlan.asStateFlow()

    private val _workoutPlan = MutableStateFlow<AiTaskState<AiWorkoutPlan>>(AiTaskState.Idle)
    val workoutPlan: StateFlow<AiTaskState<AiWorkoutPlan>> = _workoutPlan.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    fun analyzeWorkoutHistory(
        state: IronMetricUiState.Ready,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        viewModelScope.launch {
            _workoutInsights.value = AiTaskState.Loading
            try {
                val report = withTimeout(TIMEOUT_MS) {
                    service.extractWorkoutInsights(state, language)
                }
                _workoutInsights.value = AiTaskState.Success(report)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Workout insight extraction timed out", e)
                _workoutInsights.value = AiTaskState.Error(
                    language.pick(
                        en = "Analysis timed out after 60 seconds. Tap retry to try again.",
                        es = "El análisis agotó el tiempo (60 s). Pulsa reintentar.",
                        ca = "L'anàlisi ha esgotat el temps (60 s). Toca reintentar."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Workout insight extraction failed", e)
                _workoutInsights.value = AiTaskState.Error(
                    formatAiError(
                        error = e,
                        fallback = language.pick(
                            en = "Failed to extract workout insights.",
                            es = "No se pudieron extraer las conclusiones de entrenamientos.",
                            ca = "No s'han pogut extreure les conclusions dels entrenaments."
                        ),
                        language = language
                    )
                )
            }
        }
    }

    fun analyzeDietHistory(
        state: IronMetricUiState.Ready,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        viewModelScope.launch {
            _dietInsights.value = AiTaskState.Loading
            try {
                val report = withTimeout(TIMEOUT_MS) {
                    service.extractDietInsights(state, language)
                }
                _dietInsights.value = AiTaskState.Success(report)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Diet insight extraction timed out", e)
                _dietInsights.value = AiTaskState.Error(
                    language.pick(
                        en = "Analysis timed out after 60 seconds. Tap retry to try again.",
                        es = "El análisis agotó el tiempo (60 s). Pulsa reintentar.",
                        ca = "L'anàlisi ha esgotat el temps (60 s). Toca reintentar."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Diet insight extraction failed", e)
                _dietInsights.value = AiTaskState.Error(
                    formatAiError(
                        error = e,
                        fallback = language.pick(
                            en = "Failed to extract diet insights.",
                            es = "No se pudieron extraer las conclusiones de nutrición.",
                            ca = "No s'han pogut extreure les conclusions de nutrició."
                        ),
                        language = language
                    )
                )
            }
        }
    }

    fun analyzeAllInsights(
        state: IronMetricUiState.Ready,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        if (_workoutInsights.value !is AiTaskState.Loading) {
            analyzeWorkoutHistory(state, language)
        }
        if (_dietInsights.value !is AiTaskState.Loading) {
            analyzeDietHistory(state, language)
        }
    }

    fun generateSimpleDietPlan(
        state: IronMetricUiState.Ready,
        preferences: String,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        viewModelScope.launch {
            _dietPlan.value = AiTaskState.Loading
            try {
                val plan = withTimeout(TIMEOUT_MS) {
                    service.generateSimpleDietPlan(state, preferences, language)
                }
                _dietPlan.value = AiTaskState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Diet plan generation timed out", e)
                _dietPlan.value = AiTaskState.Error(
                    language.pick(
                        en = "Diet plan generation timed out after 60 seconds. Please try again.",
                        es = "La generación del plan de dieta agotó el tiempo (60 s). Inténtalo de nuevo.",
                        ca = "La generació del pla de dieta ha esgotat el temps (60 s). Torna-ho a provar."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Diet plan generation failed", e)
                _dietPlan.value = AiTaskState.Error(
                    formatAiError(
                        error = e,
                        fallback = language.pick(
                            en = "Could not generate diet plan.",
                            es = "No se pudo generar el plan de dieta.",
                            ca = "No s'ha pogut generar el pla de dieta."
                        ),
                        language = language
                    )
                )
            }
        }
    }

    fun generateSimpleWorkoutPlan(
        state: IronMetricUiState.Ready,
        preferences: String,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        viewModelScope.launch {
            _workoutPlan.value = AiTaskState.Loading
            try {
                val plan = withTimeout(TIMEOUT_MS) {
                    service.generateSimpleWorkoutPlan(state, preferences, language)
                }
                _workoutPlan.value = AiTaskState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Workout plan generation timed out", e)
                _workoutPlan.value = AiTaskState.Error(
                    language.pick(
                        en = "Workout plan generation timed out after 60 seconds. Please try again.",
                        es = "La generación del plan de entrenamiento agotó el tiempo (60 s). Inténtalo de nuevo.",
                        ca = "La generació del pla d'entrenament ha esgotat el temps (60 s). Torna-ho a provar."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Workout plan generation failed", e)
                _workoutPlan.value = AiTaskState.Error(
                    formatAiError(
                        error = e,
                        fallback = language.pick(
                            en = "Could not generate workout plan.",
                            es = "No se pudo generar el plan de entrenamiento.",
                            ca = "No s'ha pogut generar el pla d'entrenament."
                        ),
                        language = language
                    )
                )
            }
        }
    }

    fun sendChatMessage(
        state: IronMetricUiState.Ready,
        rawPrompt: String,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _isChatStreaming.value) return

        val historySnapshot = _chatMessages.value
        val userMsg = AiChatMessage(id = UUID.randomUUID().toString(), isUser = true, text = prompt)
        val assistantId = UUID.randomUUID().toString()
        val placeholderMsg = AiChatMessage(
            id = assistantId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        _chatError.value = null
        _isChatStreaming.value = true
        _chatMessages.value = historySnapshot + userMsg + placeholderMsg

        viewModelScope.launch {
            val accumulated = StringBuilder()
            try {
                withTimeout(TIMEOUT_MS) {
                    service.streamChatReply(state, historySnapshot, prompt, language).collect { chunk ->
                        accumulated.append(chunk)
                        val latest = accumulated.toString()
                        _chatMessages.update { list ->
                            list.map { msg ->
                                if (msg.id == assistantId) msg.copy(text = latest, isStreaming = true) else msg
                            }
                        }
                    }
                }
                val finalText = accumulated.toString().trim()
                if (finalText.isBlank()) {
                    markAssistantError(
                        assistantId,
                        language.pick(
                            en = "AI Buddy returned an empty response. Please try again.",
                            es = "AI Buddy devolvió una respuesta vacía. Inténtalo de nuevo.",
                            ca = "AI Buddy ha retornat una resposta buida. Torna-ho a provar."
                        )
                    )
                } else {
                    _chatMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantId) msg.copy(text = finalText, isStreaming = false) else msg
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Buddy chat stream timed out", e)
                markAssistantError(
                    assistantId,
                    language.pick(
                        en = "Response timed out after 60 seconds. Please try again.",
                        es = "La respuesta agotó el tiempo (60 s). Inténtalo de nuevo.",
                        ca = "La resposta ha esgotat el temps (60 s). Torna-ho a provar."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Buddy chat stream failed", e)
                markAssistantError(
                    assistantId,
                    formatAiError(
                        error = e,
                        fallback = language.pick(
                            en = "AI Buddy could not reply right now.",
                            es = "AI Buddy no pudo responder ahora mismo.",
                            ca = "AI Buddy no ha pogut respondre ara mateix."
                        ),
                        language = language
                    )
                )
            } finally {
                _isChatStreaming.value = false
            }
        }
    }

    fun clearChat() {
        if (!_isChatStreaming.value) {
            _chatMessages.value = emptyList()
            _chatError.value = null
        }
    }

    private fun markAssistantError(assistantId: String, message: String) {
        _chatError.value = message
        _chatMessages.update { list ->
            list.map { msg ->
                if (msg.id == assistantId) {
                    msg.copy(
                        text = message,
                        isStreaming = false,
                        isError = true
                    )
                } else msg
            }
        }
    }

    private fun formatAiError(
        error: Throwable,
        fallback: String,
        language: AppLanguage
    ): String {
        val causeChain = generateSequence(error) { it.cause }.toList()
        val combinedRaw = causeChain
            .mapNotNull { it.localizedMessage ?: it.message }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(" — ")

        val lower = combinedRaw.lowercase()
        val isNetwork = causeChain.any { it is IOException } ||
            lower.contains("unable to resolve host") ||
            lower.contains("failed to connect") ||
            lower.contains("network")

        val isAppCheckOrAuth = lower.contains("403") ||
            lower.contains("app check") ||
            lower.contains("attestation") ||
            lower.contains("recaptcha") ||
            lower.contains("permission_denied")

        val isQuota = lower.contains("429") ||
            lower.contains("quota") ||
            lower.contains("resource_exhausted")

        val prefix = when {
            isNetwork -> language.pick(
                en = "No internet connection to AI service.",
                es = "Sin conexión a internet con el servicio de IA.",
                ca = "Sense connexió a internet amb el servei d'IA."
            )
            isAppCheckOrAuth -> language.pick(
                en = "App Check verification was rejected.",
                es = "La verificación de App Check fue rechazada.",
                ca = "La verificació d'App Check ha estat rebutjada."
            )
            isQuota -> language.pick(
                en = "AI request limit reached briefly. Please retry in a moment.",
                es = "Límite de peticiones de IA alcanzado temporalmente. Reintenta en un momento.",
                ca = "Límit de peticions d'IA assolit temporalment. Reintenta d'aquí un moment."
            )
            else -> fallback
        }

        val detail = combinedRaw.take(220)
        return if (detail.isNotBlank() && detail != prefix) "$prefix ($detail)" else prefix
    }

    private companion object {
        const val TAG = "AiBuddyViewModel"
        const val TIMEOUT_MS = 60_000L
    }
}
