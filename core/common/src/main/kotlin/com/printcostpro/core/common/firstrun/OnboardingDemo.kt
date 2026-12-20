package com.printcostpro.core.common.firstrun

import com.printcostpro.core.common.calc.PricingMath

object OnboardingDemo {
    const val TEE_COST = 7.00
    const val TEE_PRICE = 11.67
    const val UNIT_PROFIT = 4.67
    val QUANTITY_TIERS = listOf(25, 50, 100)

    fun grossProfit(quantity: Int): Double {
        val safeQty = if (quantity in QUANTITY_TIERS) quantity else QUANTITY_TIERS.first()
        return PricingMath.roundMoney(
            PricingMath.decimal(safeQty).multiply(PricingMath.decimal(UNIT_PROFIT)).toDouble(),
        )
    }

    fun orderTotal(quantity: Int): Double {
        val safeQty = quantity.coerceAtLeast(0)
        return PricingMath.roundMoney(
            PricingMath.decimal(safeQty).multiply(PricingMath.decimal(TEE_PRICE)).toDouble(),
        )
    }

    fun sheetSlots(rotated: Boolean): Int = if (rotated) 33 else 32
}
