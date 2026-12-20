package com.printcostpro.feature.calculator

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.printcostpro.core.analytics.AnalyticsEvents
import com.printcostpro.core.analytics.FirebaseLogUtils
import com.printcostpro.core.billing.EntitlementRepository
import com.printcostpro.core.common.calc.DtfDtgCalculator
import com.printcostpro.core.common.calc.DtfDtgInputs
import com.printcostpro.core.common.calc.EmbroideryCalculator
import com.printcostpro.core.common.calc.EmbroideryInputs
import com.printcostpro.core.common.calc.GangSheetCalculator
import com.printcostpro.core.common.calc.GangSheetInputs
import com.printcostpro.core.common.calc.ScreenPrintCalculator
import com.printcostpro.core.common.calc.ScreenPrintInputs
import com.printcostpro.core.common.calc.SublimationCalculator
import com.printcostpro.core.common.calc.SublimationInputs
import com.printcostpro.core.common.model.CostRecipe
import com.printcostpro.core.common.model.PricingMode
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.common.model.UnitSystem
import com.printcostpro.core.database.prefs.AppPreferences
import com.printcostpro.core.database.repo.RecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

@HiltViewModel
class CalculatorViewModel @Inject constructor(
    private val recipeRepository: RecipeRepository,
    private val preferences: AppPreferences,
    private val entitlements: EntitlementRepository,
    private val analytics: FirebaseLogUtils,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true }
    private val methodCopies = mutableMapOf<PrintMode, CalculatorUiState>()
    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    private val eventsChannel = Channel<CalculatorEvent>(Channel.BUFFERED)
    val events = eventsChannel.receiveAsFlow()

    init {
        analytics.logEvent(AnalyticsEvents.CALC_START)
        viewModelScope.launch {
            combine(preferences.currency, preferences.unitSystem, entitlements.isPro) { currency, units, pro ->
                Triple(currency, units == UnitSystem.CENTIMETERS, pro)
            }.collect { (currency, cm, pro) ->
                _uiState.update {
                    val currencyChanged = it.pricedCurrency.isNotBlank() && it.pricedCurrency != currency.code && it.result.isValid
                    it.copy(
                        currencyCode = currency.code,
                        currencySymbol = currency.symbol,
                        useCentimeters = cm,
                        isPro = pro,
                        ratesNeedReview = it.ratesNeedReview || currencyChanged,
                    )
                }
                recalculate()
            }
        }
        val recipeId = savedStateHandle.get<Long>("recipeId") ?: -1L
        val starterMode = savedStateHandle.get<String>("mode")
        if (recipeId > 0L) {
            viewModelScope.launch { applyRecipe(recipeId) }
        } else if (!starterMode.isNullOrBlank()) {
            val mode = PrintMode.entries.firstOrNull { it.name == starterMode } ?: PrintMode.DTF_DTG
            _uiState.update { starterState(mode, it) }
            recalculate()
        } else {
            viewModelScope.launch { loadWorkingJob() }
        }
    }

    fun onMode(mode: PrintMode) {
        _uiState.update { MethodSwitching.switch(it, methodCopies, mode) }
        recalculate()
        persistWorkingJob()
    }

    fun applyCompareQuantity(quantity: Int) {
        update { it.copy(quantity = quantity.coerceAtLeast(1).toString(), showCompare = false) }
    }

    fun resetStarter() {
        _uiState.update { starterState(it.mode, it) }
        recalculate()
    }

    fun stepQuantity(delta: Int) {
        val next = ((_uiState.value.quantity.toIntOrNull() ?: 1) + delta).coerceAtLeast(1)
        update { it.copy(quantity = next.toString()) }
    }

    fun update(transform: (CalculatorUiState) -> CalculatorUiState) {
        _uiState.update(transform)
        recalculate()
        persistWorkingJob()
    }

    fun onQuantityChange(raw: String) {
        val filtered = raw.filter { it.isDigit() }
        _uiState.update { it.copy(quantity = filtered) }
        recalculate()
        persistWorkingJob()
    }

    private fun persistWorkingJob() {
        val state = _uiState.value
        viewModelScope.launch {
            preferences.setWorkingJobJson(
                JobJson.encodeWorking(
                    WorkingJob(
                        mode = state.mode.name,
                        name = state.recipeName.ifBlank { "Custom job" },
                        label = state.jobLabel,
                        currencyCode = state.pricedCurrency.ifBlank { state.currencyCode },
                        payload = state.toRecipePayload(),
                        calculated = state.result.isValid,
                    ),
                ),
            )
        }
    }

    fun saveRecipe(updateExisting: Boolean = false) {
        val state = _uiState.value
        if (state.ratesNeedReview) {
            emit(CalculatorEvent.Message("Review the existing rates after the currency change."))
            return
        }
        if (!state.result.isValid) {
            emit(CalculatorEvent.Message(state.result.errorMessage ?: "Fix the inputs before saving."))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val name = state.recipeName.ifBlank { "${state.mode.name.replace('_', ' ')} recipe" }.trim()
                val duplicate = recipeRepository.all().any { recipe ->
                    recipe.mode == state.mode &&
                        recipe.id != (if (updateExisting) state.sourceRecipeId else 0L) &&
                        com.printcostpro.core.common.quote.NameUniqueness.isDuplicate(name, listOf(recipe.name))
                }
                if (duplicate) {
                    emit(CalculatorEvent.Message("A recipe with that name already exists for this method."))
                    return@launch
                }
                recipeRepository.save(
                    CostRecipe(
                        id = if (updateExisting) state.sourceRecipeId else 0L,
                        name = name,
                        mode = state.mode,
                        payloadJson = json.encodeToString(state.toRecipePayload()),
                        updatedAtEpochMs = System.currentTimeMillis(),
                    ),
                )
                emit(CalculatorEvent.Message("Recipe saved."))
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                analytics.recordException(e, "calculator", "save_recipe")
                emit(CalculatorEvent.Message("Could not save recipe."))
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun batchCsv(): String? {
        val state = _uiState.value
        val gang = state.gang ?: return null
        if (!state.result.isValid) return null
        return com.printcostpro.core.common.calc.BatchCosting.csv(
            listOf(
                com.printcostpro.core.common.calc.BatchRun(
                    designWidth = state.designWidth.toDoubleOrNull() ?: 0.0,
                    designHeight = state.designHeight.toDoubleOrNull() ?: 0.0,
                    quantity = state.result.quantity,
                    rotated = gang.rotated,
                    sheets = gang.sheetsNeeded,
                    spare = gang.spareSlots,
                    cost = state.result.totalCost,
                    price = state.result.suggestedPrice,
                ),
            ),
        )
    }

    fun createQuote() {
        val state = _uiState.value
        val result = state.result
        if (state.ratesNeedReview) {
            emit(CalculatorEvent.Message("Review the existing rates after the currency change."))
            return
        }
        if (!result.isValid) {
            emit(CalculatorEvent.Message(result.errorMessage ?: "Complete the calculation first."))
            return
        }
        if (state.mode == PrintMode.GANG_SHEET && !state.isPro) {
            emit(CalculatorEvent.OpenPaywall("gang_sheet_batch_export"))
            return
        }
        emit(
            CalculatorEvent.OpenQuote(
                QuoteDraft(
                    mode = state.mode.name,
                    quantity = result.quantity,
                    unitCost = result.unitCost,
                    totalCost = result.totalCost,
                    suggestedPrice = result.suggestedPrice,
                    breakdownJson = json.encodeToString(state.toRecipePayload()),
                ),
            ),
        )
    }

    private suspend fun applyRecipe(id: Long) {
        val recipe = recipeRepository.get(id) ?: return
        val payload = runCatching { json.decodeFromString<RecipePayload>(recipe.payloadJson) }.getOrNull()
        if (payload != null) {
            _uiState.update {
                payload.applyTo(it).copy(
                    mode = recipe.mode,
                    recipeName = recipe.name,
                    jobLabel = "CUSTOMIZE A COPY",
                    sourceRecipeId = recipe.id,
                )
            }
        }
        recalculate()
    }

    private suspend fun loadWorkingJob() {
        val job = JobJson.decodeWorking(preferences.workingJobJson.first()) ?: return
        val mode = PrintMode.entries.firstOrNull { it.name == job.mode } ?: PrintMode.DTF_DTG
        _uiState.update {
            job.payload.applyTo(it).copy(
                mode = mode,
                recipeName = job.name,
                jobLabel = job.label,
                pricedCurrency = job.currencyCode,
            )
        }
        recalculate()
    }

    fun markRatesReviewed() {
        _uiState.update { it.copy(ratesNeedReview = false) }
    }

    private fun recalculate() {
        val state = _uiState.value
        val qty = state.quantity.toIntOrNull() ?: 0
        val pricing = state.pricingPercent.toDoubleOrNull() ?: 0.0
        val waste = state.wastePercent.toDoubleOrNull() ?: 0.0
        val result = when (state.mode) {
            PrintMode.DTF_DTG -> DtfDtgCalculator.calculate(
                DtfDtgInputs(
                    garmentCost = state.garmentCost.d(),
                    transferOrInkCost = state.transferOrInkCost.d(),
                    filmPowderCost = state.filmPowderCost.d(),
                    pressMinutes = state.pressMinutes.d(),
                    laborRatePerHour = state.laborRate.d(),
                    overheadPerUnit = state.overhead.d(),
                    wastePercent = waste,
                    quantity = qty,
                    pricingMode = state.pricingMode,
                    pricingPercent = pricing,
                ),
            )
            PrintMode.EMBROIDERY -> EmbroideryCalculator.calculate(
                EmbroideryInputs(
                    stitchCount = state.stitchCount.d(),
                    ratePerThousand = state.ratePerThousand.d(),
                    digitizingFee = state.digitizingFee.d(),
                    threadBackingCost = state.threadBacking.d(),
                    garmentCost = state.garmentCost.d(),
                    laborCost = state.embroideryLabor.d(),
                    wastePercent = waste,
                    quantity = qty,
                    pricingMode = state.pricingMode,
                    pricingPercent = pricing,
                ),
            )
            PrintMode.SUBLIMATION -> SublimationCalculator.calculate(
                SublimationInputs(
                    blankCost = state.blankCost.d(),
                    paperInkTapeCost = state.paperInkTape.d(),
                    pressMinutes = state.pressMinutes.d(),
                    laborRatePerHour = state.laborRate.d(),
                    wastePercent = waste,
                    quantity = qty,
                    pricingMode = state.pricingMode,
                    pricingPercent = pricing,
                ),
            )
            PrintMode.SCREEN_PRINT -> ScreenPrintCalculator.calculate(
                ScreenPrintInputs(
                    garmentCost = state.garmentCost.d(),
                    screensSetupFee = state.screensSetupFee.d(),
                    inkColors = state.inkColors.toIntOrNull() ?: 0,
                    inkCostPerColor = state.inkCostPerColor.d(),
                    laborCost = state.screenLabor.d(),
                    wastePercent = waste,
                    quantity = qty,
                    pricingMode = state.pricingMode,
                    pricingPercent = pricing,
                ),
            )
            PrintMode.GANG_SHEET -> {
                val gang = GangSheetCalculator.calculate(
                    GangSheetInputs(
                        sheetWidth = state.sheetWidth.d(),
                        sheetHeight = state.sheetHeight.d(),
                        designWidth = state.designWidth.d(),
                        designHeight = state.designHeight.d(),
                        spacing = state.spacing.d(),
                        margin = state.margin.d(),
                        sheetCost = state.sheetCost.d(),
                        quantity = qty,
                        useCentimeters = state.useCentimeters,
                        pricingMode = state.pricingMode,
                        pricingPercent = pricing,
                    ),
                )
                _uiState.update { it.copy(gangExtra = gang.breakdown.extraValue, result = gang.breakdown, gang = gang) }
                if (gang.breakdown.isValid) {
                    analytics.logEvent(AnalyticsEvents.CALC_COMPLETE, mapOf("mode" to state.mode.name))
                }
                return
            }
        }
        _uiState.update { it.copy(result = result, gangExtra = null, gang = null) }
        if (result.isValid) {
            analytics.logEvent(AnalyticsEvents.CALC_COMPLETE, mapOf("mode" to state.mode.name))
        }
    }

    private fun emit(event: CalculatorEvent) {
        viewModelScope.launch { eventsChannel.send(event) }
    }

    private fun String.d(): Double = toDoubleOrNull() ?: 0.0
}

@kotlinx.serialization.Serializable
data class RecipePayload(
    val pricingMode: String = PricingMode.MARGIN.name,
    val pricingPercent: String = "40",
    val quantity: String = "12",
    val wastePercent: String = "8",
    val garmentCost: String = "3.25",
    val transferOrInkCost: String = "1.85",
    val filmPowderCost: String = "0.55",
    val pressMinutes: String = "4",
    val laborRate: String = "18",
    val overhead: String = "0.40",
    val stitchCount: String = "8000",
    val ratePerThousand: String = "1.25",
    val digitizingFee: String = "35",
    val threadBacking: String = "0.65",
    val embroideryLabor: String = "2.00",
    val blankCost: String = "1.75",
    val paperInkTape: String = "0.70",
    val screensSetupFee: String = "36",
    val inkColors: String = "2",
    val inkCostPerColor: String = "0.35",
    val screenLabor: String = "1.25",
    val sheetWidth: String = "22",
    val sheetHeight: String = "60",
    val designWidth: String = "10",
    val designHeight: String = "12",
    val spacing: String = "0.25",
    val margin: String = "0.5",
    val sheetCost: String = "16.50",
) {
    fun applyTo(state: CalculatorUiState): CalculatorUiState = state.copy(
        pricingMode = PricingMode.entries.firstOrNull { it.name == pricingMode } ?: PricingMode.MARGIN,
        pricingPercent = pricingPercent,
        quantity = quantity,
        wastePercent = wastePercent,
        garmentCost = garmentCost,
        transferOrInkCost = transferOrInkCost,
        filmPowderCost = filmPowderCost,
        pressMinutes = pressMinutes,
        laborRate = laborRate,
        overhead = overhead,
        stitchCount = stitchCount,
        ratePerThousand = ratePerThousand,
        digitizingFee = digitizingFee,
        threadBacking = threadBacking,
        embroideryLabor = embroideryLabor,
        blankCost = blankCost,
        paperInkTape = paperInkTape,
        screensSetupFee = screensSetupFee,
        inkColors = inkColors,
        inkCostPerColor = inkCostPerColor,
        screenLabor = screenLabor,
        sheetWidth = sheetWidth,
        sheetHeight = sheetHeight,
        designWidth = designWidth,
        designHeight = designHeight,
        spacing = spacing,
        margin = margin,
        sheetCost = sheetCost,
    )
}

fun CalculatorUiState.toRecipePayload() = RecipePayload(
    pricingMode = pricingMode.name,
    pricingPercent = pricingPercent,
    quantity = quantity,
    wastePercent = wastePercent,
    garmentCost = garmentCost,
    transferOrInkCost = transferOrInkCost,
    filmPowderCost = filmPowderCost,
    pressMinutes = pressMinutes,
    laborRate = laborRate,
    overhead = overhead,
    stitchCount = stitchCount,
    ratePerThousand = ratePerThousand,
    digitizingFee = digitizingFee,
    threadBacking = threadBacking,
    embroideryLabor = embroideryLabor,
    blankCost = blankCost,
    paperInkTape = paperInkTape,
    screensSetupFee = screensSetupFee,
    inkColors = inkColors,
    inkCostPerColor = inkCostPerColor,
    screenLabor = screenLabor,
    sheetWidth = sheetWidth,
    sheetHeight = sheetHeight,
    designWidth = designWidth,
    designHeight = designHeight,
    spacing = spacing,
    margin = margin,
    sheetCost = sheetCost,
)
