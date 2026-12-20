package com.printcostpro.feature.quotes

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import coil3.compose.AsyncImage
import com.printcostpro.core.common.calc.CurrencyFormatter
import com.printcostpro.core.common.locale.LocaleCatalog
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.common.model.QuoteJob
import com.printcostpro.core.common.model.QuoteStage
import com.printcostpro.core.designsystem.component.NumericField
import com.printcostpro.core.designsystem.component.PressQuoteChip
import com.printcostpro.core.designsystem.component.PrimaryAction
import com.printcostpro.core.designsystem.component.TextFieldLine
import com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage
import com.printcostpro.core.designsystem.motion.pageEnter
import com.printcostpro.core.designsystem.motion.paperFeed
import com.printcostpro.core.designsystem.motion.pressQuoteNavigationBarsPadding
import com.printcostpro.core.designsystem.motion.pressQuoteStatusBarsPadding
import com.printcostpro.core.designsystem.theme.BarlowCondensed
import com.printcostpro.core.designsystem.theme.pressQuotePalette
import com.printcostpro.core.pdf.QuoteShareHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun QuotesRoute(
    onOpenQuote: (Long) -> Unit,
    onOpenPaywall: (String) -> Unit,
    onNewQuote: () -> Unit = {},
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
        onNewQuote = onNewQuote,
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
    onNewQuote: () -> Unit = {},
) {
    val palette = pressQuotePalette()
    val lang = LocalPressQuoteLanguage.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val won = state.quotes.count { it.stage == QuoteStage.WON }
    val sent = state.quotes.count { it.stage == QuoteStage.SENT }
    val lost = state.quotes.count { it.stage == QuoteStage.LOST }
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .pressQuoteStatusBarsPadding()
            .pageEnter()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(LocaleCatalog.t(lang, "Quotes"), style = MaterialTheme.typography.headlineMedium, color = palette.ink)
            Box(
                Modifier.size(46.dp).clip(CircleShape).background(palette.paper).border(1.dp, palette.line, CircleShape).clickable(onClick = onNewQuote),
                contentAlignment = Alignment.Center,
            ) { Text("+", color = palette.ink, fontSize = 26.sp, fontWeight = FontWeight.Bold) }
        }
        TextFieldLine(LocaleCatalog.t(lang, "Search by customer or quote number"), state.query, onQuery)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(15.dp))
                .background(palette.paper)
                .border(1.dp, palette.line, RoundedCornerShape(15.dp))
                .clickable { onFilter(if (state.methodFilter == null) PrintMode.DTF_DTG else null) }
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("▤", color = palette.accent, modifier = Modifier.padding(end = 10.dp))
            Text(
                if (state.methodFilter == null) LocaleCatalog.t(lang, "All methods") else quoteModeLabel(state.methodFilter),
                color = palette.ink,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                if (state.isPro) "PRO" else "${state.quotes.size} / 5 ${LocaleCatalog.t(lang, "free")}",
                color = palette.accent,
                fontWeight = FontWeight.Bold,
            )
            Text(if (rtl) "‹" else "›", color = palette.mut, modifier = Modifier.padding(start = 8.dp))
        }
        if (state.quotes.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$won ${LocaleCatalog.t(lang, "won")}",
                    modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(palette.positive).padding(horizontal = 10.dp, vertical = 6.dp),
                    color = palette.gain,
                    fontWeight = FontWeight.Bold,
                )
                Text("   $sent ${LocaleCatalog.t(lang, "sent")}   ·   $lost ${LocaleCatalog.t(lang, "lost")}", color = palette.mut, modifier = Modifier.weight(1f))
                Text(LocaleCatalog.t(lang, "All quotes"), color = palette.mut)
            }
        }
        if (state.draftPresent) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(palette.paper).border(1.dp, palette.line, RoundedCornerShape(17.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Continue your draft?", color = palette.ink, style = MaterialTheme.typography.titleMedium)
                PressQuoteChip("Start fresh", false, onDiscardDraft)
            }
        }
        if (!state.isPro && state.quotes.size >= 5) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.warn).clickable { onOpenPaywall("unlimited_saved_jobs") }.padding(14.dp)) {
                Text("Free limit reached. Upgrade or delete an item.", color = palette.amber)
            }
        }
        when {
            state.quotes.isEmpty() && state.query.isBlank() && state.methodFilter == null -> {
                Column(Modifier.fillMaxWidth().padding(top = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(146.dp).clip(CircleShape).background(palette.tone), contentAlignment = Alignment.Center) {
                        Text("PQ", color = palette.accent, fontFamily = BarlowCondensed, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(LocaleCatalog.t(lang, "No quotes yet"), color = palette.ink, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 18.dp))
                    Text(LocaleCatalog.t(lang, "Your first saved quote will appear here."), color = palette.mut, modifier = Modifier.padding(top = 6.dp, bottom = 18.dp))
                    PrimaryAction("${LocaleCatalog.t(lang, "Price a job")}  →", onNewQuote)
                }
            }
            state.quotes.isEmpty() -> {
                Text(LocaleCatalog.t(lang, "No matching quotes"), color = palette.ink, style = MaterialTheme.typography.titleLarge)
                Text(LocaleCatalog.t(lang, "Try another name or print method."), color = palette.mut)
                PressQuoteChip(LocaleCatalog.t(lang, "Clear filters"), false, onClear)
            }
            else -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f, fill = false)) {
                    items(state.quotes, key = { it.id }, contentType = { "quote" }) { job ->
                        QuoteStudioCard(job, state, onOpenQuote, onActions, onStage)
                    }
                }
            }
        }
    }
    val actionsId = state.actionsForId
    if (actionsId != null) {
        val job = state.quotes.firstOrNull { it.id == actionsId }
        if (job != null) {
            Column(
                Modifier.padding(16.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(palette.paper).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Quote actions", style = MaterialTheme.typography.titleLarge, color = palette.ink)
                PressQuoteChip("Edit quote", false, { onOpenQuote(job.id) })
                PressQuoteChip("Duplicate", false, {
                    if (!state.isPro && state.quotes.size >= 5) onOpenPaywall("unlimited_saved_jobs") else onDuplicate(job)
                })
                PressQuoteChip(LocaleCatalog.t(lang, "Share PDF"), false, { onOpenQuote(job.id) })
                PressQuoteChip("Delete", false, { onAskDelete(job.id) })
                PressQuoteChip("Cancel", false, { onActions(null) })
            }
        }
    }
    val deleteId = state.pendingDeleteId
    if (deleteId != null) {
        Column(
            Modifier.padding(16.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(palette.paper).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Delete quote?", style = MaterialTheme.typography.titleLarge, color = palette.ink)
            Text("This cannot be undone.", color = palette.mut)
            PressQuoteChip("Delete", true, { onDelete(deleteId) })
            PressQuoteChip("Cancel", false, { onAskDelete(null) })
        }
    }
}

@Composable
private fun QuoteStudioCard(
    job: QuoteJob,
    state: QuotesUiState,
    onOpenQuote: (Long) -> Unit,
    onActions: (Long?) -> Unit,
    onStage: (QuoteJob, QuoteStage) -> Unit,
) {
    val palette = pressQuotePalette()
    val lang = LocalPressQuoteLanguage.current
    val profit = job.suggestedPrice - job.totalCost
    val margin = if (job.suggestedPrice > 0) ((profit / job.suggestedPrice) * 100).toInt() else 0
    val date = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(job.createdAtEpochMs.takeIf { it > 0 } ?: System.currentTimeMillis()))
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(palette.paper)
            .border(1.dp, palette.line, RoundedCornerShape(17.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                quoteModeLabel(job.mode),
                modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(palette.tone).padding(horizontal = 10.dp, vertical = 5.dp),
                color = palette.accent,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
            )
            Text(job.quoteNumber.ifBlank { "#${job.id}" }, color = palette.mut, modifier = Modifier.padding(start = 10.dp).weight(1f))
            Text("···", color = palette.mut, modifier = Modifier.clickable { onActions(job.id) }.padding(8.dp), fontSize = 20.sp)
        }
        Text(job.customerName.ifBlank { "Valued Customer" }, color = palette.ink, style = MaterialTheme.typography.titleLarge, modifier = Modifier.clickable { onOpenQuote(job.id) })
        Text("${job.quantity} ${LocaleCatalog.t(lang, "pcs")}  ·  $date", color = palette.mut)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(CurrencyFormatter.format(job.suggestedPrice, state.currencySymbol), color = palette.ink, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 26.sp, modifier = Modifier.weight(1f))
            Text(
                "${CurrencyFormatter.format(profit, state.currencySymbol)}  ·  $margin%",
                modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (profit > 0) palette.positive else palette.warn).padding(horizontal = 10.dp, vertical = 6.dp),
                color = if (profit > 0) palette.gain else palette.amber,
                fontWeight = FontWeight.Bold,
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(palette.line))
        Row(Modifier.fillMaxWidth()) {
            Text(
                LocaleCatalog.t(lang, "Preview"),
                color = palette.accent,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).clickable { onOpenQuote(job.id) }.padding(vertical = 10.dp),
            )
            Text(
                LocaleCatalog.t(lang, "Share PDF"),
                color = palette.accent,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).clickable { onOpenQuote(job.id) }.padding(vertical = 10.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.soft).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            QuoteStage.entries.forEach { stage ->
                val selected = job.stage == stage
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (selected) palette.paper else Color.Transparent)
                        .clickable { onStage(job, stage) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(LocaleCatalog.t(lang, stage.label()), color = if (selected) palette.accent else palette.mut, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun QuoteEditorRoute(
    onOpenPaywall: (String) -> Unit,
    onBack: () -> Unit = {},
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
            onBack = onBack,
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
    onBack: () -> Unit = {},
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
    val lang = LocalPressQuoteLanguage.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    if (state.showPreview) {
        Column(
            Modifier
                .fillMaxSize()
                .background(palette.bg)
                .padding(contentPadding)
                .pressQuoteStatusBarsPadding()
                .pressQuoteNavigationBarsPadding()
                .pageEnter(),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (rtl) "→" else "←", color = palette.ink, fontSize = 22.sp, modifier = Modifier.clickable {
                    onUpdate { it.copy(showPreview = false) }
                    onBack()
                }.padding(8.dp))
                Text(LocaleCatalog.t(lang, "Quote preview"), color = palette.ink, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f).padding(start = 8.dp))
                Text("↗", color = palette.ink, fontSize = 20.sp, modifier = Modifier.padding(8.dp))
            }
            Row(
                Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(palette.soft).padding(4.dp),
            ) {
                listOf("A4" to LocaleCatalog.t(lang, "A4"), "Letter" to LocaleCatalog.t(lang, "US Letter")).forEach { (value, label) ->
                    val selected = state.paper == value
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).background(if (selected) palette.paper else Color.Transparent).clickable { onUpdate { it.copy(paper = value) } }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, color = if (selected) palette.accent else palette.mut, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (state.paper == "Letter") 430.dp else 470.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White)
                        .border(1.dp, palette.line, RoundedCornerShape(4.dp))
                        .paperFeed(state.showPreview to state.paper)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Inkline Studio", color = Color(0xFF111413), fontWeight = FontWeight.Bold)
                            Text("Customer quote", color = Color(0xFF595D58), fontSize = 12.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("QUOTE", color = Color(0xFF193FEB), fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                            Text(state.quoteNumber, color = Color(0xFF595D58), fontSize = 12.sp)
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFD8DBD2)))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("BILL TO", color = Color(0xFF595D58), fontSize = 11.sp)
                            Text(state.customerName.ifBlank { "Customer" }, color = Color(0xFF111413), fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("METHOD", color = Color(0xFF595D58), fontSize = 11.sp)
                            Text(quoteModeLabel(state.mode), color = Color(0xFF111413), fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(Modifier.fillMaxWidth().background(Color(0xFFF4F5F0)).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("DESCRIPTION", color = Color(0xFF595D58), fontSize = 9.sp, modifier = Modifier.weight(1.3f), maxLines = 1)
                        Text("QTY", color = Color(0xFF595D58), fontSize = 9.sp, modifier = Modifier.weight(0.45f), maxLines = 1)
                        Text("UNIT PRICE", color = Color(0xFF595D58), fontSize = 9.sp, modifier = Modifier.weight(0.9f), maxLines = 1)
                        Text("AMOUNT", color = Color(0xFF595D58), fontSize = 9.sp, modifier = Modifier.weight(0.8f), maxLines = 1)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(state.title.ifBlank { quoteModeLabel(state.mode) }, color = Color(0xFF111413), modifier = Modifier.weight(1.4f), fontWeight = FontWeight.Bold)
                        Text("${state.quantity}", color = Color(0xFF111413), modifier = Modifier.weight(0.5f))
                        Text(CurrencyFormatter.format(if (state.quantity > 0) state.suggestedPrice / state.quantity else 0.0, state.currencySymbol), color = Color(0xFF111413), modifier = Modifier.weight(0.8f))
                        Text(CurrencyFormatter.format(amounts.subtotal, state.currencySymbol), color = Color(0xFF111413), modifier = Modifier.weight(0.8f))
                    }
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                        Text("Subtotal    ${CurrencyFormatter.format(amounts.subtotal, state.currencySymbol)}", color = Color(0xFF111413))
                        if (amounts.discount > 0) Text("Discount    ${CurrencyFormatter.format(amounts.discount, state.currencySymbol)}", color = Color(0xFF111413))
                        Text("Tax    ${CurrencyFormatter.format(amounts.tax, state.currencySymbol)}", color = Color(0xFF111413))
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color(0xFF193FEB)).padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("TOTAL", color = Color.White, fontWeight = FontWeight.Bold)
                        Text(CurrencyFormatter.format(amounts.total, state.currencySymbol), color = Color.White, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    }
                    val photo = state.photoUri
                    if (photo != null) {
                        AsyncImage(model = photo, contentDescription = "Design proof", modifier = Modifier.fillMaxWidth())
                    }
                    Text("Notes & terms", color = Color(0xFF111413), fontWeight = FontWeight.Bold)
                    Text(state.notes.ifBlank { "Thank you for your business." }, color = Color(0xFF595D58), fontSize = 12.sp)
                    Spacer(Modifier.height(24.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Thank you for your business.", color = Color(0xFF595D58), fontSize = 11.sp)
                        Text("Generated with PressQuote", color = Color(0xFF595D58), fontSize = 11.sp)
                    }
                }
                Text(
                    LocaleCatalog.t(lang, "Tap to enlarge. Costs and profit stay private."),
                    color = palette.mut,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
                val error = state.error
                if (error != null) Text(error, color = palette.danger, modifier = Modifier.padding(top = 8.dp))
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .weight(0.8f)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(palette.tone)
                        .clickable { onUpdate { it.copy(showPreview = false) } },
                    contentAlignment = Alignment.Center,
                ) { Text(LocaleCatalog.t(lang, "Edit"), color = palette.accent, fontWeight = FontWeight.Bold) }
                Box(Modifier.weight(1.6f)) {
                    PrimaryAction(
                        if (state.isExporting) "Creating PDF…" else "${LocaleCatalog.t(lang, "Save & share PDF")}  →",
                        onExport,
                        enabled = !state.isExporting,
                    )
                }
            }
        }
        return
    }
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
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(LocaleCatalog.t(lang, "Create quote"), style = MaterialTheme.typography.headlineMedium, color = palette.ink)
            Text(
                state.quoteNumber.ifBlank { LocaleCatalog.t(lang, "Quote number") },
                modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(palette.tone).padding(horizontal = 10.dp, vertical = 6.dp),
                color = palette.accent,
            )
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF15201B)).padding(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(state.title.ifBlank { "Classic DTF tee" }, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(LocaleCatalog.t(lang, "Edit"), color = Color(0xFFDBFF46))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${state.quantity} × ${CurrencyFormatter.format(if (state.quantity > 0) state.suggestedPrice / state.quantity else state.suggestedPrice, state.currencySymbol)}", color = Color.White)
                Text(CurrencyFormatter.format(state.suggestedPrice, state.currencySymbol), color = Color.White, style = MaterialTheme.typography.titleLarge)
            }
        }
        Text(LocaleCatalog.t(lang, "Customer & item"), style = MaterialTheme.typography.titleMedium, color = palette.ink)
        TextFieldLine(
            LocaleCatalog.t(lang, "Name"),
            state.customerName,
            { v -> onUpdate { it.copy(customerName = v, customerNameError = null, error = null) } },
            isError = state.customerNameError != null,
            supportingText = state.customerNameError,
        )
        TextFieldLine(LocaleCatalog.t(lang, "Phone"), state.customerPhone, { v -> onUpdate { it.copy(customerPhone = v) } })
        TextFieldLine(LocaleCatalog.t(lang, "Email"), state.customerEmail, { v -> onUpdate { it.copy(customerEmail = v) } })
        TextFieldLine(LocaleCatalog.t(lang, "Description"), state.title, { v -> onUpdate { it.copy(title = v) } })
        TextFieldLine(
            LocaleCatalog.t(lang, "Quote number"),
            state.quoteNumber,
            { v -> onUpdate { it.copy(quoteNumber = v, quoteNumberEdited = true, error = null) } },
        )
        Text("Adjustments", style = MaterialTheme.typography.titleMedium, color = palette.ink)
        NumericField("Tax %", state.taxPercent, { v -> onUpdate { it.copy(taxPercent = v) } }, suffix = "%")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PressQuoteChip(state.currencySymbol, !state.discountIsPercent, { onUpdate { it.copy(discountIsPercent = false) } })
            PressQuoteChip("%", state.discountIsPercent, { onUpdate { it.copy(discountIsPercent = true) } })
        }
        NumericField("Discount", state.discount, { v -> onUpdate { it.copy(discount = v) } })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("7", "14", "30").forEach { days ->
                PressQuoteChip("$days days", state.validityDays == days, { onUpdate { it.copy(validityDays = days) } })
            }
        }
        TextFieldLine("Notes & payment terms", state.notes, { v -> onUpdate { it.copy(notes = v) } }, singleLine = false)
        PressQuoteChip(if (state.photoUri == null) "Add design proof" else "Replace image", false, {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        })
        if (state.imageError) {
            Text("Image unavailable. Try a JPEG or PNG file. You can also continue without artwork.", color = palette.danger)
        }
        PressQuoteChip(if (state.isPro) "Show shop logo" else "Remove app footer  ·  PRO", state.showLogo, {
            if (!state.isPro) onOpenPaywall("custom_branding") else onUpdate { it.copy(showLogo = !state.showLogo) }
        })
        val error = state.error
        if (error != null && state.customerNameError == null) Text(error, color = palette.danger)
        Text("Quote total  ${CurrencyFormatter.format(amounts.total, state.currencySymbol)}", style = MaterialTheme.typography.titleLarge, color = palette.ink)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.weight(1f).heightIn(min = 56.dp).clip(RoundedCornerShape(15.dp)).background(palette.tone).clickable(onClick = onPreview),
                contentAlignment = Alignment.Center,
            ) { Text("Preview quote", color = palette.accent, fontWeight = FontWeight.Bold) }
            Box(Modifier.weight(1.4f)) {
                PrimaryAction(if (state.isExporting) "Creating PDF…" else "${LocaleCatalog.t(lang, "Save & share PDF")}  →", onExport, enabled = !state.isExporting)
            }
        }
        if (state.showBelowCost) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(palette.paper).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("This quote is below cost", style = MaterialTheme.typography.headlineMedium, color = palette.ink)
                Text("The discount makes this job unprofitable. Check your price before sending it.", color = palette.mut)
                PrimaryAction("Preview anyway", onPreviewAnyway)
                PressQuoteChip("Edit discount", false, onEditDiscount)
            }
        }
        PressQuoteChip("Download PDF", false, onDownload)
        if (!state.isPro) {
            PressQuoteChip("Export without saving", false, onExportWithoutSaving)
        }
    }
}

private fun quoteModeLabel(mode: PrintMode?): String = when (mode) {
    PrintMode.DTF_DTG -> "DTF / DTG"
    PrintMode.EMBROIDERY -> "Embroidery"
    PrintMode.SUBLIMATION -> "Sublimation"
    PrintMode.SCREEN_PRINT -> "Screen Print"
    PrintMode.GANG_SHEET -> "Gang sheet"
    null -> "All methods"
}
