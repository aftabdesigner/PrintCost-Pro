package com.printcostpro.core.common.quote

import com.google.common.truth.Truth.assertThat
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.common.model.QuoteJob
import com.printcostpro.core.common.model.ShopProfile
import org.junit.Test
import java.util.TimeZone

class CustomerPdfLayoutTest {
    private val shop = ShopProfile(
        shopName = "Inkline Studio",
        contactName = "Amina",
        phone = "555-0100",
        email = "hello@inkline.test",
        address = "12 Press Lane",
        notes = "Payment due in 14 days.",
    )

    @Test
    fun freeA4_includesShopNameNumberDatesAndUnitPrice() {
        val content = CustomerPdfLayout.content(sampleJob("A4"), shop, "$", isPro = false, paper = "A4", clockMs = CLOCK, timeZone = UTC)
        val lines = content.visibleLines().joinToString("\n")
        assertThat(content.page).isEqualTo(CustomerPdfLayout.A4)
        assertThat(content.shopName).isEqualTo("Inkline Studio")
        assertThat(lines).contains("Q-2026-0042")
        assertThat(lines).contains("Date Sep 18, 2026")
        assertThat(lines).contains("Valid until Oct 2, 2026")
        assertThat(lines).contains("Unit price")
        assertThat(content.unitPrice).isEqualTo(11.67)
        assertThat(lines.lowercase()).doesNotContain("upgrade to pro")
        assertThat(content.shopName).isNotEqualTo("PressQuote")
        assertThat(CustomerPdfLayout.privateLeaks(content, sampleJob("A4"))).isEmpty()
    }

    @Test
    fun letterFooter_staysInside792PointPage() {
        val content = CustomerPdfLayout.content(sampleJob("Letter"), shop, "$", isPro = false, paper = "Letter", clockMs = CLOCK, timeZone = UTC)
        assertThat(content.page.width).isEqualTo(612)
        assertThat(content.page.height).isEqualTo(792)
        assertThat(content.page.footerY).isLessThan(792f)
        assertThat(content.page.footerY).isGreaterThan(700f)
        assertThat(content.page.footerY).isNotEqualTo(800f)
    }

    @Test
    fun proQuote_keepsShopDetailsWithoutPrivateCosts() {
        val job = sampleJob("A4")
        val content = CustomerPdfLayout.content(job, shop, "$", isPro = true, paper = "A4", clockMs = CLOCK, timeZone = UTC)
        val lines = content.visibleLines().joinToString("\n")
        assertThat(lines).contains("Inkline Studio")
        assertThat(lines).contains("Amina")
        assertThat(lines.lowercase()).doesNotContain("gross profit")
        assertThat(lines.lowercase()).doesNotContain("unit cost")
        assertThat(CustomerPdfLayout.privateLeaks(content, job)).isEmpty()
    }

    @Test
    fun downloadShare_doesNotChangePreparedStage() {
        val job = sampleJob("A4")
        assertThat(job.stage.name).isEqualTo("PREPARED")
    }

    private fun sampleJob(paper: String) = QuoteJob(
        id = 7L,
        quoteNumber = "Q-2026-0042",
        customerName = "Northside Athletics",
        customerContact = "orders@example.com",
        title = "Classic DTF tee",
        mode = PrintMode.DTF_DTG,
        quantity = 50,
        unitCost = 7.00,
        totalCost = 350.00,
        suggestedPrice = 583.50,
        taxPercent = 5.0,
        validityDays = 14,
        paper = paper,
        notes = "Thanks for your business.",
        breakdownJson = "{}",
        createdAtEpochMs = CLOCK,
    )

    companion object {
        private const val CLOCK = 1_789_689_600_000L // 2026-09-18 UTC
        private val UTC: TimeZone = TimeZone.getTimeZone("UTC")
    }
}
