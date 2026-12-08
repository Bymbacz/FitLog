package com.example.fitlog.ui.screens.progress

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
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
import com.example.fitlog.ui.components.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class ProgressTopTab(@StringRes val labelRes: Int) {
    CHARTS(R.string.progress_tab_charts),
    MEASUREMENTS(R.string.progress_tab_measurements),
    PHYSIQUE(R.string.progress_tab_physique)
}

@Composable
fun ProgressScreen(
    viewModel: ProgressViewModel,
    onOpenPhotoSession: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var activeTab by remember { mutableStateOf(ProgressTopTab.CHARTS) }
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.progress_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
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
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ProgressTopTab.entries.forEachIndexed { idx, tab ->
                    SegmentedButton(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(idx, ProgressTopTab.entries.size),
                        label = { Text(stringResource(tab.labelRes), maxLines = 1, softWrap = false) }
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ZAKRES CZASU",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TimeRange.entries.forEach { range ->
                                    FilterChip(
                                        selected = state.timeRange == range,
                                        onClick = { viewModel.setTimeRange(range) },
                                        label = {
                                            Text(
                                                text = range.label.replace(" dni", "d"),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    AnimatedContent(
                        targetState = state.category,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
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
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ActivityFilterButton(
                                    selectedTypes = state.selectedActivityTypes,
                                    onApplyFilter = { viewModel.setActivityFilter(it) }
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(WorkoutChartMetric.entries) { metric ->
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
                }

                item {
                    FitCard {
                        SectionHeader(title = state.chartTitle)
                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.headlineValue,
                                fontSize = 26.sp,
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
                                            imageVector = if (delta.startsWith("-")) Icons.Rounded.TrendingDown else Icons.Rounded.TrendingUp,
                                            contentDescription = null,
                                            tint = badgeColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = delta,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = badgeColor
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
                                state.chartUnit
                            ),
                            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                            label = "ChartContentTransition"
                        ) { target ->
                            if (target.isLineChart) {
                                AnimatedLineChart(
                                    points = target.points,
                                    lineColor = activeAccent,
                                    unit = target.unit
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
                        StrengthAnalyticsCard(allWorkouts = state.allWorkouts)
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
                        FitCard {
                            Text(
                                text = "Brak zapisanych pomiarów ciała.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Kliknij „+ Pomiar” w prawym górnym rogu, aby zapisać dzisiejszą wagę lub obwody.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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

private data class QuadChartKey(
    val title: String,
    val isLineChart: Boolean,
    val points: List<ChartPoint>,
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
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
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