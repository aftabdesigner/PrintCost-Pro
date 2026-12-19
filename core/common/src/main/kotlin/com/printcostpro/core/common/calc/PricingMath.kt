package com.printcostpro.core.common.calc

import com.printcostpro.core.common.model.CostBreakdown
import com.printcostpro.core.common.model.CostLineItem
import com.printcostpro.core.common.model.PricingMode
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.max

object PricingMath {
    const val CM_PER_INCH = 2.54

    fun toInches(value: Double, centimeters: Boolean): Double {
        return if (centimeters) decimal(value).divide(decimal(CM_PER_INCH), 8, RoundingMode.HALF_UP).toDouble() else value
    }

    fun fromInches(inches: Double, centimeters: Boolean): Double {
        return if (centimeters) decimal(inches).multiply(decimal(CM_PER_INCH)).toDouble() else inches
    }

    fun applyWaste(baseCost: Double, wastePercent: Double): Double {
        val waste = max(0.0, wastePercent)
        return decimal(baseCost)
            .multiply(BigDecimal.ONE.add(decimal(waste).divide(decimal(100), 8, RoundingMode.HALF_UP)))
            .toDouble()
    }

    fun sellingPrice(unitCost: Double, mode: PricingMode, percent: Double): Double? {
        val p = max(0.0, percent)
        return when (mode) {
            PricingMode.MARGIN -> {
                if (p >= 100.0) {
                    null
                } else {
                    val divisor = BigDecimal.ONE.subtract(decimal(p).divide(decimal(100), 8, RoundingMode.HALF_UP))
                    decimal(unitCost).divide(divisor, 8, RoundingMode.HALF_UP).toDouble()
                }
            }
            PricingMode.MARKUP -> {
                decimal(unitCost)
                    .multiply(BigDecimal.ONE.add(decimal(p).divide(decimal(100), 8, RoundingMode.HALF_UP)))
                    .toDouble()
            }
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
        val totalCost = roundMoney(decimal(unitCost).multiply(decimal(quantity)).toDouble())
        val suggested = roundMoney(decimal(unitPrice).multiply(decimal(quantity)).toDouble())
        val profit = roundMoney(decimal(suggested).subtract(decimal(totalCost)).toDouble())
        val margin = if (suggested == 0.0) {
            0.0
        } else {
            decimal(profit).divide(decimal(suggested), 8, RoundingMode.HALF_UP).multiply(decimal(100)).toDouble()
        }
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
        if (denominator == 0.0) return 0.0
        return decimal(numerator).divide(decimal(denominator), 8, RoundingMode.HALF_UP).toDouble()
    }

    fun positiveOrZero(value: Double): Double = max(0.0, value)

    fun ceilToCent(value: Double): Double {
        return decimal(value).setScale(2, RoundingMode.CEILING).toDouble()
    }

    fun roundMoney(value: Double): Double {
        return decimal(value).setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    fun decimal(value: Double): BigDecimal = BigDecimal.valueOf(value)

    fun decimal(value: Int): BigDecimal = BigDecimal.valueOf(value.toLong())
}
