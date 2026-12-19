package com.printcostpro.core.billing

object BillingProducts {
    const val PRO_YEARLY = "printcost_pro_yearly"
    const val PRO_MONTHLY = "printcost_pro_monthly"
    const val YEARLY_ANCHOR_PRICE = "$49.99/yr"
    const val MONTHLY_PLACEHOLDER_PRICE = "$7.99/mo"
    val ALL = listOf(PRO_YEARLY, PRO_MONTHLY)
}
