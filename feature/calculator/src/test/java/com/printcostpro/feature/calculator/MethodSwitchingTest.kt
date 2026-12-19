package com.printcostpro.feature.calculator

import com.google.common.truth.Truth.assertThat
import com.printcostpro.core.common.model.PrintMode
import org.junit.Test

class MethodSwitchingTest {
    @Test
    fun switchingMethods_keepsQuantityAndName_andRestoresCosts() {
        val copies = mutableMapOf<PrintMode, CalculatorUiState>()
        val dtf = CalculatorUiState(
            mode = PrintMode.DTF_DTG,
            quantity = "72",
            recipeName = "Shop hoodie run",
            pricingPercent = "35",
            garmentCost = "6.40",
            transferOrInkCost = "1.10",
        )
        val embroidery = MethodSwitching.switch(dtf, copies, PrintMode.EMBROIDERY)
        assertThat(embroidery.mode).isEqualTo(PrintMode.EMBROIDERY)
        assertThat(embroidery.quantity).isEqualTo("72")
        assertThat(embroidery.recipeName).isEqualTo("Shop hoodie run")
        assertThat(embroidery.pricingPercent).isEqualTo("35")
        assertThat(embroidery.garmentCost).isEqualTo("8.00")

        val editedEmbroidery = embroidery.copy(garmentCost = "9.25", stitchCount = "6500")
        val backToDtf = MethodSwitching.switch(editedEmbroidery, copies, PrintMode.DTF_DTG)
        assertThat(backToDtf.mode).isEqualTo(PrintMode.DTF_DTG)
        assertThat(backToDtf.quantity).isEqualTo("72")
        assertThat(backToDtf.recipeName).isEqualTo("Shop hoodie run")
        assertThat(backToDtf.pricingPercent).isEqualTo("35")
        assertThat(backToDtf.garmentCost).isEqualTo("6.40")
        assertThat(backToDtf.transferOrInkCost).isEqualTo("1.10")

        val backToEmbroidery = MethodSwitching.switch(backToDtf, copies, PrintMode.EMBROIDERY)
        assertThat(backToEmbroidery.garmentCost).isEqualTo("9.25")
        assertThat(backToEmbroidery.stitchCount).isEqualTo("6500")
        assertThat(backToEmbroidery.quantity).isEqualTo("72")
    }

    @Test
    fun switchingAwayAndBack_doesNotResetToSampleQuantityOrMargin() {
        val copies = mutableMapOf<PrintMode, CalculatorUiState>()
        val custom = CalculatorUiState(quantity = "18", pricingPercent = "22", garmentCost = "5.55")
        val other = MethodSwitching.switch(custom, copies, PrintMode.SUBLIMATION)
        val restored = MethodSwitching.switch(other, copies, PrintMode.DTF_DTG)
        assertThat(restored.quantity).isEqualTo("18")
        assertThat(restored.pricingPercent).isEqualTo("22")
        assertThat(restored.garmentCost).isEqualTo("5.55")
        assertThat(restored.quantity).isNotEqualTo("50")
        assertThat(restored.pricingPercent).isNotEqualTo("40")
    }
}
