package com.printcostpro.feature.calculator

import com.google.common.truth.Truth.assertThat
import com.printcostpro.core.common.calc.DtfDtgCalculator
import com.printcostpro.core.common.calc.DtfDtgInputs
import org.junit.Test

class LiveQuantityRecalcTest {
    @Test
    fun eachQuantityKeystroke_recalculatesProfitPriceAndTotal() {
        val first = calculate("5")
        val second = calculate("50")
        val third = calculate("100")
        assertThat(first.quantity).isEqualTo(5)
        assertThat(second.suggestedPrice).isEqualTo(583.50)
        assertThat(second.grossProfit).isEqualTo(233.50)
        assertThat(second.unitSuggestedPrice).isEqualTo(11.67)
        assertThat(third.suggestedPrice).isEqualTo(1167.00)
        assertThat(third.grossProfit).isEqualTo(467.00)
        assertThat(second.grossProfit).isNotEqualTo(first.grossProfit)
    }

    private fun calculate(quantity: String) = DtfDtgCalculator.calculate(
        DtfDtgInputs(
            garmentCost = 4.5,
            transferOrInkCost = 1.25,
            filmPowderCost = 0.25,
            pressMinutes = 1.5,
            laborRatePerHour = 18.0,
            overheadPerUnit = 0.25,
            wastePercent = 5.0,
            quantity = quantity.filter { it.isDigit() }.toIntOrNull() ?: 0,
            pricingPercent = 40.0,
        ),
    )
}
