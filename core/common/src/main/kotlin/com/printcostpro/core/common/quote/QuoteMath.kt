package com.printcostpro.core.common.quote

import com.printcostpro.core.common.calc.PricingMath
import java.math.RoundingMode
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
        val safeSub = PricingMath.decimal(max(0.0, subtotal))
        val rawDiscount = if (discountIsPercent) {
            safeSub.multiply(PricingMath.decimal(max(0.0, discount)))
                .divide(PricingMath.decimal(100), 8, RoundingMode.HALF_UP)
        } else {
            PricingMath.decimal(max(0.0, discount))
        }
        val applied = rawDiscount.min(safeSub)
        val base = safeSub.subtract(applied)
        val tax = base.multiply(PricingMath.decimal(max(0.0, taxPercent)))
            .divide(PricingMath.decimal(100), 8, RoundingMode.HALF_UP)
        return QuoteAmounts(
            subtotal = PricingMath.roundMoney(safeSub.toDouble()),
            discount = PricingMath.roundMoney(applied.toDouble()),
            base = PricingMath.roundMoney(base.toDouble()),
            tax = PricingMath.roundMoney(tax.toDouble()),
            total = PricingMath.roundMoney(base.add(tax).toDouble()),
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

    fun nextUnusedQuoteNumber(
        prefix: String,
        existingNumbers: Iterable<String>,
        startSerial: Int,
        year: Int = 2026,
    ): Pair<String, Int> {
        var serial = startSerial.coerceAtLeast(1)
        var candidate = nextQuoteNumber(prefix, serial, year)
        val taken = existingNumbers.map { it.trim().lowercase() }.toSet()
        while (candidate.trim().lowercase() in taken) {
            serial += 1
            candidate = nextQuoteNumber(prefix, serial, year)
        }
        return candidate to serial
    }
}
