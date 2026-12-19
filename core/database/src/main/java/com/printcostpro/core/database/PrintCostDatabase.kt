package com.printcostpro.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.printcostpro.core.database.dao.CostRecipeDao
import com.printcostpro.core.database.dao.MaterialPresetDao
import com.printcostpro.core.database.dao.QuoteJobDao
import com.printcostpro.core.database.dao.ShopProfileDao
import com.printcostpro.core.database.entity.CostRecipeEntity
import com.printcostpro.core.database.entity.MaterialPresetEntity
import com.printcostpro.core.database.entity.QuoteJobEntity
import com.printcostpro.core.database.entity.ShopProfileEntity

@Database(
    entities = [
        CostRecipeEntity::class,
        QuoteJobEntity::class,
        MaterialPresetEntity::class,
        ShopProfileEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class PrintCostDatabase : RoomDatabase() {
    abstract fun recipeDao(): CostRecipeDao
    abstract fun quoteDao(): QuoteJobDao
    abstract fun presetDao(): MaterialPresetDao
    abstract fun shopProfileDao(): ShopProfileDao
}
