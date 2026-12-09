package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.FoodCatalogItem
import com.example.model.FoodCategory
import com.example.model.MealEntry
import com.example.model.MealSlot
import com.example.model.PlanType
import com.example.ui.components.DateNavigatorBar
import com.example.ui.components.MacroProgressBar
import com.example.ui.components.TelemetryCard
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedShortLabel
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import com.example.ui.theme.LocalTelemetryColors
import com.example.viewmodel.IronMetricUiState
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DietScreen(
    state: IronMetricUiState.Ready,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToday: () -> Unit,
    onLogFoodItem: (FoodCatalogItem, Double, MealSlot, PlanType, Boolean) -> Unit,
    onToggleMealCompleted: (String, Boolean) -> Unit,
    onUpdateMealPortion: (MealEntry, Double) -> Unit,
    onDeleteMealEntry: (String) -> Unit,
    onApplyTemplateToSelectedDay: () -> Unit,
    onCreateCustomFood: (String, FoodCategory, Double, String, Int, Double, Double, Double) -> Unit,
    onDeleteCustomFood: (String) -> Unit,
    pendingOpenFoodSheet: Boolean = false,
    onConsumeOpenFoodSheet: () -> Unit = {}
) {
    var activePlanMode by remember { mutableStateOf(PlanType.DAILY) }
    var foodDbTargetSlot by remember { mutableStateOf<MealSlot?>(null) }
    var editingPortionEntry by remember { mutableStateOf<MealEntry?>(null) }
    var showCreateCustomFood by remember { mutableStateOf(false) }

    LaunchedEffect(pendingOpenFoodSheet) {
        if (pendingOpenFoodSheet) {
            activePlanMode = PlanType.DAILY
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            foodDbTargetSlot = when {
                hour < 11 -> MealSlot.BREAKFAST
                hour < 15 -> MealSlot.LUNCH
                hour < 18 -> MealSlot.SNACK
                else -> MealSlot.DINNER
            }
            onConsumeOpenFoodSheet()
        }
    }

    val lang = LocalAppLanguage.current
    val telemetry = LocalTelemetryColors.current
    val activeEntries = if (activePlanMode == PlanType.DAILY) state.selectedDayMeals else state.templateMeals

    val summaryKcal = if (activePlanMode == PlanType.DAILY) {
        state.selectedDayNutrition.consumedCalories
    } else {
        state.templateMeals.sumOf { it.calories }
    }
    val summaryProtein = if (activePlanMode == PlanType.DAILY) {
        state.selectedDayNutrition.consumedProteinG
    } else {
        state.templateMeals.sumOf { it.proteinG }
    }
    val summaryCarbs = if (activePlanMode == PlanType.DAILY) {
        state.selectedDayNutrition.consumedCarbsG
    } else {
        state.templateMeals.sumOf { it.carbsG }
    }
    val summaryFat = if (activePlanMode == PlanType.DAILY) {
        state.selectedDayNutrition.consumedFatG
    } else {
        state.templateMeals.sumOf { it.fatG }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("NUTRITION", "NUTRICIÓN", "NUTRICIÓ"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr("Diet & Food Database", "Dieta y alimentos", "Dieta i aliments"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = lang.pick(
                            en = "Editable meal plan · ${state.foodCatalog.size} searchable foods",
                            es = "Plan editable · ${state.foodCatalog.size} alimentos disponibles",
                            ca = "Pla editable · ${state.foodCatalog.size} aliments disponibles"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(10.dp))
                OutlinedButton(
                    onClick = { foodDbTargetSlot = MealSlot.LUNCH },
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_food_database_button")
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tr("Foods", "Alimentos", "Aliments"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // Daily vs Template Mode Toggle
        item {
            val segColors = SegmentedButtonDefaults.colors(
                activeContainerColor = MaterialTheme.colorScheme.primary,
                activeContentColor = MaterialTheme.colorScheme.onPrimary,
                activeBorderColor = MaterialTheme.colorScheme.primary,
                inactiveContainerColor = MaterialTheme.colorScheme.surface,
                inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = activePlanMode == PlanType.DAILY,
                    onClick = { activePlanMode = PlanType.DAILY },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = 0,
                        count = 2,
                        baseShape = RoundedCornerShape(6.dp)
                    ),
                    colors = segColors,
                    icon = {},
                    modifier = Modifier.testTag("diet_mode_daily")
                ) {
                    Text(tr("Daily Meals", "Comidas diarias", "Àpats diaris"))
                }
                SegmentedButton(
                    selected = activePlanMode == PlanType.TEMPLATE,
                    onClick = { activePlanMode = PlanType.TEMPLATE },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = 1,
                        count = 2,
                        baseShape = RoundedCornerShape(6.dp)
                    ),
                    colors = segColors,
                    icon = {},
                    modifier = Modifier.testTag("diet_mode_template")
                ) {
                    Text(tr("Meal Plan Template", "Plantilla de dieta", "Plantilla de dieta"))
                }
            }
        }

        if (activePlanMode == PlanType.DAILY) {
            item {
                DateNavigatorBar(
                    dateIso = state.selectedDateIso,
                    onPreviousDay = onPreviousDay,
                    onNextDay = onNextDay,
                    onJumpToday = onJumpToday
                )
            }
        }

        // Calorie & Macro Budget Card
        item {
            TelemetryCard(accentColor = MaterialTheme.colorScheme.primary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = if (activePlanMode == PlanType.DAILY) {
                                tr("EATEN TODAY", "CONSUMIDO HOY", "CONSUMIT AVUI")
                            } else {
                                tr("TEMPLATE TOTAL", "TOTAL DE LA PLANTILLA", "TOTAL DE LA PLANTILLA")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$summaryKcal",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "/ ${state.metabolic.targetKcal} kcal",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                    if (activePlanMode == PlanType.DAILY) {
                        val planned = state.selectedDayNutrition.plannedCalories
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = lang.pick(
                                    en = "PLANNED $planned KCAL",
                                    es = "PLAN $planned KCAL",
                                    ca = "PLANIFICAT $planned KCAL"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MacroProgressBar(
                        label = tr("Protein", "Proteína", "Proteïna"),
                        currentG = summaryProtein,
                        targetG = state.metabolic.proteinTargetG,
                        color = telemetry.protein,
                        modifier = Modifier.weight(1f)
                    )
                    MacroProgressBar(
                        label = tr("Carbs", "Carbos", "Carbs"),
                        currentG = summaryCarbs,
                        targetG = state.metabolic.carbsTargetG,
                        color = telemetry.carbs,
                        modifier = Modifier.weight(1f)
                    )
                    MacroProgressBar(
                        label = tr("Fat", "Grasas", "Greixos"),
                        currentG = summaryFat,
                        targetG = state.metabolic.fatTargetG,
                        color = telemetry.fat,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (activePlanMode == PlanType.DAILY && state.selectedDayMeals.isEmpty() && state.templateMeals.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onApplyTemplateToSelectedDay,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("apply_meal_template_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            lang.pick(
                                en = "Load My Meal Plan Template (${state.templateMeals.sumOf { it.calories }} kcal)",
                                es = "Cargar mi plantilla de dieta (${state.templateMeals.sumOf { it.calories }} kcal)",
                                ca = "Carregar la meva plantilla (${state.templateMeals.sumOf { it.calories }} kcal)"
                            )
                        )
                    }
                }
            }
        }

        // Meal Slots
        items(MealSlot.entries, key = { it.name }) { slot ->
            val slotEntries = activeEntries.filter { MealSlot.fromRaw(it.mealSlot) == slot }
            val slotKcal = slotEntries.sumOf { it.calories }
            val slotProtein = slotEntries.sumOf { it.proteinG }

            TelemetryCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = slot.localizedLabel(lang),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = lang.pick(
                                en = "$slotKcal kcal · ${slotProtein.toInt()}g protein",
                                es = "$slotKcal kcal · ${slotProtein.toInt()}g proteína",
                                ca = "$slotKcal kcal · ${slotProtein.toInt()}g proteïna"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { foodDbTargetSlot = slot },
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("add_food_${slot.name.lowercase()}")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = tr("Add Food", "Añadir", "Afegir"),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                if (slotEntries.isEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = lang.pick(
                            en = "No foods planned in ${slot.localizedShortLabel(lang).lowercase()}.",
                            es = "Sin alimentos en ${slot.localizedShortLabel(lang).lowercase()}.",
                            ca = "Sense aliments a ${slot.localizedShortLabel(lang).lowercase()}."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(4.dp))
                    slotEntries.forEachIndexed { idx, entry ->
                        if (idx > 0) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (activePlanMode == PlanType.DAILY) {
                                Checkbox(
                                    checked = entry.completed,
                                    onCheckedChange = { checked ->
                                        onToggleMealCompleted(entry.id, checked)
                                    }
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { editingPortionEntry = entry }
                                    .padding(vertical = 6.dp)
                            ) {
                                Text(
                                    text = entry.foodName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${entry.servingGrams.toInt()}g · ${entry.calories} kcal · P ${entry.proteinG.toInt()}g · C ${entry.carbsG.toInt()}g · ${lang.pick("F", "G", "G")} ${entry.fatG.toInt()}g",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { editingPortionEntry = entry }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = tr("Edit portion", "Editar ración", "Editar ració"),
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteMealEntry(entry.id) }) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = tr("Remove food", "Eliminar alimento", "Eliminar aliment"),
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Searchable Food Database Sheet
    val targetSlot = foodDbTargetSlot
    if (targetSlot != null) {
        ModalBottomSheet(
            onDismissRequest = { foodDbTargetSlot = null },
            shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            FoodDatabaseSheetContent(
                catalog = state.foodCatalog,
                initialSlot = targetSlot,
                planMode = activePlanMode,
                onLogFood = { food, grams, slot ->
                    onLogFoodItem(food, grams, slot, activePlanMode, activePlanMode == PlanType.DAILY)
                    foodDbTargetSlot = null
                },
                onOpenCreateCustom = { showCreateCustomFood = true },
                onDeleteCustomFood = onDeleteCustomFood
            )
        }
    }

    // Inline Portion Editor Dialog
    val editEntry = editingPortionEntry
    if (editEntry != null) {
        EditPortionDialog(
            entry = editEntry,
            onDismiss = { editingPortionEntry = null },
            onSave = { grams ->
                onUpdateMealPortion(editEntry, grams)
                editingPortionEntry = null
            }
        )
    }

    // Create Custom Food Dialog
    if (showCreateCustomFood) {
        CreateCustomFoodDialog(
            onDismiss = { showCreateCustomFood = false },
            onSave = { name, cat, grams, label, kcal, p, c, f ->
                onCreateCustomFood(name, cat, grams, label, kcal, p, c, f)
                showCreateCustomFood = false
            }
        )
    }
}

@Composable
private fun FoodDatabaseSheetContent(
    catalog: List<FoodCatalogItem>,
    initialSlot: MealSlot,
    planMode: PlanType,
    onLogFood: (FoodCatalogItem, Double, MealSlot) -> Unit,
    onOpenCreateCustom: () -> Unit,
    onDeleteCustomFood: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<FoodCategory?>(null) }
    var selectedSlot by remember(initialSlot) { mutableStateOf(initialSlot) }
    var selectedFood by remember { mutableStateOf<FoodCatalogItem?>(null) }
    var portionGramsText by remember { mutableStateOf("100") }

    val filteredFoods by remember(catalog, query, selectedCategory, lang) {
        derivedStateOf {
            val q = query.trim().lowercase()
            catalog.filter { item ->
                val matchesCat = selectedCategory == null || item.category == selectedCategory
                val matchesQ = q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.category.label.lowercase().contains(q) ||
                    item.category.localizedLabel(lang).lowercase().contains(q)
                matchesCat && matchesQ
            }
        }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        containerColor = MaterialTheme.colorScheme.surface,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("Food Database", "Base de alimentos", "Base d'aliments"),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = if (planMode == PlanType.DAILY) {
                        lang.pick(
                            en = "Log food to ${selectedSlot.localizedLabel(lang)}",
                            es = "Añadir a ${selectedSlot.localizedLabel(lang)}",
                            ca = "Afegir a ${selectedSlot.localizedLabel(lang)}"
                        )
                    } else {
                        tr("Add to Meal Plan Template", "Añadir a la plantilla", "Afegir a la plantilla")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onOpenCreateCustom,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("create_custom_food_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = tr("Custom Food", "Alimento propio", "Aliment propi"),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Meal slot selector row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(MealSlot.entries) { slot ->
                FilterChip(
                    selected = selectedSlot == slot,
                    onClick = { selectedSlot = slot },
                    shape = RoundedCornerShape(4.dp),
                    colors = chipColors,
                    label = { Text(slot.localizedShortLabel(lang)) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = {
                Text(
                    tr(
                        "Search chicken, oats, salmon, rice...",
                        "Buscar pollo, avena, salmón, arroz...",
                        "Cercar pollastre, civada, salmó, arròs..."
                    )
                )
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("food_search_input")
        )

        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    shape = RoundedCornerShape(4.dp),
                    colors = chipColors,
                    label = {
                        Text(
                            lang.pick(
                                en = "All (${catalog.size})",
                                es = "Todos (${catalog.size})",
                                ca = "Tots (${catalog.size})"
                            )
                        )
                    }
                )
            }
            items(FoodCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    shape = RoundedCornerShape(4.dp),
                    colors = chipColors,
                    label = { Text(cat.localizedLabel(lang)) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (selectedFood != null) {
            val food = selectedFood!!
            val grams = portionGramsText.replace(",", ".").toDoubleOrNull()?.coerceIn(1.0, 5000.0) ?: food.servingSizeG
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(food.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = lang.pick(
                                    en = "Base serving: ${food.servingLabel} (${food.caloriesPerServing} kcal)",
                                    es = "Ración base: ${food.servingLabel} (${food.caloriesPerServing} kcal)",
                                    ca = "Ració base: ${food.servingLabel} (${food.caloriesPerServing} kcal)"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { selectedFood = null }) {
                            Text(tr("Back", "Atrás", "Enrere"))
                        }
                    }

                    OutlinedTextField(
                        value = portionGramsText,
                        onValueChange = { portionGramsText = it },
                        label = { Text(tr("Portion Size (grams)", "Cantidad (gramos)", "Quantitat (grams)")) },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("food_portion_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MacroPreviewPill(tr("Calories", "Calorías", "Calories"), "${food.scaledCalories(grams)} kcal")
                        MacroPreviewPill(tr("Protein", "Proteína", "Proteïna"), String.format(Locale.US, "%.1fg", food.scaledProtein(grams)))
                        MacroPreviewPill(tr("Carbs", "Carbos", "Carbs"), String.format(Locale.US, "%.1fg", food.scaledCarbs(grams)))
                        MacroPreviewPill(tr("Fat", "Grasas", "Greixos"), String.format(Locale.US, "%.1fg", food.scaledFat(grams)))
                    }

                    Button(
                        onClick = { onLogFood(food, grams, selectedSlot) },
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("confirm_log_food_button")
                    ) {
                        Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            lang.pick(
                                en = "Log to ${selectedSlot.localizedShortLabel(lang)}",
                                es = "Añadir a ${selectedSlot.localizedShortLabel(lang)}",
                                ca = "Afegir a ${selectedSlot.localizedShortLabel(lang)}"
                            )
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filteredFoods, key = { it.id }) { food ->
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedFood = food
                            portionGramsText = food.servingSizeG.toInt().toString()
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = food.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (food.customOwned) {
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = RoundedCornerShape(3.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                    ) {
                                        Text(
                                            text = tr("CUSTOM", "PROPIO", "PROPI"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${food.servingLabel} · P ${food.proteinPerServing.toInt()}g · C ${food.carbsPerServing.toInt()}g · ${lang.pick("F", "G", "G")} ${food.fatPerServing.toInt()}g",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${food.caloriesPerServing} kcal",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (food.customOwned) {
                            IconButton(onClick = { onDeleteCustomFood(food.id) }) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = tr("Delete custom food", "Eliminar alimento propio", "Eliminar aliment propi"),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroPreviewPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun EditPortionDialog(
    entry: MealEntry,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val lang = LocalAppLanguage.current
    var gramsText by remember(entry) { mutableStateOf(entry.servingGrams.toInt().toString()) }
    val newGrams = gramsText.replace(",", ".").toDoubleOrNull()?.coerceIn(1.0, 5000.0) ?: entry.servingGrams
    val ratio = if (entry.servingGrams > 0) newGrams / entry.servingGrams else 1.0

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(8.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("Adjust Portion", "Ajustar ración", "Ajustar ració")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(entry.foodName, style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    label = { Text(tr("Serving (grams)", "Ración (gramos)", "Ració (grams)")) },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = lang.pick(
                        en = "Updated: ${(entry.calories * ratio).toInt()} kcal · P ${(entry.proteinG * ratio).toInt()}g · C ${(entry.carbsG * ratio).toInt()}g · F ${(entry.fatG * ratio).toInt()}g",
                        es = "Actualizado: ${(entry.calories * ratio).toInt()} kcal · P ${(entry.proteinG * ratio).toInt()}g · C ${(entry.carbsG * ratio).toInt()}g · G ${(entry.fatG * ratio).toInt()}g",
                        ca = "Actualitzat: ${(entry.calories * ratio).toInt()} kcal · P ${(entry.proteinG * ratio).toInt()}g · C ${(entry.carbsG * ratio).toInt()}g · G ${(entry.fatG * ratio).toInt()}g"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(newGrams) },
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(tr("Update", "Actualizar", "Actualitzar"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancel", "Cancelar", "Cancel·lar")) }
        }
    )
}

@Composable
private fun CreateCustomFoodDialog(
    onDismiss: () -> Unit,
    onSave: (String, FoodCategory, Double, String, Int, Double, Double, Double) -> Unit
) {
    val lang = LocalAppLanguage.current
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(FoodCategory.PROTEIN) }
    var gramsText by remember { mutableStateOf("100") }
    var labelText by remember { mutableStateOf("100 g") }
    var kcalText by remember { mutableStateOf("") }
    var proteinText by remember { mutableStateOf("") }
    var carbsText by remember { mutableStateOf("") }
    var fatText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        containerColor = MaterialTheme.colorScheme.surface,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(8.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("Add Custom Food", "Añadir alimento propio", "Afegir aliment propi")) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text(tr("Food Name", "Nombre del alimento", "Nom de l'aliment")) },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FoodCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            shape = RoundedCornerShape(4.dp),
                            colors = chipColors,
                            label = { Text(cat.localizedLabel(lang)) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gramsText,
                        onValueChange = { gramsText = it },
                        label = { Text(tr("Serving (g)", "Ración (g)", "Ració (g)")) },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it },
                        label = { Text(tr("Serving Label", "Etiqueta", "Etiqueta")) },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(tr("Calories (kcal)", "Calorías (kcal)", "Calories (kcal)")) },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = proteinText,
                        onValueChange = { proteinText = it },
                        label = { Text(tr("Protein (g)", "Prot. (g)", "Prot. (g)")) },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbsText,
                        onValueChange = { carbsText = it },
                        label = { Text(tr("Carbs (g)", "Carbs (g)", "Carbs (g)")) },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it },
                        label = { Text(tr("Fat (g)", "Grasas (g)", "Greix (g)")) },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val kcal = kcalText.toIntOrNull()
                    if (cleanName.isEmpty() || kcal == null) {
                        errorMsg = lang.pick(
                            en = "Please enter a food name and calories.",
                            es = "Introduce un nombre de alimento y las calorías.",
                            ca = "Introdueix un nom d'aliment i les calories."
                        )
                        return@Button
                    }
                    onSave(
                        cleanName,
                        category,
                        gramsText.replace(",", ".").toDoubleOrNull()?.coerceIn(1.0, 2000.0) ?: 100.0,
                        labelText.ifBlank { "${gramsText} g" },
                        kcal,
                        proteinText.replace(",", ".").toDoubleOrNull() ?: 0.0,
                        carbsText.replace(",", ".").toDoubleOrNull() ?: 0.0,
                        fatText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    )
                },
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(tr("Save Food", "Guardar alimento", "Desar aliment"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancel", "Cancelar", "Cancel·lar")) }
        }
    )
}
