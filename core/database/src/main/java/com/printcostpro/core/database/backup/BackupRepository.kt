package com.printcostpro.core.database.backup

import com.printcostpro.core.common.backup.BackupSnapshot
import com.printcostpro.core.common.backup.BackupValidator
import com.printcostpro.core.common.di.IoDispatcher
import com.printcostpro.core.common.model.CostRecipe
import com.printcostpro.core.common.model.QuoteJob
import com.printcostpro.core.common.model.ShopProfile
import com.printcostpro.core.database.prefs.AppPreferences
import com.printcostpro.core.database.repo.QuoteRepository
import com.printcostpro.core.database.repo.RecipeRepository
import com.printcostpro.core.database.repo.ShopProfileRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepository @Inject constructor(
    private val quotes: QuoteRepository,
    private val recipes: RecipeRepository,
    private val shop: ShopProfileRepository,
    private val preferences: AppPreferences,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun exportJson(): String = withContext(io) {
        val snapshot = BackupSnapshot(
            jobsJson = json.encodeToString(quotes.observeQuotes().first().map { it.toBackup() }),
            recipesJson = json.encodeToString(recipes.observeRecipes().first().map { it.toBackup() }),
            profileJson = json.encodeToString(shop.get().toBackup()),
            currencyCode = preferences.currency.first().code,
            currencySymbol = preferences.currency.first().symbol,
            unit = if (preferences.unitSystem.first().name == "CENTIMETERS") "cm" else "in",
            theme = preferences.theme.first(),
            language = preferences.language.first(),
        )
        BackupValidator.encode(snapshot)
    }

    suspend fun exportCsv(): String = withContext(io) {
        val jobs = quotes.observeQuotes().first()
        val recipeList = recipes.observeRecipes().first()
        buildString {
            append("Collection,Record,Data\r\n")
            jobs.forEachIndexed { index, job ->
                append("quotes,${index + 1},\"${job.quoteNumber} ${job.customerName}\"\r\n")
            }
            recipeList.forEachIndexed { index, recipe ->
                append("recipes,${index + 1},\"${recipe.name}\"\r\n")
            }
        }
    }

    suspend fun restore(raw: String): Result<BackupSnapshot> = withContext(io) {
        val parsed = BackupValidator.validate(raw)
        val snapshot = parsed.getOrElse { return@withContext Result.failure(it) }
        try {
            val jobItems = json.decodeFromString<List<QuoteBackup>>(snapshot.jobsJson)
            val recipeItems = json.decodeFromString<List<RecipeBackup>>(snapshot.recipesJson)
            val profile = json.decodeFromString<ProfileBackup>(snapshot.profileJson)
            jobItems.forEach { quotes.save(it.toDomain()) }
            recipeItems.forEach { recipes.save(it.toDomain()) }
            shop.save(profile.toDomain())
            preferences.setCurrency(snapshot.currencyCode, snapshot.currencySymbol)
            preferences.setTheme(snapshot.theme)
            preferences.setLanguage(snapshot.language)
            Result.success(snapshot)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("That file is not a valid PressQuote backup."))
        }
    }
}

@kotlinx.serialization.Serializable
private data class QuoteBackup(
    val quoteNumber: String = "",
    val customerName: String = "",
    val customerContact: String = "",
    val mode: String = "DTF_DTG",
    val quantity: Int = 1,
    val unitCost: Double = 0.0,
    val totalCost: Double = 0.0,
    val suggestedPrice: Double = 0.0,
    val taxPercent: Double = 0.0,
    val notes: String = "",
    val breakdownJson: String = "{}",
    val createdAtEpochMs: Long = 0L,
) {
    fun toDomain() = QuoteJob(
        quoteNumber = quoteNumber,
        customerName = customerName,
        customerContact = customerContact,
        mode = com.printcostpro.core.common.model.PrintMode.entries.firstOrNull { it.name == mode }
            ?: com.printcostpro.core.common.model.PrintMode.DTF_DTG,
        quantity = quantity,
        unitCost = unitCost,
        totalCost = totalCost,
        suggestedPrice = suggestedPrice,
        taxPercent = taxPercent,
        notes = notes,
        breakdownJson = breakdownJson,
        createdAtEpochMs = createdAtEpochMs,
    )
}

@kotlinx.serialization.Serializable
private data class RecipeBackup(
    val name: String = "",
    val mode: String = "DTF_DTG",
    val payloadJson: String = "{}",
    val updatedAtEpochMs: Long = 0L,
) {
    fun toDomain() = CostRecipe(
        name = name,
        mode = com.printcostpro.core.common.model.PrintMode.entries.firstOrNull { it.name == mode }
            ?: com.printcostpro.core.common.model.PrintMode.DTF_DTG,
        payloadJson = payloadJson,
        updatedAtEpochMs = updatedAtEpochMs,
    )
}

@kotlinx.serialization.Serializable
private data class ProfileBackup(
    val shopName: String = "PressQuote Shop",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val taxPercent: Double = 0.0,
    val notes: String = "",
) {
    fun toDomain() = ShopProfile(
        shopName = shopName,
        phone = phone,
        email = email,
        address = address,
        taxPercent = taxPercent,
        notes = notes,
    )
}

private fun QuoteJob.toBackup() = QuoteBackup(
    quoteNumber = quoteNumber,
    customerName = customerName,
    customerContact = customerContact,
    mode = mode.name,
    quantity = quantity,
    unitCost = unitCost,
    totalCost = totalCost,
    suggestedPrice = suggestedPrice,
    taxPercent = taxPercent,
    notes = notes,
    breakdownJson = breakdownJson,
    createdAtEpochMs = createdAtEpochMs,
)

private fun CostRecipe.toBackup() = RecipeBackup(
    name = name,
    mode = mode.name,
    payloadJson = payloadJson,
    updatedAtEpochMs = updatedAtEpochMs,
)

private fun ShopProfile.toBackup() = ProfileBackup(
    shopName = shopName,
    phone = phone,
    email = email,
    address = address,
    taxPercent = taxPercent,
    notes = notes,
)
