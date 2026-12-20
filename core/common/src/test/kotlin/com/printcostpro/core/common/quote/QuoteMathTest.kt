package com.printcostpro.core.common.quote

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class QuoteMathTest {
    @Test
    fun nextUnusedQuoteNumber_skipsTakenSerials() {
        val (number, serial) = QuoteMath.nextUnusedQuoteNumber(
            prefix = "Q",
            existingNumbers = listOf("Q-2026-0001", "Q-2026-0002"),
            startSerial = 1,
        )
        assertThat(number).isEqualTo("Q-2026-0003")
        assertThat(serial).isEqualTo(3)
    }

    @Test
    fun handbookTaxExample_matches612_68() {
        val amounts = QuoteMath.amounts(
            subtotal = 583.50,
            taxPercent = 5.0,
            discount = 0.0,
            discountIsPercent = false,
        )
        assertThat(amounts.total).isWithin(0.001).of(612.68)
    }

    @Test
    fun percentDiscount_appliesBeforeTax() {
        val amounts = QuoteMath.amounts(
            subtotal = 583.50,
            taxPercent = 5.0,
            discount = 10.0,
            discountIsPercent = true,
        )
        assertThat(amounts.discount).isWithin(0.001).of(58.35)
        assertThat(amounts.base).isWithin(0.001).of(525.15)
        assertThat(amounts.total).isWithin(0.001).of(551.41)
    }

    @Test
    fun invalidTaxOrDiscount_isRejected() {
        assertThat(QuoteMath.validate(120.0, 0.0, false, 10.0)).isNotNull()
        assertThat(QuoteMath.validate(5.0, -1.0, false, 10.0)).isNotNull()
        assertThat(QuoteMath.validate(5.0, 150.0, true, 10.0)).isNotNull()
        assertThat(QuoteMath.validate(5.0, 10.0, true, 10.0)).isNull()
    }

    @Test
    fun quoteNumber_usesPrefixAndSerial() {
        assertThat(QuoteMath.nextQuoteNumber("Q", 42)).isEqualTo("Q-2026-0042")
    }

    @Test
    fun guideDiscountAndTax_areExactCents() {
        val amounts = QuoteMath.amounts(150.0, 5.0, 10.0, true)
        assertThat(amounts.discount).isEqualTo(15.00)
        assertThat(amounts.tax).isEqualTo(6.75)
        assertThat(amounts.total).isEqualTo(141.75)
    }
}
