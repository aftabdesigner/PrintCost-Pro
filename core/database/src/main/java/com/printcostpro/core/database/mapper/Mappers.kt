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
    customerName = customerName,
    customerContact = customerContact,
    mode = mode.toPrintMode(),
    quantity = quantity,
    unitCost = unitCost,
    totalCost = totalCost,
    suggestedPrice = suggestedPrice,
    taxPercent = taxPercent,
    notes = notes,
    photoUri = photoUri,
    breakdownJson = breakdownJson,
    createdAtEpochMs = createdAtEpochMs,
)

fun QuoteJob.toEntity() = QuoteJobEntity(
    id = id,
    customerName = customerName,
    customerContact = customerContact,
    mode = mode.asStorage(),
    quantity = quantity,
    unitCost = unitCost,
    totalCost = totalCost,
    suggestedPrice = suggestedPrice,
    taxPercent = taxPercent,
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
    logoUri = logoUri,
    taxPercent = taxPercent,
    notes = notes,
)

fun ShopProfile.toEntity() = ShopProfileEntity(
    id = id,
    shopName = shopName,
    contactName = contactName,
    phone = phone,
    email = email,
    address = address,
    logoUri = logoUri,
    taxPercent = taxPercent,
    notes = notes,
)
