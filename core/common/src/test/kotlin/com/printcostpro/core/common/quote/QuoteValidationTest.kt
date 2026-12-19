package com.printcostpro.core.common.quote

import com.google.common.truth.Truth.assertThat
import com.printcostpro.core.common.calc.CompareOrderSizes
import com.printcostpro.core.common.firstrun.SplashTiming
import org.junit.Test

class QuoteValidationTest {
    @Test
    fun customerName_isRequiredBeforePreview() {
        assertThat(QuoteValidation.customerNameError("")).isNotNull()
        assertThat(QuoteValidation.customerNameError("   ")).isNotNull()
        assertThat(QuoteValidation.customerNameError("Northside Athletics")).isNull()
    }

    @Test
    fun quoteNumbers_areTrimmedAndCaseInsensitive() {
        val existing = listOf("Q-2026-0042")
        assertThat(QuoteValidation.quoteNumberError(" q-2026-0042 ", existing)).isNotNull()
        assertThat(QuoteValidation.quoteNumberError("Q-2026-0043", existing)).isNull()
        assertThat(QuoteValidation.quoteNumberError("Q-2026-0042", existing, currentNumber = "Q-2026-0042")).isNull()
    }

    @Test
    fun recipeNames_areUniquePerNormalizedValue() {
        assertThat(NameUniqueness.isDuplicate(" Classic DTF Tee ", listOf("classic dtf tee"))).isTrue()
        assertThat(NameUniqueness.isDuplicate("Logo polo", listOf("classic dtf tee"))).isFalse()
    }

    @Test
    fun compareQuantities_useHalfCurrentAndDouble() {
        assertThat(CompareOrderSizes.quantities(50).map { it.quantity }).containsExactly(25, 50, 100).inOrder()
        assertThat(CompareOrderSizes.quantities(1).map { it.quantity }).containsExactly(1, 2).inOrder()
        assertThat(CompareOrderSizes.quantities(51).map { it.quantity }).containsExactly(25, 51, 102).inOrder()
    }

    @Test
    fun splashTiming_matchesLaunchModes() {
        assertThat(SplashTiming.durationMs(firstLaunch = true, replay = false, reducedMotion = false, warmResume = false)).isEqualTo(1950L)
        assertThat(SplashTiming.durationMs(firstLaunch = false, replay = false, reducedMotion = false, warmResume = false)).isEqualTo(1350L)
        assertThat(SplashTiming.durationMs(firstLaunch = false, replay = true, reducedMotion = false, warmResume = false)).isEqualTo(1750L)
        assertThat(SplashTiming.durationMs(firstLaunch = true, replay = false, reducedMotion = true, warmResume = false)).isEqualTo(0L)
    }
}
