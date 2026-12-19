package com.printcostpro.feature.quotes

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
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
import com.printcostpro.core.common.model.QuoteJob
import com.printcostpro.core.designsystem.component.EmptyState
import com.printcostpro.core.designsystem.component.NumericField
import com.printcostpro.core.designsystem.component.PrimaryAction
import com.printcostpro.core.designsystem.component.TextFieldLine
import com.printcostpro.core.pdf.QuoteShareHelper

@Composable
fun QuotesRoute(
    onOpenQuote: (Long) -> Unit,
    viewModel: QuotesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    QuotesScreen(state = state, onQuery = viewModel::onQuery, onOpenQuote = onOpenQuote, onDelete = viewModel::delete)
}

@Composable
fun QuotesScreen(
    state: QuotesUiState,
    onQuery: (String) -> Unit,
    onOpenQuote: (Long) -> Unit,
    onDelete: (Long) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Job History", style = MaterialTheme.typography.headlineMedium)
        TextFieldLine("Search customer or notes", state.query, onQuery)
        if (state.quotes.isEmpty()) {
            EmptyState("No quotes yet", "Create a quote from the calculator to see it here.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.quotes, key = { it.id }, contentType = { "quote" }) { job ->
                    QuoteRow(job, state.currencySymbol, onOpenQuote, onDelete)
                }
            }
        }
    }
}

@Composable
private fun QuoteRow(
    job: QuoteJob,
    symbol: String,
    onOpenQuote: (Long) -> Unit,
    onDelete: (Long) -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(job.customerName.ifBlank { "Walk-in" }, style = MaterialTheme.typography.titleMedium)
            Text("${job.mode.name.replace('_', ' ')}  •  qty ${job.quantity}")
            Text(CurrencyFormatter.format(job.suggestedPrice, symbol), style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = { onOpenQuote(job.id) }) { Text("Open") }
            OutlinedButton(onClick = { onDelete(job.id) }) { Text("Delete") }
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
    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        QuoteEditorScreen(
            state = state,
            contentPadding = padding,
            onUpdate = viewModel::update,
            onExport = viewModel::exportPdf,
        )
    }
}

@Composable
fun QuoteEditorScreen(
    state: QuoteEditorUiState,
    contentPadding: PaddingValues,
    onUpdate: ((QuoteEditorUiState) -> QuoteEditorUiState) -> Unit,
    onExport: () -> Unit,
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        onUpdate { it.copy(photoUri = uri?.toString()) }
    }
    Column(
        Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Quote Builder", style = MaterialTheme.typography.headlineMedium)
        TextFieldLine("Customer name", state.customerName, { v -> onUpdate { it.copy(customerName = v) } })
        TextFieldLine("Customer contact", state.customerContact, { v -> onUpdate { it.copy(customerContact = v) } })
        NumericField("Tax %", state.taxPercent, { v -> onUpdate { it.copy(taxPercent = v) } }, suffix = "%")
        TextFieldLine("Notes", state.notes, { v -> onUpdate { it.copy(notes = v) } }, singleLine = false)
        OutlinedButton(
            onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        ) { Text(if (state.photoUri == null) "Add design photo" else "Change design photo") }
        val photo = state.photoUri
        if (photo != null) {
            AsyncImage(model = photo, contentDescription = "Design photo", modifier = Modifier.fillMaxWidth())
        }
        Text("Qty ${state.quantity}  •  ${CurrencyFormatter.format(state.suggestedPrice, state.currencySymbol)}")
        PrimaryAction(if (state.isExporting) "Creating PDF…" else "Export / Share PDF", onExport, enabled = !state.isExporting)
        if (!state.isPro) {
            Text(
                "Free PDFs include a small PrintCost footer. Pro unlocks shop branding.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
