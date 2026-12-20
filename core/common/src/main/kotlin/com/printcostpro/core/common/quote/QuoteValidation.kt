package com.printcostpro.core.common.quote

object QuoteValidation {
    fun customerNameError(name: String, language: String = "en"): String? {
        return if (name.trim().isEmpty()) {
            com.printcostpro.core.common.locale.LocaleCatalog.t(language, "Enter the customer name before preview.")
        } else {
            null
        }
    }

    fun quoteNumberError(
        number: String,
        existingNumbers: Iterable<String>,
        currentNumber: String? = null,
    ): String? {
        val trimmed = number.trim()
        if (trimmed.isEmpty()) return "Enter a quote number."
        return if (NameUniqueness.isDuplicate(trimmed, existingNumbers, currentNumber)) {
            "That quote number is already used."
        } else {
            null
        }
    }

    fun discountedProfit(discountedSubtotal: Double, totalCost: Double): Double {
        return com.printcostpro.core.common.calc.PricingMath.roundMoney(discountedSubtotal - totalCost)
    }

    fun belowCostWarning(
        discountAmount: Double,
        discountedSubtotal: Double,
        totalCost: Double,
    ): Boolean {
        if (discountAmount <= 0.0) return false
        return discountedProfit(discountedSubtotal, totalCost) < 0.0
    }
}
