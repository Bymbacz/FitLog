package com.example.fitlog.ui.screens.progress

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fitlog.R
import com.example.fitlog.data.local.BodyMeasurement
import com.example.fitlog.data.local.WorkoutType
import com.example.fitlog.ui.components.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ProgressScreen(
    viewModel: ProgressViewModel,
    onOpenPhotoSession: () -> Unit,
    onOpenShareSummary: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val activeTab by viewModel.activeTab.collectAsState()
    var showAddMeasurementSheet by remember { mutableStateOf(false) }
    var editingMeasurement by remember { mutableStateOf<BodyMeasurement?>(null) }

    val activeAccent = when {
        state.category == ProgressCategory.WORKOUTS && state.selectedActivityTypes.size == 1 ->
            state.selectedActivityTypes.first().accentColor()
        state.category == ProgressCategory.WORKOUTS && state.workoutMetric == WorkoutChartMetric.CALORIES ->
            MacroCarbsColor
        else -> MaterialTheme.colorScheme.primary
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Nagłówek + szybki przycisk dodania pomiaru
        item {
            ScreenTopHeader(title = stringResource(R.string.progress_title)) {
                IconButton(onClick = onOpenShareSummary) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.share_monthly_title),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                FilledTonalButton(
                    onClick = { showAddMeasurementSheet = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.progress_add_measurement), fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // 3 główne zakładki: Wykresy | Pomiary | Sylwetka
        item {
            SecondaryTabRow(
                selectedTabIndex = ProgressTopTab.entries.indexOf(activeTab),
                containerColor = MaterialTheme.colorScheme.background,
                divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.7.dp) }
            ) {
                ProgressTopTab.entries.forEach { tab ->
                    Tab(
                        selected = activeTab == tab,
                        onClick = { viewModel.setActiveTab(tab) },
                        text = {
                            Text(
                                text = stringResource(tab.labelRes),
                                fontWeight = if (activeTab == tab) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    )
                }
            }
        }

        when (activeTab) {
            ProgressTopTab.CHARTS -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ProgressCategory.entries.forEachIndexed { index, cat ->
                                SegmentedButton(
                                    selected = state.category == cat,
                                    onClick = { viewModel.setCategory(cat) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = ProgressCategory.entries.size
                                    ),
                                    label = {
                                        Text(
                                            text = cat.label,
                                            maxLines = 1,
                                            softWrap = false,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                )
                            }
                        }

                        // Pasek rozwijanych filtrów (Zakres czasu + opcjonalnie Aktywność)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TimeRangeDropdownButton(
                                selectedRange = state.timeRange,
                                onSelectRange = { viewModel.setTimeRange(it) }
                            )
                            if (state.category == ProgressCategory.WORKOUTS) {
                                ActivityFilterButton(
                                    selectedTypes = state.selectedActivityTypes,
                                    onApplyFilter = { viewModel.setActivityFilter(it) }
                                )
                            }
                        }
                    }
                }

                // Podfiltry metryk (Waga/Pas/Klatka... albo Częstotliwość/Kalorie/Progres)
                item {
                    AnimatedContent(
                        targetState = state.category,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "SubFiltersTransition"
                    ) { category ->
                        if (category == ProgressCategory.BODY) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(BodyMetric.entries) { metric ->
                                    FilterChip(
                                        selected = state.bodyMetric == metric,
                                        onClick = { viewModel.setBodyMetric(metric) },
                                        label = { Text(metric.label) },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                            }
                        } else {
                            val availableMetrics = if (state.selectedActivityTypes.size == 1) {
                                WorkoutChartMetric.entries
                            } else {
                                listOf(WorkoutChartMetric.DURATION, WorkoutChartMetric.FREQUENCY, WorkoutChartMetric.CALORIES)
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(availableMetrics) { metric ->
                                    FilterChip(
                                        selected = state.workoutMetric == metric,
                                        onClick = { viewModel.setWorkoutMetric(metric) },
                                        label = { Text(metric.label) },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Główna karta wykresu
                item {
                    FitCard {
                        SectionHeader(title = state.chartTitle)
                        Spacer(Modifier.height(8.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = state.headlineValue,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            state.deltaLabel?.let { delta ->
                                val badgeColor = if (state.isPositiveTrend) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MacroCarbsColor
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = badgeColor.copy(alpha = 0.14f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (delta.startsWith("-")) Icons.AutoMirrored.Rounded.TrendingDown else Icons.AutoMirrored.Rounded.TrendingUp,
                                            contentDescription = null,
                                            tint = badgeColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = delta,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = badgeColor,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        AnimatedContent(
                            targetState = QuadChartKey(
                                state.chartTitle,
                                state.isLineChart,
                                state.chartPoints,
                                state.trendValues,
                                state.chartUnit
                            ),
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                            label = "ChartContentTransition"
                        ) { target ->
                            if (target.isLineChart) {
                                AnimatedLineChart(
                                    points = target.points,
                                    lineColor = activeAccent,
                                    unit = target.unit,
                                    allowNegative = false,
                                    trendValues = target.trendValues.takeIf { it.isNotEmpty() }
                                )
                            } else {
                                AnimatedBarChart(
                                    points = target.points,
                                    barColor = activeAccent,
                                    unit = target.unit
                                )
                            }
                        }
                    }
                }

                if (state.category == ProgressCategory.WORKOUTS) {
                    item {
                        ActivityHeatmapCard(
                            insights = state.insights,
                            onUpdateWeeklyGoal = { viewModel.updateWeeklyWorkoutGoal(it) }
                        )
                    }
                    when (val singleSport = state.selectedActivityTypes.singleOrNull()) {
                        null -> {
                            item { DisciplineBreakdownCard(workoutsInRange = state.filteredWorkoutsInRange) }
                        }
                        WorkoutType.STRENGTH -> {
                            item { StrengthAnalyticsCard(allWorkouts = state.allWorkouts) }
                        }
                        else -> {
                            item { DisciplinePrCard(type = singleSport, allWorkouts = state.allWorkouts) }
                        }
                    }
                }
            }

            ProgressTopTab.MEASUREMENTS -> {
                item {
                    FitCard {
                        SectionHeader(title = "Aktualne pomiary")
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MeasurementMiniStat("Waga", state.latestWeight, "kg")
                            MeasurementMiniStat("Pas", state.latestWaist, "cm")
                            MeasurementMiniStat("Klatka", state.latestChest, "cm")
                            MeasurementMiniStat("Biceps", state.latestBiceps, "cm")
                            MeasurementMiniStat("Udo", state.latestThigh, "cm")
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Historia pomiarów (${state.measurementsHistory.size})",
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (state.measurementsHistory.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.MonitorWeight,
                            title = stringResource(R.string.empty_measurements_title),
                            description = stringResource(R.string.empty_measurements_desc),
                            actionLabel = stringResource(R.string.empty_measurements_cta),
                            onAction = { showAddMeasurementSheet = true }
                        )
                    }
                } else {
                    items(state.measurementsHistory.take(30), key = { it.id }) { item ->
                        MeasurementHistoryRow(
                            measurement = item,
                            onClick = { editingMeasurement = item },
                            onDelete = { viewModel.deleteMeasurement(item) }
                        )
                    }
                }
            }

            ProgressTopTab.PHYSIQUE -> {
                item {
                    PhysiqueTabContent(
                        photos = state.photos,
                        onStartPhotoSession = onOpenPhotoSession,
                        onLinkGalleryPhoto = { uri, pose -> viewModel.linkGalleryPhoto(uri, pose) },
                        onDeletePhoto = { viewModel.deletePhoto(it) }
                    )
                }
            }
        }
    }

    if (showAddMeasurementSheet || editingMeasurement != null) {
        val currentEditing = editingMeasurement
        AddMeasurementBottomSheet(
            initial = currentEditing,
            onDismiss = {
                showAddMeasurementSheet = false
                editingMeasurement = null
            },
            onSave = { dateEpochDay, weight, waist, chest, biceps, thigh ->
                viewModel.saveMeasurement(
                    existingId = currentEditing?.id ?: 0L,
                    dateEpochDay = dateEpochDay,
                    weightKg = weight,
                    waistCm = waist,
                    chestCm = chest,
                    bicepsCm = biceps,
                    thighCm = thigh
                )
                showAddMeasurementSheet = false
                editingMeasurement = null
            }
        )
    }
}

@Composable
private fun TimeRangeDropdownButton(
    selectedRange: TimeRange,
    onSelectRange: (TimeRange) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = true },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Rounded.DateRange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = selectedRange.shortLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            TimeRange.entries.forEach { range ->
                val isSelected = range == selectedRange
                DropdownMenuItem(
                    text = {
                        Text(
                            text = range.label,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        onSelectRange(range)
                        expanded = false
                    }
                )
            }
        }
    }
}

private data class QuadChartKey(
    val title: String,
    val isLineChart: Boolean,
    val points: List<ChartPoint>,
    val trendValues: List<Float>,
    val unit: String
)

@Composable
private fun MeasurementMiniStat(label: String, value: Float?, unit: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value?.let { "%.1f".format(it) } ?: "—",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "$label ($unit)",
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MeasurementHistoryRow(
    measurement: BodyMeasurement,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale("pl", "PL")) }
    val dateStr = LocalDate.ofEpochDay(measurement.dateEpochDay).format(formatter)

    val parts = buildList {
        measurement.weightKg?.let { add("Waga %.1f kg".format(it)) }
        measurement.waistCm?.let { add("Pas %.1f cm".format(it)) }
        measurement.chestCm?.let { add("Klatka %.1f cm".format(it)) }
        measurement.bicepsCm?.let { add("Biceps %.1f cm".format(it)) }
        measurement.thighCm?.let { add("Udo %.1f cm".format(it)) }
    }.joinToString("  ·  ")

    FitCard(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (measurement.source == "HEALTH_CONNECT") {
                        Icon(
                            Icons.Rounded.MonitorWeight,
                            contentDescription = "Health Connect",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = parts,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Usuń pomiar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMeasurementBottomSheet(
    initial: BodyMeasurement? = null,
    onDismiss: () -> Unit,
    onSave: (Long, Float?, Float?, Float?, Float?, Float?) -> Unit
) {
    fun Float?.toField(): String = this?.let { "%.1f".format(Locale.US, it) } ?: ""

    var selectedDate by remember(initial?.id) {
        mutableStateOf(initial?.let { LocalDate.ofEpochDay(it.dateEpochDay) } ?: LocalDate.now())
    }
    var weight by remember(initial?.id) { mutableStateOf(initial?.weightKg.toField()) }
    var waist by remember(initial?.id) { mutableStateOf(initial?.waistCm.toField()) }
    var chest by remember(initial?.id) { mutableStateOf(initial?.chestCm.toField()) }
    var biceps by remember(initial?.id) { mutableStateOf(initial?.bicepsCm.toField()) }
    var thigh by remember(initial?.id) { mutableStateOf(initial?.thighCm.toField()) }

    fun parseDecimal(s: String): Float? = s.replace(',', '.').toFloatOrNull()
    fun filterDecimal(s: String): String = s.filter { it.isDigit() || it == '.' || it == ',' }

    val hasAnyValue = listOf(weight, waist, chest, biceps, thigh).any { parseDecimal(it) != null }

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
                text = if (initial != null) stringResource(R.string.edit_measurement_title) else "Dodaj pomiar ciała",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            InlineDateField(selectedDate = selectedDate, onDateSelected = { selectedDate = it })
            Text(
                text = "Możesz wpisać samą wagę albo wybrane obwody — puste pola zostaną pominięte.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = weight,
                onValueChange = { weight = filterDecimal(it) },
                label = { Text("Masa ciała (kg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = waist,
                    onValueChange = { waist = filterDecimal(it) },
                    label = { Text("Pas (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = chest,
                    onValueChange = { chest = filterDecimal(it) },
                    label = { Text("Klatka (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = biceps,
                    onValueChange = { biceps = filterDecimal(it) },
                    label = { Text("Biceps (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = thigh,
                    onValueChange = { thigh = filterDecimal(it) },
                    label = { Text("Udo (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    onSave(
                        selectedDate.toEpochDay(),
                        parseDecimal(weight),
                        parseDecimal(waist),
                        parseDecimal(chest),
                        parseDecimal(biceps),
                        parseDecimal(thigh)
                    )
                },
                enabled = hasAnyValue,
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