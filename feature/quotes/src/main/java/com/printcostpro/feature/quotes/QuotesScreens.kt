package com.printcostpro.feature.quotes

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.printcostpro.core.designsystem.theme.AcidLime
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import coil3.compose.AsyncImage
import com.printcostpro.core.common.calc.CurrencyFormatter
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.common.model.QuoteJob
import com.printcostpro.core.common.model.QuoteStage
import com.printcostpro.core.designsystem.component.EmptyState
import com.printcostpro.core.designsystem.component.NumericField
import com.printcostpro.core.designsystem.component.PrimaryAction
import com.printcostpro.core.designsystem.component.TextFieldLine
import com.printcostpro.core.designsystem.motion.pageEnter
import com.printcostpro.core.designsystem.motion.paperFeed
import com.printcostpro.core.designsystem.motion.pressQuoteNavigationBarsPadding
import com.printcostpro.core.designsystem.motion.pressQuoteStatusBarsPadding
import com.printcostpro.core.designsystem.theme.pressQuotePalette
import com.printcostpro.core.pdf.QuoteShareHelper

@Composable
fun QuotesRoute(
    onOpenQuote: (Long) -> Unit,
    onOpenPaywall: (String) -> Unit,
    viewModel: QuotesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    QuotesScreen(
        state = state,
        onQuery = viewModel::onQuery,
        onFilter = viewModel::onFilter,
        onClear = viewModel::clearFilters,
        onOpenQuote = onOpenQuote,
        onActions = viewModel::showActions,
        onAskDelete = viewModel::askDelete,
        onDelete = viewModel::delete,
        onDuplicate = viewModel::duplicate,
        onStage = viewModel::setStage,
        onDiscardDraft = viewModel::discardDraft,
        onOpenPaywall = onOpenPaywall,
    )
}

@Composable
fun QuotesScreen(
    state: QuotesUiState,
    onQuery: (String) -> Unit,
    onFilter: (PrintMode?) -> Unit,
    onClear: () -> Unit,
    onOpenQuote: (Long) -> Unit,
    onActions: (Long?) -> Unit,
    onAskDelete: (Long?) -> Unit,
    onDelete: (Long) -> Unit,
    onDuplicate: (QuoteJob) -> Unit,
    onStage: (QuoteJob, QuoteStage) -> Unit,
    onDiscardDraft: () -> Unit,
    onOpenPaywall: (String) -> Unit,
) {
    val palette = pressQuotePalette()
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .pressQuoteStatusBarsPadding()
            .pageEnter()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(com.printcostpro.core.common.locale.LocaleCatalog.t(com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current, "Quotes"), style = MaterialTheme.typography.headlineMedium)
        TextFieldLine("Search by customer or quote number", state.query, onQuery)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "all", contentType = "filter") {
                FilterChip(selected = state.methodFilter == null, onClick = { onFilter(null) }, label = { Text("All") })
            }
            items(PrintMode.entries, key = { it.name }, contentType = { "filter" }) { mode ->
                FilterChip(
                    selected = state.methodFilter == mode,
                    onClick = { onFilter(mode) },
                    label = { Text(mode.name.replace('_', ' ')) },
                )
            }
        }
        if (state.draftPresent) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Continue your draft?", style = MaterialTheme.typography.titleMedium)
                    Text("Starting fresh clears the draft details. Saved quotes stay in your history.")
                    OutlinedButton(onClick = onDiscardDraft) { Text("Start fresh") }
                }
            }
        }
        if (!state.isPro && state.quotes.size >= 5) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Free limit reached. Upgrade or delete an item.")
                    OutlinedButton(onClick = { onOpenPaywall("unlimited_saved_jobs") }) { Text("Upgrade to Pro") }
                }
            }
        }
        when {
            state.quotes.isEmpty() && state.query.isBlank() && state.methodFilter == null -> {
                EmptyState("No quotes yet", "Your first saved quote will appear here.")
            }
            state.quotes.isEmpty() -> {
                EmptyState("No matching quotes", "Try another name or print method.")
                OutlinedButton(onClick = onClear) { Text("Clear filters") }
            }
            else -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.quotes, key = { it.id }, contentType = { "quote" }) { job ->
                        QuoteRow(job, state, onOpenQuote, onActions, onStage)
                    }
                }
            }
        }
    }
    val actionsId = state.actionsForId
    if (actionsId != null) {
        val job = state.quotes.firstOrNull { it.id == actionsId }
        if (job != null) {
            Card(Modifier.padding(16.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Quote actions", style = MaterialTheme.typography.titleLarge)
                    OutlinedButton(onClick = { onOpenQuote(job.id) }) { Text("Edit quote") }
                    OutlinedButton(onClick = {
                        if (!state.isPro && state.quotes.size >= 5) onOpenPaywall("unlimited_saved_jobs") else onDuplicate(job)
                    }) { Text("Duplicate") }
                    OutlinedButton(onClick = { onOpenQuote(job.id) }) { Text("Share PDF") }
                    OutlinedButton(onClick = { onAskDelete(job.id) }) { Text("Delete") }
                    OutlinedButton(onClick = { onActions(null) }) { Text("Cancel") }
                }
            }
        }
    }
    val deleteId = state.pendingDeleteId
    if (deleteId != null) {
        Card(Modifier.padding(16.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Delete quote?", style = MaterialTheme.typography.titleLarge)
                Text("This cannot be undone.")
                OutlinedButton(onClick = { onDelete(deleteId) }) { Text("Delete") }
                OutlinedButton(onClick = { onAskDelete(null) }) { Text("Cancel") }
            }
        }
    }
}

@Composable
private fun QuoteRow(
    job: QuoteJob,
    state: QuotesUiState,
    onOpenQuote: (Long) -> Unit,
    onActions: (Long?) -> Unit,
    onStage: (QuoteJob, QuoteStage) -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(job.customerName.ifBlank { "Valued Customer" }, style = MaterialTheme.typography.titleMedium)
            Text("${job.quoteNumber.ifBlank { "#${job.id}" }}  ·  ${job.mode.name.replace('_', ' ')}")
            Text("${job.quantity} pcs")
            Text(CurrencyFormatter.format(job.suggestedPrice, state.currencySymbol), style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                QuoteStage.entries.forEach { stage ->
                    FilterChip(
                        selected = job.stage == stage,
                        onClick = { onStage(job, stage) },
                        label = { Text(stage.label()) },
                    )
                }
            }
            OutlinedButton(onClick = { onOpenQuote(job.id) }) { Text("Preview") }
            OutlinedButton(onClick = { onActions(job.id) }) { Text("Quote actions") }
        }
    }
}

@Composable
fun QuoteEditorRoute(
    onOpenPaywall: (String) -> Unit,
    viewModel: QuoteEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    is QuotesEvent.Message -> snackbar.showSnackbar(event.text)
                    is QuotesEvent.SharePdf -> QuoteShareHelper.sharePdf(context, Uri.parse(event.uri))
                    is QuotesEvent.OpenPaywall -> onOpenPaywall(event.reason)
                }
            }
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        QuoteEditorScreen(
            state = state,
            contentPadding = padding,
            onUpdate = viewModel::update,
            onPreview = viewModel::preview,
            onPreviewAnyway = viewModel::previewAnyway,
            onEditDiscount = viewModel::editDiscount,
            onExport = { viewModel.exportPdf(true) },
            onDownload = { viewModel.exportPdf(save = true, share = false) },
            onExportWithoutSaving = { viewModel.exportPdf(false) },
            onOpenPaywall = onOpenPaywall,
        )
    }
}

@Composable
fun QuoteEditorScreen(
    state: QuoteEditorUiState,
    contentPadding: PaddingValues,
    onUpdate: ((QuoteEditorUiState) -> QuoteEditorUiState) -> Unit,
    onPreview: () -> Unit,
    onPreviewAnyway: () -> Unit = {},
    onEditDiscount: () -> Unit = {},
    onExport: () -> Unit,
    onDownload: () -> Unit = {},
    onExportWithoutSaving: () -> Unit,
    onOpenPaywall: (String) -> Unit,
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) {
            onUpdate { it.copy(imageError = true) }
        } else {
            onUpdate { it.copy(photoUri = uri.toString(), imageError = false) }
        }
    }
    val amounts = state.amounts()
    val palette = pressQuotePalette()
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(contentPadding)
            .pressQuoteStatusBarsPadding()
            .pressQuoteNavigationBarsPadding()
            .imePadding()
            .pageEnter()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (state.showPreview) "Quote preview" else "Create quote", style = MaterialTheme.typography.headlineMedium)
            Text(
                state.quoteNumber.ifBlank { "Quote number" },
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.tone)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                color = palette.accent,
            )
        }
        if (!state.showPreview) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF15201B)).padding(16.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(state.title.ifBlank { "Classic DTF tee" }, color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text("Edit", color = AcidLime)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${state.quantity} × ${CurrencyFormatter.format(if (state.quantity > 0) state.suggestedPrice / state.quantity else state.suggestedPrice, state.currencySymbol)}", color = Color.White)
                    Text(CurrencyFormatter.format(state.suggestedPrice, state.currencySymbol), color = Color.White, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        if (!state.showPreview) {
            Text("Customer & item", style = MaterialTheme.typography.titleMedium)
            TextFieldLine("Name", state.customerName, { v -> onUpdate { it.copy(customerName = v) } })
            TextFieldLine("Phone", state.customerPhone, { v -> onUpdate { it.copy(customerPhone = v) } })
            TextFieldLine("Email", state.customerEmail, { v -> onUpdate { it.copy(customerEmail = v) } })
            TextFieldLine("Description", state.title, { v -> onUpdate { it.copy(title = v) } })
            Text("Adjustments", style = MaterialTheme.typography.titleMedium)
            NumericField("Tax %", state.taxPercent, { v -> onUpdate { it.copy(taxPercent = v) } }, suffix = "%")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !state.discountIsPercent, onClick = { onUpdate { it.copy(discountIsPercent = false) } }, label = { Text(state.currencySymbol) })
                FilterChip(selected = state.discountIsPercent, onClick = { onUpdate { it.copy(discountIsPercent = true) } }, label = { Text("%") })
            }
            NumericField("Discount", state.discount, { v -> onUpdate { it.copy(discount = v) } })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("7", "14", "30").forEach { days ->
                    FilterChip(
                        selected = state.validityDays == days,
                        onClick = { onUpdate { it.copy(validityDays = days) } },
                        label = { Text("$days days") },
                    )
                }
            }
            TextFieldLine("Notes & payment terms", state.notes, { v -> onUpdate { it.copy(notes = v) } }, singleLine = false)
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            ) { Text(if (state.photoUri == null) "Add design proof" else "Replace image") }
            if (state.imageError) {
                Text("Image unavailable. Try a JPEG or PNG file. You can also continue without artwork.")
            }
            OutlinedButton(
                onClick = {
                    if (!state.isPro) onOpenPaywall("custom_branding") else onUpdate { it.copy(showLogo = !state.showLogo) }
                },
            ) { Text(if (state.isPro) "Show shop logo" else "Remove app footer  ·  PRO") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onUpdate { it.copy(paper = "A4") } }) { Text(if (state.paper == "A4") "A4 ✓" else "A4") }
            OutlinedButton(onClick = { onUpdate { it.copy(paper = "Letter") } }) { Text(if (state.paper == "Letter") "US Letter ✓" else "US Letter") }
        }
        Card(Modifier.fillMaxWidth().paperFeed(state.showPreview to state.paper)) {
            Column(
                Modifier
                    .padding(if (state.showZoom) 8.dp else 16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("QUOTE", style = MaterialTheme.typography.headlineMedium, color = palette.accent)
                Text(state.quoteNumber, color = palette.mut)
                Text("Bill to  ${state.customerName.ifBlank { "Customer" }}")
                Text("${state.title.ifBlank { state.mode.name.replace('_', ' ') }}")
                Text("Qty ${state.quantity}   Unit price ${CurrencyFormatter.format(if (state.quantity > 0) state.suggestedPrice / state.quantity else 0.0, state.currencySymbol)}   Amount ${CurrencyFormatter.format(amounts.subtotal, state.currencySymbol)}")
                Text("Subtotal  ${CurrencyFormatter.format(amounts.subtotal, state.currencySymbol)}")
                if (amounts.discount > 0) Text("Discount  ${CurrencyFormatter.format(amounts.discount, state.currencySymbol)}")
                Text("Tax  ${CurrencyFormatter.format(amounts.tax, state.currencySymbol)}")
                Text("TOTAL  ${CurrencyFormatter.format(amounts.total, state.currencySymbol)}", style = MaterialTheme.typography.titleLarge, color = palette.accent)
                val photo = state.photoUri
                if (photo != null) {
                    AsyncImage(model = photo, contentDescription = "Design proof", modifier = Modifier.fillMaxWidth())
                }
                Text("Tap to enlarge. Costs and profit stay private.")
                Text("Thank you for your business.")
                OutlinedButton(onClick = { onUpdate { it.copy(showZoom = !state.showZoom) } }) {
                    Text(if (state.showZoom) "Close document detail" else "Document detail")
                }
            }
        }
        val error = state.error
        if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
        Text("Quote total  ${CurrencyFormatter.format(amounts.total, state.currencySymbol)}", style = MaterialTheme.typography.titleLarge)
        Text("Private · Gross profit ${CurrencyFormatter.format(state.suggestedPrice - state.totalCost, state.currencySymbol)}", color = palette.mut)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    if (state.showPreview) onUpdate { it.copy(showPreview = false) } else onPreview()
                },
                modifier = Modifier.weight(1f),
            ) { Text(if (state.showPreview) "Edit" else "Preview quote") }
            Box(Modifier.weight(1.4f)) {
                PrimaryAction(if (state.isExporting) "Creating PDF…" else "Save & share PDF", onExport, enabled = !state.isExporting)
            }
        }
        if (state.showBelowCost) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(palette.paper).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("This quote is below cost", style = MaterialTheme.typography.headlineMedium)
                Text("The discount makes this job unprofitable. Check your price before sending it.")
                PrimaryAction("Preview anyway", onPreviewAnyway)
                OutlinedButton(onClick = onEditDiscount, modifier = Modifier.fillMaxWidth()) { Text("Edit discount") }
            }
        }
        OutlinedButton(onClick = onDownload, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Download PDF")
        }
        if (!state.isPro) {
            OutlinedButton(onClick = onExportWithoutSaving, modifier = Modifier.fillMaxWidth()) {
                Text("Export without saving")
            }
        }
    }
}
