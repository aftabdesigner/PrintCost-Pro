package com.printcostpro.feature.calculator

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.printcostpro.core.common.calc.GangSheetCalculator
import com.printcostpro.core.common.calc.GangSheetInputs
import com.printcostpro.core.common.calc.JobDraftInput
import com.printcostpro.core.common.calc.JobInputValidator
import com.printcostpro.core.common.model.PricingMode
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.common.model.UnitSystem
import com.printcostpro.core.database.prefs.AppPreferences
import com.printcostpro.core.designsystem.R
import com.printcostpro.core.designsystem.component.NumericField
import com.printcostpro.core.designsystem.component.PrimaryAction
import com.printcostpro.core.designsystem.component.TextFieldLine
import com.printcostpro.core.designsystem.motion.methodEnter
import com.printcostpro.core.designsystem.motion.pageEnter
import com.printcostpro.core.designsystem.motion.pressQuoteNavigationBarsPadding
import com.printcostpro.core.designsystem.motion.pressQuoteStatusBarsPadding
import com.printcostpro.core.designsystem.theme.ProductGradients
import com.printcostpro.core.designsystem.theme.pressQuotePalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CustomJobViewModel @Inject constructor(
    private val preferences: AppPreferences,
) : ViewModel() {
    private val _draft = MutableStateFlow(CustomJobDraft())
    val draft: StateFlow<CustomJobDraft> = _draft.asStateFlow()
    private val _hint = MutableStateFlow<String?>(null)
    val hint: StateFlow<String?> = _hint.asStateFlow()
    private val _currency = MutableStateFlow("USD" to "in")
    val currency: StateFlow<Pair<String, String>> = _currency.asStateFlow()

    init {
        viewModelScope.launch {
            _draft.value = JobJson.decodeCustom(preferences.customJobJson.first())
            val units = preferences.unitSystem.first()
            _currency.value = preferences.currency.first().code to if (units == UnitSystem.CENTIMETERS) "cm" else "in"
        }
    }

    fun update(transform: (CustomJobDraft) -> CustomJobDraft) {
        val next = transform(_draft.value)
        _draft.value = next
        _hint.value = null
        viewModelScope.launch { preferences.setCustomJobJson(JobJson.encodeCustom(next)) }
    }

    fun selectMethod(mode: PrintMode) {
        update { it.copy(method = mode.name) }
    }

    fun updateCopy(transform: (MethodCopy) -> MethodCopy) {
        val mode = _draft.value.method ?: return
        update { draft ->
            val current = draft.copyFor(PrintMode.valueOf(mode))
            draft.copy(copies = draft.copies + (mode to transform(current)))
        }
    }

    fun calculate(onReady: () -> Unit) {
        val draft = _draft.value
        val mode = draft.method?.let { name -> PrintMode.entries.firstOrNull { it.name == name } }
        val copy = mode?.let { draft.copyFor(it) } ?: MethodCopy()
        val gangFits = if (mode == PrintMode.GANG_SHEET) {
            GangSheetCalculator.calculate(
                GangSheetInputs(
                    sheetWidth = JobInputValidator.blankCountsAsZero(copy.sheetWidth),
                    sheetHeight = JobInputValidator.blankCountsAsZero(copy.sheetHeight),
                    designWidth = JobInputValidator.blankCountsAsZero(copy.designWidth),
                    designHeight = JobInputValidator.blankCountsAsZero(copy.designHeight),
                    spacing = JobInputValidator.blankCountsAsZero(copy.spacing),
                    margin = JobInputValidator.blankCountsAsZero(copy.margin),
                    quantity = draft.quantity.toIntOrNull() ?: 0,
                    useCentimeters = _currency.value.second == "cm",
                ),
            ).designsPerSheet > 0
        } else {
            null
        }
        val issues = JobInputValidator.validate(
            JobDraftInput(
                method = mode,
                quantity = draft.quantity,
                pricingMode = draft.pricingMode?.let { name -> PricingMode.entries.firstOrNull { it.name == name } },
                pricingPercent = draft.pricingPercent,
                costs = mapOf(
                    "garment" to copy.garmentCost,
                    "transfer" to copy.transferOrInkCost,
                    "film" to copy.filmPowderCost,
                    "overhead" to copy.overhead,
                    "blank" to copy.blankCost,
                    "sheet" to copy.sheetCost,
                ),
                laborMinutes = copy.pressMinutes,
                laborRate = copy.laborRate,
                sheetWidth = copy.sheetWidth,
                sheetHeight = copy.sheetHeight,
                designWidth = copy.designWidth,
                designHeight = copy.designHeight,
                fits = gangFits,
            ),
        )
        if (issues.isNotEmpty()) {
            _hint.value = issues.first().message
            return
        }
        val selected = mode ?: return
        val pricing = PricingMode.entries.first { it.name == draft.pricingMode }
        viewModelScope.launch {
            val job = WorkingJob(
                mode = selected.name,
                name = draft.jobName.ifBlank { "Custom job" },
                label = "CUSTOM JOB",
                currencyCode = _currency.value.first,
                payload = copy.forCalculator(selected).toPayload(draft.quantity, pricing, draft.pricingPercent),
                calculated = true,
            )
            preferences.setWorkingJobJson(JobJson.encodeWorking(job))
            preferences.setPricedCurrency(job.currencyCode)
            onReady()
        }
    }
}

@Composable
fun PrintMethodRoute(
    onBack: () -> Unit,
    onPick: (PrintMode) -> Unit,
    onCurrency: () -> Unit,
    viewModel: CustomJobViewModel = hiltViewModel(),
) {
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val palette = pressQuotePalette()
    val methods = listOf(
        PrintMode.DTF_DTG to "DTF / DTG",
        PrintMode.EMBROIDERY to "Embroidery",
        PrintMode.SUBLIMATION to "Sublimation",
        PrintMode.SCREEN_PRINT to "Screen Print",
        PrintMode.GANG_SHEET to "Gang Sheet",
    )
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
            Text("Choose a print method", style = MaterialTheme.typography.titleLarge)
        }
        Text("Start with blank costs and your own quantity.", color = palette.mut, modifier = Modifier.padding(bottom = 12.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            methods.forEachIndexed { index, (mode, label) ->
                Row(
                    Modifier
                        .methodEnter(index)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(palette.paper)
                        .border(1.dp, palette.line, RoundedCornerShape(13.dp))
                        .clickable {
                            viewModel.selectMethod(mode)
                            onPick(mode)
                        }
                        .padding(12.dp)
                        .heightIn(min = 64.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(artworkForMode(mode)),
                        contentDescription = label,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(ProductGradients[index])),
                        contentScale = ContentScale.Fit,
                    )
                    Spacer(Modifier.size(12.dp))
                    Text(label, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        PrimaryAction("Currency & units · ${currency.first} / ${currency.second}", onCurrency)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun CustomJobRoute(
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onChangeMethod: () -> Unit,
    onCalculated: () -> Unit,
    viewModel: CustomJobViewModel = hiltViewModel(),
) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val hint by viewModel.hint.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val palette = pressQuotePalette()
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val mode = draft.method?.let { name -> PrintMode.entries.firstOrNull { it.name == name } }
    val copy = mode?.let { draft.copyFor(it) } ?: MethodCopy()
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .pressQuoteStatusBarsPadding()
            .pressQuoteNavigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            Text("Custom job", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = onHelp) { Icon(Icons.Outlined.HelpOutline, contentDescription = "Help") }
        }
        Row(
            Modifier.padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            JumpPill("Job details") { scope.launch { scroll.animateScrollTo(0) } }
            JumpPill("Costs") { scope.launch { scroll.animateScrollTo(420) } }
            JumpPill("Pricing") { scope.launch { scroll.animateScrollTo(scroll.maxValue) } }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextFieldLine("Job name (optional)", draft.jobName, { value -> viewModel.update { it.copy(jobName = value) } })
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(palette.paper)
                    .clickable(onClick = onChangeMethod)
                    .padding(14.dp)
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(mode?.let { methodLabel(it) } ?: "Choose a print method", modifier = Modifier.weight(1f))
                Text("${currency.first} · ${currency.second} · Change method >", color = palette.accent)
            }
            Text("Order quantity", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QtyButton("−") {
                    val current = draft.quantity.toIntOrNull()
                    if (current != null && current > 1) viewModel.update { it.copy(quantity = (current - 1).toString()) }
                }
                NumericField("Quantity", draft.quantity, { value ->
                    if (value.all { it.isDigit() }) viewModel.update { it.copy(quantity = value) }
                }, modifier = Modifier.weight(1f))
                QtyButton("+") {
                    val current = draft.quantity.toIntOrNull() ?: 0
                    viewModel.update { it.copy(quantity = (current + 1).toString()) }
                }
            }
            Text("Unused cost fields count as zero.", color = palette.mut)
            if (mode != null) {
                CostFields(mode, copy, viewModel::updateCopy)
            }
            Text("Pricing method", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = draft.pricingMode == PricingMode.MARGIN.name,
                    onClick = { viewModel.update { it.copy(pricingMode = PricingMode.MARGIN.name) } },
                    label = { Text("Margin") },
                )
                FilterChip(
                    selected = draft.pricingMode == PricingMode.MARKUP.name,
                    onClick = { viewModel.update { it.copy(pricingMode = PricingMode.MARKUP.name) } },
                    label = { Text("Markup") },
                )
            }
            NumericField("Rate %", draft.pricingPercent, { value -> viewModel.update { it.copy(pricingPercent = value) } }, suffix = "%")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("30", "40", "50").forEach { rate ->
                    FilterChip(
                        selected = draft.pricingPercent == rate,
                        onClick = { viewModel.update { it.copy(pricingPercent = rate) } },
                        label = { Text("$rate%") },
                    )
                }
            }
            if (draft.pricingMode == null || draft.pricingPercent.isBlank()) {
                Text("Choose a pricing method and enter a rate.", color = palette.mut)
            }
            Spacer(Modifier.height(12.dp))
        }
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val message = hint
            if (message != null) {
                Text(
                    message,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = palette.danger,
                )
            }
            PrimaryAction("Calculate price ✓", onClick = { viewModel.calculate(onCalculated) })
        }
    }
}

@Composable
private fun CostFields(mode: PrintMode, copy: MethodCopy, onCopy: ((MethodCopy) -> MethodCopy) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Materials", style = MaterialTheme.typography.titleMedium)
        when (mode) {
            PrintMode.DTF_DTG -> {
                NumericField("Garment / blank", copy.garmentCost, { v -> onCopy { it.copy(garmentCost = v) } })
                NumericField("Transfer / ink", copy.transferOrInkCost, { v -> onCopy { it.copy(transferOrInkCost = v) } })
                NumericField("Film & powder", copy.filmPowderCost, { v -> onCopy { it.copy(filmPowderCost = v) } })
                NumericField("Minutes per piece", copy.pressMinutes, { v -> onCopy { it.copy(pressMinutes = v) } })
                NumericField("Labor per hour", copy.laborRate, { v -> onCopy { it.copy(laborRate = v) } })
                NumericField("Overhead per piece", copy.overhead, { v -> onCopy { it.copy(overhead = v) } })
            }
            PrintMode.EMBROIDERY -> {
                NumericField("Garment / blank", copy.garmentCost, { v -> onCopy { it.copy(garmentCost = v) } })
                NumericField("Stitch count", copy.stitchCount, { v -> onCopy { it.copy(stitchCount = v) } })
                NumericField("Rate per 1,000", copy.ratePerThousand, { v -> onCopy { it.copy(ratePerThousand = v) } })
                NumericField("Digitizing fee", copy.digitizingFee, { v -> onCopy { it.copy(digitizingFee = v) } })
                NumericField("Thread & backing", copy.threadBacking, { v -> onCopy { it.copy(threadBacking = v) } })
                NumericField("Labor", copy.embroideryLabor, { v -> onCopy { it.copy(embroideryLabor = v) } })
            }
            PrintMode.SUBLIMATION -> {
                NumericField("Blank", copy.blankCost, { v -> onCopy { it.copy(blankCost = v) } })
                NumericField("Paper, ink & tape", copy.paperInkTape, { v -> onCopy { it.copy(paperInkTape = v) } })
                NumericField("Minutes per piece", copy.pressMinutes, { v -> onCopy { it.copy(pressMinutes = v) } })
                NumericField("Labor per hour", copy.laborRate, { v -> onCopy { it.copy(laborRate = v) } })
            }
            PrintMode.SCREEN_PRINT -> {
                NumericField("Garment / blank", copy.garmentCost, { v -> onCopy { it.copy(garmentCost = v) } })
                NumericField("Number of colors", copy.inkColors, { v -> onCopy { it.copy(inkColors = v) } })
                NumericField("Ink per color", copy.inkCostPerColor, { v -> onCopy { it.copy(inkCostPerColor = v) } })
                NumericField("Setup per color", copy.screensSetupFee, { v -> onCopy { it.copy(screensSetupFee = v) } })
                NumericField("Labor", copy.screenLabor, { v -> onCopy { it.copy(screenLabor = v) } })
            }
            PrintMode.GANG_SHEET -> {
                NumericField("Sheet width", copy.sheetWidth, { v -> onCopy { it.copy(sheetWidth = v) } })
                NumericField("Sheet height", copy.sheetHeight, { v -> onCopy { it.copy(sheetHeight = v) } })
                NumericField("Cost per sheet", copy.sheetCost, { v -> onCopy { it.copy(sheetCost = v) } })
                NumericField("Design width", copy.designWidth, { v -> onCopy { it.copy(designWidth = v) } })
                NumericField("Design height", copy.designHeight, { v -> onCopy { it.copy(designHeight = v) } })
                NumericField("Spacing", copy.spacing, { v -> onCopy { it.copy(spacing = v) } })
                NumericField("Sheet margin", copy.margin, { v -> onCopy { it.copy(margin = v) } })
            }
        }
        if (mode != PrintMode.GANG_SHEET && mode != PrintMode.EMBROIDERY) {
            Text("Waste / misprints", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("0", "5", "10").forEach { waste ->
                    FilterChip(
                        selected = copy.wastePercent == waste,
                        onClick = { onCopy { it.copy(wastePercent = waste) } },
                        label = { Text("$waste%") },
                    )
                }
            }
            NumericField("Waste / misprints", copy.wastePercent, { v -> onCopy { it.copy(wastePercent = v) } }, suffix = "%")
        }
    }
}

@Composable
private fun JumpPill(label: String, onClick: () -> Unit) {
    val palette = pressQuotePalette()
    Text(
        label,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.tone)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .heightIn(min = 40.dp),
        color = palette.accent,
    )
}

@Composable
private fun QtyButton(label: String, onClick: () -> Unit) {
    val palette = pressQuotePalette()
    Text(
        label,
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.soft)
            .clickable(onClick = onClick)
            .padding(12.dp),
        color = palette.accent,
        style = MaterialTheme.typography.titleLarge,
    )
}

private fun MethodCopy.forCalculator(mode: PrintMode): MethodCopy {
    if (mode != PrintMode.SCREEN_PRINT) return this
    val colors = inkColors.toIntOrNull() ?: 0
    val perColor = screensSetupFee.toDoubleOrNull() ?: return this
    return copy(screensSetupFee = (perColor * colors.coerceAtLeast(0)).toString())
}

private fun methodLabel(mode: PrintMode): String = when (mode) {
    PrintMode.DTF_DTG -> "DTF / DTG"
    PrintMode.EMBROIDERY -> "Embroidery"
    PrintMode.SUBLIMATION -> "Sublimation"
    PrintMode.SCREEN_PRINT -> "Screen Print"
    PrintMode.GANG_SHEET -> "Gang Sheet"
}

private fun artworkForMode(mode: PrintMode): Int = when (mode) {
    PrintMode.DTF_DTG -> R.drawable.artwork_0
    PrintMode.EMBROIDERY -> R.drawable.artwork_1
    PrintMode.SUBLIMATION -> R.drawable.artwork_2
    PrintMode.SCREEN_PRINT -> R.drawable.artwork_3
    PrintMode.GANG_SHEET -> R.drawable.artwork_4
}
