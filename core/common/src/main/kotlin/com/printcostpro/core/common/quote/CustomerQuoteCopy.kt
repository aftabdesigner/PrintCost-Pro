package com.printcostpro.core.common.quote

data class CustomerQuoteDocument(
    val shopName: String,
    val quoteNumber: String,
    val customerName: String,
    val title: String,
    val quantity: Int,
    val unitPrice: Double,
    val subtotal: Double,
    val discount: Double,
    val tax: Double,
    val total: Double,
    val currencySymbol: String,
    val notes: String,
    val brandedFooter: Boolean,
)

object CustomerQuoteCopy {
    private val privateTerms = listOf("cost", "profit", "margin", "markup")

    fun lines(document: CustomerQuoteDocument): List<String> {
        val symbol = document.currencySymbol.ifBlank { "$" }
        return buildList {
            add(document.shopName.ifBlank { "PressQuote" })
            add(document.quoteNumber)
            add("Bill to ${document.customerName.ifBlank { "Valued Customer" }}")
            add("${document.title.ifBlank { "Print job" }}  x ${document.quantity}")
            add("Unit price ${money(document.unitPrice, symbol)}")
            add("Subtotal ${money(document.subtotal, symbol)}")
            if (document.discount > 0.0) add("Discount ${money(document.discount, symbol)}")
            add("Tax ${money(document.tax, symbol)}")
            add("Amount due ${money(document.total, symbol)}")
            if (document.notes.isNotBlank()) add(document.notes)
            add("Tap to enlarge. Costs and profit stay private.")
            if (!document.brandedFooter) add("Created with PressQuote")
        }
    }

    fun metadata(document: CustomerQuoteDocument): Map<String, String> = mapOf(
        "Title" to document.quoteNumber.ifBlank { "PressQuote quote" },
        "Author" to document.shopName.ifBlank { "PressQuote" },
        "Subject" to "Customer quote",
    )

    fun privateTermHits(text: String): List<String> {
        val lowered = text.lowercase()
        return privateTerms.filter { term ->
            Regex("""\b$term\b""").containsMatchIn(lowered) &&
                !lowered.contains("costs and profit stay private")
        }
    }

    fun assertCustomerSafe(document: CustomerQuoteDocument) {
        val blob = (lines(document) + metadata(document).values).joinToString("\n")
        val hits = privateTermHits(blob.replace("Costs and profit stay private.", "", ignoreCase = true))
        require(hits.isEmpty()) { "Customer quote leaked private terms: $hits" }
    }

    private fun money(amount: Double, symbol: String): String = "$symbol${"%.2f".format(amount)}"
}
