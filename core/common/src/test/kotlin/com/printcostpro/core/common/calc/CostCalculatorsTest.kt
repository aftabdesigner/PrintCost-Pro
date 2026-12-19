package com.printcostpro.core.common.calc

import com.google.common.truth.Truth.assertThat
import com.printcostpro.core.common.model.PricingMode
import org.junit.Test

class CostCalculatorsTest {

    @Test
    fun dtf_starterRecipe_matchesHandbookPrice() {
        val result = DtfDtgCalculator.calculate(
            DtfDtgInputs(
                garmentCost = 4.5,
                transferOrInkCost = 1.25,
                filmPowderCost = 0.25,
                pressMinutes = 1.5,
                laborRatePerHour = 18.0,
                overheadPerUnit = 0.25,
                wastePercent = 5.0,
                quantity = 50,
                pricingMode = PricingMode.MARGIN,
                pricingPercent = 40.0,
            ),
        )
        assertThat(result.isValid).isTrue()
        assertThat(result.unitCost).isWithin(0.001).of(7.00)
        assertThat(result.unitSuggestedPrice).isWithin(0.001).of(11.67)
        assertThat(result.suggestedPrice).isWithin(0.001).of(583.50)
        assertThat(result.totalCost).isWithin(0.001).of(350.00)
        assertThat(result.grossProfit).isWithin(0.001).of(233.50)
    }

    @Test
    fun dtf_appliesWasteToMaterialsOnly() {
        val result = DtfDtgCalculator.calculate(
            DtfDtgInputs(
                garmentCost = 4.0,
                transferOrInkCost = 2.0,
                filmPowderCost = 1.0,
                pressMinutes = 6.0,
                laborRatePerHour = 20.0,
                overheadPerUnit = 0.5,
                wastePercent = 10.0,
                quantity = 10,
                pricingMode = PricingMode.MARGIN,
                pricingPercent = 40.0,
            ),
        )
        // materials 7 * 1.10 = 7.7; labor 2; overhead 0.5 => 10.2
        assertThat(result.isValid).isTrue()
        assertThat(result.unitCost).isWithin(0.001).of(10.2)
        assertThat(result.totalCost).isWithin(0.001).of(102.0)
        assertThat(result.quantity).isEqualTo(10)
    }

    @Test
    fun dtf_zeroQuantity_isInvalid() {
        val result = DtfDtgCalculator.calculate(DtfDtgInputs(quantity = 0, garmentCost = 5.0))
        assertThat(result.isValid).isFalse()
        assertThat(result.errorMessage).contains("Quantity")
    }

    @Test
    fun dtf_markupPricing() {
        val result = DtfDtgCalculator.calculate(
            DtfDtgInputs(
                garmentCost = 10.0,
                quantity = 2,
                pricingMode = PricingMode.MARKUP,
                pricingPercent = 50.0,
            ),
        )
        assertThat(result.unitCost).isWithin(0.001).of(10.0)
        assertThat(result.unitSuggestedPrice).isWithin(0.001).of(15.0)
        assertThat(result.suggestedPrice).isWithin(0.001).of(30.0)
    }

    @Test
    fun dtf_marginAtOrAbove100_isInvalid() {
        val result = DtfDtgCalculator.calculate(
            DtfDtgInputs(garmentCost = 5.0, quantity = 1, pricingPercent = 100.0),
        )
        assertThat(result.isValid).isFalse()
    }

    @Test
    fun embroidery_amortizesDigitizingOverQuantity() {
        val result = EmbroideryCalculator.calculate(
            EmbroideryInputs(
                stitchCount = 8000.0,
                ratePerThousand = 1.25,
                digitizingFee = 40.0,
                threadBackingCost = 0.75,
                garmentCost = 6.0,
                laborCost = 2.0,
                quantity = 10,
                pricingMode = PricingMode.MARGIN,
                pricingPercent = 50.0,
            ),
        )
        // stitch = 8 * 1.25 = 10; digitizing = 4; unit = 10+4+0.75+6+2 = 22.75
        assertThat(result.isValid).isTrue()
        assertThat(result.unitCost).isWithin(0.001).of(22.75)
        assertThat(result.totalCost).isWithin(0.001).of(227.5)
    }

    @Test
    fun embroidery_zeroQuantity_doesNotDivideByZero() {
        val result = EmbroideryCalculator.calculate(
            EmbroideryInputs(digitizingFee = 40.0, quantity = 0),
        )
        assertThat(result.isValid).isFalse()
        assertThat(result.unitCost).isEqualTo(0.0)
    }

    @Test
    fun embroidery_doesNotApplyWasteToStitchLabor() {
        val result = EmbroideryCalculator.calculate(
            EmbroideryInputs(garmentCost = 10.0, quantity = 1, wastePercent = 20.0, pricingPercent = 0.0),
        )
        assertThat(result.unitCost).isWithin(0.001).of(10.0)
    }

    @Test
    fun sublimation_includesPressLaborAndWasteOnMaterials() {
        val result = SublimationCalculator.calculate(
            SublimationInputs(
                blankCost = 3.0,
                paperInkTapeCost = 1.5,
                pressMinutes = 3.0,
                laborRatePerHour = 18.0,
                wastePercent = 5.0,
                quantity = 4,
                pricingPercent = 40.0,
            ),
        )
        // materials 4.5 * 1.05 = 4.725; labor 0.9; unit = 5.625
        assertThat(result.unitCost).isWithin(0.001).of(5.625)
        assertThat(result.totalCost).isWithin(0.001).of(22.50)
    }

    @Test
    fun sublimation_zeroQuantity_isInvalid() {
        val result = SublimationCalculator.calculate(SublimationInputs(quantity = 0, blankCost = 2.0))
        assertThat(result.isValid).isFalse()
    }

    @Test
    fun screenPrint_amortizesSetupAndCountsInkColors() {
        val result = ScreenPrintCalculator.calculate(
            ScreenPrintInputs(
                garmentCost = 3.5,
                screensSetupFee = 50.0,
                inkColors = 3,
                inkCostPerColor = 0.4,
                laborCost = 1.25,
                quantity = 25,
                pricingPercent = 40.0,
            ),
        )
        // setup = 2; ink = 1.2; unit = 3.5+1.2+1.25+2 = 7.95
        assertThat(result.unitCost).isWithin(0.001).of(7.95)
        assertThat(result.quantity).isEqualTo(25)
    }

    @Test
    fun screenPrint_zeroQuantity_isInvalid() {
        val result = ScreenPrintCalculator.calculate(
            ScreenPrintInputs(screensSetupFee = 40.0, quantity = 0),
        )
        assertThat(result.isValid).isFalse()
    }

    @Test
    fun gangSheet_starterFitsThirtyThreeRotated() {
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
        assertThat(result.rotated).isTrue()
        assertThat(result.sheetsNeeded).isEqualTo(2)
        assertThat(result.spareSlots).isEqualTo(16)
        assertThat(result.breakdown.unitCost).isWithin(0.001).of(1.40)
        assertThat(result.breakdown.unitSuggestedPrice).isWithin(0.001).of(2.34)
    }

    @Test
    fun gangSheet_countsFitAndAllowsRotation() {
        val result = GangSheetCalculator.calculate(
            GangSheetInputs(
                sheetWidth = 22.0,
                sheetHeight = 12.0,
                designWidth = 10.0,
                designHeight = 8.0,
                spacing = 0.0,
                margin = 0.0,
                sheetCost = 18.0,
                quantity = 5,
                pricingPercent = 0.0,
            ),
        )
        val rotated = GangSheetCalculator.calculate(
            GangSheetInputs(
                sheetWidth = 20.0,
                sheetHeight = 12.0,
                designWidth = 11.0,
                designHeight = 6.0,
                spacing = 0.0,
                margin = 0.0,
                sheetCost = 10.0,
                quantity = 4,
                pricingPercent = 0.0,
            ),
        )
        assertThat(rotated.designsPerSheet).isEqualTo(3)
        assertThat(rotated.rotated).isTrue()
        assertThat(rotated.sheetsNeeded).isEqualTo(2)
        assertThat(rotated.costPerDesign).isWithin(0.001).of(10.0 / 3.0)
        assertThat(result.designsPerSheet).isAtLeast(1)
    }

    @Test
    fun gangSheet_centimeterInputsMatchInchEquivalent() {
        val inches = GangSheetCalculator.calculate(
            GangSheetInputs(
                sheetWidth = 22.0,
                sheetHeight = 60.0,
                designWidth = 10.0,
                designHeight = 12.0,
                spacing = 0.5,
                margin = 0.5,
                sheetCost = 20.0,
                quantity = 20,
                useCentimeters = false,
                pricingPercent = 0.0,
            ),
        )
        val cm = GangSheetCalculator.calculate(
            GangSheetInputs(
                sheetWidth = 22.0 * 2.54,
                sheetHeight = 60.0 * 2.54,
                designWidth = 10.0 * 2.54,
                designHeight = 12.0 * 2.54,
                spacing = 0.5 * 2.54,
                margin = 0.5 * 2.54,
                sheetCost = 20.0,
                quantity = 20,
                useCentimeters = true,
                pricingPercent = 0.0,
            ),
        )
        assertThat(cm.designsPerSheet).isEqualTo(inches.designsPerSheet)
        assertThat(cm.sheetsNeeded).isEqualTo(inches.sheetsNeeded)
        assertThat(cm.costPerDesign).isWithin(0.001).of(inches.costPerDesign)
    }

    @Test
    fun gangSheet_zeroQuantity_isInvalid() {
        val result = GangSheetCalculator.calculate(GangSheetInputs(quantity = 0, sheetCost = 12.0))
        assertThat(result.breakdown.isValid).isFalse()
    }

    @Test
    fun gangSheet_designLargerThanSheet_isInvalid() {
        val result = GangSheetCalculator.calculate(
            GangSheetInputs(
                sheetWidth = 10.0,
                sheetHeight = 10.0,
                designWidth = 12.0,
                designHeight = 12.0,
                margin = 0.5,
                quantity = 1,
            ),
        )
        assertThat(result.designsPerSheet).isEqualTo(0)
        assertThat(result.breakdown.isValid).isFalse()
    }

    @Test
    fun gangSheet_spacingReducesCount() {
        val tight = GangSheetCalculator.calculate(
            GangSheetInputs(
                sheetWidth = 20.0,
                sheetHeight = 20.0,
                designWidth = 5.0,
                designHeight = 5.0,
                spacing = 0.0,
                margin = 0.0,
                quantity = 1,
                pricingPercent = 0.0,
            ),
        )
        val spaced = GangSheetCalculator.calculate(
            GangSheetInputs(
                sheetWidth = 20.0,
                sheetHeight = 20.0,
                designWidth = 5.0,
                designHeight = 5.0,
                spacing = 1.0,
                margin = 0.0,
                quantity = 1,
                pricingPercent = 0.0,
            ),
        )
        assertThat(tight.designsPerSheet).isEqualTo(16)
        assertThat(spaced.designsPerSheet).isLessThan(tight.designsPerSheet)
    }

    @Test
    fun currencyFormatter_usesProvidedSymbol() {
        assertThat(CurrencyFormatter.format(12.5, "€")).isEqualTo("€12.50")
        assertThat(CurrencyFormatter.format(-3.0, "Rs")).isEqualTo("-Rs3.00")
    }
}
