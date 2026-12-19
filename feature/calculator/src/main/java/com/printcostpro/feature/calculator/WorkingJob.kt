package com.printcostpro.feature.calculator

import com.printcostpro.core.common.model.PricingMode
import com.printcostpro.core.common.model.PrintMode
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class WorkingJob(
    val mode: String,
    val name: String,
    val label: String,
    val currencyCode: String,
    val payload: RecipePayload,
    val calculated: Boolean = true,
)

@Serializable
data class MethodCopy(
    val wastePercent: String = "",
    val garmentCost: String = "",
    val transferOrInkCost: String = "",
    val filmPowderCost: String = "",
    val pressMinutes: String = "",
    val laborRate: String = "",
    val overhead: String = "",
    val stitchCount: String = "",
    val ratePerThousand: String = "",
    val digitizingFee: String = "",
    val threadBacking: String = "",
    val embroideryLabor: String = "",
    val blankCost: String = "",
    val paperInkTape: String = "",
    val screensSetupFee: String = "",
    val inkColors: String = "",
    val inkCostPerColor: String = "",
    val screenLabor: String = "",
    val sheetWidth: String = "",
    val sheetHeight: String = "",
    val designWidth: String = "",
    val designHeight: String = "",
    val spacing: String = "",
    val margin: String = "",
    val sheetCost: String = "",
)

@Serializable
data class CustomJobDraft(
    val jobName: String = "",
    val quantity: String = "",
    val method: String? = null,
    val pricingMode: String? = null,
    val pricingPercent: String = "",
    val copies: Map<String, MethodCopy> = emptyMap(),
)

object JobJson {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encodeWorking(job: WorkingJob): String = json.encodeToString(job)
    fun decodeWorking(raw: String?): WorkingJob? =
        raw?.let { runCatching { json.decodeFromString<WorkingJob>(it) }.getOrNull() }

    fun encodeCustom(draft: CustomJobDraft): String = json.encodeToString(draft)
    fun decodeCustom(raw: String?): CustomJobDraft =
        raw?.let { runCatching { json.decodeFromString<CustomJobDraft>(it) }.getOrNull() } ?: CustomJobDraft()
}

fun CustomJobDraft.copyFor(mode: PrintMode): MethodCopy = copies[mode.name] ?: MethodCopy()

fun MethodCopy.toPayload(quantity: String, pricingMode: PricingMode?, pricingPercent: String): RecipePayload =
    RecipePayload(
        pricingMode = pricingMode?.name ?: "",
        pricingPercent = pricingPercent,
        quantity = quantity,
        wastePercent = wastePercent,
        garmentCost = garmentCost,
        transferOrInkCost = transferOrInkCost,
        filmPowderCost = filmPowderCost,
        pressMinutes = pressMinutes,
        laborRate = laborRate,
        overhead = overhead,
        stitchCount = stitchCount,
        ratePerThousand = ratePerThousand,
        digitizingFee = digitizingFee,
        threadBacking = threadBacking,
        embroideryLabor = embroideryLabor,
        blankCost = blankCost,
        paperInkTape = paperInkTape,
        screensSetupFee = screensSetupFee,
        inkColors = inkColors,
        inkCostPerColor = inkCostPerColor,
        screenLabor = screenLabor,
        sheetWidth = sheetWidth,
        sheetHeight = sheetHeight,
        designWidth = designWidth,
        designHeight = designHeight,
        spacing = spacing,
        margin = margin,
        sheetCost = sheetCost,
    )

fun starterWorkingJob(mode: PrintMode, currencyCode: String): WorkingJob {
    val state = starterState(mode, CalculatorUiState())
    return WorkingJob(
        mode = mode.name,
        name = starterName(mode),
        label = "SAMPLE JOB",
        currencyCode = currencyCode,
        payload = state.toRecipePayload(),
        calculated = true,
    )
}
