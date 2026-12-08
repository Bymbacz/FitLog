package com.example.fitlog.ui.screens.diet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.fitlog.R
import com.example.fitlog.data.food.FoodProduct
import com.example.fitlog.data.local.MealBlock
import com.example.fitlog.data.local.MealTemplate
import com.example.fitlog.ui.components.EmptyStateCard
import com.example.fitlog.ui.components.FitCard
import com.example.fitlog.ui.components.SectionHeader
import kotlinx.coroutines.launch
import java.time.LocalTime
import kotlin.math.roundToInt

private data class PortionableFood(
    val name: String,
    val brand: String,
    val baseKcal: Int,
    val baseProtein: Float,
    val baseCarbs: Float,
    val baseFat: Float,
    val defaultServingG: Int,
    val isPer100Unit: Boolean,
    val isLiquid: Boolean,
    val allowSaveAsTemplate: Boolean,
    val initialBlocks: Set<MealBlock>
)

private enum class HouseholdUnit(
    val label: String,
    val gramsPerUnit: Float?, // null = używa defaultServingG produktu
    val solidsOnly: Boolean = false
) {
    GRAMS_OR_ML("g / ml", 1f),
    PACKAGE("Opakowanie", null),
    TEASPOON("Łyżeczka (5g)", 5f),
    TABLESPOON("Łyżka (15g)", 15f),
    HANDFUL("Garść (30g)", 30f, solidsOnly = true),
    SLICE("Kromka (35g)", 35f, solidsOnly = true),
    GLASS("Szklanka (250ml)", 250f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMealScreen(
    viewModel: AddMealViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var showCustomMealSheet by remember { mutableStateOf(false) }
    var selectedItemForPortion by remember { mutableStateOf<PortionableFood?>(null) }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var barcodeError by remember { mutableStateOf<String?>(null) }

    fun FoodProduct.toPortionable(): PortionableFood = PortionableFood(
        name = name,
        brand = brand,
        baseKcal = kcalPer100g,
        baseProtein = proteinPer100g,
        baseCarbs = carbsPer100g,
        baseFat = fatPer100g,
        defaultServingG = defaultPortionG.coerceAtLeast(1),
        isPer100Unit = true,
        isLiquid = isLiquid,
        allowSaveAsTemplate = true,
        initialBlocks = setOf(state.targetBlock)
    )

    fun MealTemplate.toPortionable(): PortionableFood = PortionableFood(
        name = name,
        brand = brand,
        baseKcal = kcal,
        baseProtein = proteinG.toFloat(),
        baseCarbs = carbsG.toFloat(),
        baseFat = fatG.toFloat(),
        defaultServingG = defaultServingG.coerceAtLeast(1),
        isPer100Unit = isPer100Unit,
        isLiquid = isLiquid,
        allowSaveAsTemplate = false,
        initialBlocks = allowedBlocks
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = {
                    Text(
                        text = state.targetBlock.label,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
                actions = {
                    IconButton(onClick = { barcodeError = null; showBarcodeScanner = true }) {
                        Icon(
                            Icons.Rounded.QrCodeScanner,
                            contentDescription = stringResource(R.string.barcode_scan_btn),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilledTonalButton(
                        onClick = { showCustomMealSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Własny", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.setQuery(it) },
                placeholder = {
                    Text(
                        if (state.activeTab == MealSourceTab.ONLINE_PL) {
                            "Np. serek wiejski piątnica, skyr..."
                        } else {
                            stringResource(R.string.diet_search_placeholder_local)
                        }
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Wyczyść")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        if (state.activeTab == MealSourceTab.ONLINE_PL) {
                            viewModel.searchOnlineNow()
                        }
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            )

            barcodeError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                MealSourceTab.entries.forEachIndexed { idx, tab ->
                    SegmentedButton(
                        selected = state.activeTab == tab,
                        onClick = { viewModel.setTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(idx, MealSourceTab.entries.size),
                        label = { Text(tab.label, maxLines = 1, softWrap = false) }
                    )
                }
            }

            if (state.activeTab != MealSourceTab.ONLINE_PL) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MealBlock.entries) { block ->
                        FilterChip(
                            selected = state.activeBlockFilter == block,
                            onClick = { viewModel.toggleBlockFilter(block) },
                            label = { Text(block.label) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            when (state.activeTab) {
                MealSourceTab.MY_TEMPLATES -> {
                    MyTemplatesList(
                        state = state,
                        onSelectTemplate = { selectedItemForPortion = it.toPortionable() },
                        onDeleteTemplate = { viewModel.deleteTemplate(it) },
                        onCreateCustom = { showCustomMealSheet = true },
                        onSwitchToOnline = { viewModel.setTab(MealSourceTab.ONLINE_PL)}
                    )
                }
                MealSourceTab.ONLINE_PL -> {
                    OnlineSearchSection(
                        state = state,
                        onSearchClick = { viewModel.searchOnlineNow() },
                        onSelectProduct = { selectedItemForPortion = it.toPortionable() }
                    )
                }
            }
        }
    }

    selectedItemForPortion?.let { item ->
        PortionCalculatorSheet(
            item = item,
            targetBlock = state.targetBlock,
            onDismiss = { selectedItemForPortion = null },
            onSave = { entryName, hour, minute, kcal, p, c, f, templateToSave, liquidMl ->
                selectedItemForPortion = null
                viewModel.saveMealWithExtras(
                    entryName = entryName,
                    hour = hour,
                    minute = minute,
                    kcal = kcal,
                    proteinG = p,
                    carbsG = c,
                    fatG = f,
                    templateToSave = templateToSave,
                    liquidVolumeMl = liquidMl,
                    onDone = onBack
                )
            }
        )
    }

    if (showCustomMealSheet) {
        CustomMealBottomSheet(
            initialBlock = state.targetBlock,
            onDismiss = { showCustomMealSheet = false },
            onSave = { entryName, hour, minute, kcal, p, c, f, templateToSave, liquidMl ->
                showCustomMealSheet = false
                viewModel.saveMealWithExtras(
                    entryName = entryName,
                    hour = hour,
                    minute = minute,
                    kcal = kcal,
                    proteinG = p,
                    carbsG = c,
                    fatG = f,
                    templateToSave = templateToSave,
                    liquidVolumeMl = liquidMl,
                    onDone = onBack
                )
            }
        )
    }

    if (showBarcodeScanner) {
        val notFoundTpl = stringResource(R.string.barcode_not_found)
        BarcodeScannerDialog(
            onDismiss = { showBarcodeScanner = false },
            onBarcodeDetected = { code ->
                showBarcodeScanner = false
                viewModel.lookupBarcode(
                    barcode = code,
                    onFound = { product -> selectedItemForPortion = product.toPortionable() },
                    onNotFound = { missingCode -> barcodeError = notFoundTpl.format(missingCode) }
                )
            }
        )
    }
}

@Composable
private fun MyTemplatesList(
    state: AddMealUiState,
    onSelectTemplate: (MealTemplate) -> Unit,
    onDeleteTemplate: (MealTemplate) -> Unit,
    onCreateCustom: () -> Unit,
    onSwitchToOnline: () -> Unit
) {
    if (state.matchingTemplates.isEmpty() && state.otherTemplates.isEmpty()) {
        EmptyStateCard(
            icon = Icons.Rounded.RestaurantMenu,
            title = stringResource(R.string.empty_my_base_title),
            description = stringResource(R.string.empty_my_base_desc),
            actionLabel = stringResource(R.string.empty_my_base_cta_custom),
            onAction = onCreateCustom,
            secondaryActionLabel = stringResource(R.string.empty_my_base_cta_online),
            onSecondaryAction = onSwitchToOnline
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (state.matchingTemplates.isNotEmpty()) {
            item {
                val heading = state.activeBlockFilter?.let { "Pasujące do: ${it.label}" } ?: "Wszystkie w Twojej bazie"
                SectionHeader(title = "$heading (${state.matchingTemplates.size})")
            }
            items(state.matchingTemplates, key = { "m_${it.id}" }) { template ->
                TemplateListCard(
                    template = template,
                    onClick = { onSelectTemplate(template) },
                    onDelete = { onDeleteTemplate(template) }
                )
            }
        }

        if (state.otherTemplates.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                SectionHeader(title = "Pozostałe posiłki (${state.otherTemplates.size})")
            }
            items(state.otherTemplates, key = { "o_${it.id}" }) { template ->
                TemplateListCard(
                    template = template,
                    onClick = { onSelectTemplate(template) },
                    onDelete = { onDeleteTemplate(template) }
                )
            }
        }
    }
}

@Composable
private fun TemplateListCard(
    template: MealTemplate,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val unitSuffix = if (template.isLiquid) "ml" else "g"
    val baseTag = if (template.isPer100Unit) "100$unitSuffix" else "1 porcja"
    val servingInfo = if (template.isPer100Unit && template.defaultServingG != 100) {
        " · opak. ${template.defaultServingG}$unitSuffix"
    } else ""
    val metaLine = buildList {
        if (template.brand.isNotBlank()) add(template.brand)
        val blocks = template.allowedBlocks.joinToString(", ") { it.label }
        if (blocks.isNotBlank()) add(blocks)
    }.joinToString(" · ")

    FitCard(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = template.name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$baseTag: ${template.kcal} kcal · B ${template.proteinG}g · W ${template.carbsG}g · T ${template.fatG}g$servingInfo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (metaLine.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.common_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun OnlineSearchSection(
    state: AddMealUiState,
    onSearchClick: () -> Unit,
    onSelectProduct: (FoodProduct) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onSearchClick,
            enabled = state.searchQuery.trim().length >= 2 && !state.isSearchingOnline,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Szukaj w bazie Open Food Facts PL", fontWeight = FontWeight.SemiBold)
        }

        when {
            state.isSearchingOnline -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            state.onlineError != null -> {
                FitCard {
                    Text(
                        text = "Nie udało się pobrać wyników: ${state.onlineError}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            !state.hasSearchedOnline -> {
                FitCard {
                    Text(
                        text = "Wpisz nazwę polskiego produktu lub producenta (np. „serek wiejski piątnica”, „skyr pilos”) i kliknij Szukaj.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Baza jest odpytywana wyłącznie online — nie zajmuje pamięci w telefonie.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            state.onlineResults.isEmpty() -> {
                FitCard {
                    Text(
                        text = "Brak wyników dla „${state.searchQuery}”. Spróbuj krótszej nazwy.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.onlineResults, key = { it.id }) { product ->
                        FoodProductRowCard(product = product, onClick = { onSelectProduct(product) })
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodProductRowCard(
    product: FoodProduct,
    onClick: () -> Unit
) {
    val unitSuffix = if (product.isLiquid) "ml" else "g"
    FitCard(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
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
                    text = product.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (product.brand.isNotBlank()) {
                    Text(
                        text = product.brand,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "100$unitSuffix: ${product.kcalPer100g} kcal · B ${product.proteinPer100g.toInt()}g · W ${product.carbsPer100g.toInt()}g · T ${product.fatPer100g.toInt()}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Icon(
                Icons.Rounded.AddCircleOutline,
                contentDescription = "Wybierz",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PortionCalculatorSheet(
    item: PortionableFood,
    targetBlock: MealBlock,
    onDismiss: () -> Unit,
    onSave: (
        entryName: String,
        hour: Int,
        minute: Int,
        kcal: Int,
        proteinG: Int,
        carbsG: Int,
        fatG: Int,
        templateToSave: MealTemplate?,
        liquidVolumeMl: Int
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val now = remember { LocalTime.now() }
    val unitSuffix = if (item.isLiquid) "ml" else "g"

    val availableUnits = remember(item) {
        HouseholdUnit.entries.filter { u ->
            (!u.solidsOnly || !item.isLiquid) &&
                    (u != HouseholdUnit.PACKAGE || item.defaultServingG != 100)
        }
    }

    val initialUnit = remember(item) {
        if (item.isPer100Unit && item.defaultServingG != 100) HouseholdUnit.PACKAGE else HouseholdUnit.GRAMS_OR_ML
    }

    var selectedUnit by remember(item) { mutableStateOf(initialUnit) }
    var quantityText by remember(item) {
        mutableStateOf(
            when {
                !item.isPer100Unit -> "1"
                initialUnit == HouseholdUnit.PACKAGE -> "1"
                else -> item.defaultServingG.toString()
            }
        )
    }
    var hourText by remember { mutableStateOf("%02d".format(now.hour)) }
    var minuteText by remember { mutableStateOf("%02d".format(now.minute)) }
    var includeInFluids by remember(item) { mutableStateOf(item.isLiquid) }
    var saveAsTemplate by remember { mutableStateOf(false) }
    var selectedBlocks by remember { mutableStateOf(item.initialBlocks.ifEmpty { setOf(targetBlock) }) }

    val parsedQty = (quantityText.replace(',', '.').toFloatOrNull() ?: 0f).coerceAtLeast(0f)

    // Przeliczanie na gramy/ml lub mnożnik porcji
    val totalGramsOrMl: Int = if (item.isPer100Unit) {
        val unitWeight = selectedUnit.gramsPerUnit ?: item.defaultServingG.toFloat()
        (parsedQty * unitWeight).roundToInt().coerceAtLeast(0)
    } else {
        (parsedQty * item.defaultServingG).roundToInt().coerceAtLeast(0)
    }

    val scaleFactor: Float = if (item.isPer100Unit) totalGramsOrMl / 100f else parsedQty
    val calcKcal = (item.baseKcal * scaleFactor).roundToInt().coerceAtLeast(0)
    val calcProtein = (item.baseProtein * scaleFactor).roundToInt().coerceAtLeast(0)
    val calcCarbs = (item.baseCarbs * scaleFactor).roundToInt().coerceAtLeast(0)
    val calcFat = (item.baseFat * scaleFactor).roundToInt().coerceAtLeast(0)

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(item.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                if (item.brand.isNotBlank()) {
                    Text(item.brand, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Podgląd makro na żywo
            FitCard(contentPadding = PaddingValues(12.dp)) {
                val amountBadge = if (item.isPer100Unit) "$totalGramsOrMl $unitSuffix" else "${quantityText.ifBlank { "0" }} porcji"
                Text(
                    text = "$amountBadge  →  $calcKcal kcal  ·  B ${calcProtein}g  ·  W ${calcCarbs}g  ·  T ${calcFat}g",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (item.isPer100Unit) {
                Text(
                    text = stringResource(R.string.diet_unit_label).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableUnits) { unit ->
                        val chipText = when (unit) {
                            HouseholdUnit.GRAMS_OR_ML -> unitSuffix
                            HouseholdUnit.PACKAGE -> "Opak. (${item.defaultServingG}$unitSuffix)"
                            else -> unit.label
                        }
                        FilterChip(
                            selected = selectedUnit == unit,
                            onClick = {
                                selectedUnit = unit
                                quantityText = if (unit == HouseholdUnit.GRAMS_OR_ML) {
                                    item.defaultServingG.toString()
                                } else {
                                    "1"
                                }
                            },
                            label = { Text(chipText) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            // Szybkie mnożniki lub szybkie gramatury
            val quickValues = if (!item.isPer100Unit || selectedUnit != HouseholdUnit.GRAMS_OR_ML) {
                listOf("0.5" to "0.5×", "1" to "1×", "1.5" to "1.5×", "2" to "2×")
            } else {
                listOf("50" to "50$unitSuffix", "100" to "100$unitSuffix", "150" to "150$unitSuffix", "200" to "200$unitSuffix", "250" to "250$unitSuffix")
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickValues) { (rawVal, chipLabel) ->
                    AssistChip(
                        onClick = { quantityText = rawVal },
                        label = { Text(chipLabel) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                val qtyLabel = when {
                    !item.isPer100Unit -> stringResource(R.string.diet_servings_label)
                    selectedUnit == HouseholdUnit.GRAMS_OR_ML -> stringResource(if (item.isLiquid) R.string.diet_ml_label else R.string.diet_grams_label)
                    else -> stringResource(R.string.diet_quantity_label)
                }
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { s -> quantityText = s.filter { it.isDigit() || it == '.' || it == ',' } },
                    label = { Text(qtyLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = hourText,
                    onValueChange = { if (it.length <= 2) hourText = it.filter(Char::isDigit) },
                    label = { Text("Godz.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
                OutlinedTextField(
                    value = minuteText,
                    onValueChange = { if (it.length <= 2) minuteText = it.filter(Char::isDigit) },
                    label = { Text("Min.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
            }

            if (totalGramsOrMl > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { includeInFluids = !includeInFluids }
                ) {
                    Checkbox(checked = includeInFluids, onCheckedChange = { includeInFluids = it })
                    Text(
                        text = stringResource(R.string.diet_include_fluids, totalGramsOrMl),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (item.allowSaveAsTemplate) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { saveAsTemplate = !saveAsTemplate }
                ) {
                    Checkbox(checked = saveAsTemplate, onCheckedChange = { saveAsTemplate = it })
                    Text(stringResource(R.string.diet_save_base_100), style = MaterialTheme.typography.bodyMedium)
                }

                if (saveAsTemplate) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MealBlock.entries) { block ->
                            val checked = selectedBlocks.contains(block)
                            FilterChip(
                                selected = checked,
                                onClick = {
                                    selectedBlocks = if (checked && selectedBlocks.size > 1) {
                                        selectedBlocks - block
                                    } else {
                                        selectedBlocks + block
                                    }
                                },
                                label = { Text(block.label) },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val h = hourText.toIntOrNull() ?: now.hour
                    val m = minuteText.toIntOrNull() ?: now.minute
                    val brandPrefix = if (item.brand.isNotBlank()) " (${item.brand})" else ""
                    val amountSuffix = if (item.isPer100Unit) " · $totalGramsOrMl$unitSuffix" else if (parsedQty != 1f) " · ${quantityText}×" else ""
                    val entryLabel = "${item.name}$brandPrefix$amountSuffix"

                    val tpl = if (item.allowSaveAsTemplate && saveAsTemplate) {
                        val rememberedServing = if (selectedUnit == HouseholdUnit.PACKAGE) {
                            item.defaultServingG
                        } else {
                            totalGramsOrMl.coerceAtLeast(1)
                        }
                        MealTemplate(
                            name = item.name,
                            brand = item.brand,
                            kcal = item.baseKcal,
                            proteinG = item.baseProtein.roundToInt(),
                            carbsG = item.baseCarbs.roundToInt(),
                            fatG = item.baseFat.roundToInt(),
                            defaultServingG = rememberedServing,
                            isPer100Unit = true,
                            isLiquid = item.isLiquid || includeInFluids,
                            allowedBlocks = selectedBlocks.ifEmpty { setOf(targetBlock) }
                        )
                    } else null

                    val fluidMl = if (includeInFluids) totalGramsOrMl else 0

                    scope.launch {
                        sheetState.hide()
                        onSave(entryLabel, h, m, calcKcal, calcProtein, calcCarbs, calcFat, tpl, fluidMl)
                    }
                },
                enabled = scaleFactor > 0f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Dodaj do ${targetBlock.label}", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomMealBottomSheet(
    initialBlock: MealBlock,
    onDismiss: () -> Unit,
    onSave: (
        entryName: String,
        hour: Int,
        minute: Int,
        kcal: Int,
        proteinG: Int,
        carbsG: Int,
        fatG: Int,
        templateToSave: MealTemplate?,
        liquidVolumeMl: Int
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val now = remember { LocalTime.now() }

    var isPer100Mode by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var packageSizeText by remember { mutableStateOf("100") }
    var eatenNowText by remember { mutableStateOf("100") }
    var eatenManuallyEdited by remember { mutableStateOf(false) }

    var hourText by remember { mutableStateOf("%02d".format(now.hour)) }
    var minuteText by remember { mutableStateOf("%02d".format(now.minute)) }
    var kcalText by remember { mutableStateOf("") }
    var proteinText by remember { mutableStateOf("") }
    var carbsText by remember { mutableStateOf("") }
    var fatText by remember { mutableStateOf("") }
    var isLiquid by remember { mutableStateOf(false) }
    var saveAsTemplate by remember { mutableStateOf(true) }
    var selectedBlocks by remember { mutableStateOf(setOf(initialBlock)) }

    val baseKcal = kcalText.toIntOrNull() ?: 0
    val baseP = proteinText.toIntOrNull() ?: 0
    val baseC = carbsText.toIntOrNull() ?: 0
    val baseF = fatText.toIntOrNull() ?: 0
    val pkgSize = (packageSizeText.toIntOrNull() ?: 100).coerceAtLeast(1)
    val eatenAmt = (eatenNowText.toIntOrNull() ?: 0).coerceAtLeast(0)

    val scale = if (isPer100Mode) eatenAmt / 100f else 1f
    val finalKcal = (baseKcal * scale).roundToInt()
    val finalP = (baseP * scale).roundToInt()
    val finalC = (baseC * scale).roundToInt()
    val finalF = (baseF * scale).roundToInt()

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Nowy własny posiłek / produkt", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))

            // Tryb: Produkt na 100g/ml vs Gotowe danie (1 porcja)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val modes = listOf(
                    true to stringResource(R.string.diet_mode_per_100),
                    false to stringResource(R.string.diet_mode_per_serving)
                )
                modes.forEachIndexed { idx, (per100, label) ->
                    SegmentedButton(
                        selected = isPer100Mode == per100,
                        onClick = { isPer100Mode = per100 },
                        shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                        label = { Text(label, maxLines = 1, softWrap = false) }
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(if (isPer100Mode) "Nazwa (np. Skyr naturalny, Mleko 2%)" else "Nazwa dania (np. Jajecznica z 3 jaj)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = brand,
                onValueChange = { brand = it },
                label = { Text(stringResource(R.string.diet_brand_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it.filter(Char::isDigit) },
                    label = { Text(if (isPer100Mode) "Kcal / 100" else "Kcal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = hourText,
                    onValueChange = { if (it.length <= 2) hourText = it.filter(Char::isDigit) },
                    label = { Text("Godz.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
                OutlinedTextField(
                    value = minuteText,
                    onValueChange = { if (it.length <= 2) minuteText = it.filter(Char::isDigit) },
                    label = { Text("Min.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = proteinText,
                    onValueChange = { proteinText = it.filter(Char::isDigit) },
                    label = { Text(if (isPer100Mode) "B / 100" else "Białko (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = carbsText,
                    onValueChange = { carbsText = it.filter(Char::isDigit) },
                    label = { Text(if (isPer100Mode) "W / 100" else "Węgle (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fatText,
                    onValueChange = { fatText = it.filter(Char::isDigit) },
                    label = { Text(if (isPer100Mode) "T / 100" else "Tłuszcze (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            if (isPer100Mode) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = packageSizeText,
                        onValueChange = {
                            val clean = it.filter(Char::isDigit)
                            packageSizeText = clean
                            if (!eatenManuallyEdited) eatenNowText = clean
                        },
                        label = { Text(stringResource(R.string.diet_package_weight_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = eatenNowText,
                        onValueChange = {
                            eatenManuallyEdited = true
                            eatenNowText = it.filter(Char::isDigit)
                        },
                        label = { Text(stringResource(R.string.diet_eaten_now_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (eatenAmt > 0 && baseKcal > 0) {
                    val unitSuffix = if (isLiquid) "ml" else "g"
                    FitCard(contentPadding = PaddingValues(12.dp)) {
                        Text(
                            text = "Teraz ($eatenAmt$unitSuffix): $finalKcal kcal · B ${finalP}g · W ${finalC}g · T ${finalF}g",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { isLiquid = !isLiquid }
            ) {
                Checkbox(checked = isLiquid, onCheckedChange = { isLiquid = it })
                Text(stringResource(R.string.diet_is_liquid_label), style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { saveAsTemplate = !saveAsTemplate }
            ) {
                Checkbox(checked = saveAsTemplate, onCheckedChange = { saveAsTemplate = it })
                Text("Zapisz w Mojej bazie posiłków", style = MaterialTheme.typography.bodyMedium)
            }

            if (saveAsTemplate) {
                Text(
                    text = "PASUJE DO KATEGORII:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MealBlock.entries) { block ->
                        val checked = selectedBlocks.contains(block)
                        FilterChip(
                            selected = checked,
                            onClick = {
                                selectedBlocks = if (checked && selectedBlocks.size > 1) {
                                    selectedBlocks - block
                                } else {
                                    selectedBlocks + block
                                }
                            },
                            label = { Text(block.label) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val h = hourText.toIntOrNull() ?: now.hour
                    val m = minuteText.toIntOrNull() ?: now.minute
                    val unitSuffix = if (isLiquid) "ml" else "g"
                    val brandSuffix = if (brand.isNotBlank()) " (${brand.trim()})" else ""
                    val amountSuffix = if (isPer100Mode) " · $eatenAmt$unitSuffix" else ""
                    val entryLabel = "${name.trim()}$brandSuffix$amountSuffix"

                    val tpl = if (saveAsTemplate) {
                        MealTemplate(
                            name = name.trim(),
                            brand = brand.trim(),
                            kcal = baseKcal,
                            proteinG = baseP,
                            carbsG = baseC,
                            fatG = baseF,
                            defaultServingG = if (isPer100Mode) pkgSize else 100,
                            isPer100Unit = isPer100Mode,
                            isLiquid = isLiquid,
                            allowedBlocks = selectedBlocks.ifEmpty { setOf(initialBlock) }
                        )
                    } else null

                    val fluidMl = if (isLiquid) (if (isPer100Mode) eatenAmt else pkgSize) else 0

                    scope.launch {
                        sheetState.hide()
                        onSave(entryLabel, h, m, finalKcal, finalP, finalC, finalF, tpl, fluidMl)
                    }
                },
                enabled = name.isNotBlank() && (!isPer100Mode || eatenAmt > 0),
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