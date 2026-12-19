package com.printcostpro.core.common.firstrun

import com.printcostpro.core.common.calc.PricingMath

object OnboardingDemo {
    const val TEE_COST = 7.00
    const val TEE_PRICE = 11.67
    const val UNIT_PROFIT = 4.67

    fun grossProfit(quantity: Int): Double {
        return PricingMath.roundMoney(PricingMath.decimal(quantity).multiply(PricingMath.decimal(UNIT_PROFIT)).toDouble())
    }

    fun orderTotal(quantity: Int): Double {
        return PricingMath.roundMoney(PricingMath.decimal(quantity).multiply(PricingMath.decimal(TEE_PRICE)).toDouble())
    }

    fun sheetSlots(rotated: Boolean): Int = if (rotated) 33 else 32
}
