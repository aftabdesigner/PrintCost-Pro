package com.printcostpro.core.billing

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BillingMessagesTest {
    @Test
    fun rawSkuErrors_becomeFriendlyCopy() {
        val friendly = BillingMessages.userFacing("This Pro plan is not available yet. Add SKUs in Play Console.")
        assertThat(friendly).isEqualTo(BillingMessages.PLAN_UNAVAILABLE)
        assertThat(friendly?.lowercase()).doesNotContain("sku")
        assertThat(friendly?.lowercase()).doesNotContain("play console")
    }
}
