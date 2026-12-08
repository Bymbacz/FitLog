package com.example.fitlog.ui.screens.diet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.fitlog.R
import com.example.fitlog.data.local.MealBlock
import com.example.fitlog.data.local.MealEntry
import com.example.fitlog.ui.components.DateSwitcherBar
import com.example.fitlog.ui.components.FitCard
import com.example.fitlog.ui.components.ScreenTopHeader

@Composable
fun DietScreen(
    viewModel: DietViewModel,
    onOpenAddMeal: (epochDay: Long, block: MealBlock) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var mealToEdit by remember { mutableStateOf<MealEntry?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenTopHeader(title = "Dieta")
        }
        item {
            DateSwitcherBar(
                selectedDate = state.selectedDate,
                onPreviousDay = { viewModel.shiftDay(-1) },
                onNextDay = { viewModel.shiftDay(1) },
                onDateSelected = { viewModel.selectDate(it) }
            )
        }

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

        items(MealBlock.entries) { block ->
            val meals = state.mealsByBlock[block].orEmpty()
            val yesterdayCount = state.yesterdayCountsByBlock[block] ?: 0
            MealBlockCard(
                block = block,
                meals = meals,
                yesterdayCount = yesterdayCount,
                onAddClick = { onOpenAddMeal(state.selectedDate.toEpochDay(), block) },
                onCopyYesterday = { viewModel.copyBlockFromYesterday(block) },
                onEditMeal = { mealToEdit = it },
                onDeleteMeal = { viewModel.deleteMeal(it) }
            )
        }
    }

    mealToEdit?.let { meal ->
        EditMealSheet(
            meal = meal,
            onDismiss = { mealToEdit = null },
            onSave = { name, hour, minute, kcal, p, c, f ->
                viewModel.updateMeal(meal, name, hour, minute, kcal, p, c, f)
                mealToEdit = null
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
    yesterdayCount: Int,
    onAddClick: () -> Unit,
    onCopyYesterday: () -> Unit,
    onEditMeal: (MealEntry) -> Unit,
    onDeleteMeal: (MealEntry) -> Unit
) {
    val blockKcal = meals.sumOf { it.kcal }
    val blockProtein = meals.sumOf { it.proteinG }
    val blockCarbs = meals.sumOf { it.carbsG }
    val blockFat = meals.sumOf { it.fatG }

    FitCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = block.label,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (meals.isEmpty()) {
                    Text(
                        text = "Brak wpisów",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "$blockKcal kcal  ·  B ${blockProtein}g · W ${blockCarbs}g · T ${blockFat}g",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (yesterdayCount > 0) {
                    TextButton(
                        onClick = onCopyYesterday,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.diet_copy_yesterday),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.diet_copy_yesterday),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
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
        }

        if (meals.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.7.dp)
            Spacer(Modifier.height(4.dp))
            meals.forEachIndexed { idx, meal ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onEditMeal(meal) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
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
                            contentDescription = stringResource(R.string.common_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (idx < meals.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.7.dp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditMealSheet(
    meal: MealEntry,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, Int, Int, Int, Int) -> Unit
) {
    val initHour = (meal.timeMinutesOfDay / 60).coerceIn(0, 23)
    val initMinute = (meal.timeMinutesOfDay % 60).coerceIn(0, 59)

    var name by remember(meal.id) { mutableStateOf(meal.name) }
    var hourText by remember(meal.id) { mutableStateOf("%02d".format(initHour)) }
    var minuteText by remember(meal.id) { mutableStateOf("%02d".format(initMinute)) }
    var kcalText by remember(meal.id) { mutableStateOf(meal.kcal.toString()) }
    var proteinText by remember(meal.id) { mutableStateOf(meal.proteinG.toString()) }
    var carbsText by remember(meal.id) { mutableStateOf(meal.carbsG.toString()) }
    var fatText by remember(meal.id) { mutableStateOf(meal.fatG.toString()) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.edit_meal_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nazwa posiłku") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = hourText,
                    onValueChange = { if (it.length <= 2) hourText = it.filter(Char::isDigit) },
                    label = { Text("Godz.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = minuteText,
                    onValueChange = { if (it.length <= 2) minuteText = it.filter(Char::isDigit) },
                    label = { Text("Min.") },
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
                    modifier = Modifier.weight(1.3f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            Button(
                onClick = {
                    onSave(
                        name,
                        hourText.toIntOrNull() ?: initHour,
                        minuteText.toIntOrNull() ?: initMinute,
                        kcalText.toIntOrNull() ?: 0,
                        proteinText.toIntOrNull() ?: 0,
                        carbsText.toIntOrNull() ?: 0,
                        fatText.toIntOrNull() ?: 0
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(stringResource(R.string.common_save), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}