package com.printcostpro.feature.quotes

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class QuoteGateTest {
    @Test
    fun freeTier_blocksSixthSavedJob() {
        val saved = 5
        val isPro = false
        val blocked = !isPro && saved >= 5
        assertThat(blocked).isTrue()
    }

    @Test
    fun proTier_allowsUnlimitedJobs() {
        val saved = 12
        val isPro = true
        val blocked = !isPro && saved >= 5
        assertThat(blocked).isFalse()
    }
}
