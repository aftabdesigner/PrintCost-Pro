package com.printcostpro.feature.quotes

import androidx.compose.runtime.Immutable
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.common.model.QuoteJob
import com.printcostpro.core.common.model.QuoteStage

@Immutable
data class QuotesUiState(
    val query: String = "",
    val quotes: List<QuoteJob> = emptyList(),
    val currencySymbol: String = "$",
    val isPro: Boolean = false,
    val methodFilter: PrintMode? = null,
    val draftPresent: Boolean = false,
    val error: String? = null,
    val pendingDeleteId: Long? = null,
    val actionsForId: Long? = null,
)

@Immutable
data class QuoteEditorUiState(
    val quoteId: Long = -1L,
    val quoteNumber: String = "",
    val customerName: String = "",
    val customerContact: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val title: String = "",
    val taxPercent: String = "0",
    val discount: String = "0",
    val discountIsPercent: Boolean = false,
    val validityDays: String = "14",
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
    val showPreview: Boolean = false,
    val showZoom: Boolean = false,
    val imageError: Boolean = false,
    val showLogo: Boolean = true,
    val showBelowCost: Boolean = false,
    val previewAnyway: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    val customerNameError: String? = null,
    val quoteNumberEdited: Boolean = false,
)

sealed interface QuotesEvent {
    data class Message(val text: String) : QuotesEvent
    data class SharePdf(val uri: String) : QuotesEvent
    data class OpenPaywall(val reason: String) : QuotesEvent
}

fun QuoteEditorUiState.amounts() = com.printcostpro.core.common.quote.QuoteMath.amounts(
    subtotal = suggestedPrice,
    taxPercent = taxPercent.toDoubleOrNull() ?: 0.0,
    discount = discount.toDoubleOrNull() ?: 0.0,
    discountIsPercent = discountIsPercent,
)

fun QuoteStage.label(): String = when (this) {
    QuoteStage.PREPARED -> "Prepared"
    QuoteStage.SENT -> "Sent"
    QuoteStage.WON -> "Won"
    QuoteStage.LOST -> "Lost"
}
