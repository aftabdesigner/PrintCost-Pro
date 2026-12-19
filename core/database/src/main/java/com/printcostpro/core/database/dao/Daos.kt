package com.printcostpro.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.printcostpro.core.database.entity.CostRecipeEntity
import com.printcostpro.core.database.entity.MaterialPresetEntity
import com.printcostpro.core.database.entity.QuoteJobEntity
import com.printcostpro.core.database.entity.ShopProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CostRecipeDao {
    @Query("SELECT * FROM cost_recipes ORDER BY updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<CostRecipeEntity>>

    @Query("SELECT * FROM cost_recipes ORDER BY updatedAtEpochMs DESC")
    suspend fun getAll(): List<CostRecipeEntity>

    @Query("SELECT * FROM cost_recipes WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CostRecipeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CostRecipeEntity): Long

    @Query("DELETE FROM cost_recipes WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface QuoteJobDao {
    @Query("SELECT * FROM quote_jobs ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<QuoteJobEntity>>

    @Query("SELECT * FROM quote_jobs ORDER BY createdAtEpochMs DESC")
    suspend fun getAll(): List<QuoteJobEntity>

    @Query(
        "SELECT * FROM quote_jobs WHERE customerName LIKE '%' || :query || '%' " +
            "OR notes LIKE '%' || :query || '%' ORDER BY createdAtEpochMs DESC",
    )
    fun search(query: String): Flow<List<QuoteJobEntity>>

    @Query("SELECT * FROM quote_jobs WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): QuoteJobEntity?

    @Query("SELECT COUNT(*) FROM quote_jobs")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: QuoteJobEntity): Long

    @Query("DELETE FROM quote_jobs WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface MaterialPresetDao {
    @Query("SELECT * FROM material_presets ORDER BY mode, name")
    fun observeAll(): Flow<List<MaterialPresetEntity>>

    @Query("SELECT COUNT(*) FROM material_presets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MaterialPresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<MaterialPresetEntity>)

    @Query("DELETE FROM material_presets WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ShopProfileDao {
    @Query("SELECT * FROM shop_profile WHERE id = 1 LIMIT 1")
    fun observe(): Flow<ShopProfileEntity?>

    @Query("SELECT * FROM shop_profile WHERE id = 1 LIMIT 1")
    suspend fun get(): ShopProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ShopProfileEntity)

    @Update
    suspend fun update(entity: ShopProfileEntity)
}
