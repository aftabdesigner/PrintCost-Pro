package com.printcostpro.feature.calculator

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.printcostpro.core.common.calc.CurrencyFormatter
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.database.prefs.AppPreferences
import com.printcostpro.core.designsystem.component.PrimaryAction
import com.printcostpro.core.designsystem.motion.pageEnter
import com.printcostpro.core.designsystem.motion.pressQuoteNavigationBarsPadding
import com.printcostpro.core.designsystem.motion.pressQuoteStatusBarsPadding
import com.printcostpro.core.designsystem.theme.pressQuotePalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TemplatesViewModel @Inject constructor(
    private val preferences: AppPreferences,
) : ViewModel() {
    private val _symbol = MutableStateFlow("$")
    val symbol: StateFlow<String> = _symbol.asStateFlow()

    init {
        viewModelScope.launch { _symbol.value = preferences.currency.first().symbol }
    }

    fun useTemplate(mode: PrintMode, onReady: () -> Unit) {
        viewModelScope.launch {
            val currency = preferences.currency.first().code
            preferences.setWorkingJobJson(JobJson.encodeWorking(starterWorkingJob(mode, currency)))
            preferences.setPricedCurrency(currency)
            onReady()
        }
    }
}

@Composable
fun TemplatesRoute(
    onBack: () -> Unit,
    onReview: (PrintMode) -> Unit,
) {
    val palette = pressQuotePalette()
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .pressQuoteStatusBarsPadding()
            .pressQuoteNavigationBarsPadding()
            .pageEnter()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            Text("Browse templates", style = MaterialTheme.typography.titleLarge)
        }
        Text("Examples only. Check every rate before use.", color = palette.mut)
        PrintMode.entries.forEach { mode ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(palette.paper)
                    .border(1.dp, palette.line, RoundedCornerShape(13.dp))
                    .clickable { onReview(mode) }
                    .padding(14.dp)
                    .heightIn(min = 64.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(templateArt(mode)),
                    contentDescription = starterName(mode),
                    modifier = Modifier.size(56.dp),
                    contentScale = ContentScale.Fit,
                )
                Spacer(Modifier.size(12.dp))
                Column {
                    Text(starterName(mode), style = MaterialTheme.typography.titleMedium)
                    Text(mode.name.replace('_', ' '), color = palette.mut)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateReviewRoute(
    mode: PrintMode,
    onBack: () -> Unit,
    onUse: () -> Unit,
    viewModel: TemplatesViewModel = hiltViewModel(),
) {
    val symbol by viewModel.symbol.collectAsStateWithLifecycle()
    val palette = pressQuotePalette()
    val preview = starterState(mode, CalculatorUiState())
    var showReview by remember { mutableStateOf(true) }
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .pressQuoteStatusBarsPadding()
            .pressQuoteNavigationBarsPadding()
            .pageEnter()
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            Text("Review sample costs", style = MaterialTheme.typography.titleLarge)
        }
        Text("Sample rates · Replace with your shop costs.", color = palette.mut)
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(starterName(mode), style = MaterialTheme.typography.headlineMedium)
            Text("Quantity ${preview.quantity}")
            Text("Garment / blank ${preview.garmentCost}")
            Text("Pricing ${preview.pricingPercent}% ${preview.pricingMode.name.lowercase()}")
            Text("These sample values stay unchanged until you use a reviewed copy.", color = palette.mut)
        }
        val summary = previewSummary(mode)
        Text(
            "Cost ${CurrencyFormatter.format(summary.unitCost, symbol)}  |  Sell ${CurrencyFormatter.format(summary.unitSuggestedPrice, symbol)}  |  ${"%.0f".format(summary.profitMarginPercent)}% margin",
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))
        PrimaryAction("Use reviewed costs ✓", onClick = { showReview = true })
        Spacer(Modifier.height(8.dp))
    }
    if (showReview) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { showReview = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Use these rates?", style = MaterialTheme.typography.headlineMedium)
                    Text("✕", modifier = Modifier.clickable { showReview = false }.padding(8.dp))
                }
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(palette.tone),
                    contentAlignment = Alignment.Center,
                ) { Text("✓", color = palette.accent, style = MaterialTheme.typography.titleLarge) }
                Text("These are example costs. Check that they match your shop before using them in a quote.")
                PrimaryAction("I reviewed the rates", onClick = { viewModel.useTemplate(mode, onUse) })
                Text(
                    "Cancel",
                    color = palette.accent,
                    modifier = Modifier.align(Alignment.CenterHorizontally).clickable { showReview = false }.padding(12.dp),
                )
            }
        }
    }
}

private fun previewSummary(mode: PrintMode): com.printcostpro.core.common.model.CostBreakdown {
    val state = starterState(mode, CalculatorUiState())
    val qty = state.quantity.toIntOrNull() ?: 0
    val pricing = state.pricingPercent.toDoubleOrNull() ?: 0.0
    val waste = state.wastePercent.toDoubleOrNull() ?: 0.0
    fun s(value: String) = value.toDoubleOrNull() ?: 0.0
    return when (mode) {
        PrintMode.DTF_DTG -> com.printcostpro.core.common.calc.DtfDtgCalculator.calculate(
            com.printcostpro.core.common.calc.DtfDtgInputs(
                garmentCost = s(state.garmentCost),
                transferOrInkCost = s(state.transferOrInkCost),
                filmPowderCost = s(state.filmPowderCost),
                pressMinutes = s(state.pressMinutes),
                laborRatePerHour = s(state.laborRate),
                overheadPerUnit = s(state.overhead),
                wastePercent = waste,
                quantity = qty,
                pricingPercent = pricing,
            ),
        )
        PrintMode.EMBROIDERY -> com.printcostpro.core.common.calc.EmbroideryCalculator.calculate(
            com.printcostpro.core.common.calc.EmbroideryInputs(
                stitchCount = s(state.stitchCount),
                ratePerThousand = s(state.ratePerThousand),
                digitizingFee = s(state.digitizingFee),
                threadBackingCost = s(state.threadBacking),
                garmentCost = s(state.garmentCost),
                laborCost = s(state.embroideryLabor),
                quantity = qty,
                pricingPercent = pricing,
            ),
        )
        PrintMode.SUBLIMATION -> com.printcostpro.core.common.calc.SublimationCalculator.calculate(
            com.printcostpro.core.common.calc.SublimationInputs(
                blankCost = s(state.blankCost),
                paperInkTapeCost = s(state.paperInkTape),
                pressMinutes = s(state.pressMinutes),
                laborRatePerHour = s(state.laborRate),
                wastePercent = waste,
                quantity = qty,
                pricingPercent = pricing,
            ),
        )
        PrintMode.SCREEN_PRINT -> com.printcostpro.core.common.calc.ScreenPrintCalculator.calculate(
            com.printcostpro.core.common.calc.ScreenPrintInputs(
                garmentCost = s(state.garmentCost),
                screensSetupFee = s(state.screensSetupFee),
                inkColors = state.inkColors.toIntOrNull() ?: 0,
                inkCostPerColor = s(state.inkCostPerColor),
                laborCost = s(state.screenLabor),
                wastePercent = waste,
                quantity = qty,
                pricingPercent = pricing,
            ),
        )
        PrintMode.GANG_SHEET -> com.printcostpro.core.common.calc.GangSheetCalculator.calculate(
            com.printcostpro.core.common.calc.GangSheetInputs(
                sheetWidth = s(state.sheetWidth),
                sheetHeight = s(state.sheetHeight),
                designWidth = s(state.designWidth),
                designHeight = s(state.designHeight),
                spacing = s(state.spacing),
                margin = s(state.margin),
                sheetCost = s(state.sheetCost),
                quantity = qty,
                pricingPercent = pricing,
            ),
        ).breakdown
    }
}

private fun templateArt(mode: PrintMode): Int = when (mode) {
    PrintMode.DTF_DTG -> com.printcostpro.core.designsystem.R.drawable.artwork_0
    PrintMode.EMBROIDERY -> com.printcostpro.core.designsystem.R.drawable.artwork_1
    PrintMode.SUBLIMATION -> com.printcostpro.core.designsystem.R.drawable.artwork_2
    PrintMode.SCREEN_PRINT -> com.printcostpro.core.designsystem.R.drawable.artwork_3
    PrintMode.GANG_SHEET -> com.printcostpro.core.designsystem.R.drawable.artwork_4
}
