package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DataExportFormatter
import com.example.model.ActivityLevel
import com.example.model.DailyLog
import com.example.model.FitnessGoal
import com.example.model.Gender
import com.example.model.GoalAggressiveness
import com.example.model.MetabolicEngine
import com.example.model.UserProfile
import com.example.ui.components.BodyWeightLineChart
import com.example.ui.components.DailyCheckInDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryCard
import com.example.ui.components.WeightChartPoint
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LanguageSelectorRow
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedShortDate
import com.example.ui.i18n.localizedShortDayLabel
import com.example.ui.i18n.localizedSubtitle
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import com.example.viewmodel.IronMetricUiState
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProfileScreen(
    state: IronMetricUiState.Ready,
    userEmail: String?,
    onUpdateProfile: (
        weightKg: Double,
        heightCm: Double,
        age: Int,
        gender: Gender,
        activityLevel: ActivityLevel,
        goal: FitnessGoal,
        aggressiveness: GoalAggressiveness,
        dailyStepGoal: Int,
        proteinPct: Int,
        carbsPct: Int,
        fatPct: Int
    ) -> Unit,
    onSaveDailyLog: (String, Int, String?, Double?, Int?, Int?, Int?, String?) -> Unit,
    onClearAllLogs: () -> Unit,
    onBuildExportPayload: suspend (DataExportFormatter.ExportFormat) -> Result<String>,
    onNotifyMessage: (String) -> Unit,
    onDeleteAccount: suspend () -> Result<Unit>,
    onSignOut: () -> Unit,
    onReplayWalkthrough: () -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onOpenCheckInHistory: () -> Unit = {},
    pendingOpenCheckIn: Boolean = false,
    onConsumeOpenCheckIn: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var weightText by remember(state.profile) {
        mutableStateOf(String.format(Locale.US, "%.2f", state.profile.weightKg))
    }
    var heightText by remember(state.profile) {
        mutableStateOf(state.profile.heightCm.toInt().toString())
    }
    var ageText by remember(state.profile) {
        mutableStateOf(state.profile.age.toString())
    }
    var gender by remember(state.profile) {
        mutableStateOf(Gender.fromRaw(state.profile.gender))
    }
    var activity by remember(state.profile) {
        mutableStateOf(ActivityLevel.fromRaw(state.profile.activityLevel))
    }
    var goal by remember(state.profile) {
        mutableStateOf(FitnessGoal.fromRaw(state.profile.goal))
    }
    var aggressiveness by remember(state.profile) {
        mutableStateOf(GoalAggressiveness.fromRaw(state.profile.aggressiveness))
    }
    var stepGoalText by remember(state.profile) {
        mutableStateOf(state.profile.dailyStepGoal.toString())
    }
    var proteinPctText by remember(state.profile) {
        mutableStateOf(state.profile.proteinPct.toString())
    }
    var carbsPctText by remember(state.profile) {
        mutableStateOf(state.profile.carbsPct.toString())
    }
    var fatPctText by remember(state.profile) {
        mutableStateOf(state.profile.fatPct.toString())
    }

    var editingLogDate by remember { mutableStateOf<Pair<String, DailyLog?>?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var pendingExportFormat by remember { mutableStateOf<DataExportFormatter.ExportFormat?>(null) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }
    var deleteConfirmText by remember { mutableStateOf("") }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var deleteAccountError by remember { mutableStateOf<String?>(null) }

    fun writeExportToUri(uri: Uri?, format: DataExportFormatter.ExportFormat) {
        if (uri == null) {
            pendingExportFormat = null
            return
        }
        isExporting = true
        scope.launch {
            val payloadResult = onBuildExportPayload(format)
            payloadResult.fold(
                onSuccess = { content ->
                    val writeResult = runCatching {
                        withContext(Dispatchers.IO) {
                            context.contentResolver.openOutputStream(uri)?.use { stream ->
                                stream.write(content.toByteArray(Charsets.UTF_8))
                                stream.flush()
                            } ?: error(
                                lang.pick(
                                    "Unable to open destination file.",
                                    "No se pudo abrir el archivo de destino.",
                                    "No s'ha pogut obrir el fitxer de destinació."
                                )
                            )
                        }
                    }
                    isExporting = false
                    pendingExportFormat = null
                    writeResult.onSuccess {
                        val ext = format.extension.uppercase(Locale.US)
                        onNotifyMessage(
                            lang.pick(
                                "Data exported as $ext successfully",
                                "Datos exportados como $ext correctamente",
                                "Dades exportades com a $ext correctament"
                            )
                        )
                    }.onFailure { err ->
                        onNotifyMessage(
                            err.message ?: lang.pick(
                                "Failed to save exported file",
                                "No se pudo guardar el archivo exportado",
                                "No s'ha pogut desar el fitxer exportat"
                            )
                        )
                    }
                },
                onFailure = { err ->
                    isExporting = false
                    pendingExportFormat = null
                    onNotifyMessage(
                        err.message ?: lang.pick(
                            "Failed to prepare data export",
                            "No se pudo preparar la exportación de datos",
                            "No s'ha pogut preparar l'exportació de dades"
                        )
                    )
                }
            )
        }
    }

    val createJsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(DataExportFormatter.ExportFormat.JSON.mimeType)
    ) { uri ->
        writeExportToUri(uri, DataExportFormatter.ExportFormat.JSON)
    }

    val createCsvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(DataExportFormatter.ExportFormat.CSV.mimeType)
    ) { uri ->
        writeExportToUri(uri, DataExportFormatter.ExportFormat.CSV)
    }

    LaunchedEffect(pendingOpenCheckIn) {
        if (pendingOpenCheckIn) {
            val today = MetabolicEngine.todayIso()
            val existing = state.dailyLogs.firstOrNull { it.dateIso == today }
            editingLogDate = today to existing
            onConsumeOpenCheckIn()
        }
    }

    val weightPoints = remember(state.dailyLogs, lang) {
        state.dailyLogs
            .filter { it.weightKg != null }
            .sortedBy { it.dateIso }
            .map { log ->
                WeightChartPoint(
                    dateIso = log.dateIso,
                    label = localizedShortDate(log.dateIso, lang),
                    weightKg = log.weightKg!!
                )
            }
    }
    val weightAvg = remember(weightPoints) {
        weightPoints.takeIf { it.isNotEmpty() }?.map { it.weightKg }?.average()
    }
    val weightDelta = remember(weightPoints) {
        if (weightPoints.size >= 2) weightPoints.last().weightKg - weightPoints.first().weightKg else 0.0
    }

    // Live preview calculation
    val previewProfile = UserProfile(
        weightKg = weightText.replace(",", ".").toDoubleOrNull()?.coerceIn(25.0, 300.0) ?: state.profile.weightKg,
        heightCm = heightText.replace(",", ".").toDoubleOrNull()?.coerceIn(100.0, 250.0) ?: state.profile.heightCm,
        age = ageText.toIntOrNull()?.coerceIn(13, 120) ?: state.profile.age,
        gender = gender.name,
        activityLevel = activity.name,
        goal = goal.name,
        aggressiveness = aggressiveness.name,
        dailyStepGoal = stepGoalText.toIntOrNull()?.coerceIn(1000, 50000) ?: state.profile.dailyStepGoal,
        proteinPct = proteinPctText.toIntOrNull()?.coerceIn(10, 60) ?: state.profile.proteinPct,
        carbsPct = carbsPctText.toIntOrNull()?.coerceIn(10, 70) ?: state.profile.carbsPct,
        fatPct = fatPctText.toIntOrNull()?.coerceIn(10, 60) ?: state.profile.fatPct
    )
    val previewMetabolic = MetabolicEngine.calculateMetabolicSummary(previewProfile)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("BIOMETRICS & PROFILE", "BIOMETRÍA Y PERFIL", "BIOMETRIA I PERFIL"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr("Body Weight & Profile", "Peso corporal y perfil", "Pes corporal i perfil"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = tr(
                            "Track weigh-ins, weekly averages & metabolic targets",
                            "Registra pesajes, medias semanales y objetivos metabólicos",
                            "Registra pesatges, mitjanes setmanals i objectius metabòlics"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        val today = MetabolicEngine.todayIso()
                        val existing = state.dailyLogs.firstOrNull { it.dateIso == today }
                        editingLogDate = today to existing
                    },
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("body_weight_log_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Log", "Anotar", "Registrar"))
                }
            }
        }

        // Body Weight Trend Graph Hero Card
        item {
            TelemetryCard {
                SectionHeader(
                    title = tr("Body Weight Progression", "Evolución del peso corporal", "Evolució del pes corporal"),
                    subtitle = tr(
                        "Daily morning weigh-ins vs. average",
                        "Pesajes diarios frente a la media",
                        "Pesatges diaris respecte a la mitjana"
                    ),
                    icon = Icons.Default.MonitorWeight
                )
                Spacer(Modifier.height(12.dp))
                if (weightPoints.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.MonitorWeight,
                        title = tr("No Weigh-Ins Logged Yet", "Sin pesajes registrados", "Encara no hi ha pesatges"),
                        description = tr(
                            "Register your first body weight check-in to start tracking your trend and automatic weekly averages.",
                            "Registra tu primer peso corporal para ver tu tendencia y las medias semanales automáticas.",
                            "Registra el teu primer pes corporal per veure la tendència i les mitjanes setmanals automàtiques."
                        ),
                        actionLabel = tr("Log First Weigh-In", "Registrar primer peso", "Registrar primer pes"),
                        onAction = {
                            val today = MetabolicEngine.todayIso()
                            val existing = state.dailyLogs.firstOrNull { it.dateIso == today }
                            editingLogDate = today to existing
                        }
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WeightMiniMetric(
                            label = tr("Latest", "Último", "Últim"),
                            value = String.format(Locale.US, "%.2f kg", weightPoints.last().weightKg),
                            modifier = Modifier.weight(1f)
                        )
                        WeightMiniMetric(
                            label = tr("Average", "Media", "Mitjana"),
                            value = weightAvg?.let { String.format(Locale.US, "%.2f kg", it) } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        val sign = if (weightDelta >= 0) "+" else ""
                        WeightMiniMetric(
                            label = tr("Net Change", "Cambio neto", "Canvi net"),
                            value = String.format(Locale.US, "%s%.2f kg", sign, weightDelta),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    BodyWeightLineChart(
                        points = weightPoints,
                        averageWeightKg = weightAvg
                    )
                }
            }
        }

        // Spreadsheet-Style Weekly Weigh-In & Check-In Register (2-week first-glance limit)
        item {
            val totalWeeks = state.weeklySummaries.size
            SectionHeader(
                title = tr("Weekly Check-In Sheet", "Registro semanal", "Registre setmanal"),
                subtitle = if (totalWeeks > 2) {
                    lang.pick(
                        en = "Showing latest 2 of $totalWeeks weeks • Tap any row to edit",
                        es = "Últimas 2 de $totalWeeks semanas • Toca una fila para editar",
                        ca = "Últimes 2 de $totalWeeks setmanes • Toca una fila per editar"
                    )
                } else {
                    tr(
                        "Tap any row to edit • automatic weekly averages",
                        "Toca cualquier fila para editar • medias semanales automáticas",
                        "Toca qualsevol fila per editar • mitjanes setmanals automàtiques"
                    )
                },
                icon = Icons.Default.TableChart,
                actionLabel = tr("Log Today", "Hoy", "Avui"),
                onActionClick = {
                    val today = MetabolicEngine.todayIso()
                    val existing = state.dailyLogs.firstOrNull { it.dateIso == today }
                    editingLogDate = today to existing
                }
            )
        }

        if (state.weeklySummaries.isEmpty()) {
            item {
                TelemetryCard {
                    Text(
                        text = tr(
                            "Your weekly check-in table will appear here as soon as you log your first weigh-in, steps, or fatigue rating.",
                            "Tu tabla semanal aparecerá aquí en cuanto registres tu primer peso, pasos o fatiga.",
                            "La teva taula setmanal apareixerà aquí tan bon punt registris el primer pes, passos o fatiga."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val recentTwoWeeks = state.weeklySummaries.reversed().take(2)
            items(recentTwoWeeks, key = { it.weekNumber }) { week ->
                WeeklyCheckInCard(
                    week = week,
                    mealEntriesAll = state.mealEntriesAll,
                    onEditDay = { day -> editingLogDate = day.dateIso to day }
                )
            }

            item {
                val totalWeeks = state.weeklySummaries.size
                OutlinedButton(
                    onClick = onOpenCheckInHistory,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_checkin_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (totalWeeks > 2) {
                            lang.pick(
                                en = "View Full Check-In History ($totalWeeks weeks)",
                                es = "Ver historial completo ($totalWeeks semanas)",
                                ca = "Veure historial complet ($totalWeeks setmanes)"
                            )
                        } else {
                            tr(
                                "Open Full Check-In History",
                                "Abrir historial completo",
                                "Obrir historial complet"
                            )
                        }
                    )
                }
            }
        }

        // Live Mifflin-St Jeor Calculator Card
        item {
            TelemetryCard {
                SectionHeader(
                    title = tr("Energy Requirement Engine", "Calculadora de gasto energético", "Calculadora de despesa energètica"),
                    subtitle = tr(
                        "Mifflin-St Jeor formula synced across Dashboard & Diet",
                        "Fórmula Mifflin-St Jeor sincronizada con Panel y Dieta",
                        "Fórmula Mifflin-St Jeor sincronitzada amb Tauler i Dieta"
                    ),
                    icon = Icons.Default.Calculate
                )
                Spacer(Modifier.height(14.dp))

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                CalcStatCell(tr("BMR", "TMB", "TMB"), "${previewMetabolic.bmrKcal} kcal")
                                CalcStatCell(tr("DEE", "GET", "DET"), "${previewMetabolic.deeKcal} kcal")
                                val sign = if (previewMetabolic.deltaKcal >= 0) "+" else ""
                                CalcStatCell(tr("Def. / Sur.", "Déf. / Sup.", "Dèf. / Sup."), "$sign${previewMetabolic.deltaKcal} kcal")
                            }
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("Daily Energy Requirement", "Objetivo calórico diario", "Objectiu calòric diari"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${previewMetabolic.targetKcal} kcal",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            val fLetter = tr("F", "G", "G")
                            Text(
                                text = "${tr("Macros", "Macros", "Macros")}: P ${previewMetabolic.proteinTargetG}g · C ${previewMetabolic.carbsTargetG}g · $fLetter ${previewMetabolic.fatTargetG}g",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text(tr("Baseline (kg)", "Base (kg)", "Base (kg)")) },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(tr("Height (cm)", "Altura (cm)", "Alçada (cm)")) },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(tr("Age", "Edad", "Edat")) },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.75f)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(tr("GENDER", "SEXO", "SEXE"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Gender.entries.forEach { g ->
                        val isSelected = gender == g
                        FilterChip(
                            selected = isSelected,
                            onClick = { gender = g },
                            label = { Text(g.localizedLabel(lang)) },
                            shape = RoundedCornerShape(4.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(tr("ACTIVITY LEVEL", "NIVEL DE ACTIVIDAD", "NIVELL D'ACTIVITAT"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ActivityLevel.entries) { lvl ->
                        val isSelected = activity == lvl
                        FilterChip(
                            selected = isSelected,
                            onClick = { activity = lvl },
                            label = { Text(lvl.localizedLabel(lang)) },
                            shape = RoundedCornerShape(4.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(tr("GOAL", "OBJETIVO", "OBJECTIU"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FitnessGoal.entries.forEach { g ->
                        val isSelected = goal == g
                        FilterChip(
                            selected = isSelected,
                            onClick = { goal = g },
                            label = { Text(g.localizedLabel(lang)) },
                            shape = RoundedCornerShape(4.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                if (goal != FitnessGoal.MAINTAIN) {
                    Spacer(Modifier.height(8.dp))
                    Text(tr("AGGRESSIVENESS", "INTENSIDAD", "INTENSITAT"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GoalAggressiveness.entries.forEach { ag ->
                            val isSelected = aggressiveness == ag
                            FilterChip(
                                selected = isSelected,
                                onClick = { aggressiveness = ag },
                                label = { Text("${ag.localizedLabel(lang)} (${(ag.fraction * 100).toInt()}%)") },
                                shape = RoundedCornerShape(4.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stepGoalText,
                        onValueChange = { stepGoalText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(tr("Step Goal", "Objetivo pasos", "Objectiu passos")) },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = proteinPctText,
                        onValueChange = { proteinPctText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("P%") },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.75f)
                    )
                    OutlinedTextField(
                        value = carbsPctText,
                        onValueChange = { carbsPctText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("C%") },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.75f)
                    )
                    OutlinedTextField(
                        value = fatPctText,
                        onValueChange = { fatPctText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(tr("F%", "G%", "G%")) },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.75f)
                    )
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        onUpdateProfile(
                            previewProfile.weightKg,
                            previewProfile.heightCm,
                            previewProfile.age,
                            gender,
                            activity,
                            goal,
                            aggressiveness,
                            previewProfile.dailyStepGoal,
                            previewProfile.proteinPct,
                            previewProfile.carbsPct,
                            previewProfile.fatPct
                        )
                    },
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_profile_button")
                ) {
                    Text(tr("Save Metabolic Targets", "Guardar objetivos metabólicos", "Desar objectius metabòlics"))
                }
            }
        }

        // Language Settings Card
        item {
            TelemetryCard {
                SectionHeader(
                    title = tr("Language", "Idioma", "Idioma"),
                    subtitle = tr(
                        "Switch app interface & AI Buddy responses instantly",
                        "Cambia el idioma de la app y de AI Buddy al instante",
                        "Canvia l'idioma de l'app i d'AI Buddy a l'instant"
                    ),
                    icon = Icons.Default.Language
                )
                Spacer(Modifier.height(10.dp))
                LanguageSelectorRow(
                    selectedLanguage = lang,
                    onSelectLanguage = onSelectLanguage,
                    compact = false
                )
            }
        }

        // Cloud Sync, Data Portability & Account Privacy Card
        item {
            TelemetryCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = tr("Cloud Sync Active", "Sincronización en la nube activa", "Sincronització al núvol activa"),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = userEmail ?: tr("Google Account", "Cuenta de Google", "Compte de Google"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        enabled = !isDeletingAccount,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Sign Out", "Cerrar sesión", "Tancar sessió"))
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 14.dp)
                )

                SectionHeader(
                    title = tr("Data & Privacy", "Datos y privacidad", "Dades i privacitat"),
                    subtitle = tr(
                        "Replay the app tour, export a portable copy of your records, or permanently erase your account",
                        "Repite la guía rápida, exporta una copia de tus registros o elimina tu cuenta permanentemente",
                        "Repeteix la guia ràpida, exporta una còpia dels teus registres o elimina el teu compte permanentment"
                    ),
                    icon = Icons.Default.PrivacyTip
                )
                Spacer(Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onReplayWalkthrough,
                    enabled = !isDeletingAccount,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("replay_walkthrough_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Replay Quick Walkthrough", "Ver guía rápida de nuevo", "Tornar a veure la guia ràpida"))
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showExportDialog = true },
                    enabled = !isExporting && !isDeletingAccount,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_my_data_button")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Preparing Export...", "Preparando exportación...", "Preparant exportació..."))
                    } else {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Export My Data (JSON / CSV)", "Exportar mis datos (JSON / CSV)", "Exportar les meves dades (JSON / CSV)"))
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showClearConfirm = true },
                    enabled = !isDeletingAccount,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_all_logs_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        tr("Clear All Logs & Start Fresh", "Borrar todos los registros", "Esborrar tots els registres"),
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = {
                        deleteConfirmText = ""
                        deleteAccountError = null
                        showDeleteAccountConfirm = true
                    },
                    enabled = !isDeletingAccount,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_account_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr("Delete Account & All Data", "Eliminar cuenta y todos los datos", "Eliminar compte i totes les dades"),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    val editTarget = editingLogDate
    if (editTarget != null) {
        val firstLogDateIso = remember(state.dailyLogs) { state.dailyLogs.minOfOrNull { it.dateIso } }
        DailyCheckInDialog(
            dateIso = editTarget.first,
            existingLog = editTarget.second,
            defaultWeightKg = state.latestWeightKg,
            firstLogDateIso = firstLogDateIso,
            onDismiss = { editingLogDate = null },
            onSave = onSaveDailyLog
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            shape = RoundedCornerShape(8.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text(tr("Export Your Data", "Exportar tus datos", "Exportar les teves dades")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = tr(
                            "Download a complete copy of your profile targets, weigh-ins, meal logs, custom foods, workout routines, and logged sessions.",
                            "Descarga una copia completa de tus objetivos, pesajes, comidas, alimentos personalizados, rutinas y sesiones registradas.",
                            "Descarrega una còpia completa dels teus objectius, pesatges, àpats, aliments personalitzats, rutines i sessions registrades."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DataExportFormatter.ExportFormat.entries.forEach { format ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showExportDialog = false
                                    pendingExportFormat = format
                                    val fileName = DataExportFormatter.suggestedFileName(format)
                                    when (format) {
                                        DataExportFormatter.ExportFormat.JSON -> createJsonExportLauncher.launch(fileName)
                                        DataExportFormatter.ExportFormat.CSV -> createCsvExportLauncher.launch(fileName)
                                    }
                                }
                                .testTag("export_format_${format.extension}_option")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = format.localizedLabel(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = format.localizedSubtitle(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text(tr("Cancel", "Cancelar", "Cancel·lar")) }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            shape = RoundedCornerShape(8.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(tr("Clear All Logs?", "¿Borrar todos los registros?", "Esborrar tots els registres?")) },
            text = {
                Text(
                    tr(
                        "This permanently deletes all weigh-ins, meals, custom foods, workout routines, and logged sessions so your account starts completely clean.",
                        "Esto elimina de forma permanente todos los pesajes, comidas, alimentos personalizados, rutinas y sesiones registradas para empezar desde cero.",
                        "Això elimina de manera permanent tots els pesatges, àpats, aliments personalitzats, rutines i sessions registrades per començar de zero."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAllLogs()
                    },
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_clear_all_logs_button")
                ) {
                    Text(tr("Clear Everything", "Borrar todo", "Esborrar-ho tot"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text(tr("Cancel", "Cancelar", "Cancel·lar")) }
            }
        )
    }

    if (showDeleteAccountConfirm) {
        val confirmWord = tr("DELETE", "ELIMINAR", "ELIMINAR")
        val trimmedConfirm = deleteConfirmText.trim()
        val canConfirmDelete = (trimmedConfirm.equals("DELETE", ignoreCase = true) ||
            trimmedConfirm.equals("ELIMINAR", ignoreCase = true)) && !isDeletingAccount
        AlertDialog(
            onDismissRequest = {
                if (!isDeletingAccount) {
                    showDeleteAccountConfirm = false
                }
            },
            shape = RoundedCornerShape(8.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(tr("Permanently Delete Account?", "¿Eliminar cuenta permanentemente?", "Eliminar el compte permanentment?")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = tr(
                            "This action cannot be undone. It will permanently erase your STRATA account, metabolic profile, body weight logs, meal entries, custom foods, workout templates, logged workouts, and widget data.",
                            "Esta acción no se puede deshacer. Se borrarán permanentemente tu cuenta de STRATA, perfil metabólico, pesajes, comidas, alimentos personalizados, rutinas, sesiones y datos del widget.",
                            "Aquesta acció no es pot desfer. S'esborraran permanentment el teu compte de STRATA, perfil metabòlic, pesatges, àpats, aliments personalitzats, rutines, sessions i dades del giny."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = tr(
                            "You may be asked to verify your Google sign-in before deletion completes.",
                            "Es posible que se te pida verificar tu inicio de sesión con Google antes de completar la eliminación.",
                            "És possible que se't demani verificar l'inici de sessió amb Google abans de completar l'eliminació."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = deleteConfirmText,
                        onValueChange = {
                            deleteConfirmText = it
                            deleteAccountError = null
                        },
                        enabled = !isDeletingAccount,
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        label = { Text(tr("Type DELETE to confirm", "Escribe ELIMINAR para confirmar", "Escriu ELIMINAR per confirmar")) },
                        placeholder = { Text(confirmWord) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_confirm_input")
                    )
                    if (deleteAccountError != null) {
                        Text(
                            text = deleteAccountError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (isDeletingAccount) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = tr(
                                    "Erasing account and cloud data...",
                                    "Borrando cuenta y datos en la nube...",
                                    "Esborrant compte i dades al núvol..."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isDeletingAccount = true
                        deleteAccountError = null
                        scope.launch {
                            val result = onDeleteAccount()
                            result.onSuccess {
                                isDeletingAccount = false
                                showDeleteAccountConfirm = false
                            }.onFailure { err ->
                                isDeletingAccount = false
                                deleteAccountError = err.message ?: lang.pick(
                                    "Unable to delete account. Please try again.",
                                    "No se pudo eliminar la cuenta. Inténtalo de nuevo.",
                                    "No s'ha pogut eliminar el compte. Torna-ho a provar."
                                )
                            }
                        }
                    },
                    enabled = canConfirmDelete,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text(tr("Delete Permanently", "Eliminar permanentemente", "Eliminar permanentment"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAccountConfirm = false },
                    enabled = !isDeletingAccount
                ) {
                    Text(tr("Cancel", "Cancelar", "Cancel·lar"))
                }
            }
        )
    }
}

@Composable
private fun WeightMiniMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CalcStatCell(label: String, value: String) {
    Column {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
