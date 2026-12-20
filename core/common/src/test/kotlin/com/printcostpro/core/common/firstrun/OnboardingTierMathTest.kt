package com.printcostpro.core.common.firstrun

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OnboardingTierMathTest {
    @Test
    fun slideOneTiers_scaleWithQuantity() {
        assertThat(OnboardingDemo.grossProfit(25)).isEqualTo(116.75)
        assertThat(OnboardingDemo.grossProfit(50)).isEqualTo(233.50)
        assertThat(OnboardingDemo.grossProfit(100)).isEqualTo(467.00)
        assertThat(OnboardingDemo.grossProfit(50)).isGreaterThan(OnboardingDemo.grossProfit(25))
        assertThat(OnboardingDemo.grossProfit(100)).isGreaterThan(OnboardingDemo.grossProfit(50))
    }
}
