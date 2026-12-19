package com.printcostpro.core.common.calc

import com.google.common.truth.Truth.assertThat
import com.printcostpro.core.common.model.PricingMode
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.common.quote.CustomerQuoteCopy
import com.printcostpro.core.common.quote.CustomerQuoteDocument
import com.printcostpro.core.common.quote.QuoteMath
import org.junit.Test

class GuideCalculationTest {

    @Test
    fun dtf_blankFive_margin20_matchesGuide() {
        val result = DtfDtgCalculator.calculate(
            DtfDtgInputs(
                garmentCost = 5.0,
                quantity = 24,
                pricingMode = PricingMode.MARGIN,
                pricingPercent = 20.0,
            ),
        )
        assertThat(result.isValid).isTrue()
        assertThat(result.unitSuggestedPrice).isEqualTo(6.25)
        assertThat(result.suggestedPrice).isEqualTo(150.00)
        assertThat(result.totalCost).isEqualTo(120.00)
        assertThat(result.grossProfit).isEqualTo(30.00)
    }

    @Test
    fun dtf_blankFive_markup20_matchesGuide() {
        val result = DtfDtgCalculator.calculate(
            DtfDtgInputs(
                garmentCost = 5.0,
                quantity = 24,
                pricingMode = PricingMode.MARKUP,
                pricingPercent = 20.0,
            ),
        )
        assertThat(result.unitSuggestedPrice).isEqualTo(6.00)
        assertThat(result.suggestedPrice).isEqualTo(144.00)
        assertThat(result.grossProfit).isEqualTo(24.00)
    }

    @Test
    fun classicDtf_fiftyPieces_margin40_matchesGuide() {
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
        assertThat(result.unitCost).isEqualTo(7.00)
        assertThat(result.unitSuggestedPrice).isEqualTo(11.67)
        assertThat(result.suggestedPrice).isEqualTo(583.50)
        assertThat(result.grossProfit).isEqualTo(233.50)
    }

    @Test
    fun embroidery_feeAmortizedPerPiece() {
        val result = EmbroideryCalculator.calculate(
            EmbroideryInputs(
                digitizingFee = 35.0,
                quantity = 10,
                pricingMode = PricingMode.MARGIN,
                pricingPercent = 0.0,
            ),
        )
        assertThat(result.unitCost).isEqualTo(3.50)
    }

    @Test
    fun screenPrint_setupPerColorAmortized() {
        val setupTotal = 25.0 * 2
        val result = ScreenPrintCalculator.calculate(
            ScreenPrintInputs(
                screensSetupFee = setupTotal,
                inkColors = 2,
                quantity = 10,
                pricingMode = PricingMode.MARGIN,
                pricingPercent = 0.0,
            ),
        )
        assertThat(result.unitCost).isEqualTo(5.00)
    }

    @Test
    fun gangSheet_fiftyDesigns_capacityThirtyThree() {
        val result = GangSheetCalculator.calculate(
            GangSheetInputs(
                sheetWidth = 22.0,
                sheetHeight = 60.0,
                designWidth = 5.0,
                designHeight = 7.0,
                spacing = 0.25,
                margin = 0.25,
                quantity = 50,
                pricingPercent = 0.0,
            ),
        )
        assertThat(result.designsPerSheet).isEqualTo(33)
        assertThat(result.sheetsNeeded).isEqualTo(2)
        assertThat(result.spareSlots).isEqualTo(16)
    }

    @Test
    fun quote_discountThenTax_matchesGuide() {
        val amounts = QuoteMath.amounts(
            subtotal = 150.0,
            taxPercent = 5.0,
            discount = 10.0,
            discountIsPercent = true,
        )
        assertThat(amounts.discount).isEqualTo(15.00)
        assertThat(amounts.tax).isEqualTo(6.75)
        assertThat(amounts.total).isEqualTo(141.75)
    }

    @Test
    fun zeroMarginAndMarkup_areValidDeliberateChoices() {
        val margin = DtfDtgCalculator.calculate(
            DtfDtgInputs(garmentCost = 5.0, quantity = 2, pricingMode = PricingMode.MARGIN, pricingPercent = 0.0),
        )
        val markup = DtfDtgCalculator.calculate(
            DtfDtgInputs(garmentCost = 5.0, quantity = 2, pricingMode = PricingMode.MARKUP, pricingPercent = 0.0),
        )
        assertThat(margin.isValid).isTrue()
        assertThat(markup.isValid).isTrue()
        assertThat(margin.unitSuggestedPrice).isEqualTo(5.00)
        assertThat(markup.unitSuggestedPrice).isEqualTo(5.00)
        val blank = JobInputValidator.validate(
            JobDraftInput(method = PrintMode.DTF_DTG, quantity = "2", pricingMode = null, pricingPercent = ""),
        )
        assertThat(blank.map { it.field }).contains("pricing")
    }

    @Test
    fun invalidGuideCases_blockExportAndKeepValidEntries() {
        val missingMethod = JobInputValidator.validate(JobDraftInput(quantity = "4", pricingMode = PricingMode.MARGIN, pricingPercent = "40"))
        val blankQty = JobInputValidator.validate(JobDraftInput(method = PrintMode.DTF_DTG, quantity = "", pricingMode = PricingMode.MARGIN, pricingPercent = "40"))
        val fractional = JobInputValidator.validate(JobDraftInput(method = PrintMode.DTF_DTG, quantity = "1.5", pricingMode = PricingMode.MARGIN, pricingPercent = "40"))
        val margin100 = JobInputValidator.validate(JobDraftInput(method = PrintMode.DTF_DTG, quantity = "4", pricingMode = PricingMode.MARGIN, pricingPercent = "100"))
        val negative = JobInputValidator.validate(
            JobDraftInput(
                method = PrintMode.DTF_DTG,
                quantity = "4",
                pricingMode = PricingMode.MARGIN,
                pricingPercent = "40",
                costs = mapOf("garment" to "-1"),
            ),
        )
        val impossible = JobInputValidator.validate(
            JobDraftInput(
                method = PrintMode.GANG_SHEET,
                quantity = "4",
                pricingMode = PricingMode.MARGIN,
                pricingPercent = "40",
                sheetWidth = "10",
                sheetHeight = "10",
                designWidth = "12",
                designHeight = "12",
                fits = false,
            ),
        )
        assertThat(missingMethod).isNotEmpty()
        assertThat(blankQty.map { it.message }).contains("Enter the order quantity.")
        assertThat(fractional.map { it.field }).contains("quantity")
        assertThat(margin100.map { it.message }).contains("Margin must be below 100%.")
        assertThat(negative.map { it.field }).contains("garment")
        assertThat(impossible.map { it.field }).contains("fit")
        assertThat(JobInputValidator.blankCountsAsZero("")).isEqualTo(0.0)
        assertThat(JobInputValidator.blankCountsAsZero("0")).isEqualTo(0.0)
    }

    @Test
    fun customerQuoteCopy_excludesPrivateTerms() {
        val document = CustomerQuoteDocument(
            shopName = "North Press",
            quoteNumber = "Q-2026-0007",
            customerName = "Amina",
            title = "Classic DTF tee",
            quantity = 50,
            unitPrice = 11.67,
            subtotal = 583.50,
            discount = 0.0,
            tax = 29.18,
            total = 612.68,
            currencySymbol = "$",
            notes = "Payment due in 14 days.",
            brandedFooter = true,
        )
        CustomerQuoteCopy.assertCustomerSafe(document)
        val text = CustomerQuoteCopy.lines(document).joinToString("\n")
        assertThat(text.lowercase()).doesNotContain("gross profit")
        assertThat(CustomerQuoteCopy.metadata(document).values.joinToString()).doesNotContain("margin")
    }
}
