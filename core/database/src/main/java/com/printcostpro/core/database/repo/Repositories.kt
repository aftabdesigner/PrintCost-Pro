package com.printcostpro.core.database.repo

import com.printcostpro.core.common.di.IoDispatcher
import com.printcostpro.core.common.model.CostRecipe
import com.printcostpro.core.common.model.MaterialPreset
import com.printcostpro.core.common.model.QuoteJob
import com.printcostpro.core.common.model.ShopProfile
import com.printcostpro.core.database.dao.CostRecipeDao
import com.printcostpro.core.database.dao.MaterialPresetDao
import com.printcostpro.core.database.dao.QuoteJobDao
import com.printcostpro.core.database.dao.ShopProfileDao
import com.printcostpro.core.database.mapper.toDomain
import com.printcostpro.core.database.mapper.toEntity
import com.printcostpro.core.database.prefs.AppPreferences
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecipeRepository @Inject constructor(
    private val dao: CostRecipeDao,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    fun observeRecipes(): Flow<List<CostRecipe>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun get(id: Long): CostRecipe? = withContext(io) { dao.getById(id)?.toDomain() }

    suspend fun all(): List<CostRecipe> = withContext(io) { dao.getAll().map { it.toDomain() } }

    suspend fun save(recipe: CostRecipe): Long = withContext(io) { dao.upsert(recipe.toEntity()) }

    suspend fun delete(id: Long) = withContext(io) { dao.delete(id) }
}

@Singleton
class QuoteRepository @Inject constructor(
    private val dao: QuoteJobDao,
    private val preferences: AppPreferences,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    fun observeQuotes(): Flow<List<QuoteJob>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun search(query: String): Flow<List<QuoteJob>> {
        val trimmed = query.trim()
        return if (trimmed.isEmpty()) observeQuotes() else dao.search(trimmed).map { list -> list.map { it.toDomain() } }
    }

    suspend fun get(id: Long): QuoteJob? = withContext(io) { dao.getById(id)?.toDomain() }

    suspend fun all(): List<QuoteJob> = withContext(io) { dao.getAll().map { it.toDomain() } }

    suspend fun count(): Int = withContext(io) { dao.count() }

    suspend fun save(job: QuoteJob): Long = withContext(io) {
        val id = dao.upsert(job.toEntity())
        preferences.setSavedJobCount(dao.count())
        id
    }

    suspend fun delete(id: Long) = withContext(io) {
        dao.delete(id)
        preferences.setSavedJobCount(dao.count())
    }
}

@Singleton
class PresetRepository @Inject constructor(
    private val dao: MaterialPresetDao,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    fun observePresets(): Flow<List<MaterialPreset>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun save(preset: MaterialPreset): Long = withContext(io) { dao.upsert(preset.toEntity()) }

    suspend fun delete(id: Long) = withContext(io) { dao.delete(id) }
}

@Singleton
class ShopProfileRepository @Inject constructor(
    private val dao: ShopProfileDao,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    fun observe(): Flow<ShopProfile> = dao.observe().map { entity ->
        entity?.toDomain() ?: ShopProfile()
    }

    suspend fun get(): ShopProfile = withContext(io) { dao.get()?.toDomain() ?: ShopProfile() }

    suspend fun save(profile: ShopProfile) = withContext(io) { dao.upsert(profile.toEntity()) }
}
