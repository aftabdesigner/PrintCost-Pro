package com.printcostpro.core.database.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.printcostpro.core.common.di.DefaultDispatcher
import com.printcostpro.core.common.di.IoDispatcher
import com.printcostpro.core.common.di.MainDispatcher
import com.printcostpro.core.database.PrintCostDatabase
import com.printcostpro.core.database.dao.CostRecipeDao
import com.printcostpro.core.database.dao.MaterialPresetDao
import com.printcostpro.core.database.dao.QuoteJobDao
import com.printcostpro.core.database.dao.ShopProfileDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PrintCostDatabase {
        return Room.databaseBuilder(context, PrintCostDatabase::class.java, "printcost.db")
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideRecipeDao(db: PrintCostDatabase): CostRecipeDao = db.recipeDao()

    @Provides
    fun provideQuoteDao(db: PrintCostDatabase): QuoteJobDao = db.quoteDao()

    @Provides
    fun providePresetDao(db: PrintCostDatabase): MaterialPresetDao = db.presetDao()

    @Provides
    fun provideShopDao(db: PrintCostDatabase): ShopProfileDao = db.shopProfileDao()

    @Provides
    @Singleton
    fun providePreferences(@ApplicationContext context: Context): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile("printcost_prefs") },
        )
    }

    @Provides
    @IoDispatcher
    fun provideIo(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @DefaultDispatcher
    fun provideDefault(): CoroutineDispatcher = Dispatchers.Default

    @Provides
    @MainDispatcher
    fun provideMain(): CoroutineDispatcher = Dispatchers.Main
}
