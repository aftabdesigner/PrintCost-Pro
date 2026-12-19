package com.printcostpro.feature.calculator

import androidx.compose.runtime.Immutable
import com.printcostpro.core.common.model.CostBreakdown
import com.printcostpro.core.common.model.GangSheetResult
import com.printcostpro.core.common.model.PricingMode
import com.printcostpro.core.common.model.PrintMode

@Immutable
data class CalculatorUiState(
    val mode: PrintMode = PrintMode.DTF_DTG,
    val currencyCode: String = "USD",
    val currencySymbol: String = "$",
    val useCentimeters: Boolean = false,
    val isPro: Boolean = false,
    val pricingMode: PricingMode = PricingMode.MARGIN,
    val pricingPercent: String = "40",
    val quantity: String = "50",
    val wastePercent: String = "5",
    val garmentCost: String = "4.50",
    val transferOrInkCost: String = "1.25",
    val filmPowderCost: String = "0.25",
    val pressMinutes: String = "1.5",
    val laborRate: String = "18",
    val overhead: String = "0.25",
    val stitchCount: String = "8000",
    val ratePerThousand: String = "1.25",
    val digitizingFee: String = "35",
    val threadBacking: String = "0.60",
    val embroideryLabor: String = "0.90",
    val blankCost: String = "2.50",
    val paperInkTape: String = "0.65",
    val screensSetupFee: String = "50",
    val inkColors: String = "2",
    val inkCostPerColor: String = "0.40",
    val screenLabor: String = "0.60",
    val sheetWidth: String = "22",
    val sheetHeight: String = "60",
    val designWidth: String = "5",
    val designHeight: String = "7",
    val spacing: String = "0.25",
    val margin: String = "0.25",
    val sheetCost: String = "35",
    val recipeName: String = "Classic DTF tee",
    val result: CostBreakdown = CostBreakdown(),
    val gang: GangSheetResult? = null,
    val gangExtra: String? = null,
    val message: String? = null,
    val isSaving: Boolean = false,
    val showCosts: Boolean = false,
    val showPricing: Boolean = false,
    val showRecipes: Boolean = false,
    val showGuide: Boolean = false,
    val showCompare: Boolean = false,
    val jobLabel: String = "SAMPLE JOB",
    val sourceRecipeId: Long = 0L,
    val pricedCurrency: String = "USD",
    val ratesNeedReview: Boolean = false,
)

sealed interface CalculatorEvent {
    data class Message(val text: String) : CalculatorEvent
    data class OpenQuote(val payload: QuoteDraft) : CalculatorEvent
    data class OpenPaywall(val reason: String) : CalculatorEvent
}

@Immutable
data class QuoteDraft(
    val mode: String,
    val quantity: Int,
    val unitCost: Double,
    val totalCost: Double,
    val suggestedPrice: Double,
    val breakdownJson: String,
)

fun starterName(mode: PrintMode): String = when (mode) {
    PrintMode.DTF_DTG -> "Classic DTF tee"
    PrintMode.EMBROIDERY -> "Logo polo"
    PrintMode.SUBLIMATION -> "11 oz ceramic mug"
    PrintMode.SCREEN_PRINT -> "Two-color hoodie"
    PrintMode.GANG_SHEET -> "DTF transfer sheet"
}

fun starterState(mode: PrintMode, current: CalculatorUiState): CalculatorUiState {
    val base = CalculatorUiState(
        currencyCode = current.currencyCode,
        currencySymbol = current.currencySymbol,
        useCentimeters = current.useCentimeters,
        isPro = current.isPro,
        mode = mode,
        recipeName = starterName(mode),
    )
    return when (mode) {
        PrintMode.DTF_DTG -> base
        PrintMode.EMBROIDERY -> base.copy(
            garmentCost = "8.00",
            stitchCount = "8000",
            ratePerThousand = "1.25",
            digitizingFee = "35",
            threadBacking = "0.60",
            embroideryLabor = "0.90",
            wastePercent = "0",
        )
        PrintMode.SUBLIMATION -> base.copy(
            blankCost = "2.50",
            paperInkTape = "0.65",
            pressMinutes = "3",
            laborRate = "18",
            wastePercent = "5",
        )
        PrintMode.SCREEN_PRINT -> base.copy(
            garmentCost = "12.00",
            screensSetupFee = "50",
            inkColors = "2",
            inkCostPerColor = "0.40",
            screenLabor = "0.60",
            wastePercent = "5",
        )
        PrintMode.GANG_SHEET -> base.copy(
            sheetWidth = "22",
            sheetHeight = "60",
            designWidth = "5",
            designHeight = "7",
            spacing = "0.25",
            margin = "0.25",
            sheetCost = "35",
        )
    }
}
