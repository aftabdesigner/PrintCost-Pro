package com.printcostpro.core.billing

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BillingProductsTest {
    @Test
    fun yearlyAnchor_isConfigured() {
        assertThat(BillingProducts.PRO_YEARLY).isEqualTo("printcost_pro_yearly")
        assertThat(BillingProducts.YEARLY_ANCHOR_PRICE).isEqualTo("$49.99/yr")
        assertThat(BillingProducts.ALL).contains(BillingProducts.PRO_MONTHLY)
    }
}
