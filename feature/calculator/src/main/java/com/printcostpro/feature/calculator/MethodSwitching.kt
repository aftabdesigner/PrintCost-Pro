package com.printcostpro.feature.calculator

import com.printcostpro.core.common.model.PrintMode

object MethodSwitching {
    fun switch(
        current: CalculatorUiState,
        copies: MutableMap<PrintMode, CalculatorUiState>,
        target: PrintMode,
    ): CalculatorUiState {
        copies[current.mode] = current
        val restored = copies[target]
        val next = restored ?: starterState(target, current).copy(
            recipeName = current.recipeName.ifBlank { starterName(target) },
            jobLabel = current.jobLabel,
        )
        return next.copy(
            mode = target,
            quantity = current.quantity,
            recipeName = current.recipeName.ifBlank { next.recipeName },
            pricingMode = current.pricingMode,
            pricingPercent = current.pricingPercent,
            currencyCode = current.currencyCode,
            currencySymbol = current.currencySymbol,
            useCentimeters = current.useCentimeters,
            isPro = current.isPro,
            showCosts = false,
            showPricing = false,
            showRecipes = false,
            showGuide = false,
            showCompare = false,
        )
    }
}
