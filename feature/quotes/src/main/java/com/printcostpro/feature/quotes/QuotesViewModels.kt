package com.printcostpro.feature.quotes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.printcostpro.core.analytics.AnalyticsEvents
import com.printcostpro.core.analytics.FirebaseLogUtils
import com.printcostpro.core.billing.EntitlementRepository
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.common.model.QuoteJob
import com.printcostpro.core.common.model.QuoteStage
import com.printcostpro.core.common.quote.QuoteMath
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class QuotesViewModel @Inject constructor(
    private val quoteRepository: QuoteRepository,
    private val preferences: AppPreferences,
    entitlements: EntitlementRepository,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow<PrintMode?>(null)
    private val extras = MutableStateFlow(QuotesUiState())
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
                combine(filter, preferences.draftJson, extras) { method, draft, extra ->
                    Triple(method, draft, extra)
                },
            ) { quotes, currency, pro, q, extra ->
                val method = extra.first
                val filtered = quotes.filter { job ->
                    (method == null || job.mode == method) &&
                        (q.isBlank() || listOf(job.customerName, job.quoteNumber, job.title, job.notes)
                            .any { it.contains(q, ignoreCase = true) })
                }
                extra.third.copy(
                    query = q,
                    quotes = filtered,
                    currencySymbol = currency.symbol,
                    isPro = pro,
                    methodFilter = method,
                    draftPresent = !extra.second.isNullOrBlank(),
                )
            }.collect { _uiState.value = it }
        }
    }

    fun onQuery(value: String) {
        query.value = value
    }

    fun onFilter(mode: PrintMode?) {
        filter.value = mode
    }

    fun clearFilters() {
        query.value = ""
        filter.value = null
    }

    fun showActions(id: Long?) {
        extras.update { it.copy(actionsForId = id) }
    }

    fun askDelete(id: Long?) {
        extras.update { it.copy(pendingDeleteId = id, actionsForId = null) }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            quoteRepository.delete(id)
            extras.update { it.copy(pendingDeleteId = null) }
        }
    }

    fun duplicate(job: QuoteJob) {
        viewModelScope.launch {
            if (!uiState.value.isPro && quoteRepository.count() >= 5) return@launch
            val serial = preferences.nextQuoteSerial()
            quoteRepository.save(
                job.copy(
                    id = 0L,
                    quoteNumber = QuoteMath.nextQuoteNumber("Q", serial),
                    stage = QuoteStage.PREPARED,
                    createdAtEpochMs = System.currentTimeMillis(),
                ),
            )
            extras.update { it.copy(actionsForId = null) }
        }
    }

    fun setStage(job: QuoteJob, stage: QuoteStage) {
        viewModelScope.launch { quoteRepository.save(job.copy(stage = stage)) }
    }

    fun discardDraft() {
        viewModelScope.launch { preferences.setDraftJson(null) }
    }
}

@HiltViewModel
class QuoteEditorViewModel @Inject constructor(
    private val quoteRepository: QuoteRepository,
    private val shopProfileRepository: ShopProfileRepository,
    private val pdfGenerator: QuotePdfGenerator,
    private val analytics: FirebaseLogUtils,
    private val preferences: AppPreferences,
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
            val shop = shopProfileRepository.get()
            if (quoteId > 0L) {
                val existing = quoteRepository.get(quoteId)
                if (existing != null) {
                    _uiState.update {
                        it.copy(
                            quoteId = existing.id,
                            quoteNumber = existing.quoteNumber,
                            customerName = existing.customerName,
                            customerContact = existing.customerContact,
                            customerPhone = existing.customerPhone,
                            customerEmail = existing.customerEmail,
                            title = existing.title,
                            taxPercent = existing.taxPercent.toString(),
                            discount = existing.discount.toString(),
                            discountIsPercent = existing.discountIsPercent,
                            validityDays = existing.validityDays.toString(),
                            notes = existing.notes,
                            photoUri = existing.photoUri,
                            mode = existing.mode,
                            quantity = existing.quantity,
                            unitCost = existing.unitCost,
                            totalCost = existing.totalCost,
                            suggestedPrice = existing.suggestedPrice,
                            breakdownJson = existing.breakdownJson,
                            paper = existing.paper,
                        )
                    }
                }
            } else {
                val serial = preferences.nextQuoteSerial()
                _uiState.update {
                    it.copy(
                        quoteNumber = QuoteMath.nextQuoteNumber(shop.quotePrefix, serial),
                        taxPercent = shop.taxPercent.toString(),
                        validityDays = shop.validityDays.toString(),
                        notes = shop.notes,
                        mode = PrintMode.entries.firstOrNull { m -> m.name == mode } ?: PrintMode.DTF_DTG,
                        quantity = quantity,
                        unitCost = unitCost,
                        totalCost = totalCost,
                        suggestedPrice = suggested,
                        breakdownJson = breakdown,
                        title = mode?.replace('_', ' ') ?: "Quote",
                    )
                }
            }
        }
    }

    fun update(transform: (QuoteEditorUiState) -> QuoteEditorUiState) {
        _uiState.update(transform)
        viewModelScope.launch {
            val state = _uiState.value
            preferences.setDraftJson("${state.quoteNumber}|${state.customerName}|${state.suggestedPrice}")
        }
    }

    fun preview() {
        viewModelScope.launch {
            val nameError = com.printcostpro.core.common.quote.QuoteValidation.customerNameError(_uiState.value.customerName)
            if (nameError != null) {
                _uiState.update { it.copy(customerNameError = nameError, error = nameError, showPreview = false) }
                return@launch
            }
            resolveQuoteNumberIfNeeded()
            val error = validate() ?: quoteNumberConflict()
            if (error != null) {
                _uiState.update { it.copy(error = error) }
                return@launch
            }
            val state = _uiState.value
            val amounts = state.amounts()
            val below = com.printcostpro.core.common.quote.QuoteValidation.belowCostWarning(
                discountAmount = amounts.discount,
                discountedSubtotal = amounts.base,
                totalCost = state.totalCost,
            )
            if (below && !state.previewAnyway) {
                _uiState.update { it.copy(showBelowCost = true, error = null) }
                return@launch
            }
            _uiState.update { it.copy(showPreview = true, showBelowCost = false, error = null) }
        }
    }

    fun previewAnyway() {
        _uiState.update { it.copy(previewAnyway = true, showBelowCost = false, showPreview = true) }
    }

    fun editDiscount() {
        _uiState.update { it.copy(showBelowCost = false, previewAnyway = false) }
    }

    fun exportPdf(save: Boolean = true, share: Boolean = true) {
        viewModelScope.launch {
            analytics.logEvent(AnalyticsEvents.QUOTE_PDF_EXPORT_CLICK)
            val nameError = com.printcostpro.core.common.quote.QuoteValidation.customerNameError(_uiState.value.customerName)
            if (nameError != null) {
                _uiState.update { it.copy(customerNameError = nameError, error = nameError, showPreview = false) }
                return@launch
            }
            resolveQuoteNumberIfNeeded()
            val state = _uiState.value
            val error = validate() ?: quoteNumberConflict()
            if (error != null) {
                _uiState.update { it.copy(error = error) }
                return@launch
            }
            if (save && !state.isPro && state.quoteId <= 0L && quoteRepository.count() >= 5) {
                eventsChannel.send(QuotesEvent.OpenPaywall("unlimited_saved_jobs"))
                return@launch
            }
            if (!state.isPro && state.showLogo) {
                eventsChannel.send(QuotesEvent.OpenPaywall("custom_branding"))
            }
            _uiState.update { it.copy(isExporting = true, error = null) }
            try {
                val amounts = state.amounts()
                val job = QuoteJob(
                    id = state.quoteId.coerceAtLeast(0L),
                    quoteNumber = state.quoteNumber,
                    customerName = state.customerName,
                    customerContact = state.customerContact.ifBlank { state.customerPhone },
                    customerPhone = state.customerPhone,
                    customerEmail = state.customerEmail,
                    title = state.title,
                    mode = state.mode,
                    quantity = state.quantity,
                    unitCost = state.unitCost,
                    totalCost = state.totalCost,
                    suggestedPrice = state.suggestedPrice,
                    taxPercent = state.taxPercent.toDoubleOrNull() ?: 0.0,
                    discount = state.discount.toDoubleOrNull() ?: 0.0,
                    discountIsPercent = state.discountIsPercent,
                    validityDays = state.validityDays.toIntOrNull() ?: 14,
                    paper = state.paper,
                    notes = state.notes,
                    photoUri = state.photoUri,
                    breakdownJson = state.breakdownJson,
                    createdAtEpochMs = System.currentTimeMillis(),
                )
                val id = if (save) quoteRepository.save(job) else job.id
                if (save && id > 0L) {
                    _uiState.update { it.copy(quoteId = id, quoteNumber = job.quoteNumber) }
                }
                val shop = shopProfileRepository.get()
                val result = pdfGenerator.generate(
                    PdfQuoteRequest(
                        job = job.copy(id = id),
                        shop = shop,
                        currencySymbol = state.currencySymbol,
                        isPro = state.isPro,
                        paper = state.paper,
                    ),
                )
                result.fold(
                    onSuccess = { uri ->
                        analytics.logEvent(AnalyticsEvents.QUOTE_PDF_EXPORT_SUCCESS)
                        preferences.setDraftJson(null)
                        if (share) {
                            eventsChannel.send(QuotesEvent.SharePdf(uri.toString()))
                        } else {
                            eventsChannel.send(QuotesEvent.Message("PDF saved. Sharing is a separate step."))
                        }
                    },
                    onFailure = { err ->
                        analytics.logEvent(AnalyticsEvents.QUOTE_PDF_EXPORT_FAIL)
                        analytics.recordException(err, "quotes", "pdf_export")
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

    private fun validate(): String? {
        val state = _uiState.value
        com.printcostpro.core.common.quote.QuoteValidation.customerNameError(state.customerName)?.let { return it }
        val amounts = state.amounts()
        return QuoteMath.validate(
            taxPercent = state.taxPercent.toDoubleOrNull() ?: -1.0,
            discount = state.discount.toDoubleOrNull() ?: -1.0,
            discountIsPercent = state.discountIsPercent,
            base = amounts.base,
        )
    }

    suspend fun quoteNumberConflict(): String? {
        val state = _uiState.value
        val existing = quoteRepository.all()
            .filter { it.id != state.quoteId }
            .map { it.quoteNumber }
        return com.printcostpro.core.common.quote.QuoteValidation.quoteNumberError(
            state.quoteNumber,
            existing,
            currentNumber = if (state.quoteId > 0L) {
                quoteRepository.get(state.quoteId)?.quoteNumber ?: state.quoteNumber
            } else {
                null
            },
        )
    }

    private suspend fun resolveQuoteNumberIfNeeded() {
        val state = _uiState.value
        if (state.quoteId > 0L) return
        val existing = quoteRepository.all().map { it.quoteNumber }
        val duplicate = com.printcostpro.core.common.quote.NameUniqueness.isDuplicate(state.quoteNumber, existing, null)
        if (!duplicate) return
        if (state.quoteNumberEdited) return
        val shop = shopProfileRepository.get()
        val (candidate, serial) = QuoteMath.nextUnusedQuoteNumber(
            prefix = shop.quotePrefix,
            existingNumbers = existing,
            startSerial = preferences.peekQuoteSerial(),
        )
        preferences.advanceQuoteSerialPast(serial)
        _uiState.update { it.copy(quoteNumber = candidate) }
    }
}
