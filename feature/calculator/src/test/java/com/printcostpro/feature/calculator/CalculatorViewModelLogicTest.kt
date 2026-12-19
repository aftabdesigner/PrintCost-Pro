package com.printcostpro.feature.calculator

import com.google.common.truth.Truth.assertThat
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
import com.printcostpro.core.common.model.PrintMode
import org.junit.Test

class CalculatorViewModelLogicTest {
    @Test
    fun defaultUiState_producesValidResultsForEveryMode() {
        val state = CalculatorUiState()
        val qty = state.quantity.toInt()
        val pricing = state.pricingPercent.toDouble()
        val waste = state.wastePercent.toDouble()

        val dtf = DtfDtgCalculator.calculate(
            DtfDtgInputs(
                garmentCost = state.garmentCost.toDouble(),
                transferOrInkCost = state.transferOrInkCost.toDouble(),
                filmPowderCost = state.filmPowderCost.toDouble(),
                pressMinutes = state.pressMinutes.toDouble(),
                laborRatePerHour = state.laborRate.toDouble(),
                overheadPerUnit = state.overhead.toDouble(),
                wastePercent = waste,
                quantity = qty,
                pricingPercent = pricing,
            ),
        )
        val embroidery = EmbroideryCalculator.calculate(
            EmbroideryInputs(
                stitchCount = state.stitchCount.toDouble(),
                ratePerThousand = state.ratePerThousand.toDouble(),
                digitizingFee = state.digitizingFee.toDouble(),
                threadBackingCost = state.threadBacking.toDouble(),
                garmentCost = state.garmentCost.toDouble(),
                laborCost = state.embroideryLabor.toDouble(),
                wastePercent = waste,
                quantity = qty,
                pricingPercent = pricing,
            ),
        )
        val sublimation = SublimationCalculator.calculate(
            SublimationInputs(
                blankCost = state.blankCost.toDouble(),
                paperInkTapeCost = state.paperInkTape.toDouble(),
                pressMinutes = state.pressMinutes.toDouble(),
                laborRatePerHour = state.laborRate.toDouble(),
                wastePercent = waste,
                quantity = qty,
                pricingPercent = pricing,
            ),
        )
        val screen = ScreenPrintCalculator.calculate(
            ScreenPrintInputs(
                garmentCost = state.garmentCost.toDouble(),
                screensSetupFee = state.screensSetupFee.toDouble(),
                inkColors = state.inkColors.toInt(),
                inkCostPerColor = state.inkCostPerColor.toDouble(),
                laborCost = state.screenLabor.toDouble(),
                wastePercent = waste,
                quantity = qty,
                pricingPercent = pricing,
            ),
        )
        val gang = GangSheetCalculator.calculate(
            GangSheetInputs(
                sheetWidth = state.sheetWidth.toDouble(),
                sheetHeight = state.sheetHeight.toDouble(),
                designWidth = state.designWidth.toDouble(),
                designHeight = state.designHeight.toDouble(),
                spacing = state.spacing.toDouble(),
                margin = state.margin.toDouble(),
                sheetCost = state.sheetCost.toDouble(),
                quantity = qty,
                pricingPercent = pricing,
            ),
        )

        assertThat(dtf.isValid).isTrue()
        assertThat(embroidery.isValid).isTrue()
        assertThat(sublimation.isValid).isTrue()
        assertThat(screen.isValid).isTrue()
        assertThat(gang.breakdown.isValid).isTrue()
        assertThat(PrintMode.entries).hasSize(5)
    }

    @Test
    fun zeroQuantityUiState_isRejectedBeforeSaveOrQuote() {
        val state = CalculatorUiState(quantity = "0")
        val result = DtfDtgCalculator.calculate(
            DtfDtgInputs(garmentCost = 3.0, quantity = state.quantity.toInt()),
        )
        assertThat(result.isValid).isFalse()
    }
}
