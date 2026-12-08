package com.example.fitlog.ui.screens.diet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.fitlog.data.food.FoodProduct
import com.example.fitlog.data.food.OpenFoodFactsClient
import com.example.fitlog.data.food.PolishFoodStarter
import com.example.fitlog.data.local.MealBlock
import com.example.fitlog.data.local.MealEntry
import com.example.fitlog.data.local.MealTemplate
import com.example.fitlog.data.repository.FitLogRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class MealSourceTab(val label: String) {
    MY_TEMPLATES("Moja baza"),
    POLISH_STARTER("Produkty PL"),
    ONLINE_PL("Online PL")
}

data class AddMealUiState(
    val targetBlock: MealBlock,
    val activeTab: MealSourceTab = MealSourceTab.MY_TEMPLATES,
    val searchQuery: String = "",
    val activeBlockFilter: MealBlock? = targetBlock, // domyślnie filtruje po klikniętym bloku
    val matchingTemplates: List<MealTemplate> = emptyList(),
    val otherTemplates: List<MealTemplate> = emptyList(),
    val matchingStarterProducts: List<FoodProduct> = emptyList(),
    val otherStarterProducts: List<FoodProduct> = emptyList(),
    val onlineResults: List<FoodProduct> = emptyList(),
    val isSearchingOnline: Boolean = false,
    val onlineError: String? = null,
    val hasSearchedOnline: Boolean = false
)

class AddMealViewModel(
    private val epochDay: Long,
    private val targetBlock: MealBlock,
    private val repository: FitLogRepository,
    private val onlineClient: OpenFoodFactsClient
) : ViewModel() {

    private val activeTabFlow = MutableStateFlow(MealSourceTab.MY_TEMPLATES)
    private val queryFlow = MutableStateFlow("")
    private val blockFilterFlow = MutableStateFlow<MealBlock?>(targetBlock)
    private val onlineStateFlow = MutableStateFlow(OnlineSearchState())

    val uiState: StateFlow<AddMealUiState> = combine(
        repository.observeMealTemplates(),
        activeTabFlow,
        queryFlow,
        blockFilterFlow,
        onlineStateFlow
    ) { templates, tab, query, blockFilter, online ->
        val q = query.trim().lowercase()

        val filteredTemplates = if (q.isEmpty()) templates else {
            templates.filter { it.name.lowercase().contains(q) }
        }
        val (matchT, otherT) = if (blockFilter != null) {
            filteredTemplates.partition { it.allowedBlocks.contains(blockFilter) }
        } else {
            filteredTemplates to emptyList()
        }

        val filteredStarter = if (q.isEmpty()) PolishFoodStarter.items else {
            PolishFoodStarter.items.filter {
                it.name.lowercase().contains(q) || it.brand.lowercase().contains(q)
            }
        }
        val (matchS, otherS) = if (blockFilter != null) {
            filteredStarter.partition { it.suggestedBlocks.contains(blockFilter) }
        } else {
            filteredStarter to emptyList()
        }

        AddMealUiState(
            targetBlock = targetBlock,
            activeTab = tab,
            searchQuery = query,
            activeBlockFilter = blockFilter,
            matchingTemplates = matchT,
            otherTemplates = otherT,
            matchingStarterProducts = matchS,
            otherStarterProducts = otherS,
            onlineResults = online.results,
            isSearchingOnline = online.isLoading,
            onlineError = online.error,
            hasSearchedOnline = online.hasSearched
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AddMealUiState(targetBlock = targetBlock)
    )

    fun setTab(tab: MealSourceTab) {
        activeTabFlow.value = tab
    }

    fun setQuery(q: String) {
        queryFlow.value = q
    }

    fun toggleBlockFilter(block: MealBlock) {
        blockFilterFlow.value = if (blockFilterFlow.value == block) null else block
    }

    fun searchOnlineNow() {
        val q = queryFlow.value.trim()
        if (q.length < 2) return
        viewModelScope.launch {
            onlineStateFlow.value = OnlineSearchState(isLoading = true, hasSearched = true)
            val result = onlineClient.searchPolishProducts(q)
            onlineStateFlow.value = result.fold(
                onSuccess = { list -> OnlineSearchState(results = list, hasSearched = true) },
                onFailure = { err ->
                    OnlineSearchState(
                        error = err.message ?: "Brak połączenia z internetem",
                        hasSearched = true
                    )
                }
            )
        }
    }

    fun saveMealEntry(
        name: String,
        hour: Int,
        minute: Int,
        kcal: Int,
        proteinG: Int,
        carbsG: Int,
        fatG: Int,
        saveAsTemplate: Boolean,
        templateBlocks: Set<MealBlock>,
        onDone: () -> Unit
    ) {
        if (name.isBlank()) return
        val minutesOfDay = hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59)
        viewModelScope.launch {
            repository.addMeal(
                entry = MealEntry(
                    dateEpochDay = epochDay,
                    timeMinutesOfDay = minutesOfDay,
                    block = targetBlock,
                    name = name.trim(),
                    kcal = kcal.coerceAtLeast(0),
                    proteinG = proteinG.coerceAtLeast(0),
                    carbsG = carbsG.coerceAtLeast(0),
                    fatG = fatG.coerceAtLeast(0)
                ),
                saveAsTemplate = saveAsTemplate,
                templateBlocks = templateBlocks
            )
            onDone()
        }
    }

    fun deleteTemplate(template: MealTemplate) {
        viewModelScope.launch { repository.deleteMealTemplate(template) }
    }

    fun lookupBarcode(
        barcode: String,
        onFound: (FoodProduct) -> Unit,
        onNotFound: (String) -> Unit
    ) {
        viewModelScope.launch {
            onlineStateFlow.value = onlineStateFlow.value.copy(isLoading = true, error = null)
            val result = onlineClient.fetchProductByBarcode(barcode)
            onlineStateFlow.value = onlineStateFlow.value.copy(isLoading = false)
            result.fold(
                onSuccess = { product ->
                    if (product != null) onFound(product) else onNotFound(barcode)
                },
                onFailure = { err ->
                    onlineStateFlow.value = onlineStateFlow.value.copy(error = err.message)
                }
            )
        }
    }

    private data class OnlineSearchState(
        val results: List<FoodProduct> = emptyList(),
        val isLoading: Boolean = false,
        val error: String? = null,
        val hasSearched: Boolean = false
    )

    companion object {
        fun factory(
            epochDay: Long,
            targetBlock: MealBlock,
            repository: FitLogRepository,
            onlineClient: OpenFoodFactsClient
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AddMealViewModel(epochDay, targetBlock, repository, onlineClient) as T
            }
        }
    }
}