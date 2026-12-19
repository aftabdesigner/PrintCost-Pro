package com.printcostpro.app

import android.app.Application
import com.printcostpro.core.analytics.FirebaseLogUtils
import com.printcostpro.core.billing.BillingService
import com.printcostpro.core.common.di.IoDispatcher
import com.printcostpro.core.database.seed.StarterDataSeeder
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class PrintCostApp : Application() {

    @Inject lateinit var analytics: FirebaseLogUtils
    @Inject lateinit var seeder: StarterDataSeeder
    @Inject lateinit var billingService: BillingService
    @Inject @IoDispatcher lateinit var ioDispatcher: CoroutineDispatcher

    override fun onCreate() {
        super.onCreate()
        // Tier A: Hilt graph only. Heavy IO waits until after first frame.
    }

    fun startDeferredWork() {
        val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
        scope.launch {
            try {
                analytics.initializeSafely()
                seeder.seedIfNeeded()
                billingService.start()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                analytics.recordException(e, screen = "app", feature = "deferred_start")
            }
        }
    }
}
