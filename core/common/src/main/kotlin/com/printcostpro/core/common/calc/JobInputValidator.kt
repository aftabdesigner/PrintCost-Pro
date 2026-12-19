package com.printcostpro.core.common.calc

import com.printcostpro.core.common.model.PricingMode
import com.printcostpro.core.common.model.PrintMode

data class FieldIssue(
    val field: String,
    val message: String,
)

data class JobDraftInput(
    val method: PrintMode? = null,
    val quantity: String = "",
    val pricingMode: PricingMode? = null,
    val pricingPercent: String = "",
    val costs: Map<String, String> = emptyMap(),
    val laborMinutes: String = "",
    val laborRate: String = "",
    val sheetWidth: String = "",
    val sheetHeight: String = "",
    val designWidth: String = "",
    val designHeight: String = "",
    val fits: Boolean? = null,
)

object JobInputValidator {
    fun validate(input: JobDraftInput): List<FieldIssue> {
        val issues = mutableListOf<FieldIssue>()
        if (input.method == null) {
            issues += FieldIssue("method", "Choose a print method.")
        }
        val quantity = input.quantity.trim()
        when {
            quantity.isEmpty() -> issues += FieldIssue("quantity", "Enter the order quantity.")
            quantity.contains('.') || quantity.contains(',') ->
                issues += FieldIssue("quantity", "Quantity must be a whole number.")
            quantity.toIntOrNull() == null || (quantity.toIntOrNull() ?: 0) < 1 ->
                issues += FieldIssue("quantity", "Quantity must be at least 1.")
        }
        if (input.pricingMode == null || input.pricingPercent.isBlank()) {
            issues += FieldIssue("pricing", "Choose margin or markup and enter a rate.")
        } else {
            val rate = input.pricingPercent.toDoubleOrNull()
            if (rate == null || rate < 0.0) {
                issues += FieldIssue("pricing", "Enter a valid rate.")
            } else if (input.pricingMode == PricingMode.MARGIN && rate >= 100.0) {
                issues += FieldIssue("pricing", "Margin must be below 100%.")
            }
        }
        input.costs.forEach { (field, raw) ->
            if (raw.isNotBlank()) {
                val value = raw.toDoubleOrNull()
                if (value == null) {
                    issues += FieldIssue(field, "Enter a valid amount.")
                } else if (value < 0.0) {
                    issues += FieldIssue(field, "Costs cannot be negative.")
                }
            }
        }
        val minutesBlank = input.laborMinutes.isBlank()
        val rateBlank = input.laborRate.isBlank()
        if (minutesBlank != rateBlank && input.method != PrintMode.EMBROIDERY && input.method != PrintMode.SCREEN_PRINT && input.method != PrintMode.GANG_SHEET) {
            issues += FieldIssue("labor", "Enter both labor minutes and the hourly rate.")
        }
        if (input.method == PrintMode.GANG_SHEET) {
            listOf(
                "sheetWidth" to input.sheetWidth,
                "sheetHeight" to input.sheetHeight,
                "designWidth" to input.designWidth,
                "designHeight" to input.designHeight,
            ).forEach { (field, raw) ->
                if (raw.isBlank() || (raw.toDoubleOrNull() ?: 0.0) <= 0.0) {
                    issues += FieldIssue(field, "Enter the sheet and design measurements.")
                }
            }
            if (input.fits == false) {
                issues += FieldIssue("fit", "Design exceeds printable sheet area. Check sizes and spacing.")
            }
        }
        return issues
    }

    fun blankCountsAsZero(raw: String): Double = raw.toDoubleOrNull() ?: 0.0
}
