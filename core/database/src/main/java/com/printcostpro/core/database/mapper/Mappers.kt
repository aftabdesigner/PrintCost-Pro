package com.printcostpro.core.database.mapper

import com.printcostpro.core.common.model.CostRecipe
import com.printcostpro.core.common.model.MaterialPreset
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.common.model.QuoteJob
import com.printcostpro.core.common.model.ShopProfile
import com.printcostpro.core.database.entity.CostRecipeEntity
import com.printcostpro.core.database.entity.MaterialPresetEntity
import com.printcostpro.core.database.entity.QuoteJobEntity
import com.printcostpro.core.database.entity.ShopProfileEntity

fun PrintMode.asStorage(): String = name

fun String.toPrintMode(): PrintMode {
    return PrintMode.entries.firstOrNull { it.name == this } ?: PrintMode.DTF_DTG
}

fun CostRecipeEntity.toDomain() = CostRecipe(
    id = id,
    name = name,
    mode = mode.toPrintMode(),
    payloadJson = payloadJson,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun CostRecipe.toEntity() = CostRecipeEntity(
    id = id,
    name = name,
    mode = mode.asStorage(),
    payloadJson = payloadJson,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun QuoteJobEntity.toDomain() = QuoteJob(
    id = id,
    quoteNumber = quoteNumber,
    customerName = customerName,
    customerContact = customerContact,
    customerPhone = customerPhone,
    customerEmail = customerEmail,
    title = title,
    mode = mode.toPrintMode(),
    quantity = quantity,
    unitCost = unitCost,
    totalCost = totalCost,
    suggestedPrice = suggestedPrice,
    taxPercent = taxPercent,
    discount = discount,
    discountIsPercent = discountIsPercent,
    validityDays = validityDays,
    paper = paper,
    stage = com.printcostpro.core.common.model.QuoteStage.entries.firstOrNull { it.name == stage }
        ?: com.printcostpro.core.common.model.QuoteStage.PREPARED,
    notes = notes,
    photoUri = photoUri,
    breakdownJson = breakdownJson,
    createdAtEpochMs = createdAtEpochMs,
)

fun QuoteJob.toEntity() = QuoteJobEntity(
    id = id,
    quoteNumber = quoteNumber,
    customerName = customerName,
    customerContact = customerContact,
    customerPhone = customerPhone,
    customerEmail = customerEmail,
    title = title,
    mode = mode.asStorage(),
    quantity = quantity,
    unitCost = unitCost,
    totalCost = totalCost,
    suggestedPrice = suggestedPrice,
    taxPercent = taxPercent,
    discount = discount,
    discountIsPercent = discountIsPercent,
    validityDays = validityDays,
    paper = paper,
    stage = stage.name,
    notes = notes,
    photoUri = photoUri,
    breakdownJson = breakdownJson,
    createdAtEpochMs = createdAtEpochMs,
)

fun MaterialPresetEntity.toDomain() = MaterialPreset(
    id = id,
    name = name,
    mode = mode.toPrintMode(),
    category = category,
    unitCost = unitCost,
    unitLabel = unitLabel,
    notes = notes,
)

fun MaterialPreset.toEntity() = MaterialPresetEntity(
    id = id,
    name = name,
    mode = mode.asStorage(),
    category = category,
    unitCost = unitCost,
    unitLabel = unitLabel,
    notes = notes,
)

fun ShopProfileEntity.toDomain() = ShopProfile(
    id = id,
    shopName = shopName,
    contactName = contactName,
    phone = phone,
    email = email,
    address = address,
    website = website,
    logoUri = logoUri,
    taxPercent = taxPercent,
    validityDays = validityDays,
    quotePrefix = quotePrefix,
    notes = notes,
)

fun ShopProfile.toEntity() = ShopProfileEntity(
    id = id,
    shopName = shopName,
    contactName = contactName,
    phone = phone,
    email = email,
    address = address,
    website = website,
    logoUri = logoUri,
    taxPercent = taxPercent,
    validityDays = validityDays,
    quotePrefix = quotePrefix,
    notes = notes,
)
