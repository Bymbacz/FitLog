package com.example.fitlog.ui.screens.diet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.fitlog.data.food.FoodProduct
import com.example.fitlog.data.local.MealBlock
import com.example.fitlog.data.local.MealTemplate
import com.example.fitlog.ui.components.FitCard
import com.example.fitlog.ui.components.SectionHeader
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMealScreen(
    viewModel: AddMealViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var showCustomMealSheet by remember { mutableStateOf(false) }
    var selectedProductForPortion by remember { mutableStateOf<FoodProduct?>(null) }
    var selectedTemplateToConfirm by remember { mutableStateOf<MealTemplate?>(null) }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var barcodeError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Dodaj: ${state.targetBlock.label}",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Wróć")
                    }
                },
                actions = {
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
                        Text("Własny", fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(onClick = { barcodeError = null; showBarcodeScanner = true }) {
                        Icon(
                            Icons.Rounded.QrCodeScanner,
                            contentDescription = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.barcode_scan_btn),
                            tint = MaterialTheme.colorScheme.primary
                        )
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
            // 1. Wyszukiwarka na górze
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.setQuery(it) },
                placeholder = {
                    Text(
                        if (state.activeTab == MealSourceTab.ONLINE_PL) {
                            "Np. serek wiejski piątnica, skyr..."
                        } else {
                            "Szukaj posiłku lub produktu..."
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

            // 2. Przełącznik źródła: Moja baza | Produkty PL | Online PL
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

            // 3. Filtry 4 kategorii (dla Mojej bazy i Startera PL)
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

            // 4. Lista wyników zależna od aktywnej zakładki
            when (state.activeTab) {
                MealSourceTab.MY_TEMPLATES -> {
                    MyTemplatesList(
                        state = state,
                        onSelectTemplate = { selectedTemplateToConfirm = it },
                        onDeleteTemplate = { viewModel.deleteTemplate(it) },
                        onCreateCustom = { showCustomMealSheet = true }
                    )
                }
                MealSourceTab.POLISH_STARTER -> {
                    StarterProductsList(
                        state = state,
                        onSelectProduct = { selectedProductForPortion = it }
                    )
                }
                MealSourceTab.ONLINE_PL -> {
                    OnlineSearchSection(
                        state = state,
                        onSearchClick = { viewModel.searchOnlineNow() },
                        onSelectProduct = { selectedProductForPortion = it }
                    )
                }
            }
        }
    }

    // Potwierdzenie dodania z Mojej bazy (z edycją godziny)
    selectedTemplateToConfirm?.let { template ->
        QuickConfirmTemplateSheet(
            template = template,
            targetBlock = state.targetBlock,
            onDismiss = { selectedTemplateToConfirm = null },
            onConfirm = { hour, minute ->
                viewModel.saveMealEntry(
                    name = template.name,
                    hour = hour,
                    minute = minute,
                    kcal = template.kcal,
                    proteinG = template.proteinG,
                    carbsG = template.carbsG,
                    fatG = template.fatG,
                    saveAsTemplate = false,
                    templateBlocks = template.allowedBlocks,
                    onDone = onBack
                )
            }
        )
    }

    // Wybór gramatury dla produktu z bazy PL / Open Food Facts PL
    selectedProductForPortion?.let { product ->
        ProductPortionSheet(
            product = product,
            targetBlock = state.targetBlock,
            onDismiss = { selectedProductForPortion = null },
            onSave = { grams, hour, minute, saveTemplate, blocks ->
                val label = "${product.name} (${grams}g)"
                viewModel.saveMealEntry(
                    name = label,
                    hour = hour,
                    minute = minute,
                    kcal = product.scaledKcal(grams),
                    proteinG = product.scaledProtein(grams),
                    carbsG = product.scaledCarbs(grams),
                    fatG = product.scaledFat(grams),
                    saveAsTemplate = saveTemplate,
                    templateBlocks = blocks,
                    onDone = onBack
                )
            }
        )
    }

    // Ręczne dodawanie własnego posiłku z wyborem pasujących kategorii
    if (showCustomMealSheet) {
        CustomMealBottomSheet(
            initialBlock = state.targetBlock,
            onDismiss = { showCustomMealSheet = false },
            onSave = { name, hour, minute, kcal, p, c, f, saveTemplate, blocks ->
                viewModel.saveMealEntry(name, hour, minute, kcal, p, c, f, saveTemplate, blocks, onBack)
            }
        )
    }

    if (showBarcodeScanner) {
        val notFoundTpl = androidx.compose.ui.res.stringResource(com.example.fitlog.R.string.barcode_not_found)
        BarcodeScannerDialog(
            onDismiss = { showBarcodeScanner = false },
            onBarcodeDetected = { code ->
                showBarcodeScanner = false
                viewModel.lookupBarcode(
                    barcode = code,
                    onFound = { product -> selectedProductForPortion = product },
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
    onCreateCustom: () -> Unit
) {
    if (state.matchingTemplates.isEmpty() && state.otherTemplates.isEmpty()) {
        FitCard {
            Text(
                text = "Twoja baza posiłków jest jeszcze pusta.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Dodaj własne danie albo wybierz produkt z zakładki „Produkty PL” / „Online PL” i zapisz go jako szablon.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            FilledTonalButton(onClick = onCreateCustom, shape = RoundedCornerShape(12.dp)) {
                Text("+ Utwórz pierwszy posiłek")
            }
        }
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
    val tags = template.allowedBlocks.joinToString(" · ") { it.label }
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
                    text = "${template.kcal} kcal  ·  B ${template.proteinG}g  ·  W ${template.carbsG}g  ·  T ${template.fatG}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (tags.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tags,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Usuń szablon",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StarterProductsList(
    state: AddMealUiState,
    onSelectProduct: (FoodProduct) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (state.matchingStarterProducts.isNotEmpty()) {
            item {
                val title = state.activeBlockFilter?.let { "Polecane na: ${it.label}" } ?: "Polskie produkty (offline)"
                SectionHeader(title = "$title (${state.matchingStarterProducts.size})")
            }
            items(state.matchingStarterProducts, key = { it.id }) { product ->
                FoodProductRowCard(product = product, onClick = { onSelectProduct(product) })
            }
        }

        if (state.otherStarterProducts.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                SectionHeader(title = "Pozostałe produkty (${state.otherStarterProducts.size})")
            }
            items(state.otherStarterProducts, key = { "other_${it.id}" }) { product ->
                FoodProductRowCard(product = product, onClick = { onSelectProduct(product) })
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
                        text = "Wpisz nazwę polskiego produktu (np. „serek wiejski piątnica”, „skyr pilos”, „chleb żytni”) i kliknij Szukaj.",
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
                    text = "100g: ${product.kcalPer100g} kcal · B ${product.proteinPer100g.toInt()}g · W ${product.carbsPer100g.toInt()}g · T ${product.fatPer100g.toInt()}g",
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
private fun QuickConfirmTemplateSheet(
    template: MealTemplate,
    targetBlock: MealBlock,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val now = remember { LocalTime.now() }
    var hourText by remember { mutableStateOf("%02d".format(now.hour)) }
    var minuteText by remember { mutableStateOf("%02d".format(now.minute)) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(template.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            Text(
                text = "${targetBlock.label} · ${template.kcal} kcal (B ${template.proteinG}g / W ${template.carbsG}g / T ${template.fatG}g)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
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
            }
            Button(
                onClick = {
                    onConfirm(hourText.toIntOrNull() ?: now.hour, minuteText.toIntOrNull() ?: now.minute)
                },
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
private fun ProductPortionSheet(
    product: FoodProduct,
    targetBlock: MealBlock,
    onDismiss: () -> Unit,
    onSave: (Int, Int, Int, Boolean, Set<MealBlock>) -> Unit
) {
    val now = remember { LocalTime.now() }
    var gramsText by remember { mutableStateOf(product.defaultPortionG.toString()) }
    var hourText by remember { mutableStateOf("%02d".format(now.hour)) }
    var minuteText by remember { mutableStateOf("%02d".format(now.minute)) }
    var saveAsTemplate by remember { mutableStateOf(false) }
    var selectedBlocks by remember { mutableStateOf(setOf(targetBlock)) }

    val grams = (gramsText.toIntOrNull() ?: 0).coerceAtLeast(0)

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(product.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))

            // Przelicznik na żywo
            FitCard(contentPadding = PaddingValues(12.dp)) {
                Text(
                    text = "${product.scaledKcal(grams)} kcal  ·  B ${product.scaledProtein(grams)}g  ·  W ${product.scaledCarbs(grams)}g  ·  T ${product.scaledFat(grams)}g",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it.filter(Char::isDigit) },
                    label = { Text("Porcja (g)") },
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

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = saveAsTemplate, onCheckedChange = { saveAsTemplate = it })
                Text("Zapisz tę porcję w Mojej bazie posiłków", style = MaterialTheme.typography.bodyMedium)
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

            Button(
                onClick = {
                    onSave(
                        grams,
                        hourText.toIntOrNull() ?: now.hour,
                        minuteText.toIntOrNull() ?: now.minute,
                        saveAsTemplate,
                        selectedBlocks
                    )
                },
                enabled = grams > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Dodaj posiłek", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomMealBottomSheet(
    initialBlock: MealBlock,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, Int, Int, Int, Int, Boolean, Set<MealBlock>) -> Unit
) {
    val now = remember { LocalTime.now() }
    var name by remember { mutableStateOf("") }
    var hourText by remember { mutableStateOf("%02d".format(now.hour)) }
    var minuteText by remember { mutableStateOf("%02d".format(now.minute)) }
    var kcalText by remember { mutableStateOf("") }
    var proteinText by remember { mutableStateOf("") }
    var carbsText by remember { mutableStateOf("") }
    var fatText by remember { mutableStateOf("") }
    var saveAsTemplate by remember { mutableStateOf(true) }
    var selectedBlocks by remember { mutableStateOf(setOf(initialBlock)) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Nowy własny posiłek", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nazwa (np. Jajecznica z 3 jaj)") },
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

            Row(verticalAlignment = Alignment.CenterVertically) {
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
                    onSave(
                        name,
                        hourText.toIntOrNull() ?: now.hour,
                        minuteText.toIntOrNull() ?: now.minute,
                        kcalText.toIntOrNull() ?: 0,
                        proteinText.toIntOrNull() ?: 0,
                        carbsText.toIntOrNull() ?: 0,
                        fatText.toIntOrNull() ?: 0,
                        saveAsTemplate,
                        selectedBlocks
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