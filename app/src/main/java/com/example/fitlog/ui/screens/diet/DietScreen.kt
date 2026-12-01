package com.example.fitlog.ui.screens.diet

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.fitlog.data.local.MealBlock
import com.example.fitlog.data.local.MealEntry
import com.example.fitlog.data.local.MealTemplate
import com.example.fitlog.ui.components.*
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DietScreen(viewModel: DietViewModel) {
    val state by viewModel.uiState.collectAsState()
    var activeBlockForSheet by remember { mutableStateOf<MealBlock?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DateSwitcherBar(
                selectedDate = state.selectedDate,
                onPreviousDay = { viewModel.shiftDay(-1) },
                onNextDay = { viewModel.shiftDay(1) }
            )
        }

        // Pasek szybkiego podsumowania dnia
        item {
            FitCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CompactStat("Kalorie", "${state.totalKcal}")
                    CompactStat("Białko", "${state.totalProtein}g")
                    CompactStat("Węgle", "${state.totalCarbs}g")
                    CompactStat("Tłuszcze", "${state.totalFat}g")
                }
            }
        }

        // Bloki posiłków (Śniadanie, Obiad, Kolacja, Przekąski)
        items(MealBlock.entries) { block ->
            val meals = state.mealsByBlock[block].orEmpty()
            MealBlockCard(
                block = block,
                meals = meals,
                onAddClick = { activeBlockForSheet = block },
                onDeleteMeal = { viewModel.deleteMeal(it) }
            )
        }
    }

    activeBlockForSheet?.let { block ->
        AddMealBottomSheet(
            block = block,
            templates = state.templates,
            onDismiss = { activeBlockForSheet = null },
            onQuickAddTemplate = { template ->
                viewModel.quickAddFromTemplate(block, template)
                activeBlockForSheet = null
            },
            onSaveMeal = { name, hour, minute, kcal, protein, carbs, fat, saveTemplate ->
                viewModel.addMeal(block, name, hour, minute, kcal, protein, carbs, fat, saveTemplate)
                activeBlockForSheet = null
            }
        )
    }
}

@Composable
private fun CompactStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MealBlockCard(
    block: MealBlock,
    meals: List<MealEntry>,
    onAddClick: () -> Unit,
    onDeleteMeal: (MealEntry) -> Unit
) {
    val blockKcal = meals.sumOf { it.kcal }

    FitCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = block.label,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (meals.isEmpty()) "Brak wpisów" else "$blockKcal kcal",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            FilledTonalIconButton(
                onClick = onAddClick,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Dodaj posiłek")
            }
        }

        if (meals.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            meals.forEachIndexed { idx, meal ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.AccessTime,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = meal.formattedTime(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = meal.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${meal.kcal} kcal  ·  B ${meal.proteinG}g  ·  W ${meal.carbsG}g  ·  T ${meal.fatG}g",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDeleteMeal(meal) }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Usuń posiłek",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (idx < meals.lastIndex) {
                    HorizontalDivider(color = CardBorderColor, thickness = 0.7.dp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMealBottomSheet(
    block: MealBlock,
    templates: List<MealTemplate>,
    onDismiss: () -> Unit,
    onQuickAddTemplate: (MealTemplate) -> Unit,
    onSaveMeal: (String, Int, Int, Int, Int, Int, Int, Boolean) -> Unit
) {
    val now = remember { LocalTime.now() }
    var name by remember { mutableStateOf("") }
    var hourText by remember { mutableStateOf("%02d".format(now.hour)) }
    var minuteText by remember { mutableStateOf("%02d".format(now.minute)) }
    var kcalText by remember { mutableStateOf("") }
    var proteinText by remember { mutableStateOf("") }
    var carbsText by remember { mutableStateOf("") }
    var fatText by remember { mutableStateOf("") }
    var saveAsTemplate by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Dodaj do: ${block.label}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )

            // Szybkie dodawanie z własnej bazy szablonów
            if (templates.isNotEmpty()) {
                Text(
                    text = "TWOJA BAZA POSIŁKÓW (1 KLIKNIĘCIE)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(templates) { template ->
                        AssistChip(
                            onClick = { onQuickAddTemplate(template) },
                            label = { Text("${template.name} · ${template.kcal} kcal") },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nazwa posiłku") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Automatyczna godzina z możliwością edycji
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = hourText,
                    onValueChange = { if (it.length <= 2) hourText = it.filter(Char::isDigit) },
                    label = { Text("Godzina") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Text(":", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = minuteText,
                    onValueChange = { if (it.length <= 2) minuteText = it.filter(Char::isDigit) },
                    label = { Text("Minuta") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it.filter(Char::isDigit) },
                    label = { Text("Kcal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = proteinText,
                    onValueChange = { proteinText = it.filter(Char::isDigit) },
                    label = { Text("Białko (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = carbsText,
                    onValueChange = { carbsText = it.filter(Char::isDigit) },
                    label = { Text("Węgle (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fatText,
                    onValueChange = { fatText = it.filter(Char::isDigit) },
                    label = { Text("Tłuszcze (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = saveAsTemplate, onCheckedChange = { saveAsTemplate = it })
                Text(
                    text = "Zapisz w mojej bazie posiłków na przyszłość",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Button(
                onClick = {
                    onSaveMeal(
                        name,
                        hourText.toIntOrNull() ?: now.hour,
                        minuteText.toIntOrNull() ?: now.minute,
                        kcalText.toIntOrNull() ?: 0,
                        proteinText.toIntOrNull() ?: 0,
                        carbsText.toIntOrNull() ?: 0,
                        fatText.toIntOrNull() ?: 0,
                        saveAsTemplate
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Zapisz posiłek", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}