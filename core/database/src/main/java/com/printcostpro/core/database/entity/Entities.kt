package com.printcostpro.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cost_recipes")
data class CostRecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val mode: String,
    val payloadJson: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "quote_jobs")
data class QuoteJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val quoteNumber: String = "",
    val customerName: String,
    val customerContact: String,
    val customerPhone: String = "",
    val customerEmail: String = "",
    val title: String = "",
    val mode: String,
    val quantity: Int,
    val unitCost: Double,
    val totalCost: Double,
    val suggestedPrice: Double,
    val taxPercent: Double,
    val discount: Double = 0.0,
    val discountIsPercent: Boolean = false,
    val validityDays: Int = 14,
    val paper: String = "A4",
    val stage: String = "PREPARED",
    val notes: String,
    val photoUri: String?,
    val breakdownJson: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "material_presets")
data class MaterialPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val mode: String,
    val category: String,
    val unitCost: Double,
    val unitLabel: String,
    val notes: String,
)

@Entity(tableName = "shop_profile")
data class ShopProfileEntity(
    @PrimaryKey val id: Long = 1L,
    val shopName: String,
    val contactName: String,
    val phone: String,
    val email: String,
    val address: String,
    val website: String = "",
    val logoUri: String?,
    val taxPercent: Double,
    val validityDays: Int = 14,
    val quotePrefix: String = "Q",
    val notes: String,
)
