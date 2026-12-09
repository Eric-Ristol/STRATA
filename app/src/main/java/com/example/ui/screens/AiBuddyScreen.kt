package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AiBuddyTab
import com.example.ai.AiChatMessage
import com.example.ai.AiDietPlan
import com.example.ai.AiTaskState
import com.example.ai.AiWorkoutPlan
import com.example.model.FitnessGoal
import com.example.ui.components.TelemetryCard
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import com.example.viewmodel.AiBuddyViewModel
import com.example.viewmodel.IronMetricUiState

enum class AiBuddyLaunchPreset {
    OPEN_CHAT,
    EXTRACT_INSIGHTS,
    BUILD_DIET_PLAN,
    BUILD_WORKOUT_PLAN
}

@Composable
fun AiBuddyScreen(
    state: IronMetricUiState.Ready,
    aiViewModel: AiBuddyViewModel,
    onSaveAiDietPlan: (plan: AiDietPlan, applyToToday: Boolean) -> Unit,
    onSaveAiWorkoutPlan: (plan: AiWorkoutPlan) -> Unit,
    pendingLaunchPreset: AiBuddyLaunchPreset? = null,
    onConsumeLaunchPreset: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val workoutInsights by aiViewModel.workoutInsights.collectAsStateWithLifecycle()
    val dietInsights by aiViewModel.dietInsights.collectAsStateWithLifecycle()
    val dietPlanState by aiViewModel.dietPlan.collectAsStateWithLifecycle()
    val workoutPlanState by aiViewModel.workoutPlan.collectAsStateWithLifecycle()
    val chatMessages by aiViewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatStreaming by aiViewModel.isChatStreaming.collectAsStateWithLifecycle()

    var activeTab by rememberSaveable { mutableStateOf(AiBuddyTab.CHAT) }
    var promptInput by rememberSaveable { mutableStateOf("") }
    var dietPreference by rememberSaveable { mutableStateOf("") }
    var workoutPreference by rememberSaveable { mutableStateOf("") }

    // Handle deep-link presets launched from the 2x1 and 5x1 AI Buddy home screen widgets
    LaunchedEffect(pendingLaunchPreset) {
        val preset = pendingLaunchPreset ?: return@LaunchedEffect
        when (preset) {
            AiBuddyLaunchPreset.OPEN_CHAT -> {
                activeTab = AiBuddyTab.CHAT
            }
            AiBuddyLaunchPreset.EXTRACT_INSIGHTS -> {
                activeTab = AiBuddyTab.INSIGHTS
                aiViewModel.analyzeAllInsights(state, lang)
            }
            AiBuddyLaunchPreset.BUILD_DIET_PLAN -> {
                activeTab = AiBuddyTab.PLANS
                if (dietPlanState is AiTaskState.Idle) {
                    aiViewModel.generateSimpleDietPlan(state, dietPreference, lang)
                }
            }
            AiBuddyLaunchPreset.BUILD_WORKOUT_PLAN -> {
                activeTab = AiBuddyTab.PLANS
                if (workoutPlanState is AiTaskState.Idle) {
                    aiViewModel.generateSimpleWorkoutPlan(state, workoutPreference, lang)
                }
            }
        }
        onConsumeLaunchPreset()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 16.dp)
    ) {
        // Screen Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Buddy",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "AI Buddy",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = lang.pick(
                            en = "${state.workoutSessions.size} workouts · ${state.dailyLogs.size} logs · ${state.metabolic.targetKcal} kcal goal",
                            es = "${state.workoutSessions.size} entrenos · ${state.dailyLogs.size} registros · ${state.metabolic.targetKcal} kcal",
                            ca = "${state.workoutSessions.size} entrenos · ${state.dailyLogs.size} registres · ${state.metabolic.targetKcal} kcal"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (activeTab == AiBuddyTab.CHAT && chatMessages.isNotEmpty() && !isChatStreaming) {
                IconButton(
                    onClick = aiViewModel::clearChat,
                    modifier = Modifier.testTag("ai_clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = tr("Clear conversation", "Limpiar conversación", "Netejar conversa"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Mode Switcher (Coach Chat | Insights | Simple Plans)
        val segColors = SegmentedButtonDefaults.colors(
            activeContainerColor = MaterialTheme.colorScheme.primary,
            activeContentColor = MaterialTheme.colorScheme.onPrimary,
            activeBorderColor = MaterialTheme.colorScheme.primary,
            inactiveContainerColor = MaterialTheme.colorScheme.surface,
            inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            AiBuddyTab.entries.forEachIndexed { index, tab ->
                SegmentedButton(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = AiBuddyTab.entries.size,
                        baseShape = RoundedCornerShape(6.dp)
                    ),
                    colors = segColors,
                    icon = {},
                    modifier = Modifier.testTag("ai_tab_${tab.name.lowercase()}")
                ) {
                    Text(tab.localizedLabel(lang), maxLines = 1)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        when (activeTab) {
            AiBuddyTab.CHAT -> {
                AiCoachChatPane(
                    state = state,
                    messages = chatMessages,
                    isStreaming = isChatStreaming,
                    promptInput = promptInput,
                    onPromptChange = { promptInput = it },
                    onSendPrompt = { text ->
                        promptInput = ""
                        aiViewModel.sendChatMessage(state, text, lang)
                    },
                    onOpenPlans = { activeTab = AiBuddyTab.PLANS },
                    onOpenInsights = {
                        activeTab = AiBuddyTab.INSIGHTS
                        aiViewModel.analyzeAllInsights(state, lang)
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            AiBuddyTab.INSIGHTS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 116.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        InsightReportCard(
                            title = tr("Workout History Insights", "Análisis de entrenamientos", "Anàlisi d'entrenaments"),
                            subtitle = lang.pick(
                                en = "${state.workoutSessions.size} sessions · ${state.strengthMilestones.size} tracked lifts",
                                es = "${state.workoutSessions.size} sesiones · ${state.strengthMilestones.size} ejercicios registrados",
                                ca = "${state.workoutSessions.size} sessions · ${state.strengthMilestones.size} exercicis registrats"
                            ),
                            icon = Icons.Default.FitnessCenter,
                            taskState = workoutInsights,
                            buttonTag = "ai_extract_workout_insights_button",
                            onAnalyze = { aiViewModel.analyzeWorkoutHistory(state, lang) }
                        )
                    }
                    item {
                        InsightReportCard(
                            title = tr("Diet & Nutrition Insights", "Análisis de dieta y nutrición", "Anàlisi de dieta i nutrició"),
                            subtitle = lang.pick(
                                en = "Target ${state.metabolic.targetKcal} kcal · ${state.compliance.dietConsistencyPct}% 7-day adherence",
                                es = "Objetivo ${state.metabolic.targetKcal} kcal · ${state.compliance.dietConsistencyPct}% adherencia 7d",
                                ca = "Objectiu ${state.metabolic.targetKcal} kcal · ${state.compliance.dietConsistencyPct}% adherència 7d"
                            ),
                            icon = Icons.Default.Restaurant,
                            taskState = dietInsights,
                            buttonTag = "ai_extract_diet_insights_button",
                            onAnalyze = { aiViewModel.analyzeDietHistory(state, lang) }
                        )
                    }
                }
            }

            AiBuddyTab.PLANS -> {
                val goalLabel = FitnessGoal.fromRaw(state.profile.goal).localizedLabel(lang)
                val macrosSummary = "P ${state.metabolic.proteinTargetG}g · C ${state.metabolic.carbsTargetG}g · ${lang.pick("F", "G", "G")} ${state.metabolic.fatTargetG}g"
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 116.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SimpleDietPlanCard(
                            targetKcal = state.metabolic.targetKcal,
                            targetMacrosSummary = macrosSummary,
                            preferenceText = dietPreference,
                            onPreferenceChange = { dietPreference = it },
                            taskState = dietPlanState,
                            onGenerate = { aiViewModel.generateSimpleDietPlan(state, dietPreference, lang) },
                            onSaveAsTemplate = { plan -> onSaveAiDietPlan(plan, false) },
                            onApplyToToday = { plan -> onSaveAiDietPlan(plan, true) }
                        )
                    }
                    item {
                        SimpleWorkoutPlanCard(
                            goalLabel = goalLabel,
                            preferenceText = workoutPreference,
                            onPreferenceChange = { workoutPreference = it },
                            taskState = workoutPlanState,
                            onGenerate = { aiViewModel.generateSimpleWorkoutPlan(state, workoutPreference, lang) },
                            onSavePlan = onSaveAiWorkoutPlan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiCoachChatPane(
    state: IronMetricUiState.Ready,
    messages: List<AiChatMessage>,
    isStreaming: Boolean,
    promptInput: String,
    onPromptChange: (String) -> Unit,
    onSendPrompt: (String) -> Unit,
    onOpenPlans: () -> Unit,
    onOpenInsights: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val starterPrompts = listOf(
        tr(
            "What are the top insights from my workout history?",
            "¿Cuáles son las claves de mi historial de entrenamientos?",
            "Quines són les claus del meu historial d'entrenaments?"
        ),
        tr(
            "Review my diet adherence and macro balance",
            "Revisa mi adherencia a la dieta y el equilibrio de macros",
            "Revisa la meva adherència a la dieta i l'equilibri de macros"
        ),
        tr(
            "Build me a simple 3-day workout split",
            "Créame una rutina sencilla de 3 días a la semana",
            "Crea'm una rutina senzilla de 3 dies a la setmana"
        ),
        tr(
            "Suggest a super simple high-protein day of eating",
            "Sugiéreme un día de comidas muy sencillo y alto en proteína",
            "Suggereix-me un dia d'àpats molt senzill i alt en proteïna"
        )
    )

    val chipBorder = AssistChipDefaults.assistChipBorder(
        enabled = true,
        borderColor = MaterialTheme.colorScheme.outlineVariant
    )

    Column(modifier = modifier.fillMaxWidth()) {
        if (messages.isEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    TelemetryCard(accentColor = MaterialTheme.colorScheme.primary) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tr(
                                    "Your Personal STRATA Coach",
                                    "Tu entrenador personal STRATA",
                                    "El teu entrenador personal STRATA"
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = tr(
                                "Ask about your logged workouts, RPE trends, calories & macros, or request a simple, ready-to-save diet or workout plan.",
                                "Pregunta por tus entrenamientos, tendencias de RPE, calorías y macros, o pide un plan sencillo de dieta o fuerza listo para guardar.",
                                "Pregunta pels teus entrenaments, tendències d'RPE, calories i macros, o demana un pla senzill de dieta o força llest per desar."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(
                                onClick = onOpenInsights,
                                shape = RoundedCornerShape(4.dp),
                                border = chipBorder,
                                label = { Text(tr("Run History Insights", "Analizar historial", "Analitzar historial")) },
                                leadingIcon = {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                }
                            )
                            AssistChip(
                                onClick = onOpenPlans,
                                shape = RoundedCornerShape(4.dp),
                                border = chipBorder,
                                label = { Text(tr("Build Simple Plan", "Crear plan", "Crear pla")) },
                                leadingIcon = {
                                    Icon(Icons.Default.FitnessCenter, contentDescription = null, modifier = Modifier.size(15.dp))
                                }
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = tr("QUICK QUESTIONS", "PREGUNTAS RÁPIDAS", "PREGUNTES RÀPIDES"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                items(starterPrompts) { prompt ->
                    Surface(
                        onClick = { onSendPrompt(prompt) },
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(10.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = tr("Ask", "Preguntar", "Preguntar"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubbleItem(message = msg)
                }
            }
        }

        // Quick shortcut chips strip above composer when chat is active
        if (messages.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                item {
                    AssistChip(
                        onClick = {
                            onSendPrompt(
                                lang.pick(
                                    en = "Summarize my key workout & RPE insights",
                                    es = "Resume las conclusiones clave de mis entrenamientos y RPE",
                                    ca = "Resumeix les conclusions clau dels meus entrenaments i RPE"
                                )
                            )
                        },
                        enabled = !isStreaming,
                        shape = RoundedCornerShape(4.dp),
                        border = chipBorder,
                        label = { Text(tr("Workout Insights", "Análisis entreno", "Anàlisi entreno")) }
                    )
                }
                item {
                    AssistChip(
                        onClick = {
                            onSendPrompt(
                                lang.pick(
                                    en = "Summarize my diet & calorie adherence",
                                    es = "Resume mi adherencia a la dieta y las calorías",
                                    ca = "Resumeix la meva adherència a la dieta i les calories"
                                )
                            )
                        },
                        enabled = !isStreaming,
                        shape = RoundedCornerShape(4.dp),
                        border = chipBorder,
                        label = { Text(tr("Diet Insights", "Análisis dieta", "Anàlisi dieta")) }
                    )
                }
                item {
                    AssistChip(
                        onClick = onOpenPlans,
                        shape = RoundedCornerShape(4.dp),
                        border = chipBorder,
                        label = { Text(tr("Open Plan Builders", "Crear planes", "Crear plans")) }
                    )
                }
            }
        }

        // Composer bar positioned cleanly above the resting bottom radial disk
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 104.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = onPromptChange,
                    placeholder = {
                        Text(
                            tr(
                                "Ask AI Buddy about workouts, diet, or plans...",
                                "Pregunta a AI Buddy sobre entrenos, dieta o planes...",
                                "Pregunta a AI Buddy sobre entrenos, dieta o plans..."
                            )
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        if (promptInput.isNotBlank() && !isStreaming) {
                            onSendPrompt(promptInput)
                        }
                    },
                    enabled = promptInput.isNotBlank() && !isStreaming,
                    shape = RoundedCornerShape(6.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_chat_send_button")
                ) {
                    if (isStreaming) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = tr("Send prompt", "Enviar mensaje", "Enviar missatge"),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(message: AiChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        if (message.isUser) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(0.84f)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                )
            }
        } else {
            val stripeColor = if (message.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            val borderColor = if (message.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth(0.92f)
            ) {
                Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .fillMaxHeight()
                            .background(stripeColor)
                    )
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = stripeColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (message.isError) "AI BUDDY · ERROR" else "STRATA COACH",
                                style = MaterialTheme.typography.labelSmall,
                                color = stripeColor
                            )
                        }
                        Spacer(Modifier.height(6.dp))

                        if (message.isStreaming && message.text.isBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = tr(
                                        "Thinking with your telemetry...",
                                        "Analizando tus datos...",
                                        "Analitzant les teves dades..."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
