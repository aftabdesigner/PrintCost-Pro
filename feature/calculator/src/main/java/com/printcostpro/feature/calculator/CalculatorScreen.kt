package com.printcostpro.feature.calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.printcostpro.core.common.calc.CurrencyFormatter
import com.printcostpro.core.common.model.PricingMode
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.designsystem.component.BreakdownCard
import com.printcostpro.core.designsystem.component.NumericField
import com.printcostpro.core.designsystem.component.PrimaryAction
import com.printcostpro.core.designsystem.component.TextFieldLine

@Composable
fun CalculatorRoute(
    onCreateQuote: (QuoteDraft) -> Unit,
    onOpenPaywall: (String) -> Unit,
    viewModel: CalculatorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    is CalculatorEvent.Message -> snackbar.showSnackbar(event.text)
                    is CalculatorEvent.OpenQuote -> onCreateQuote(event.payload)
                    is CalculatorEvent.OpenPaywall -> onOpenPaywall(event.reason)
                }
            }
        }
    }
    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        CalculatorScreen(
            state = state,
            contentPadding = padding,
            onMode = viewModel::onMode,
            onUpdate = viewModel::update,
            onSaveRecipe = viewModel::saveRecipe,
            onCreateQuote = viewModel::createQuote,
        )
    }
}

@Composable
fun CalculatorScreen(
    state: CalculatorUiState,
    contentPadding: PaddingValues,
    onMode: (PrintMode) -> Unit,
    onUpdate: ((CalculatorUiState) -> CalculatorUiState) -> Unit,
    onSaveRecipe: () -> Unit,
    onCreateQuote: () -> Unit,
) {
    val symbol = state.currencySymbol
    val unitLabel = if (state.useCentimeters) "cm" else "in"
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title", contentType = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Cost Calculator", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Instant shop-floor pricing. No account required.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item(key = "modes", contentType = "tabs") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    items = PrintMode.entries,
                    key = { it.name },
                    contentType = { "mode" },
                ) { mode ->
                    FilterChip(
                        selected = state.mode == mode,
                        onClick = { onMode(mode) },
                        label = { Text(modeLabel(mode)) },
                    )
                }
            }
        }
        item(key = "common", contentType = "fields") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NumericField("Quantity", state.quantity, { value -> onUpdate { it.copy(quantity = value) } })
                NumericField(
                    if (state.pricingMode == PricingMode.MARGIN) "Margin %" else "Markup %",
                    state.pricingPercent,
                    { value -> onUpdate { it.copy(pricingPercent = value) } },
                    suffix = "%",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.pricingMode == PricingMode.MARGIN,
                        onClick = { onUpdate { it.copy(pricingMode = PricingMode.MARGIN) } },
                        label = { Text("Margin") },
                    )
                    FilterChip(
                        selected = state.pricingMode == PricingMode.MARKUP,
                        onClick = { onUpdate { it.copy(pricingMode = PricingMode.MARKUP) } },
                        label = { Text("Markup") },
                    )
                }
            }
        }
        item(key = "mode_fields_${state.mode.name}", contentType = "mode_fields") {
            ModeFields(state, unitLabel, onUpdate)
        }
        item(key = "results", contentType = "results") {
            if (state.result.isValid) {
                val extra = buildList {
                    addAll(state.result.lineItems.map { it.label to CurrencyFormatter.format(it.amount, symbol) })
                    if (state.gangExtra != null) add("Gang fit" to state.gangExtra)
                    add("Unit cost" to CurrencyFormatter.format(state.result.unitCost, symbol))
                    add("Total cost" to CurrencyFormatter.format(state.result.totalCost, symbol))
                    add("Gross profit" to CurrencyFormatter.format(state.result.grossProfit, symbol))
                    add("Profit margin" to "${"%.1f".format(state.result.profitMarginPercent)}%")
                }
                BreakdownCard(
                    title = "Live pricing",
                    rows = extra,
                    highlight = "Sell ${CurrencyFormatter.format(state.result.suggestedPrice, symbol)}",
                )
            } else {
                BreakdownCard(
                    title = "Check inputs",
                    rows = listOf("Status" to (state.result.errorMessage ?: "Enter valid job details.")),
                )
            }
        }
        item(key = "recipe_name", contentType = "save") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextFieldLine("Recipe name", state.recipeName, { value -> onUpdate { it.copy(recipeName = value) } })
                PrimaryAction("Save Recipe", onSaveRecipe, enabled = !state.isSaving)
                PrimaryAction("Create Quote PDF", onCreateQuote)
            }
        }
    }
}

@Composable
private fun ModeFields(
    state: CalculatorUiState,
    unitLabel: String,
    onUpdate: ((CalculatorUiState) -> CalculatorUiState) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        when (state.mode) {
            PrintMode.DTF_DTG -> {
                NumericField("Garment", state.garmentCost, { v -> onUpdate { it.copy(garmentCost = v) } }, suffix = state.currencySymbol)
                NumericField("Transfer / ink", state.transferOrInkCost, { v -> onUpdate { it.copy(transferOrInkCost = v) } }, suffix = state.currencySymbol)
                NumericField("Film / powder", state.filmPowderCost, { v -> onUpdate { it.copy(filmPowderCost = v) } }, suffix = state.currencySymbol)
                NumericField("Press time", state.pressMinutes, { v -> onUpdate { it.copy(pressMinutes = v) } }, suffix = "min")
                NumericField("Labor rate", state.laborRate, { v -> onUpdate { it.copy(laborRate = v) } }, suffix = "${state.currencySymbol}/hr")
                NumericField("Overhead / unit", state.overhead, { v -> onUpdate { it.copy(overhead = v) } }, suffix = state.currencySymbol)
                NumericField("Waste", state.wastePercent, { v -> onUpdate { it.copy(wastePercent = v) } }, suffix = "%")
            }
            PrintMode.EMBROIDERY -> {
                NumericField("Stitch count", state.stitchCount, { v -> onUpdate { it.copy(stitchCount = v) } })
                NumericField("Rate per 1k stitches", state.ratePerThousand, { v -> onUpdate { it.copy(ratePerThousand = v) } }, suffix = state.currencySymbol)
                NumericField("Digitizing fee", state.digitizingFee, { v -> onUpdate { it.copy(digitizingFee = v) } }, suffix = state.currencySymbol)
                NumericField("Thread / backing", state.threadBacking, { v -> onUpdate { it.copy(threadBacking = v) } }, suffix = state.currencySymbol)
                NumericField("Garment", state.garmentCost, { v -> onUpdate { it.copy(garmentCost = v) } }, suffix = state.currencySymbol)
                NumericField("Labor", state.embroideryLabor, { v -> onUpdate { it.copy(embroideryLabor = v) } }, suffix = state.currencySymbol)
                NumericField("Waste", state.wastePercent, { v -> onUpdate { it.copy(wastePercent = v) } }, suffix = "%")
            }
            PrintMode.SUBLIMATION -> {
                NumericField("Blank", state.blankCost, { v -> onUpdate { it.copy(blankCost = v) } }, suffix = state.currencySymbol)
                NumericField("Paper / ink / tape", state.paperInkTape, { v -> onUpdate { it.copy(paperInkTape = v) } }, suffix = state.currencySymbol)
                NumericField("Press time", state.pressMinutes, { v -> onUpdate { it.copy(pressMinutes = v) } }, suffix = "min")
                NumericField("Labor rate", state.laborRate, { v -> onUpdate { it.copy(laborRate = v) } }, suffix = "${state.currencySymbol}/hr")
                NumericField("Waste", state.wastePercent, { v -> onUpdate { it.copy(wastePercent = v) } }, suffix = "%")
            }
            PrintMode.SCREEN_PRINT -> {
                NumericField("Garment", state.garmentCost, { v -> onUpdate { it.copy(garmentCost = v) } }, suffix = state.currencySymbol)
                NumericField("Screens / setup fee", state.screensSetupFee, { v -> onUpdate { it.copy(screensSetupFee = v) } }, suffix = state.currencySymbol)
                NumericField("Ink colors", state.inkColors, { v -> onUpdate { it.copy(inkColors = v) } })
                NumericField("Ink cost per color", state.inkCostPerColor, { v -> onUpdate { it.copy(inkCostPerColor = v) } }, suffix = state.currencySymbol)
                NumericField("Labor", state.screenLabor, { v -> onUpdate { it.copy(screenLabor = v) } }, suffix = state.currencySymbol)
                NumericField("Waste", state.wastePercent, { v -> onUpdate { it.copy(wastePercent = v) } }, suffix = "%")
            }
            PrintMode.GANG_SHEET -> {
                NumericField("Sheet width", state.sheetWidth, { v -> onUpdate { it.copy(sheetWidth = v) } }, suffix = unitLabel)
                NumericField("Sheet height", state.sheetHeight, { v -> onUpdate { it.copy(sheetHeight = v) } }, suffix = unitLabel)
                NumericField("Design width", state.designWidth, { v -> onUpdate { it.copy(designWidth = v) } }, suffix = unitLabel)
                NumericField("Design height", state.designHeight, { v -> onUpdate { it.copy(designHeight = v) } }, suffix = unitLabel)
                NumericField("Spacing", state.spacing, { v -> onUpdate { it.copy(spacing = v) } }, suffix = unitLabel)
                NumericField("Margin", state.margin, { v -> onUpdate { it.copy(margin = v) } }, suffix = unitLabel)
                NumericField("Sheet cost", state.sheetCost, { v -> onUpdate { it.copy(sheetCost = v) } }, suffix = state.currencySymbol)
            }
        }
    }
}

private fun modeLabel(mode: PrintMode): String = when (mode) {
    PrintMode.DTF_DTG -> "DTF / DTG"
    PrintMode.EMBROIDERY -> "Embroidery"
    PrintMode.SUBLIMATION -> "Sublimation"
    PrintMode.SCREEN_PRINT -> "Screen"
    PrintMode.GANG_SHEET -> "Gang Sheet"
}
