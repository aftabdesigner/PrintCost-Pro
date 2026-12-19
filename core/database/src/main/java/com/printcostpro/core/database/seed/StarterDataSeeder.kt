package com.printcostpro.core.database.seed

import com.printcostpro.core.common.di.IoDispatcher
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.common.model.ShopProfile
import com.printcostpro.core.database.dao.MaterialPresetDao
import com.printcostpro.core.database.dao.ShopProfileDao
import com.printcostpro.core.database.entity.MaterialPresetEntity
import com.printcostpro.core.database.mapper.toEntity
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StarterDataSeeder @Inject constructor(
    private val presetDao: MaterialPresetDao,
    private val shopDao: ShopProfileDao,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    suspend fun seedIfNeeded() = withContext(io) {
        if (shopDao.get() == null) {
            shopDao.upsert(
                ShopProfile(
                    shopName = "PressQuote Shop",
                    contactName = "Shop Owner",
                    phone = "",
                    email = "",
                    address = "",
                    taxPercent = 0.0,
                    notes = "Thank you for your business.",
                ).toEntity(),
            )
        }
        if (presetDao.count() == 0) {
            presetDao.insertAll(starterPresets())
        }
    }

    private fun starterPresets(): List<MaterialPresetEntity> = listOf(
        preset("Gildan 5000 tee", PrintMode.DTF_DTG, "Garment", 3.25, "each", "Popular cotton blank"),
        preset("Next Level 3600", PrintMode.DTF_DTG, "Garment", 4.10, "each", "Soft retail blank"),
        preset("DTF transfer 11x11", PrintMode.DTF_DTG, "Transfer", 1.85, "each", "Full front transfer"),
        preset("DTF film + powder", PrintMode.DTF_DTG, "Consumable", 0.55, "print", "Film, powder, cure"),
        preset("DTG white ink pass", PrintMode.DTF_DTG, "Ink", 1.20, "print", "Underbase + color"),
        preset("Embroidery polo", PrintMode.EMBROIDERY, "Garment", 8.50, "each", "Pique polo blank"),
        preset("Madeira thread/backing", PrintMode.EMBROIDERY, "Consumable", 0.65, "design", "Thread, backing, topping"),
        preset("Digitizing standard", PrintMode.EMBROIDERY, "Setup", 35.0, "design", "Typical left-chest logo"),
        preset("11oz mug blank", PrintMode.SUBLIMATION, "Blank", 1.75, "each", "AAA coated mug"),
        preset("Poly shirt blank", PrintMode.SUBLIMATION, "Blank", 4.40, "each", "White polyester tee"),
        preset("Sub paper/ink/tape", PrintMode.SUBLIMATION, "Consumable", 0.70, "print", "A4 sheet set"),
        preset("Screen print tee", PrintMode.SCREEN_PRINT, "Garment", 2.95, "each", "Wholesale cotton tee"),
        preset("Screen + emulsion", PrintMode.SCREEN_PRINT, "Setup", 18.0, "screen", "Burn and reclaim"),
        preset("Plastisol per color", PrintMode.SCREEN_PRINT, "Ink", 0.35, "print", "Standard spot color"),
        preset("DTF gang sheet 22x60", PrintMode.GANG_SHEET, "Sheet", 16.50, "sheet", "Standard gang sheet"),
        preset("UV DTF sheet A3", PrintMode.GANG_SHEET, "Sheet", 9.25, "sheet", "Hard-surface gang sheet"),
    )

    private fun preset(
        name: String,
        mode: PrintMode,
        category: String,
        unitCost: Double,
        unitLabel: String,
        notes: String,
    ) = MaterialPresetEntity(
        name = name,
        mode = mode.name,
        category = category,
        unitCost = unitCost,
        unitLabel = unitLabel,
        notes = notes,
    )
}
