package com.printcostpro.core.common.calc

import com.google.common.truth.Truth.assertThat
import com.printcostpro.core.common.firstrun.OnboardingDemo
import com.printcostpro.core.common.model.PricingMode
import com.printcostpro.core.common.quote.QuoteMath
import com.printcostpro.core.common.quote.QuoteValidation
import org.junit.Test

class AcceptanceMathTest {
    @Test
    fun twentyFourUnits_margin20_matchesGuide() {
        val result = DtfDtgCalculator.calculate(
            DtfDtgInputs(garmentCost = 5.0, quantity = 24, pricingMode = PricingMode.MARGIN, pricingPercent = 20.0),
        )
        assertThat(result.unitSuggestedPrice).isEqualTo(6.25)
        assertThat(result.suggestedPrice).isEqualTo(150.00)
        assertThat(result.totalCost).isEqualTo(120.00)
        assertThat(result.grossProfit).isEqualTo(30.00)
    }

    @Test
    fun twentyFourUnits_markup20_matchesGuide() {
        val result = DtfDtgCalculator.calculate(
            DtfDtgInputs(garmentCost = 5.0, quantity = 24, pricingMode = PricingMode.MARKUP, pricingPercent = 20.0),
        )
        assertThat(result.unitSuggestedPrice).isEqualTo(6.00)
        assertThat(result.suggestedPrice).isEqualTo(144.00)
        assertThat(result.grossProfit).isEqualTo(24.00)
    }

    @Test
    fun dtfSample_fiftyPieces_matchesGuide() {
        val result = dtfSample(50)
        assertThat(result.unitCost).isEqualTo(7.00)
        assertThat(result.unitSuggestedPrice).isEqualTo(11.67)
        assertThat(result.suggestedPrice).isEqualTo(583.50)
        assertThat(result.grossProfit).isEqualTo(233.50)
    }

    @Test
    fun embroiderySample_fiftyPieces_totals1683_50() {
        val result = EmbroideryCalculator.calculate(
            EmbroideryInputs(
                stitchCount = 8000.0,
                ratePerThousand = 1.25,
                digitizingFee = 35.0,
                threadBackingCost = 0.60,
                garmentCost = 8.00,
                laborCost = 0.90,
                wastePercent = 0.0,
                quantity = 50,
                pricingMode = PricingMode.MARGIN,
                pricingPercent = 40.0,
            ),
        )
        assertThat(result.suggestedPrice).isEqualTo(1683.50)
        assertThat(result.unitSuggestedPrice).isEqualTo(33.67)
    }

    @Test
    fun sublimationSample_fiftyPieces_totals351() {
        val result = SublimationCalculator.calculate(
            SublimationInputs(
                blankCost = 2.50,
                paperInkTapeCost = 0.65,
                pressMinutes = 3.0,
                laborRatePerHour = 18.0,
                wastePercent = 5.0,
                quantity = 50,
                pricingPercent = 40.0,
            ),
        )
        assertThat(result.suggestedPrice).isEqualTo(351.00)
    }

    @Test
    fun screenPrintSample_fiftyPieces_totals1253_50() {
        val result = ScreenPrintCalculator.calculate(
            ScreenPrintInputs(
                garmentCost = 12.00,
                screensSetupFee = 50.0,
                inkColors = 2,
                inkCostPerColor = 0.40,
                laborCost = 0.60,
                wastePercent = 5.0,
                quantity = 50,
                pricingPercent = 40.0,
            ),
        )
        assertThat(result.suggestedPrice).isEqualTo(1253.50)
    }

    @Test
    fun gangSheetSample_fiftyDesigns_matchesGuide() {
        val result = GangSheetCalculator.calculate(
            GangSheetInputs(
                sheetWidth = 22.0,
                sheetHeight = 60.0,
                designWidth = 5.0,
                designHeight = 7.0,
                spacing = 0.25,
                margin = 0.25,
                sheetCost = 35.0,
                quantity = 50,
                pricingPercent = 40.0,
            ),
        )
        assertThat(result.designsPerSheet).isEqualTo(33)
        assertThat(result.sheetsNeeded).isEqualTo(2)
        assertThat(result.spareSlots).isEqualTo(16)
        assertThat(result.breakdown.suggestedPrice).isEqualTo(117.00)
    }

    @Test
    fun digitizingFee_amortizesTo3_50() {
        val result = EmbroideryCalculator.calculate(
            EmbroideryInputs(digitizingFee = 35.0, quantity = 10, pricingPercent = 0.0),
        )
        assertThat(result.unitCost).isEqualTo(3.50)
    }

    @Test
    fun screenSetup_twoColorsTenPieces_is5PerPiece() {
        val result = ScreenPrintCalculator.calculate(
            ScreenPrintInputs(screensSetupFee = 50.0, inkColors = 2, quantity = 10, pricingPercent = 0.0),
        )
        assertThat(result.unitCost).isEqualTo(5.00)
    }

    @Test
    fun discountThenTax_matches141_75() {
        val amounts = QuoteMath.amounts(150.0, 5.0, 10.0, true)
        assertThat(amounts.discount).isEqualTo(15.00)
        assertThat(amounts.tax).isEqualTo(6.75)
        assertThat(amounts.total).isEqualTo(141.75)
    }

    @Test
    fun hundredTees_fixedDiscount_isBelowCost() {
        val sample = dtfSample(100)
        assertThat(sample.suggestedPrice).isEqualTo(1167.00)
        assertThat(sample.totalCost).isEqualTo(700.00)
        val amounts = QuoteMath.amounts(1167.00, 0.0, 800.0, false)
        assertThat(amounts.base).isEqualTo(367.00)
        val loss = QuoteValidation.discountedProfit(amounts.base, sample.totalCost)
        assertThat(loss).isEqualTo(-333.00)
        assertThat(QuoteValidation.belowCostWarning(amounts.discount, amounts.base, sample.totalCost)).isTrue()
    }

    @Test
    fun hundredTees_withoutDiscount_keepsPrivateProfit() {
        val sample = dtfSample(100)
        val amounts = QuoteMath.amounts(1167.00, 0.0, 0.0, false)
        assertThat(amounts.total).isEqualTo(1167.00)
        assertThat(sample.grossProfit).isEqualTo(467.00)
        assertThat(QuoteValidation.belowCostWarning(amounts.discount, amounts.base, sample.totalCost)).isFalse()
    }

    @Test
    fun onboardingQuantities_matchTourProfits() {
        assertThat(OnboardingDemo.grossProfit(25)).isEqualTo(116.75)
        assertThat(OnboardingDemo.grossProfit(50)).isEqualTo(233.50)
        assertThat(OnboardingDemo.grossProfit(100)).isEqualTo(467.00)
        assertThat(OnboardingDemo.orderTotal(50)).isEqualTo(583.50)
        assertThat(OnboardingDemo.orderTotal(100)).isEqualTo(1167.00)
        assertThat(OnboardingDemo.sheetSlots(false)).isEqualTo(32)
        assertThat(OnboardingDemo.sheetSlots(true)).isEqualTo(33)
    }

    private fun dtfSample(quantity: Int) = DtfDtgCalculator.calculate(
        DtfDtgInputs(
            garmentCost = 4.5,
            transferOrInkCost = 1.25,
            filmPowderCost = 0.25,
            pressMinutes = 1.5,
            laborRatePerHour = 18.0,
            overheadPerUnit = 0.25,
            wastePercent = 5.0,
            quantity = quantity,
            pricingMode = PricingMode.MARGIN,
            pricingPercent = 40.0,
        ),
    )
}
