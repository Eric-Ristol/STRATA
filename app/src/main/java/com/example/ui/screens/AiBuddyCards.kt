package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiDietPlan
import com.example.ai.AiInsightReport
import com.example.ai.AiTaskState
import com.example.ai.AiWorkoutPlan
import com.example.ai.InsightSeverity
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryCard
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedShortLabel
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import com.example.ui.theme.LocalTelemetryColors
import java.util.Locale

@Composable
internal fun InsightReportCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    taskState: AiTaskState<AiInsightReport>,
    buttonTag: String,
    onAnalyze: () -> Unit
) {
    val telemetry = LocalTelemetryColors.current
    TelemetryCard(accentColor = MaterialTheme.colorScheme.primary) {
        SectionHeader(
            title = title,
            subtitle = subtitle,
            icon = icon,
            actionLabel = if (taskState is AiTaskState.Success) tr("Refresh", "Actualizar", "Actualitzar") else null,
            onActionClick = if (taskState is AiTaskState.Success) onAnalyze else null
        )
        Spacer(Modifier.height(12.dp))

        when (taskState) {
            is AiTaskState.Idle -> {
                Text(
                    text = tr(
                        "Let AI Buddy inspect your logged history to surface trends, strengths, and your highest-leverage next step.",
                        "Deja que AI Buddy analice tu historial para detectar tendencias, puntos fuertes y tu mejor siguiente paso.",
                        "Deixa que AI Buddy analitzi el teu historial per detectar tendències, punts forts i el teu millor pas següent."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onAnalyze,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(buttonTag)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Extract Key Insights", "Extraer conclusiones", "Extreure conclusions"))
                }
            }

            is AiTaskState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = tr(
                            "Analyzing your history with Gemini...",
                            "Analizando tu historial con Gemini...",
                            "Analitzant el teu historial amb Gemini..."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is AiTaskState.Error -> {
                AiErrorNotice(message = taskState.message, onRetry = onAnalyze)
            }

            is AiTaskState.Success -> {
                val report = taskState.data
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = report.headline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            text = report.metricBadge.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    report.keyInsights.forEach { item ->
                        val (badgeColor, badgeIcon) = when (item.severity) {
                            InsightSeverity.STRENGTH -> telemetry.complianceGood to Icons.Default.CheckCircle
                            InsightSeverity.WATCH -> telemetry.carbs to Icons.Default.WarningAmber
                            InsightSeverity.TIP -> MaterialTheme.colorScheme.primary to Icons.Default.Lightbulb
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .fillMaxHeight()
                                        .background(badgeColor)
                                )
                                Row(
                                    modifier = Modifier.padding(11.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = badgeIcon,
                                        contentDescription = item.severity.label,
                                        tint = badgeColor,
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(16.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = item.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Column(modifier = Modifier.padding(11.dp)) {
                            Text(
                                text = tr("NEXT ACTION", "SIGUIENTE PASO", "PAS SEGÜENT"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = report.nextAction,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SimpleDietPlanCard(
    targetKcal: Int,
    targetMacrosSummary: String,
    preferenceText: String,
    onPreferenceChange: (String) -> Unit,
    taskState: AiTaskState<AiDietPlan>,
    onGenerate: () -> Unit,
    onSaveAsTemplate: (AiDietPlan) -> Unit,
    onApplyToToday: (AiDietPlan) -> Unit
) {
    val lang = LocalAppLanguage.current
    TelemetryCard(accentColor = MaterialTheme.colorScheme.primary) {
        SectionHeader(
            title = tr("Simple Diet Plan Builder", "Generador de dieta sencilla", "Generador de dieta senzilla"),
            subtitle = lang.pick(
                en = "Target $targetKcal kcal · $targetMacrosSummary",
                es = "Objetivo $targetKcal kcal · $targetMacrosSummary",
                ca = "Objectiu $targetKcal kcal · $targetMacrosSummary"
            ),
            icon = Icons.Default.Restaurant
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = preferenceText,
            onValueChange = onPreferenceChange,
            label = { Text(tr("Optional preferences", "Preferencias opcionales", "Preferències opcionals")) },
            placeholder = {
                Text(
                    tr(
                        "e.g., 4 simple meals, quick prep, high protein, no fish",
                        "ej., 4 comidas simples, preparación rápida, sin pescado",
                        "p. ex., 4 àpats simples, preparació ràpida, sense peix"
                    )
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_diet_pref_input")
        )
        Spacer(Modifier.height(10.dp))

        Button(
            onClick = onGenerate,
            enabled = taskState !is AiTaskState.Loading,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("ai_generate_diet_plan_button")
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (taskState is AiTaskState.Success) {
                    tr("Regenerate Simple Diet Plan", "Regenerar plan de dieta", "Regenerar pla de dieta")
                } else {
                    tr("Generate Simple Diet Plan", "Generar plan de dieta", "Generar pla de dieta")
                }
            )
        }

        when (taskState) {
            is AiTaskState.Idle -> Unit
            is AiTaskState.Loading -> {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = tr(
                            "Crafting a simple daily meal plan...",
                            "Creando un plan diario sencillo...",
                            "Creant un pla diari senzill..."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is AiTaskState.Error -> {
                Spacer(Modifier.height(12.dp))
                AiErrorNotice(message = taskState.message, onRetry = onGenerate)
            }

            is AiTaskState.Success -> {
                val plan = taskState.data
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(12.dp))

                Text(
                    text = plan.planTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = plan.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Total: ${plan.totalCalories} kcal · P ${plan.totalProteinG.toInt()}g · C ${plan.totalCarbsG.toInt()}g · ${lang.pick("F", "G", "G")} ${plan.totalFatG.toInt()}g",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    plan.meals.forEach { meal ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${meal.slot.localizedShortLabel(lang)} · ${meal.foodName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${meal.servingGrams.toInt()}g · P ${meal.proteinG.toInt()}g · C ${meal.carbsG.toInt()}g · ${lang.pick("F", "G", "G")} ${meal.fatG.toInt()}g" +
                                            if (meal.note.isNotBlank()) " · ${meal.note}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${meal.calories} kcal",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSaveAsTemplate(plan) },
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("ai_save_diet_template_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Save Template", "Guardar plantilla", "Desar plantilla"))
                    }
                    Button(
                        onClick = { onApplyToToday(plan) },
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("ai_apply_diet_today_button")
                    ) {
                        Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Add to Today", "Añadir a hoy", "Afegir a avui"))
                    }
                }
            }
        }
    }
}

@Composable
internal fun SimpleWorkoutPlanCard(
    goalLabel: String,
    preferenceText: String,
    onPreferenceChange: (String) -> Unit,
    taskState: AiTaskState<AiWorkoutPlan>,
    onGenerate: () -> Unit,
    onSavePlan: (AiWorkoutPlan) -> Unit
) {
    val lang = LocalAppLanguage.current
    TelemetryCard(accentColor = MaterialTheme.colorScheme.secondary) {
        SectionHeader(
            title = tr("Simple Workout Plan Builder", "Generador de plan de fuerza", "Generador de pla de força"),
            subtitle = lang.pick(
                en = "Tailored to $goalLabel with per-set RPE targets",
                es = "Adaptado a $goalLabel con RPE por serie",
                ca = "Adaptat a $goalLabel amb RPE per sèrie"
            ),
            icon = Icons.Default.FitnessCenter
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = preferenceText,
            onValueChange = onPreferenceChange,
            label = { Text(tr("Optional preferences", "Preferencias opcionales", "Preferències opcionals")) },
            placeholder = {
                Text(
                    tr(
                        "e.g., 3-day full body, dumbbells & barbell, 45 min",
                        "ej., 3 días cuerpo completo, mancuernas y barra, 45 min",
                        "p. ex., 3 dies cos complet, manuelles i barra, 45 min"
                    )
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_workout_pref_input")
        )
        Spacer(Modifier.height(10.dp))

        Button(
            onClick = onGenerate,
            enabled = taskState !is AiTaskState.Loading,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("ai_generate_workout_plan_button")
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (taskState is AiTaskState.Success) {
                    tr("Regenerate Simple Workout Plan", "Regenerar plan de entreno", "Regenerar pla d'entreno")
                } else {
                    tr("Generate Simple Workout Plan", "Generar plan de entreno", "Generar pla d'entreno")
                }
            )
        }

        when (taskState) {
            is AiTaskState.Idle -> Unit
            is AiTaskState.Loading -> {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = tr(
                            "Designing a simple strength split...",
                            "Diseñando una rutina sencilla...",
                            "Dissenyant una rutina senzilla..."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is AiTaskState.Error -> {
                Spacer(Modifier.height(12.dp))
                AiErrorNotice(message = taskState.message, onRetry = onGenerate)
            }

            is AiTaskState.Success -> {
                val plan = taskState.data
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = plan.planTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                    ) {
                        Text(
                            text = lang.pick(
                                en = "${plan.daysPerWeek} DAYS/WK",
                                es = "${plan.daysPerWeek} DÍAS/SEM",
                                ca = "${plan.daysPerWeek} DIES/SETM"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = plan.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    plan.sessions.forEach { day ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = day.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = day.focusTag.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Spacer(Modifier.height(6.dp))
                                day.exercises.forEach { ex ->
                                    val sets = ex.resolvedSets()
                                    val rpeRange = sets.joinToString("/") {
                                        String.format(Locale.US, "%.1f", it.targetRpe)
                                    }
                                    val weightLabel = sets.firstOrNull()?.targetWeightKg?.let { w ->
                                        if (w > 0.0) "${w.toInt()}kg · " else ""
                                    } ?: ""
                                    Text(
                                        text = "${ex.exerciseName} — ${sets.size}×${sets.firstOrNull()?.targetReps ?: ex.targetReps} (${weightLabel}RPE $rpeRange)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onSavePlan(plan) },
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("ai_save_workout_plan_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        lang.pick(
                            en = "Save ${plan.sessions.size} Routine${if (plan.sessions.size == 1) "" else "s"} to My Workouts",
                            es = "Guardar ${plan.sessions.size} rutina${if (plan.sessions.size == 1) "" else "s"} en Entrenamientos",
                            ca = "Desar ${plan.sessions.size} rutina${if (plan.sessions.size == 1) "" else "es"} a Entrenaments"
                        )
                    )
                }
            }
        }
    }
}

@Composable
internal fun AiErrorNotice(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.error)
            )
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = "Error",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRetry,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Retry", "Reintentar", "Reintentar"))
                }
            }
        }
    }
}
