package com.printcostpro.feature.calculator

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.printcostpro.core.common.calc.CompareOrderSizes
import com.printcostpro.core.common.calc.CurrencyFormatter
import com.printcostpro.core.common.calc.DtfDtgCalculator
import com.printcostpro.core.common.calc.DtfDtgInputs
import com.printcostpro.core.common.calc.EmbroideryCalculator
import com.printcostpro.core.common.calc.EmbroideryInputs
import com.printcostpro.core.common.calc.GangSheetCalculator
import com.printcostpro.core.common.calc.GangSheetInputs
import com.printcostpro.core.common.calc.ScreenPrintCalculator
import com.printcostpro.core.common.calc.ScreenPrintInputs
import com.printcostpro.core.common.calc.SublimationCalculator
import com.printcostpro.core.common.calc.SublimationInputs
import com.printcostpro.core.common.model.CostBreakdown
import com.printcostpro.core.common.model.PricingMode
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.designsystem.R
import com.printcostpro.core.designsystem.component.NumericField
import com.printcostpro.core.designsystem.component.PressQuoteBrandMark
import com.printcostpro.core.designsystem.component.PrimaryAction
import com.printcostpro.core.designsystem.motion.levitateArtwork
import com.printcostpro.core.designsystem.motion.motionDuration
import com.printcostpro.core.designsystem.motion.pageEnter
import com.printcostpro.core.designsystem.motion.pressQuoteStatusBarsPadding
import com.printcostpro.core.designsystem.motion.priceStamp
import com.printcostpro.core.designsystem.motion.productSwitch
import com.printcostpro.core.designsystem.motion.rememberFillProgress
import com.printcostpro.core.designsystem.motion.rememberReducedMotion
import com.printcostpro.core.designsystem.motion.snapSelect
import com.printcostpro.core.designsystem.motion.tileEnter
import com.printcostpro.core.designsystem.theme.AcidLime
import com.printcostpro.core.designsystem.theme.BarlowCondensed
import com.printcostpro.core.designsystem.theme.CobaltBrush
import com.printcostpro.core.designsystem.theme.MidnightBrush
import com.printcostpro.core.designsystem.theme.ProductGradients
import com.printcostpro.core.designsystem.theme.TabularPrice
import com.printcostpro.core.designsystem.theme.pressQuotePalette

@Composable
fun CalculatorRoute(
    onCreateQuote: (QuoteDraft) -> Unit,
    onOpenPaywall: (String) -> Unit,
    onNewJob: () -> Unit = {},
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
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        CalculatorScreen(
            state = state,
            contentPadding = padding,
            onMode = viewModel::onMode,
            onUpdate = viewModel::update,
            onStep = viewModel::stepQuantity,
            onQuantity = viewModel::onQuantityChange,
            onReset = viewModel::resetStarter,
            onSaveRecipe = { viewModel.saveRecipe(false) },
            onCreateQuote = viewModel::createQuote,
            onNewJob = onNewJob,
            onUpdateRecipe = { viewModel.saveRecipe(true) },
            onReviewRates = viewModel::markRatesReviewed,
            onCompareQuantity = viewModel::applyCompareQuantity,
            batchCsv = viewModel::batchCsv,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    state: CalculatorUiState,
    contentPadding: PaddingValues,
    onMode: (PrintMode) -> Unit,
    onUpdate: ((CalculatorUiState) -> CalculatorUiState) -> Unit,
    onStep: (Int) -> Unit,
    onQuantity: (String) -> Unit = {},
    onReset: () -> Unit,
    onSaveRecipe: () -> Unit,
    onCreateQuote: () -> Unit,
    onNewJob: () -> Unit = {},
    onUpdateRecipe: () -> Unit = {},
    onReviewRates: () -> Unit = {},
    onCompareQuantity: (Int) -> Unit = {},
    batchCsv: () -> String? = { null },
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val palette = pressQuotePalette()
    val symbol = state.currencySymbol
    val unitLabel = if (state.useCentimeters) "cm" else "in"
    val artwork = artworkFor(state.mode)
    val gradient = ProductGradients[modeIndex(state.mode)]

    val reduced = rememberReducedMotion()
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(contentPadding)
            .pressQuoteStatusBarsPadding()
            .pageEnter(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PressQuoteBrandMark(size = 35.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                "PRESSQUOTE",
                modifier = Modifier.weight(1f),
                fontFamily = BarlowCondensed,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                fontSize = 29.sp,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Text(
                "${state.currencyCode} · $unitLabel",
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.paper)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
            IconButton(onClick = onNewJob) { Icon(Icons.Outlined.Add, contentDescription = "New job") }
            IconButton(onClick = { onUpdate { it.copy(showGuide = true) } }) {
                Icon(Icons.Outlined.HelpOutline, contentDescription = "Help")
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(PrintMode.entries, key = { it.name }, contentType = { "mode" }) { mode ->
                val selected = state.mode == mode
                Column(
                    Modifier
                        .snapSelect(selected)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (selected) palette.tone else Color.Transparent)
                        .clickable { onMode(mode) }
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .heightIn(min = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(artworkFor(mode)),
                        contentDescription = modeLabel(mode),
                        modifier = Modifier.size(28.dp),
                    )
                    Text(modeLabel(mode), color = if (selected) palette.accent else palette.mut, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        AnimatedContent(
            targetState = state.mode,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                val ms = motionDuration(reduced, 360)
                (fadeIn(tween(ms)) + slideInHorizontally(tween(ms)) { it / 10 }) togetherWith fadeOut(tween(ms / 2))
            },
            label = "modeBody",
        ) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "recipe", contentType = "recipe") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(gradient))
                        .clickable { onUpdate { it.copy(showRecipes = true) } }
                        .padding(16.dp),
                ) {
                    Column(Modifier.padding(bottom = 4.dp, end = 96.dp)) {
                        Text(state.jobLabel, style = MaterialTheme.typography.labelLarge, color = Color(0xFF323932))
                        Text(state.recipeName.ifBlank { starterName(state.mode) }, style = MaterialTheme.typography.headlineMedium, color = Color(0xFF111413))
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Change recipe ▾",
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xE8FFFFFF))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            color = Color(0xFF372760),
                        )
                    }
                    Image(
                        painter = painterResource(artwork),
                        contentDescription = state.recipeName,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(120.dp)
                            .productSwitch(state.mode)
                            .levitateArtwork(),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
            item(key = "qty", contentType = "qty") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(palette.paper)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(com.printcostpro.core.common.locale.LocaleCatalog.t(com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current, "Order quantity"), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.soft)
                            .clickable { onStep(-1) },
                        contentAlignment = Alignment.Center,
                    ) { Text("−", color = palette.accent, style = MaterialTheme.typography.titleLarge) }
                    BasicTextField(
                        value = state.quantity,
                        onValueChange = onQuantity,
                        modifier = Modifier.width(56.dp),
                        textStyle = MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center, color = palette.ink),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CobaltBrush)
                            .clickable { onStep(1) },
                        contentAlignment = Alignment.Center,
                    ) { Text("+", color = Color.White, style = MaterialTheme.typography.titleLarge) }
                }
                val qty = state.quantity.toIntOrNull() ?: 0
                if (qty < 1) {
                    Text(
                        "Quantity must be at least 1.",
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.warn)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        color = palette.amber,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            if (state.ratesNeedReview) {
                item(key = "currency-review", contentType = "review") {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(palette.warn)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Currency changed. Amounts were not converted. Review these rates before saving or sharing.")
                        OutlinedButton(onClick = onReviewRates) { Text("I reviewed these rates") }
                    }
                }
            }
            item(key = "quick", contentType = "quick") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickCard(
                        title = if (state.mode == PrintMode.GANG_SHEET) "Sheet setup" else "Job costs",
                        subtitle = if (state.mode == PrintMode.GANG_SHEET) {
                            "${state.sheetWidth} × ${state.sheetHeight} $unitLabel"
                        } else {
                            "${CurrencyFormatter.format(state.result.unitCost, symbol)} / pc"
                        },
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdate { it.copy(showCosts = true) } },
                    )
                    QuickCard(
                        title = "Pricing",
                        subtitle = "${state.pricingPercent}% ${if (state.pricingMode == PricingMode.MARGIN) "margin" else "markup"}",
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdate { it.copy(showPricing = true) } },
                    )
                }
            }
            item(key = "result-${state.quantity}-${state.result.grossProfit}-${state.result.suggestedPrice}", contentType = "result") {
                ResultCard(state, symbol)
            }
            item(key = "compare", contentType = "compare") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(palette.tone)
                        .clickable { onUpdate { it.copy(showCompare = true) } }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(com.printcostpro.core.common.locale.LocaleCatalog.t(com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current, "Compare order sizes"), color = palette.accent, style = MaterialTheme.typography.titleMedium)
                    Text("↗", color = palette.accent)
                }
            }
            if (state.mode == PrintMode.GANG_SHEET && state.gang != null && state.result.isValid) {
                item(key = "gang", contentType = "gang") {
                    GangLayoutCard(state)
                }
            }
            if (state.mode == PrintMode.GANG_SHEET) {
                item(key = "batch", contentType = "batch") {
                    OutlinedButton(
                        onClick = {
                            if (!state.isPro) {
                                onCreateQuote()
                            } else {
                                val csv = batchCsv()
                                if (csv != null) {
                                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        type = "text/csv"
                                        putExtra(android.content.Intent.EXTRA_TEXT, csv)
                                    }
                                    context.startActivity(android.content.Intent.createChooser(send, "Export CSV"))
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                    ) { Text("Batch costing & export") }
                }
            }
        }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .background(palette.bg)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onSaveRecipe,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                enabled = !state.isSaving,
                shape = RoundedCornerShape(10.dp),
            ) { Text(if (state.sourceRecipeId > 0L) "Save as new" else "Save recipe") }
            if (state.sourceRecipeId > 0L) {
                OutlinedButton(
                    onClick = onUpdateRecipe,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                ) { Text("Update") }
            }
            Box(Modifier.weight(1.4f)) {
                PrimaryAction("Create quote →", onCreateQuote)
            }
        }
    }

    if (state.showCosts) {
        ModalBottomSheet(
            onDismissRequest = { onUpdate { it.copy(showCosts = false) } },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            CostSheet(state, unitLabel, onUpdate)
        }
    }
    if (state.showPricing) {
        ModalBottomSheet(
            onDismissRequest = { onUpdate { it.copy(showPricing = false) } },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            PricingSheet(state, onUpdate)
        }
    }
    if (state.showRecipes) {
        ModalBottomSheet(
            onDismissRequest = { onUpdate { it.copy(showRecipes = false) } },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                Modifier
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Choose a recipe", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(8.dp))
                PrintMode.entries.forEachIndexed { index, mode ->
                    Text(
                        starterName(mode),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (state.mode == mode) palette.tone else palette.soft)
                            .clickable {
                                onMode(mode)
                                onUpdate { it.copy(showRecipes = false) }
                            }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                    )
                    if (index < PrintMode.entries.lastIndex) {
                        HorizontalDivider(color = palette.line)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
    if (state.showCompare) {
        ModalBottomSheet(
            onDismissRequest = { onUpdate { it.copy(showCompare = false) } },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            CompareOrderSheet(state, symbol, onCompareQuantity) {
                onUpdate { it.copy(showCompare = false) }
            }
        }
    }
    if (state.showGuide) {
        ModalBottomSheet(
            onDismissRequest = { onUpdate { it.copy(showGuide = false) } },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Quick guide", style = MaterialTheme.typography.headlineMedium)
                Text("At $10 cost, a 50% margin gives $20. A 50% markup gives $15.")
                Text("A $30 setup adds $3 per piece for 10, or $0.30 per piece for 100.")
                Text("Compare 0° and 90° layouts. Whole sheets are charged, including empty slots.")
                PrimaryAction("Got it", onClick = { onUpdate { it.copy(showGuide = false) } })
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun ResultCard(state: CalculatorUiState, symbol: String) {
    val result = state.result
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(MidnightBrush)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
            if (!result.isValid) {
            Text(result.errorMessage ?: "Check your inputs", color = Color.White, style = MaterialTheme.typography.titleLarge)
            Text(
                when {
                    result.errorMessage?.contains("Margin") == true -> "Margin must be below 100%."
                    result.errorMessage?.contains("fit") == true -> "Design exceeds printable sheet area. Check sizes and spacing."
                    else -> "Enter a valid, non-negative amount."
                },
                color = Color(0xFFFF95AC),
            )
            return
        }
        if (result.grossProfit <= 0.0) {
            Text("Zero profit. Raise the selling price or lower costs.", color = Color(0xFFFFD28A))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Gross profit", color = Color(0xFFC3C7BD))
                Text(
                    CurrencyFormatter.format(result.grossProfit, symbol),
                    modifier = Modifier.priceStamp(result.grossProfit),
                    style = TabularPrice,
                    color = AcidLime,
                )
            }
            MarginRing(result.profitMarginPercent)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Selling price", color = Color(0xFFC3C7BD))
                Text(CurrencyFormatter.format(result.unitSuggestedPrice, symbol), color = Color.White, style = MaterialTheme.typography.titleLarge)
                Text("Unit cost ${CurrencyFormatter.format(result.unitCost, symbol)}", color = Color(0xFFC3C7BD), style = MaterialTheme.typography.bodyMedium)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Order total", color = Color(0xFFC3C7BD))
                Text(CurrencyFormatter.format(result.suggestedPrice, symbol), color = Color.White, style = MaterialTheme.typography.titleLarge)
                Text("Total cost ${CurrencyFormatter.format(result.totalCost, symbol)}", color = Color(0xFFC3C7BD), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color = Color.White) {
    Column {
        Text(label, color = Color(0xFFC3C7BD), style = MaterialTheme.typography.bodyMedium)
        Text(value, modifier = Modifier.priceStamp(value), color = color, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun GangLayoutCard(state: CalculatorUiState) {
    val palette = pressQuotePalette()
    val gang = state.gang ?: return
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(palette.paper)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val cols = gang.columns.coerceIn(1, 8)
        val rows = gang.rows.coerceIn(1, 10)
        Column(
            Modifier
                .width(83.dp)
                .height(140.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.soft)
                .padding(4.dp),
        ) {
            repeat(rows) { r ->
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    repeat(cols) { c ->
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(1.dp)
                                .tileEnter(r * cols + c)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (c % 2 == 0) Color(0xFF1E45FF) else Color(0xFF91ACFF)),
                        )
                    }
                }
            }
        }
        val fill = rememberFillProgress(gang.coveragePercent)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${gang.designsPerSheet} designs per sheet", style = MaterialTheme.typography.titleLarge)
            Text(
                if (gang.rotated) "90°  ·  +${gang.rotationGain} more" else "0°  ·  Best fit",
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(palette.positive)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                color = palette.gain,
            )
            Text("${gang.sheetsNeeded} sheets  ·  ${gang.spareSlots} spare slots", color = palette.mut)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.faint),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth((gang.coveragePercent / 100.0).toFloat().coerceIn(0f, 1f) * fill)
                        .height(6.dp)
                        .background(palette.accent),
                )
            }
            Text("${"%.1f".format(gang.coveragePercent)}% sheet coverage", color = palette.mut)
        }
    }
}

@Composable
private fun QuickCard(title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    val palette = pressQuotePalette()
    Column(
        modifier
            .clip(RoundedCornerShape(13.dp))
            .background(palette.paper)
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, color = palette.mut)
    }
}

@Composable
private fun CostSheet(
    state: CalculatorUiState,
    unitLabel: String,
    onUpdate: ((CalculatorUiState) -> CalculatorUiState) -> Unit,
) {
    Column(
        Modifier
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(if (state.mode == PrintMode.GANG_SHEET) "Sheet setup" else "Job costs", style = MaterialTheme.typography.headlineMedium)
        when (state.mode) {
            PrintMode.DTF_DTG -> {
                NumericField("Garment / blank", state.garmentCost, { v -> onUpdate { it.copy(garmentCost = v) } }, suffix = state.currencySymbol)
                NumericField("Transfer / ink", state.transferOrInkCost, { v -> onUpdate { it.copy(transferOrInkCost = v) } }, suffix = state.currencySymbol)
                NumericField("Film & powder", state.filmPowderCost, { v -> onUpdate { it.copy(filmPowderCost = v) } }, suffix = state.currencySymbol)
                NumericField("Minutes per piece", state.pressMinutes, { v -> onUpdate { it.copy(pressMinutes = v) } }, suffix = "min")
                NumericField("Labor per hour", state.laborRate, { v -> onUpdate { it.copy(laborRate = v) } }, suffix = state.currencySymbol)
                NumericField("Overhead per piece", state.overhead, { v -> onUpdate { it.copy(overhead = v) } }, suffix = state.currencySymbol)
                NumericField("Waste / misprints", state.wastePercent, { v -> onUpdate { it.copy(wastePercent = v) } }, suffix = "%")
            }
            PrintMode.EMBROIDERY -> {
                NumericField("Garment / blank", state.garmentCost, { v -> onUpdate { it.copy(garmentCost = v) } }, suffix = state.currencySymbol)
                NumericField("Stitch count", state.stitchCount, { v -> onUpdate { it.copy(stitchCount = v) } })
                NumericField("Rate per 1,000", state.ratePerThousand, { v -> onUpdate { it.copy(ratePerThousand = v) } }, suffix = state.currencySymbol)
                NumericField("Digitizing fee", state.digitizingFee, { v -> onUpdate { it.copy(digitizingFee = v) } }, suffix = state.currencySymbol)
                NumericField("Thread & backing", state.threadBacking, { v -> onUpdate { it.copy(threadBacking = v) } }, suffix = state.currencySymbol)
                NumericField("Labor", state.embroideryLabor, { v -> onUpdate { it.copy(embroideryLabor = v) } }, suffix = state.currencySymbol)
                val setup = (state.digitizingFee.toDoubleOrNull() ?: 0.0) / (state.quantity.toIntOrNull()?.coerceAtLeast(1) ?: 1)
                Text("Setup per piece   ${CurrencyFormatter.format(setup, state.currencySymbol)}")
            }
            PrintMode.SUBLIMATION -> {
                NumericField("Blank", state.blankCost, { v -> onUpdate { it.copy(blankCost = v) } }, suffix = state.currencySymbol)
                NumericField("Paper, ink & tape", state.paperInkTape, { v -> onUpdate { it.copy(paperInkTape = v) } }, suffix = state.currencySymbol)
                NumericField("Minutes per piece", state.pressMinutes, { v -> onUpdate { it.copy(pressMinutes = v) } }, suffix = "min")
                NumericField("Labor per hour", state.laborRate, { v -> onUpdate { it.copy(laborRate = v) } }, suffix = state.currencySymbol)
                NumericField("Waste / misprints", state.wastePercent, { v -> onUpdate { it.copy(wastePercent = v) } }, suffix = "%")
            }
            PrintMode.SCREEN_PRINT -> {
                NumericField("Garment / blank", state.garmentCost, { v -> onUpdate { it.copy(garmentCost = v) } }, suffix = state.currencySymbol)
                NumericField("Number of colors", state.inkColors, { v -> onUpdate { it.copy(inkColors = v) } })
                NumericField("Ink per color", state.inkCostPerColor, { v -> onUpdate { it.copy(inkCostPerColor = v) } }, suffix = state.currencySymbol)
                NumericField("Setup total", state.screensSetupFee, { v -> onUpdate { it.copy(screensSetupFee = v) } }, suffix = state.currencySymbol)
                NumericField("Labor", state.screenLabor, { v -> onUpdate { it.copy(screenLabor = v) } }, suffix = state.currencySymbol)
                NumericField("Waste / misprints", state.wastePercent, { v -> onUpdate { it.copy(wastePercent = v) } }, suffix = "%")
                val setup = (state.screensSetupFee.toDoubleOrNull() ?: 0.0) / (state.quantity.toIntOrNull()?.coerceAtLeast(1) ?: 1)
                Text("Setup per piece   ${CurrencyFormatter.format(setup, state.currencySymbol)}")
            }
            PrintMode.GANG_SHEET -> {
                NumericField("Sheet width", state.sheetWidth, { v -> onUpdate { it.copy(sheetWidth = v) } }, suffix = unitLabel)
                NumericField("Sheet height", state.sheetHeight, { v -> onUpdate { it.copy(sheetHeight = v) } }, suffix = unitLabel)
                NumericField("Cost per sheet", state.sheetCost, { v -> onUpdate { it.copy(sheetCost = v) } }, suffix = state.currencySymbol)
                NumericField("Design width", state.designWidth, { v -> onUpdate { it.copy(designWidth = v) } }, suffix = unitLabel)
                NumericField("Design height", state.designHeight, { v -> onUpdate { it.copy(designHeight = v) } }, suffix = unitLabel)
                NumericField("Spacing", state.spacing, { v -> onUpdate { it.copy(spacing = v) } }, suffix = unitLabel)
                NumericField("Sheet margin", state.margin, { v -> onUpdate { it.copy(margin = v) } }, suffix = unitLabel)
            }
        }
        PrimaryAction("Done", onClick = { onUpdate { it.copy(showCosts = false) } })
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PricingSheet(
    state: CalculatorUiState,
    onUpdate: ((CalculatorUiState) -> CalculatorUiState) -> Unit,
) {
    Column(
        Modifier
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Set your price", style = MaterialTheme.typography.headlineMedium)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(pressQuotePalette().soft)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { onUpdate { it.copy(pricingMode = PricingMode.MARGIN) } },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) { Text(if (state.pricingMode == PricingMode.MARGIN) "Margin ✓" else "Margin") }
            OutlinedButton(
                onClick = { onUpdate { it.copy(pricingMode = PricingMode.MARKUP) } },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) { Text(if (state.pricingMode == PricingMode.MARKUP) "Markup ✓" else "Markup") }
        }
        NumericField(
            if (state.pricingMode == PricingMode.MARGIN) "Target margin" else "Target markup",
            state.pricingPercent,
            { v -> onUpdate { it.copy(pricingPercent = v) } },
            suffix = "%",
        )
        Text("Prices round up to the next cent.")
        PrimaryAction("Done", onClick = { onUpdate { it.copy(showPricing = false) } })
        Spacer(Modifier.height(16.dp))
    }
}

private fun modeLabel(mode: PrintMode): String = when (mode) {
    PrintMode.DTF_DTG -> "DTF / DTG"
    PrintMode.EMBROIDERY -> "Embroidery"
    PrintMode.SUBLIMATION -> "Sublimation"
    PrintMode.SCREEN_PRINT -> "Screen"
    PrintMode.GANG_SHEET -> "Gang sheet"
}

private fun modeIndex(mode: PrintMode): Int = when (mode) {
    PrintMode.DTF_DTG -> 0
    PrintMode.EMBROIDERY -> 1
    PrintMode.SUBLIMATION -> 2
    PrintMode.SCREEN_PRINT -> 3
    PrintMode.GANG_SHEET -> 4
}

private fun artworkFor(mode: PrintMode): Int = when (mode) {
    PrintMode.DTF_DTG -> R.drawable.artwork_0
    PrintMode.EMBROIDERY -> R.drawable.artwork_1
    PrintMode.SUBLIMATION -> R.drawable.artwork_2
    PrintMode.SCREEN_PRINT -> R.drawable.artwork_3
    PrintMode.GANG_SHEET -> R.drawable.artwork_4
}

@Composable
private fun MarginRing(percent: Double) {
    val sweep = ((percent.coerceIn(0.0, 100.0) / 100.0) * 360.0).toFloat()
    Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(72.dp)) {
            drawArc(Color(0xFF394944), 0f, 360f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 8.dp.toPx()))
            drawArc(AcidLime, -90f, sweep, false, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 8.dp.toPx()))
        }
        Text("${percent.toInt()}%", color = AcidLime, fontFamily = BarlowCondensed, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun CompareOrderSheet(
    state: CalculatorUiState,
    symbol: String,
    onPick: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val palette = pressQuotePalette()
    val current = state.quantity.toIntOrNull() ?: 1
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Compare order sizes", style = MaterialTheme.typography.headlineMedium)
            Text("✕", modifier = Modifier.clickable(onClick = onClose).padding(12.dp), color = palette.ink)
        }
        Text("Same rates, recalculated for each quantity.", color = palette.mut)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Quantity", color = palette.mut)
            Text("Unit price", color = palette.mut)
            Text("Gross profit", color = palette.mut)
        }
        CompareOrderSizes.quantities(current).forEach { row ->
            val result = calculateForQuantity(state, row.quantity)
            val selected = row.quantity == current
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (selected) palette.tone else palette.soft)
                    .clickable { onPick(row.quantity) }
                    .padding(14.dp)
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(row.quantity.toString(), style = MaterialTheme.typography.titleMedium)
                Text(CurrencyFormatter.format(result.unitSuggestedPrice, symbol), style = MaterialTheme.typography.titleMedium)
                Text(CurrencyFormatter.format(result.grossProfit, symbol), color = palette.gain, style = MaterialTheme.typography.titleMedium)
            }
        }
        Text("Tap a row to use that quantity.", color = palette.mut, modifier = Modifier.padding(bottom = 16.dp))
    }
}

private fun calculateForQuantity(state: CalculatorUiState, quantity: Int): CostBreakdown {
    val pricing = state.pricingPercent.toDoubleOrNull() ?: 0.0
    val waste = state.wastePercent.toDoubleOrNull() ?: 0.0
    fun s(value: String) = value.toDoubleOrNull() ?: 0.0
    return when (state.mode) {
        PrintMode.DTF_DTG -> DtfDtgCalculator.calculate(
            DtfDtgInputs(s(state.garmentCost), s(state.transferOrInkCost), s(state.filmPowderCost), s(state.pressMinutes), s(state.laborRate), s(state.overhead), waste, quantity, state.pricingMode, pricing),
        )
        PrintMode.EMBROIDERY -> EmbroideryCalculator.calculate(
            EmbroideryInputs(s(state.stitchCount), s(state.ratePerThousand), s(state.digitizingFee), s(state.threadBacking), s(state.garmentCost), s(state.embroideryLabor), waste, quantity, state.pricingMode, pricing),
        )
        PrintMode.SUBLIMATION -> SublimationCalculator.calculate(
            SublimationInputs(s(state.blankCost), s(state.paperInkTape), s(state.pressMinutes), s(state.laborRate), waste, quantity, state.pricingMode, pricing),
        )
        PrintMode.SCREEN_PRINT -> ScreenPrintCalculator.calculate(
            ScreenPrintInputs(s(state.garmentCost), s(state.screensSetupFee), state.inkColors.toIntOrNull() ?: 0, s(state.inkCostPerColor), s(state.screenLabor), waste, quantity, state.pricingMode, pricing),
        )
        PrintMode.GANG_SHEET -> GangSheetCalculator.calculate(
            GangSheetInputs(s(state.sheetWidth), s(state.sheetHeight), s(state.designWidth), s(state.designHeight), s(state.spacing), s(state.margin), s(state.sheetCost), quantity, state.useCentimeters, state.pricingMode, pricing),
        ).breakdown
    }
}
