package com.printcostpro.core.common.quote

import com.printcostpro.core.common.calc.PricingMath
import kotlin.math.max

data class QuoteAmounts(
    val subtotal: Double,
    val discount: Double,
    val base: Double,
    val tax: Double,
    val total: Double,
)

object QuoteMath {
    fun amounts(
        subtotal: Double,
        taxPercent: Double,
        discount: Double,
        discountIsPercent: Boolean,
    ): QuoteAmounts {
        val safeSub = max(0.0, subtotal)
        val rawDiscount = if (discountIsPercent) {
            safeSub * max(0.0, discount) / 100.0
        } else {
            max(0.0, discount)
        }
        val applied = minOf(rawDiscount, safeSub)
        val base = PricingMath.roundMoney(safeSub - applied)
        val tax = PricingMath.roundMoney(base * max(0.0, taxPercent) / 100.0)
        return QuoteAmounts(
            subtotal = PricingMath.roundMoney(safeSub),
            discount = PricingMath.roundMoney(applied),
            base = base,
            tax = tax,
            total = PricingMath.roundMoney(base + tax),
        )
    }

    fun validate(taxPercent: Double, discount: Double, discountIsPercent: Boolean, base: Double): String? {
        if (taxPercent < 0.0 || taxPercent > 100.0) return "Tax or discount is out of range."
        if (discount < 0.0) return "Tax or discount is out of range."
        if (discountIsPercent && discount > 100.0) return "Tax or discount is out of range."
        if (base < 0.0) return "Tax or discount is out of range."
        return null
    }

    fun nextQuoteNumber(prefix: String, serial: Int, year: Int = 2026): String {
        val safePrefix = prefix.ifBlank { "Q" }
        return "$safePrefix-$year-${serial.toString().padStart(4, '0')}"
    }
}
