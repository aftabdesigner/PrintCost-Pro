package com.printcostpro.core.common.calc

data class CompareQuantity(
    val quantity: Int,
    val label: String,
)

object CompareOrderSizes {
    const val MIN_QUANTITY = 1
    const val MAX_QUANTITY = 100_000

    fun quantities(current: Int): List<CompareQuantity> {
        val safe = current.coerceIn(MIN_QUANTITY, MAX_QUANTITY)
        val half = (safe / 2).coerceAtLeast(MIN_QUANTITY)
        val doubled = (safe.toLong() * 2L).coerceAtMost(MAX_QUANTITY.toLong()).toInt()
        return listOf(half, safe, doubled)
            .distinct()
            .map { qty ->
                CompareQuantity(
                    quantity = qty,
                    label = when (qty) {
                        half -> if (half == safe) "Current" else "Half"
                        safe -> "Current"
                        else -> "Double"
                    },
                )
            }
    }
}
