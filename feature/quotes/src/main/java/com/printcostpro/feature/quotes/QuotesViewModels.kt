package com.printcostpro.feature.quotes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.printcostpro.core.analytics.AnalyticsEvents
import com.printcostpro.core.analytics.FirebaseLogUtils
import com.printcostpro.core.billing.EntitlementRepository
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.common.model.QuoteJob
import com.printcostpro.core.database.prefs.AppPreferences
import com.printcostpro.core.database.repo.QuoteRepository
import com.printcostpro.core.database.repo.ShopProfileRepository
import com.printcostpro.core.pdf.PdfQuoteRequest
import com.printcostpro.core.pdf.QuotePdfGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class QuotesViewModel @Inject constructor(
    private val quoteRepository: QuoteRepository,
    preferences: AppPreferences,
    entitlements: EntitlementRepository,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val _uiState = MutableStateFlow(QuotesUiState())
    val uiState: StateFlow<QuotesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            @OptIn(ExperimentalCoroutinesApi::class)
            combine(
                query.flatMapLatest { quoteRepository.search(it) },
                preferences.currency,
                entitlements.isPro,
                query,
            ) { quotes, currency, pro, q ->
                QuotesUiState(
                    query = q,
                    quotes = quotes,
                    currencySymbol = currency.symbol,
                    isPro = pro,
                )
            }.collect { _uiState.value = it }
        }
    }

    fun onQuery(value: String) {
        query.value = value
    }

    fun delete(id: Long) {
        viewModelScope.launch { quoteRepository.delete(id) }
    }
}

@HiltViewModel
class QuoteEditorViewModel @Inject constructor(
    private val quoteRepository: QuoteRepository,
    private val shopProfileRepository: ShopProfileRepository,
    private val pdfGenerator: QuotePdfGenerator,
    private val analytics: FirebaseLogUtils,
    preferences: AppPreferences,
    entitlements: EntitlementRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val _uiState = MutableStateFlow(QuoteEditorUiState())
    val uiState: StateFlow<QuoteEditorUiState> = _uiState.asStateFlow()
    private val eventsChannel = Channel<QuotesEvent>(Channel.BUFFERED)
    val events = eventsChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            combine(preferences.currency, entitlements.isPro) { currency, pro -> currency.symbol to pro }
                .collect { (symbol, pro) ->
                    _uiState.update { it.copy(currencySymbol = symbol, isPro = pro) }
                }
        }
        val quoteId = savedStateHandle.get<Long>("quoteId") ?: -1L
        val mode = savedStateHandle.get<String>("mode")
        val quantity = savedStateHandle.get<Int>("quantity") ?: 1
        val unitCost = savedStateHandle.get<String>("unitCost")?.toDoubleOrNull() ?: 0.0
        val totalCost = savedStateHandle.get<String>("totalCost")?.toDoubleOrNull() ?: 0.0
        val suggested = savedStateHandle.get<String>("suggestedPrice")?.toDoubleOrNull() ?: 0.0
        val breakdown = savedStateHandle.get<String>("breakdownJson") ?: "{}"
        viewModelScope.launch {
            if (quoteId > 0L) {
                val existing = quoteRepository.get(quoteId)
                if (existing != null) {
                    _uiState.update {
                        it.copy(
                            customerName = existing.customerName,
                            customerContact = existing.customerContact,
                            taxPercent = existing.taxPercent.toString(),
                            notes = existing.notes,
                            photoUri = existing.photoUri,
                            mode = existing.mode,
                            quantity = existing.quantity,
                            unitCost = existing.unitCost,
                            totalCost = existing.totalCost,
                            suggestedPrice = existing.suggestedPrice,
                            breakdownJson = existing.breakdownJson,
                        )
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        mode = PrintMode.entries.firstOrNull { m -> m.name == mode } ?: PrintMode.DTF_DTG,
                        quantity = quantity,
                        unitCost = unitCost,
                        totalCost = totalCost,
                        suggestedPrice = suggested,
                        breakdownJson = breakdown,
                    )
                }
            }
        }
    }

    fun update(transform: (QuoteEditorUiState) -> QuoteEditorUiState) {
        _uiState.update(transform)
    }

    fun exportPdf() {
        viewModelScope.launch {
            analytics.logEvent(AnalyticsEvents.QUOTE_PDF_EXPORT_CLICK)
            val state = _uiState.value
            if (!state.isPro && quoteRepository.count() >= 5) {
                eventsChannel.send(QuotesEvent.OpenPaywall("unlimited_saved_jobs"))
                return@launch
            }
            if (!state.isPro && state.photoUri != null) {
                // Photo on quote is allowed; custom branding is Pro.
            }
            _uiState.update { it.copy(isExporting = true, error = null) }
            try {
                val job = QuoteJob(
                    customerName = state.customerName,
                    customerContact = state.customerContact,
                    mode = state.mode,
                    quantity = state.quantity,
                    unitCost = state.unitCost,
                    totalCost = state.totalCost,
                    suggestedPrice = state.suggestedPrice,
                    taxPercent = state.taxPercent.toDoubleOrNull() ?: 0.0,
                    notes = state.notes,
                    photoUri = state.photoUri,
                    breakdownJson = state.breakdownJson,
                    createdAtEpochMs = System.currentTimeMillis(),
                )
                val id = quoteRepository.save(job)
                val shop = shopProfileRepository.get()
                if (!state.isPro && (shop.logoUri != null || shop.shopName != "PressQuote Shop")) {
                    eventsChannel.send(QuotesEvent.OpenPaywall("custom_branding"))
                }
                val result = pdfGenerator.generate(
                    PdfQuoteRequest(
                        job = job.copy(id = id),
                        shop = shop,
                        currencySymbol = state.currencySymbol,
                        isPro = state.isPro,
                    ),
                )
                result.fold(
                    onSuccess = { uri ->
                        analytics.logEvent(AnalyticsEvents.QUOTE_PDF_EXPORT_SUCCESS)
                        eventsChannel.send(QuotesEvent.SharePdf(uri.toString()))
                    },
                    onFailure = { error ->
                        analytics.logEvent(AnalyticsEvents.QUOTE_PDF_EXPORT_FAIL)
                        analytics.recordException(error, "quotes", "pdf_export")
                        eventsChannel.send(QuotesEvent.Message("Could not create the PDF."))
                    },
                )
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                analytics.recordException(e, "quotes", "pdf_export")
                eventsChannel.send(QuotesEvent.Message("Could not save this quote."))
            } finally {
                _uiState.update { it.copy(isExporting = false) }
            }
        }
    }
}
