package com.printcostpro.core.common.model

enum class PrintMode {
    DTF_DTG,
    EMBROIDERY,
    SUBLIMATION,
    SCREEN_PRINT,
    GANG_SHEET,
}

enum class PricingMode {
    MARGIN,
    MARKUP,
}

enum class UnitSystem {
    INCHES,
    CENTIMETERS,
}

data class CurrencySettings(
    val code: String = "USD",
    val symbol: String = "$",
)

data class ShopProfile(
    val id: Long = 1L,
    val shopName: String = "My Print Shop",
    val contactName: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val website: String = "",
    val logoUri: String? = null,
    val taxPercent: Double = 0.0,
    val validityDays: Int = 14,
    val quotePrefix: String = "Q",
    val notes: String = "",
)

data class CostLineItem(
    val label: String,
    val amount: Double,
)

data class CostBreakdown(
    val unitCost: Double = 0.0,
    val totalCost: Double = 0.0,
    val suggestedPrice: Double = 0.0,
    val unitSuggestedPrice: Double = 0.0,
    val grossProfit: Double = 0.0,
    val profitMarginPercent: Double = 0.0,
    val quantity: Int = 1,
    val lineItems: List<CostLineItem> = emptyList(),
    val extraLabel: String? = null,
    val extraValue: String? = null,
    val errorMessage: String? = null,
) {
    val isValid: Boolean get() = errorMessage == null
}

data class CostRecipe(
    val id: Long = 0L,
    val name: String,
    val mode: PrintMode,
    val payloadJson: String,
    val updatedAtEpochMs: Long,
)

enum class QuoteStage {
    PREPARED,
    SENT,
    WON,
    LOST,
}

data class QuoteJob(
    val id: Long = 0L,
    val quoteNumber: String = "",
    val customerName: String,
    val customerContact: String,
    val customerPhone: String = "",
    val customerEmail: String = "",
    val title: String = "",
    val mode: PrintMode,
    val quantity: Int,
    val unitCost: Double,
    val totalCost: Double,
    val suggestedPrice: Double,
    val taxPercent: Double,
    val discount: Double = 0.0,
    val discountIsPercent: Boolean = false,
    val validityDays: Int = 14,
    val paper: String = "A4",
    val stage: QuoteStage = QuoteStage.PREPARED,
    val notes: String,
    val photoUri: String? = null,
    val breakdownJson: String,
    val createdAtEpochMs: Long,
)

data class MaterialPreset(
    val id: Long = 0L,
    val name: String,
    val mode: PrintMode,
    val category: String,
    val unitCost: Double,
    val unitLabel: String,
    val notes: String = "",
)

data class GangSheetResult(
    val designsPerSheet: Int,
    val rotated: Boolean,
    val columns: Int,
    val rows: Int,
    val sheetsNeeded: Int,
    val costPerDesign: Double,
    val spareSlots: Int = 0,
    val rotationGain: Int = 0,
    val coveragePercent: Double = 0.0,
    val breakdown: CostBreakdown,
)
