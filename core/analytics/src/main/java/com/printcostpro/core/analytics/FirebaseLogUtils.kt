package com.printcostpro.core.analytics

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseLogUtils @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "printcost-analytics").apply { isDaemon = true }
    }

    @Volatile
    private var ready: Boolean = false

    fun initializeSafely() {
        executor.execute {
            ready = tryInitialize()
        }
    }

    fun isReady(): Boolean = ready

    fun logEvent(name: String, params: Map<String, String> = emptyMap()) {
        executor.execute {
            if (!ready) return@execute
            try {
                val bundle = Bundle()
                params.forEach { (key, value) -> bundle.putString(key, value) }
                FirebaseAnalytics.getInstance(context).logEvent(name, bundle)
            } catch (e: Exception) {
                Log.w(TAG, "Analytics event skipped: $name", e)
            }
        }
    }

    fun recordException(
        error: Throwable,
        screen: String,
        feature: String,
        billingCode: String? = null,
    ) {
        executor.execute {
            if (!ready) {
                Log.w(TAG, "Non-fatal on $screen/$feature", error)
                return@execute
            }
            try {
                val crashlytics = FirebaseCrashlytics.getInstance()
                crashlytics.setCustomKey("screen", screen)
                crashlytics.setCustomKey("feature", feature)
                crashlytics.setCustomKey("billing_code", billingCode ?: "none")
                crashlytics.recordException(error)
            } catch (e: Exception) {
                Log.w(TAG, "Crashlytics record skipped", e)
            }
        }
    }

    private fun tryInitialize(): Boolean {
        return try {
            val apps = FirebaseApp.getApps(context)
            if (apps.isEmpty()) {
                val initialized = FirebaseApp.initializeApp(context)
                initialized != null
            } else {
                true
            }
        } catch (e: Exception) {
            Log.i(TAG, "Firebase is not configured yet; analytics will no-op.")
            false
        }
    }

    private companion object {
        const val TAG = "PrintCostAnalytics"
    }
}

object AnalyticsEvents {
    const val SPLASH_VIEW = "splash_view"
    const val SPLASH_DONE = "splash_done"
    const val CALC_START = "calc_start"
    const val CALC_COMPLETE = "calc_complete"
    const val QUOTE_PDF_EXPORT_CLICK = "quote_pdf_export_click"
    const val QUOTE_PDF_EXPORT_SUCCESS = "quote_pdf_export_success"
    const val QUOTE_PDF_EXPORT_FAIL = "quote_pdf_export_fail"
    const val PRO_VIEW = "pro_view"
    const val PRO_PURCHASE_CLICK = "pro_purchase_click"
    const val PURCHASE = "purchase"
}
