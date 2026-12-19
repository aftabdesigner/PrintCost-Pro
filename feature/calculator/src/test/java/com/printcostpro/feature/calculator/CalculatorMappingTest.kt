package com.printcostpro.feature.calculator

import com.google.common.truth.Truth.assertThat
import com.printcostpro.core.common.model.PrintMode
import org.junit.Test

class CalculatorMappingTest {
    @Test
    fun recipePayload_roundTripsCalculatorInputs() {
        val original = CalculatorUiState(
            mode = PrintMode.EMBROIDERY,
            quantity = "24",
            stitchCount = "6500",
            digitizingFee = "40",
            garmentCost = "7.50",
        )
        val restored = original.toRecipePayload().applyTo(CalculatorUiState())
        assertThat(restored.quantity).isEqualTo("24")
        assertThat(restored.stitchCount).isEqualTo("6500")
        assertThat(restored.digitizingFee).isEqualTo("40")
        assertThat(restored.garmentCost).isEqualTo("7.50")
    }
}
