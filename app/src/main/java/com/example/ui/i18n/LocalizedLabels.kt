package com.example.ui.i18n

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiBuddyTab
import com.example.data.DataExportFormatter
import com.example.model.ActivityLevel
import com.example.model.FitnessGoal
import com.example.model.FoodCategory
import com.example.model.Gender
import com.example.model.GoalAggressiveness
import com.example.model.MealSlot
import com.example.model.SplitDayOfWeek
import com.example.model.VolumeComparisonMode
import com.example.model.WorkoutSetType
import com.example.ui.components.DiskNavDestination
import com.example.viewmodel.ProgressTimeframe
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

fun Gender.localizedLabel(lang: AppLanguage): String = when (this) {
    Gender.MAN -> lang.pick("Man", "Hombre", "Home")
    Gender.WOMAN -> lang.pick("Woman", "Mujer", "Dona")
}

fun ActivityLevel.localizedLabel(lang: AppLanguage): String = when (this) {
    ActivityLevel.SEDENTARY -> lang.pick("Sedentary", "Sedentario", "Sedentari")
    ActivityLevel.LIGHT -> lang.pick("Light", "Ligero", "Lleuger")
    ActivityLevel.MODERATE -> lang.pick("Moderate", "Moderado", "Moderat")
    ActivityLevel.VERY_ACTIVE -> lang.pick("Very Active", "Muy activo", "Molt actiu")
    ActivityLevel.EXTRA_ACTIVE -> lang.pick("Extra Active", "Extra activo", "Extra actiu")
}

fun FitnessGoal.localizedLabel(lang: AppLanguage): String = when (this) {
    FitnessGoal.LOSE_FAT -> lang.pick("Lose fat", "Perder grasa", "Perdre greix")
    FitnessGoal.MAINTAIN -> lang.pick("Maintain", "Mantener", "Mantenir")
    FitnessGoal.GAIN_MUSCLE -> lang.pick("Gain muscle", "Ganar músculo", "Guanyar múscul")
}

fun GoalAggressiveness.localizedLabel(lang: AppLanguage): String = when (this) {
    GoalAggressiveness.LIGHT -> lang.pick("Light", "Suave", "Suau")
    GoalAggressiveness.MODERATE -> lang.pick("Moderate", "Moderado", "Moderat")
    GoalAggressiveness.AGGRESSIVE -> lang.pick("Aggressive", "Agresivo", "Agressiu")
}

fun MealSlot.localizedLabel(lang: AppLanguage): String = when (this) {
    MealSlot.BREAKFAST -> lang.pick("Breakfast", "Desayuno", "Esmorzar")
    MealSlot.LUNCH -> lang.pick("Lunch", "Comida", "Dinar")
    MealSlot.WORKOUT -> lang.pick("Pre / Post Workout", "Pre / Post Entreno", "Pre / Post Entrenament")
    MealSlot.DINNER -> lang.pick("Dinner", "Cena", "Sopar")
    MealSlot.SNACK -> lang.pick("Snacks", "Merienda / Snacks", "Berenar / Snacks")
}

fun MealSlot.localizedShortLabel(lang: AppLanguage): String = when (this) {
    MealSlot.BREAKFAST -> lang.pick("Breakfast", "Desayuno", "Esmorzar")
    MealSlot.LUNCH -> lang.pick("Lunch", "Comida", "Dinar")
    MealSlot.WORKOUT -> lang.pick("Workout", "Entreno", "Entreno")
    MealSlot.DINNER -> lang.pick("Dinner", "Cena", "Sopar")
    MealSlot.SNACK -> lang.pick("Snacks", "Snacks", "Snacks")
}

fun FoodCategory.localizedLabel(lang: AppLanguage): String = when (this) {
    FoodCategory.PROTEIN -> lang.pick("Proteins", "Proteínas", "Proteïnes")
    FoodCategory.CARBS -> lang.pick("Carbs", "Carbohidratos", "Carbohidrats")
    FoodCategory.FATS -> lang.pick("Healthy Fats", "Grasas saludables", "Greixos saludables")
    FoodCategory.DAIRY -> lang.pick("Dairy & Eggs", "Lácteos y huevos", "Làctics i ous")
    FoodCategory.PRODUCE -> lang.pick("Fruits & Veg", "Frutas y verduras", "Fruites i verdures")
    FoodCategory.SUPPLEMENTS -> lang.pick("Supplements", "Suplementos", "Suplements")
    FoodCategory.MEAL -> lang.pick("Meals", "Platos", "Plats")
}

fun SplitDayOfWeek.localizedShortLabel(lang: AppLanguage): String = when (this) {
    SplitDayOfWeek.MON -> lang.pick("Mon", "Lun", "Dll")
    SplitDayOfWeek.TUE -> lang.pick("Tue", "Mar", "Dmt")
    SplitDayOfWeek.WED -> lang.pick("Wed", "Mié", "Dmc")
    SplitDayOfWeek.THU -> lang.pick("Thu", "Jue", "Djs")
    SplitDayOfWeek.FRI -> lang.pick("Fri", "Vie", "Dvn")
    SplitDayOfWeek.SAT -> lang.pick("Sat", "Sáb", "Dss")
    SplitDayOfWeek.SUN -> lang.pick("Sun", "Dom", "Dmg")
}

fun SplitDayOfWeek.localizedFullLabel(lang: AppLanguage): String = when (this) {
    SplitDayOfWeek.MON -> lang.pick("Monday", "Lunes", "Dilluns")
    SplitDayOfWeek.TUE -> lang.pick("Tuesday", "Martes", "Dimarts")
    SplitDayOfWeek.WED -> lang.pick("Wednesday", "Miércoles", "Dimecres")
    SplitDayOfWeek.THU -> lang.pick("Thursday", "Jueves", "Dijous")
    SplitDayOfWeek.FRI -> lang.pick("Friday", "Viernes", "Divendres")
    SplitDayOfWeek.SAT -> lang.pick("Saturday", "Sábado", "Dissabte")
    SplitDayOfWeek.SUN -> lang.pick("Sunday", "Domingo", "Diumenge")
}

fun DiskNavDestination.localizedLabel(lang: AppLanguage): String = when (this) {
    DiskNavDestination.DASHBOARD -> lang.pick("Dashboard", "Panel", "Tauler")
    DiskNavDestination.DIET -> lang.pick("Diet", "Dieta", "Dieta")
    DiskNavDestination.AI_BUDDY -> "AI Buddy"
    DiskNavDestination.WORKOUT -> lang.pick("Workout", "Entreno", "Entrenament")
    DiskNavDestination.BODY_WEIGHT -> lang.pick("Body Weight", "Peso corporal", "Pes corporal")
}

fun DiskNavDestination.localizedShortLabel(lang: AppLanguage): String = when (this) {
    DiskNavDestination.DASHBOARD -> lang.pick("Dashboard", "Panel", "Tauler")
    DiskNavDestination.DIET -> lang.pick("Diet", "Dieta", "Dieta")
    DiskNavDestination.AI_BUDDY -> "AI Buddy"
    DiskNavDestination.WORKOUT -> lang.pick("Workout", "Entreno", "Entreno")
    DiskNavDestination.BODY_WEIGHT -> lang.pick("Weight", "Peso", "Pes")
}

fun AiBuddyTab.localizedLabel(lang: AppLanguage): String = when (this) {
    AiBuddyTab.CHAT -> lang.pick("Coach Chat", "Chat", "Xat")
    AiBuddyTab.INSIGHTS -> lang.pick("Insights", "Análisis", "Anàlisi")
    AiBuddyTab.PLANS -> lang.pick("Simple Plans", "Planes", "Plans")
}

fun ProgressTimeframe.localizedLabel(lang: AppLanguage): String = when (this) {
    ProgressTimeframe.SEVEN_DAYS -> lang.pick("7 Days", "7 días", "7 dies")
    ProgressTimeframe.FOUR_WEEKS -> lang.pick("4 Weeks", "4 semanas", "4 setmanes")
    ProgressTimeframe.ALL -> lang.pick("All Time", "Todo", "Tot")
}

fun VolumeComparisonMode.localizedLabel(lang: AppLanguage): String = when (this) {
    VolumeComparisonMode.SAME_WORKOUT -> lang.pick("Same Workout", "Mismo entreno", "Mateix entreno")
    VolumeComparisonMode.EXERCISE -> lang.pick("Exercise", "Ejercicio", "Exercici")
    VolumeComparisonMode.WEEKLY_TOTAL -> lang.pick("Weekly Total", "Semanal", "Setmanal")
}

fun WorkoutSetType.localizedLabel(lang: AppLanguage): String = when (this) {
    WorkoutSetType.NORMAL -> lang.pick("Normal Set", "Serie normal", "Sèrie normal")
    WorkoutSetType.DROPSET -> lang.pick("Dropset", "Dropset", "Dropset")
    WorkoutSetType.REST_PAUSE -> lang.pick("Rest-Pause", "Rest-Pause", "Rest-Pause")
    WorkoutSetType.SUPERSET -> lang.pick("Superset", "Superserie", "Supersèrie")
}

fun WorkoutSetType.localizedShortLabel(lang: AppLanguage): String = when (this) {
    WorkoutSetType.NORMAL -> lang.pick("Normal", "Normal", "Normal")
    WorkoutSetType.DROPSET -> lang.pick("Drop", "Drop", "Drop")
    WorkoutSetType.REST_PAUSE -> lang.pick("Rest-Pause", "Rest-Pause", "Rest-Pause")
    WorkoutSetType.SUPERSET -> lang.pick("Superset", "Superserie", "Supersèrie")
}

fun WorkoutSetType.localizedDescription(lang: AppLanguage): String = when (this) {
    WorkoutSetType.NORMAL -> lang.pick(
        "Single straight set with one weight & rep count.",
        "Serie convencional con un solo peso y repeticiones.",
        "Sèrie convencional amb un sol pes i repeticions."
    )
    WorkoutSetType.DROPSET -> lang.pick(
        "Counts as 1 set: reduce weight across back-to-back drops.",
        "Cuenta como 1 serie: baja el peso en descensos seguidos.",
        "Compta com 1 sèrie: baixa el pes en descensos seguits."
    )
    WorkoutSetType.REST_PAUSE -> lang.pick(
        "Counts as 1 set: multiple mini-clusters with short pauses.",
        "Cuenta como 1 serie: varios bloques cortos con pausas breves.",
        "Compta com 1 sèrie: diversos blocs curts amb pauses breus."
    )
    WorkoutSetType.SUPERSET -> lang.pick(
        "Counts as 1 set: pair back-to-back movements with different loads.",
        "Cuenta como 1 serie: combina ejercicios seguidos con cargas distintas.",
        "Compta com 1 sèrie: combina exercicis seguits amb càrregues diferents."
    )
}

fun WorkoutSetType.localizedSubEntryPrefix(lang: AppLanguage, stepNumber: Int): String = when (this) {
    WorkoutSetType.DROPSET -> lang.pick("Drop $stepNumber", "Bajada $stepNumber", "Baixada $stepNumber")
    WorkoutSetType.REST_PAUSE -> lang.pick("Cluster $stepNumber", "Bloque $stepNumber", "Bloc $stepNumber")
    WorkoutSetType.SUPERSET -> lang.pick("Pair $stepNumber", "Par $stepNumber", "Parell $stepNumber")
    WorkoutSetType.NORMAL -> lang.pick("Part $stepNumber", "Parte $stepNumber", "Part $stepNumber")
}

fun WorkoutSetType.localizedAddSubEntryLabel(lang: AppLanguage): String = when (this) {
    WorkoutSetType.DROPSET -> lang.pick("Add drop", "Añadir bajada", "Afegir baixada")
    WorkoutSetType.REST_PAUSE -> lang.pick("Add cluster", "Añadir bloque", "Afegir bloc")
    WorkoutSetType.SUPERSET -> lang.pick("Add paired set", "Añadir par", "Afegir parell")
    WorkoutSetType.NORMAL -> lang.pick("Add sub-set", "Añadir subserie", "Afegir subsèrie")
}

fun DataExportFormatter.ExportFormat.localizedLabel(lang: AppLanguage): String = when (this) {
    DataExportFormatter.ExportFormat.JSON -> lang.pick("JSON Backup", "Copia JSON", "Còpia JSON")
    DataExportFormatter.ExportFormat.CSV -> lang.pick("CSV Spreadsheet", "Hoja CSV", "Full CSV")
}

fun DataExportFormatter.ExportFormat.localizedSubtitle(lang: AppLanguage): String = when (this) {
    DataExportFormatter.ExportFormat.JSON -> lang.pick(
        "Complete structured export of all profile, logs, meals, and workouts.",
        "Exportación completa y estructurada de tu perfil, registros, comidas y entrenamientos.",
        "Exportació completa i estructurada del teu perfil, registres, àpats i entrenaments."
    )
    DataExportFormatter.ExportFormat.CSV -> lang.pick(
        "Spreadsheet-friendly tables for Excel or Google Sheets.",
        "Tablas compatibles con Excel o Hojas de cálculo de Google.",
        "Taules compatibles amb Excel o Fulls de càlcul de Google."
    )
}

fun localizedShortDate(dateIso: String, lang: AppLanguage): String {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = parser.parse(dateIso) ?: return dateIso
        val pattern = if (lang == AppLanguage.ENGLISH) "MMM d" else "d MMM"
        SimpleDateFormat(pattern, lang.toJavaLocale()).format(date)
    }.getOrDefault(dateIso)
}

fun localizedShortDayLabel(dateIso: String, lang: AppLanguage): String {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = parser.parse(dateIso) ?: return ""
        val cal = Calendar.getInstance().apply { time = date }
        when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> SplitDayOfWeek.MON.localizedShortLabel(lang)
            Calendar.TUESDAY -> SplitDayOfWeek.TUE.localizedShortLabel(lang)
            Calendar.WEDNESDAY -> SplitDayOfWeek.WED.localizedShortLabel(lang)
            Calendar.THURSDAY -> SplitDayOfWeek.THU.localizedShortLabel(lang)
            Calendar.FRIDAY -> SplitDayOfWeek.FRI.localizedShortLabel(lang)
            Calendar.SATURDAY -> SplitDayOfWeek.SAT.localizedShortLabel(lang)
            Calendar.SUNDAY -> SplitDayOfWeek.SUN.localizedShortLabel(lang)
            else -> ""
        }
    }.getOrDefault("")
}

/**
 * Reusable language selector chips used on AuthScreen and ProfileScreen.
 */
@Composable
fun LanguageSelectorRow(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (compact) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AppLanguage.entries.forEach { lang ->
                val isSelected = lang == selectedLanguage
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectLanguage(lang) },
                    label = {
                        Text(
                            text = if (lang == AppLanguage.SPANISH_ES) "ES" else lang.shortCode,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    },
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
                    ),
                    modifier = Modifier.testTag("auth_language_${lang.shortCode.lowercase()}")
                )
            }
        }
    } else {
        LazyRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AppLanguage.entries) { lang ->
                val isSelected = lang == selectedLanguage
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectLanguage(lang) },
                    label = {
                        Text(
                            text = lang.nativeLabel,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    },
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
                    ),
                    modifier = Modifier.testTag("profile_language_${lang.shortCode.lowercase()}")
                )
            }
        }
    }
}
