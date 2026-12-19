package com.printcostpro.feature.quotes

import androidx.compose.runtime.Immutable
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.common.model.QuoteJob

@Immutable
data class QuotesUiState(
    val query: String = "",
    val quotes: List<QuoteJob> = emptyList(),
    val currencySymbol: String = "$",
    val isPro: Boolean = false,
    val error: String? = null,
)

@Immutable
data class QuoteEditorUiState(
    val customerName: String = "",
    val customerContact: String = "",
    val taxPercent: String = "0",
    val notes: String = "",
    val photoUri: String? = null,
    val mode: PrintMode = PrintMode.DTF_DTG,
    val quantity: Int = 1,
    val unitCost: Double = 0.0,
    val totalCost: Double = 0.0,
    val suggestedPrice: Double = 0.0,
    val breakdownJson: String = "{}",
    val currencySymbol: String = "$",
    val isPro: Boolean = false,
    val isExporting: Boolean = false,
    val error: String? = null,
    val paper: String = "A4",
    val showEditor: Boolean = true,
)

sealed interface QuotesEvent {
    data class Message(val text: String) : QuotesEvent
    data class SharePdf(val uri: String) : QuotesEvent
    data class OpenPaywall(val reason: String) : QuotesEvent
}
