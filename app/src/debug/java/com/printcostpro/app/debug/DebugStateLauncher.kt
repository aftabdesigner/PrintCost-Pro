package com.printcostpro.app.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.printcostpro.app.splash.SplashUiState
import com.printcostpro.app.splash.StudioLanguageScreen
import com.printcostpro.app.splash.StudioOnboardingScreen
import com.printcostpro.app.splash.StudioSplashScreen
import com.printcostpro.core.designsystem.motion.pressQuoteStatusBarsPadding
import com.printcostpro.core.designsystem.theme.PrintCostTheme
import com.printcostpro.core.designsystem.theme.pressQuotePalette
import com.printcostpro.feature.calculator.CalculatorScreen
import com.printcostpro.feature.calculator.CalculatorUiState
import com.printcostpro.feature.calculator.JobChoicesUiState
import com.printcostpro.feature.calculator.JobHomeScreen
import com.printcostpro.feature.paywall.PaywallScreen
import com.printcostpro.feature.paywall.PaywallUiState
import com.printcostpro.feature.quotes.QuoteEditorScreen
import com.printcostpro.feature.quotes.QuoteEditorUiState
import androidx.compose.foundation.layout.PaddingValues
import com.printcostpro.core.common.model.PrintMode

private val catalog = (1..95).map { id ->
    id to when (id) {
        1 -> "Splash"
        2 -> "Language"
        3 -> "Costing introduction"
        4 -> "Sheet introduction"
        5 -> "Quote introduction"
        6 -> "Job home"
        8 -> "DTF and DTG"
        31 -> "Quote builder"
        35 -> "Free preview"
        75 -> "Yearly plan"
        93 -> "Compare order sizes"
        94 -> "Review sample rates"
        95 -> "Below cost warning"
        else -> "State $id"
    }
}

@Composable
fun DebugStateLauncherRoute(
    onOpen: (Int, Boolean) -> Unit,
    onClose: () -> Unit,
) {
    var dark by remember { mutableStateOf(false) }
    val palette = pressQuotePalette()
    Column(
        Modifier.fillMaxSize().background(palette.bg).pressQuoteStatusBarsPadding().padding(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Debug states 01–95", style = MaterialTheme.typography.headlineMedium)
            Text("Close", modifier = Modifier.clickable(onClick = onClose).padding(8.dp), color = palette.accent)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            FilterChip(selected = !dark, onClick = { dark = false }, label = { Text("Light") })
            FilterChip(selected = dark, onClick = { dark = true }, label = { Text("Dark") })
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(catalog, key = { it.first }) { (id, title) ->
                Text(
                    "%02d  %s".format(id, title),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.paper)
                        .clickable { onOpen(id, dark) }
                        .padding(14.dp)
                        .heightIn(min = 48.dp),
                )
            }
        }
    }
}

@Composable
fun DebugStateHost(
    stateId: Int,
    dark: Boolean,
    onClose: () -> Unit,
    onOpenPaywall: (String) -> Unit,
) {
    PrintCostTheme(darkTheme = dark) {
        when (stateId) {
            1 -> StudioSplashScreen(onContinue = onClose)
            2 -> StudioLanguageScreen(SplashUiState(language = "en"), {}, {}, onClose, firstRun = true)
            3 -> StudioOnboardingScreen(0, onClose, onClose)
            4 -> StudioOnboardingScreen(1, onClose, onClose)
            5 -> StudioOnboardingScreen(2, onClose, onClose)
            6 -> JobHomeScreen(
                state = JobChoicesUiState(recipeCount = 2, currencyCode = "USD", unitLabel = "in"),
                onCustomJob = onClose,
                onTemplates = onClose,
                onRecipes = onClose,
                onResume = onClose,
                onLanguage = onClose,
                onTour = onClose,
                onCurrency = onClose,
                onCancelReplace = onClose,
                onConfirmReplace = onClose,
            )
            8, 93 -> CalculatorScreen(
                state = debugCalculatorState(stateId),
                contentPadding = PaddingValues(),
                onMode = {},
                onUpdate = {},
                onStep = {},
                onReset = {},
                onSaveRecipe = {},
                onCreateQuote = {},
            )
            31, 35, 95 -> QuoteEditorScreen(
                state = QuoteEditorUiState(
                    quoteNumber = "Q-2026-0042",
                    customerName = "Northside Athletics",
                    customerEmail = "orders@example.com",
                    title = "Classic DTF tee",
                    quantity = 50,
                    unitCost = 7.0,
                    totalCost = 350.0,
                    suggestedPrice = 583.50,
                    taxPercent = "5",
                    discount = if (stateId == 95) "800" else "0",
                    showPreview = stateId == 35,
                    showBelowCost = stateId == 95,
                ),
                contentPadding = PaddingValues(),
                onUpdate = {},
                onPreview = {},
                onExport = {},
                onExportWithoutSaving = {},
                onOpenPaywall = onOpenPaywall,
            )
            75 -> PaywallScreen(PaywallUiState(yearlySelected = true), {}, {}, {}, onClose)
            else -> Column(Modifier.fillMaxSize().background(pressQuotePalette().bg).padding(24.dp)) {
                Text("State %02d".format(stateId), style = MaterialTheme.typography.headlineMedium)
                Text("This debug fixture opens the closest production screen for review.")
                Text("Close", modifier = Modifier.clickable(onClick = onClose).padding(12.dp), color = pressQuotePalette().accent)
            }
        }
    }
}

private fun debugCalculatorState(stateId: Int): CalculatorUiState {
    val embroidery = stateId == 93
    val base = if (embroidery) {
        com.printcostpro.feature.calculator.starterState(PrintMode.EMBROIDERY, CalculatorUiState())
    } else {
        CalculatorUiState()
    }
    val result = if (embroidery) {
        com.printcostpro.core.common.calc.EmbroideryCalculator.calculate(
            com.printcostpro.core.common.calc.EmbroideryInputs(
                stitchCount = 8000.0,
                ratePerThousand = 1.25,
                digitizingFee = 35.0,
                threadBackingCost = 0.60,
                garmentCost = 8.00,
                laborCost = 0.90,
                quantity = 50,
                pricingPercent = 40.0,
            ),
        )
    } else {
        com.printcostpro.core.common.calc.DtfDtgCalculator.calculate(
            com.printcostpro.core.common.calc.DtfDtgInputs(
                garmentCost = 4.5,
                transferOrInkCost = 1.25,
                filmPowderCost = 0.25,
                pressMinutes = 1.5,
                laborRatePerHour = 18.0,
                overheadPerUnit = 0.25,
                wastePercent = 5.0,
                quantity = 50,
                pricingPercent = 40.0,
            ),
        )
    }
    return base.copy(showCompare = stateId == 93, result = result)
}
