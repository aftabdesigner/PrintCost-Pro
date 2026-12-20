package com.printcostpro.core.billing

object BillingMessages {
    const val PLAN_UNAVAILABLE = "This plan isn't available right now. Please try again later."
    const val BILLING_UNAVAILABLE = "Purchases aren't available on this device right now."
    const val PURCHASE_FAILED = "The purchase could not be completed. Please try again."
    const val CANNOT_START = "The purchase screen could not be opened. Please try again."

    fun userFacing(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val lowered = raw.lowercase()
        return when {
            lowered.contains("sku") ||
                lowered.contains("play console") ||
                lowered.contains("not available yet") ||
                lowered.contains("product") && lowered.contains("not") -> PLAN_UNAVAILABLE
            lowered.contains("not connected") || lowered.contains("unavailable") -> BILLING_UNAVAILABLE
            lowered.contains("cannot start") -> CANNOT_START
            lowered.contains("purchase failed") -> PURCHASE_FAILED
            else -> raw
        }
    }
}
