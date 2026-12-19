package com.printcostpro.core.common.quote

import com.printcostpro.core.common.calc.PricingMath
import com.printcostpro.core.common.model.QuoteJob
import com.printcostpro.core.common.model.ShopProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class PdfPageSize(
    val width: Int,
    val height: Int,
) {
    val footerY: Float get() = (height - 36).toFloat()
    val contentBottom: Float get() = (height - 56).toFloat()
}

data class CustomerPdfContent(
    val shopName: String,
    val shopLines: List<String>,
    val quoteNumber: String,
    val dateLabel: String,
    val validUntilLabel: String,
    val customerName: String,
    val customerContact: String,
    val methodLabel: String,
    val description: String,
    val quantity: Int,
    val unitPrice: Double,
    val amount: Double,
    val subtotal: Double,
    val discount: Double,
    val taxPercent: Double,
    val tax: Double,
    val total: Double,
    val notes: String,
    val branded: Boolean,
    val footer: String,
    val currencySymbol: String,
    val page: PdfPageSize,
) {
    fun visibleLines(): List<String> = buildList {
        add(shopName)
        addAll(shopLines)
        add("QUOTE")
        add(quoteNumber)
        add(dateLabel)
        add(validUntilLabel)
        add("Bill to $customerName")
        if (customerContact.isNotBlank()) add(customerContact)
        add(methodLabel)
        add("Description")
        add("Qty")
        add("Unit price")
        add("Amount")
        add(description)
        add(quantity.toString())
        add(money(unitPrice))
        add(money(amount))
        add("Subtotal ${money(subtotal)}")
        if (discount > 0.0) add("Discount ${money(discount)}")
        add("Tax ${money(tax)}")
        add("Total ${money(total)}")
        if (notes.isNotBlank()) add(notes)
        add(footer)
    }

    fun money(value: Double): String {
        val symbol = currencySymbol.ifBlank { "$" }
        return "$symbol${"%.2f".format(value)}"
    }
}

object CustomerPdfLayout {
    val A4 = PdfPageSize(595, 842)
    val LETTER = PdfPageSize(612, 792)

    fun page(paper: String): PdfPageSize {
        return if (paper.equals("Letter", ignoreCase = true) || paper.equals("US Letter", ignoreCase = true)) {
            LETTER
        } else {
            A4
        }
    }

    fun content(
        job: QuoteJob,
        shop: ShopProfile,
        currencySymbol: String,
        isPro: Boolean,
        paper: String = job.paper,
        clockMs: Long = job.createdAtEpochMs,
        timeZone: TimeZone = TimeZone.getTimeZone("UTC"),
    ): CustomerPdfContent {
        val page = page(paper)
        val amounts = QuoteMath.amounts(
            subtotal = job.suggestedPrice,
            taxPercent = job.taxPercent,
            discount = job.discount,
            discountIsPercent = job.discountIsPercent,
        )
        val quantity = job.quantity.coerceAtLeast(1)
        val unitPrice = PricingMath.roundMoney(job.suggestedPrice / quantity.toDouble())
        val formatter = SimpleDateFormat("MMM d, yyyy", Locale.US).apply { this.timeZone = timeZone }
        val issued = Date(clockMs)
        val validUntil = Date(clockMs + job.validityDays.coerceAtLeast(0) * 24L * 60L * 60L * 1000L)
        val shopName = shop.shopName.trim().ifBlank { "My Print Shop" }
        val shopLines = if (isPro) {
            listOf(shop.contactName, shop.phone, shop.email, shop.address).map { it.trim() }.filter { it.isNotEmpty() }
        } else {
            emptyList()
        }
        val footer = if (isPro) {
            shop.notes.trim().ifBlank { "Thank you for your business." }
        } else {
            "Thank you for your business."
        }
        return CustomerPdfContent(
            shopName = shopName,
            shopLines = shopLines,
            quoteNumber = job.quoteNumber.trim(),
            dateLabel = "Date ${formatter.format(issued)}",
            validUntilLabel = "Valid until ${formatter.format(validUntil)}",
            customerName = job.customerName.trim().ifBlank { "Customer" },
            customerContact = job.customerContact.ifBlank { job.customerPhone }.ifBlank { job.customerEmail },
            methodLabel = job.mode.name.replace('_', ' '),
            description = job.title.ifBlank { job.mode.name.replace('_', ' ') },
            quantity = job.quantity,
            unitPrice = unitPrice,
            amount = amounts.subtotal,
            subtotal = amounts.subtotal,
            discount = amounts.discount,
            taxPercent = job.taxPercent,
            tax = amounts.tax,
            total = amounts.total,
            notes = job.notes,
            branded = isPro,
            footer = footer,
            currencySymbol = currencySymbol,
            page = page,
        )
    }

    fun privateLeaks(content: CustomerPdfContent, job: QuoteJob): List<String> {
        val blob = content.visibleLines().joinToString("\n").lowercase()
        val leaks = mutableListOf<String>()
        if (blob.contains("upgrade to pro")) leaks += "upsell"
        if (blob.contains("gross profit") || blob.contains("unit cost") || blob.contains("total cost")) leaks += "cost"
        if (Regex("""\bmargin\b""").containsMatchIn(blob)) leaks += "margin"
        if (blob.contains(job.unitCost.toString()) && job.unitCost > 0.0) leaks += "unitCostValue"
        if (content.footerYOutsidePage()) leaks += "footer"
        return leaks
    }

    private fun CustomerPdfContent.footerYOutsidePage(): Boolean {
        return page.footerY <= 0f || page.footerY >= page.height
    }
}
