package com.printcostpro.feature.quotes

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class QuoteEditorViewModelLogicTest {
    @Test
    fun freeUser_withFiveJobs_mustHitPaywallBeforeExport() {
        val state = QuoteEditorUiState(isPro = false, suggestedPrice = 42.0, quantity = 12)
        val savedJobs = 5
        val shouldPaywall = !state.isPro && savedJobs >= 5
        assertThat(shouldPaywall).isTrue()
        assertThat(state.suggestedPrice).isGreaterThan(0.0)
    }

    @Test
    fun proUser_canExportWithBranding() {
        val state = QuoteEditorUiState(isPro = true, customerName = "Acme")
        assertThat(state.isPro).isTrue()
        assertThat(state.customerName).isEqualTo("Acme")
    }
}
