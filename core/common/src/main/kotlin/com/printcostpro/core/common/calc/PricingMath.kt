package com.printcostpro.core.common.calc

import com.printcostpro.core.common.model.CostBreakdown
import com.printcostpro.core.common.model.CostLineItem
import com.printcostpro.core.common.model.PricingMode
import kotlin.math.max

object PricingMath {
    const val CM_PER_INCH = 2.54

    fun toInches(value: Double, centimeters: Boolean): Double {
        return if (centimeters) value / CM_PER_INCH else value
    }

    fun fromInches(inches: Double, centimeters: Boolean): Double {
        return if (centimeters) inches * CM_PER_INCH else inches
    }

    fun applyWaste(baseCost: Double, wastePercent: Double): Double {
        val waste = wastePercent.coerceAtLeast(0.0)
        return baseCost * (1.0 + waste / 100.0)
    }

    fun sellingPrice(unitCost: Double, mode: PricingMode, percent: Double): Double? {
        val p = percent.coerceAtLeast(0.0)
        return when (mode) {
            PricingMode.MARGIN -> {
                if (p >= 100.0) null else unitCost / (1.0 - p / 100.0)
            }
            PricingMode.MARKUP -> unitCost * (1.0 + p / 100.0)
        }
    }

    fun invalid(message: String, quantity: Int = 0): CostBreakdown {
        return CostBreakdown(quantity = quantity.coerceAtLeast(0), errorMessage = message)
    }

    fun complete(
        unitCost: Double,
        quantity: Int,
        pricingMode: PricingMode,
        pricingPercent: Double,
        lineItems: List<CostLineItem>,
        extraLabel: String? = null,
        extraValue: String? = null,
    ): CostBreakdown {
        if (quantity <= 0) {
            return invalid("Quantity must be at least 1.", quantity)
        }
        if (unitCost < 0.0 || unitCost.isNaN() || unitCost.isInfinite()) {
            return invalid("Cost inputs produced an invalid total.", quantity)
        }
        val rawPrice = sellingPrice(unitCost, pricingMode, pricingPercent)
            ?: return invalid("Margin must be below 100%.", quantity)
        val unitPrice = ceilToCent(rawPrice)
        val totalCost = roundMoney(unitCost * quantity)
        val suggested = roundMoney(unitPrice * quantity)
        val profit = roundMoney(suggested - totalCost)
        val margin = if (suggested == 0.0) 0.0 else (profit / suggested) * 100.0
        return CostBreakdown(
            unitCost = unitCost,
            totalCost = totalCost,
            suggestedPrice = suggested,
            unitSuggestedPrice = unitPrice,
            grossProfit = profit,
            profitMarginPercent = margin,
            quantity = quantity,
            lineItems = lineItems,
            extraLabel = extraLabel,
            extraValue = extraValue,
        )
    }

    fun safeDiv(numerator: Double, denominator: Double): Double {
        return if (denominator == 0.0) 0.0 else numerator / denominator
    }

    fun positiveOrZero(value: Double): Double = max(0.0, value)

    fun ceilToCent(value: Double): Double {
        return kotlin.math.ceil((value - 1e-9) * 100.0) / 100.0
    }

    fun roundMoney(value: Double): Double {
        return kotlin.math.round((value + 1e-9) * 100.0) / 100.0
    }
}
