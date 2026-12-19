package com.printcostpro.feature.calculator

import androidx.compose.runtime.Immutable
import com.printcostpro.core.common.model.CostBreakdown
import com.printcostpro.core.common.model.PricingMode
import com.printcostpro.core.common.model.PrintMode

@Immutable
data class CalculatorUiState(
    val mode: PrintMode = PrintMode.DTF_DTG,
    val currencySymbol: String = "$",
    val useCentimeters: Boolean = false,
    val isPro: Boolean = false,
    val pricingMode: PricingMode = PricingMode.MARGIN,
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
    val recipeName: String = "",
    val result: CostBreakdown = CostBreakdown(),
    val gangExtra: String? = null,
    val message: String? = null,
    val isSaving: Boolean = false,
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
