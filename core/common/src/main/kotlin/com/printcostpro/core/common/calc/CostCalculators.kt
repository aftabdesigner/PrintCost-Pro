package com.printcostpro.core.common.calc

import com.printcostpro.core.common.model.CostBreakdown
import com.printcostpro.core.common.model.CostLineItem
import com.printcostpro.core.common.model.GangSheetResult
import com.printcostpro.core.common.model.PricingMode
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

data class DtfDtgInputs(
    val garmentCost: Double = 0.0,
    val transferOrInkCost: Double = 0.0,
    val filmPowderCost: Double = 0.0,
    val pressMinutes: Double = 0.0,
    val laborRatePerHour: Double = 0.0,
    val overheadPerUnit: Double = 0.0,
    val wastePercent: Double = 0.0,
    val quantity: Int = 1,
    val pricingMode: PricingMode = PricingMode.MARGIN,
    val pricingPercent: Double = 40.0,
)

data class EmbroideryInputs(
    val stitchCount: Double = 0.0,
    val ratePerThousand: Double = 0.0,
    val digitizingFee: Double = 0.0,
    val threadBackingCost: Double = 0.0,
    val garmentCost: Double = 0.0,
    val laborCost: Double = 0.0,
    val wastePercent: Double = 0.0,
    val quantity: Int = 1,
    val pricingMode: PricingMode = PricingMode.MARGIN,
    val pricingPercent: Double = 45.0,
)

data class SublimationInputs(
    val blankCost: Double = 0.0,
    val paperInkTapeCost: Double = 0.0,
    val pressMinutes: Double = 0.0,
    val laborRatePerHour: Double = 0.0,
    val wastePercent: Double = 0.0,
    val quantity: Int = 1,
    val pricingMode: PricingMode = PricingMode.MARGIN,
    val pricingPercent: Double = 40.0,
)

data class ScreenPrintInputs(
    val garmentCost: Double = 0.0,
    val screensSetupFee: Double = 0.0,
    val inkColors: Int = 1,
    val inkCostPerColor: Double = 0.0,
    val laborCost: Double = 0.0,
    val wastePercent: Double = 0.0,
    val quantity: Int = 1,
    val pricingMode: PricingMode = PricingMode.MARGIN,
    val pricingPercent: Double = 40.0,
)

data class GangSheetInputs(
    val sheetWidth: Double = 22.0,
    val sheetHeight: Double = 60.0,
    val designWidth: Double = 10.0,
    val designHeight: Double = 12.0,
    val spacing: Double = 0.25,
    val margin: Double = 0.5,
    val sheetCost: Double = 0.0,
    val quantity: Int = 1,
    val useCentimeters: Boolean = false,
    val pricingMode: PricingMode = PricingMode.MARGIN,
    val pricingPercent: Double = 40.0,
)

object DtfDtgCalculator {
    fun calculate(inputs: DtfDtgInputs): CostBreakdown {
        if (inputs.quantity <= 0) return PricingMath.invalid("Quantity must be at least 1.", inputs.quantity)
        val labor = (PricingMath.positiveOrZero(inputs.pressMinutes) / 60.0) *
            PricingMath.positiveOrZero(inputs.laborRatePerHour)
        val garment = PricingMath.positiveOrZero(inputs.garmentCost)
        val transfer = PricingMath.positiveOrZero(inputs.transferOrInkCost)
        val film = PricingMath.positiveOrZero(inputs.filmPowderCost)
        val overhead = PricingMath.positiveOrZero(inputs.overheadPerUnit)
        val materials = garment + transfer + film
        val wastedMaterials = PricingMath.applyWaste(materials, inputs.wastePercent)
        val wasteAmount = wastedMaterials - materials
        val unitCost = wastedMaterials + labor + overhead
        return PricingMath.complete(
            unitCost = unitCost,
            quantity = inputs.quantity,
            pricingMode = inputs.pricingMode,
            pricingPercent = inputs.pricingPercent,
            lineItems = listOf(
                CostLineItem("Garment", garment),
                CostLineItem("Transfer / ink", transfer),
                CostLineItem("Film / powder", film),
                CostLineItem("Press labor", labor),
                CostLineItem("Overhead", overhead),
                CostLineItem("Waste", wasteAmount),
            ),
        )
    }
}

object EmbroideryCalculator {
    fun calculate(inputs: EmbroideryInputs): CostBreakdown {
        if (inputs.quantity <= 0) return PricingMath.invalid("Quantity must be at least 1.", inputs.quantity)
        val stitchCost = (PricingMath.positiveOrZero(inputs.stitchCount) / 1000.0) *
            PricingMath.positiveOrZero(inputs.ratePerThousand)
        val digitizing = PricingMath.safeDiv(
            PricingMath.positiveOrZero(inputs.digitizingFee),
            inputs.quantity.toDouble(),
        )
        val thread = PricingMath.positiveOrZero(inputs.threadBackingCost)
        val garment = PricingMath.positiveOrZero(inputs.garmentCost)
        val labor = PricingMath.positiveOrZero(inputs.laborCost)
        val unitCost = stitchCost + digitizing + thread + garment + labor
        return PricingMath.complete(
            unitCost = unitCost,
            quantity = inputs.quantity,
            pricingMode = inputs.pricingMode,
            pricingPercent = inputs.pricingPercent,
            lineItems = listOf(
                CostLineItem("Stitches", stitchCost),
                CostLineItem("Digitizing (amortized)", digitizing),
                CostLineItem("Thread / backing", thread),
                CostLineItem("Garment", garment),
                CostLineItem("Labor", labor),
            ),
        )
    }
}

object SublimationCalculator {
    fun calculate(inputs: SublimationInputs): CostBreakdown {
        if (inputs.quantity <= 0) return PricingMath.invalid("Quantity must be at least 1.", inputs.quantity)
        val labor = (PricingMath.positiveOrZero(inputs.pressMinutes) / 60.0) *
            PricingMath.positiveOrZero(inputs.laborRatePerHour)
        val blank = PricingMath.positiveOrZero(inputs.blankCost)
        val paper = PricingMath.positiveOrZero(inputs.paperInkTapeCost)
        val materials = blank + paper
        val wastedMaterials = PricingMath.applyWaste(materials, inputs.wastePercent)
        val unitCost = wastedMaterials + labor
        return PricingMath.complete(
            unitCost = unitCost,
            quantity = inputs.quantity,
            pricingMode = inputs.pricingMode,
            pricingPercent = inputs.pricingPercent,
            lineItems = listOf(
                CostLineItem("Blank", blank),
                CostLineItem("Paper / ink / tape", paper),
                CostLineItem("Press labor", labor),
                CostLineItem("Waste", wastedMaterials - materials),
            ),
        )
    }
}

object ScreenPrintCalculator {
    fun calculate(inputs: ScreenPrintInputs): CostBreakdown {
        if (inputs.quantity <= 0) return PricingMath.invalid("Quantity must be at least 1.", inputs.quantity)
        val colors = inputs.inkColors.coerceAtLeast(0)
        val setup = PricingMath.safeDiv(
            PricingMath.positiveOrZero(inputs.screensSetupFee),
            inputs.quantity.toDouble(),
        )
        val ink = colors * PricingMath.positiveOrZero(inputs.inkCostPerColor)
        val garment = PricingMath.positiveOrZero(inputs.garmentCost)
        val labor = PricingMath.positiveOrZero(inputs.laborCost)
        val materials = garment + ink
        val wastedMaterials = PricingMath.applyWaste(materials, inputs.wastePercent)
        val unitCost = wastedMaterials + labor + setup
        return PricingMath.complete(
            unitCost = unitCost,
            quantity = inputs.quantity,
            pricingMode = inputs.pricingMode,
            pricingPercent = inputs.pricingPercent,
            lineItems = listOf(
                CostLineItem("Garment", garment),
                CostLineItem("Screens / setup (amortized)", setup),
                CostLineItem("Ink ($colors colors)", ink),
                CostLineItem("Labor", labor),
                CostLineItem("Waste", wastedMaterials - materials),
            ),
        )
    }
}

object GangSheetCalculator {
    fun calculate(inputs: GangSheetInputs): GangSheetResult {
        val qty = inputs.quantity
        if (qty <= 0) {
            return GangSheetResult(
                designsPerSheet = 0,
                rotated = false,
                columns = 0,
                rows = 0,
                sheetsNeeded = 0,
                costPerDesign = 0.0,
                breakdown = PricingMath.invalid("Quantity must be at least 1.", qty),
            )
        }
        val sheetW = PricingMath.toInches(PricingMath.positiveOrZero(inputs.sheetWidth), inputs.useCentimeters)
        val sheetH = PricingMath.toInches(PricingMath.positiveOrZero(inputs.sheetHeight), inputs.useCentimeters)
        val designW = PricingMath.toInches(PricingMath.positiveOrZero(inputs.designWidth), inputs.useCentimeters)
        val designH = PricingMath.toInches(PricingMath.positiveOrZero(inputs.designHeight), inputs.useCentimeters)
        val spacing = PricingMath.toInches(PricingMath.positiveOrZero(inputs.spacing), inputs.useCentimeters)
        val margin = PricingMath.toInches(PricingMath.positiveOrZero(inputs.margin), inputs.useCentimeters)

        val fitNormal = fit(sheetW, sheetH, designW, designH, spacing, margin)
        val fitRotated = fit(sheetW, sheetH, designH, designW, spacing, margin)
        val useRotated = fitRotated.count > fitNormal.count
        val best = if (useRotated) fitRotated else fitNormal
        if (best.count <= 0) {
            return GangSheetResult(
                designsPerSheet = 0,
                rotated = false,
                columns = 0,
                rows = 0,
                sheetsNeeded = 0,
                costPerDesign = 0.0,
                breakdown = PricingMath.invalid(
                    "Design does not fit on the sheet with the current margins.",
                    qty,
                ),
            )
        }
        val sheetsNeeded = ceil(qty / best.count.toDouble()).toInt()
        val sheetCost = PricingMath.positiveOrZero(inputs.sheetCost)
        val costPerDesign = sheetCost / best.count
        val totalCost = sheetCost * sheetsNeeded
        val unitCost = PricingMath.safeDiv(totalCost, qty.toDouble())
        val breakdown = PricingMath.complete(
            unitCost = unitCost,
            quantity = qty,
            pricingMode = inputs.pricingMode,
            pricingPercent = inputs.pricingPercent,
            lineItems = listOf(
                CostLineItem("Sheet cost × $sheetsNeeded", totalCost),
                CostLineItem("Cost per design (full sheet)", costPerDesign),
            ),
            extraLabel = "Designs per sheet",
            extraValue = "${best.count} (${best.columns} × ${best.rows}${if (useRotated) ", rotated" else ""})",
        )
        val spare = (best.count * sheetsNeeded - qty).coerceAtLeast(0)
        val coverage = if (sheetW > 0.0 && sheetH > 0.0) {
            100.0 * best.count * designW * designH / (sheetW * sheetH)
        } else {
            0.0
        }
        return GangSheetResult(
            designsPerSheet = best.count,
            rotated = useRotated,
            columns = best.columns,
            rows = best.rows,
            sheetsNeeded = sheetsNeeded,
            costPerDesign = costPerDesign,
            spareSlots = spare,
            rotationGain = (fitRotated.count - fitNormal.count).coerceAtLeast(0),
            coveragePercent = coverage,
            breakdown = breakdown,
        )
    }

    internal data class Fit(val columns: Int, val rows: Int, val count: Int)

    internal fun fit(
        sheetW: Double,
        sheetH: Double,
        designW: Double,
        designH: Double,
        spacing: Double,
        margin: Double,
    ): Fit {
        if (designW <= 0.0 || designH <= 0.0) return Fit(0, 0, 0)
        val usableW = sheetW - 2.0 * margin
        val usableH = sheetH - 2.0 * margin
        if (usableW <= 0.0 || usableH <= 0.0) return Fit(0, 0, 0)
        val columns = max(0, floor((usableW + spacing) / (designW + spacing)).toInt())
        val rows = max(0, floor((usableH + spacing) / (designH + spacing)).toInt())
        return Fit(columns, rows, columns * rows)
    }
}

object CurrencyFormatter {
    fun format(amount: Double, symbol: String): String {
        val safeSymbol = symbol.ifBlank { "$" }
        val rounded = kotlin.math.round(amount * 100.0) / 100.0
        val sign = if (rounded < 0) "-" else ""
        val abs = kotlin.math.abs(rounded)
        return "$sign$safeSymbol${"%.2f".format(abs)}"
    }
}
