package com.printcostpro.core.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.printcostpro.core.analytics.FirebaseLogUtils
import com.printcostpro.core.common.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class ProOffer(
    val productId: String,
    val title: String,
    val priceLabel: String,
    val productDetails: ProductDetails?,
)

@Singleton
class BillingService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val entitlements: EntitlementRepository,
    private val analytics: FirebaseLogUtils,
    @IoDispatcher private val io: CoroutineDispatcher,
) : PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + io)

    private val _offers = MutableStateFlow(placeholderOffers())
    val offers: StateFlow<List<ProOffer>> = _offers

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError

    private var billingClient: BillingClient? = null

    suspend fun start() = withContext(io) {
        try {
            val client = billingClient ?: BillingClient.newBuilder(context)
                .setListener(this@BillingService)
                .enablePendingPurchases(
                    PendingPurchasesParams.newBuilder().enableOneTimeProducts().build(),
                )
                .build()
                .also { billingClient = it }
            if (!client.isReady) {
                connect(client)
            }
            queryProducts(client)
            restorePurchasesInternal(client)
        } catch (e: Exception) {
            analytics.recordException(e, screen = "billing", feature = "start")
            _lastError.value = "Billing is unavailable on this device right now."
        }
    }

    suspend fun restorePurchases(): Boolean = withContext(io) {
        val client = billingClient
        if (client == null || !client.isReady) {
            start()
        }
        val readyClient = billingClient
        if (readyClient == null || !readyClient.isReady) return@withContext false
        restorePurchasesInternal(readyClient)
    }

    fun launchPurchase(activity: Activity, productId: String): Boolean {
        val client = billingClient
        if (client == null || !client.isReady) {
            _lastError.value = "Play Billing is not connected."
            return false
        }
        if (activity.isFinishing || activity.isDestroyed) {
            _lastError.value = "Cannot start purchase from this screen."
            return false
        }
        val details = _offers.value.firstOrNull { it.productId == productId }?.productDetails
        if (details == null) {
            _lastError.value = "This Pro plan is not available yet. Add SKUs in Play Console."
            return false
        }
        val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .apply { if (offerToken != null) setOfferToken(offerToken) }
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()
        val result = client.launchBillingFlow(activity, flowParams)
        return result.responseCode == BillingClient.BillingResponseCode.OK
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            purchases.forEach { purchase -> handlePurchase(purchase) }
        } else if (result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED) {
            _lastError.value = "Purchase failed (${result.responseCode})."
            analytics.recordException(
                IllegalStateException(result.debugMessage),
                screen = "paywall",
                feature = "purchase",
                billingCode = result.responseCode.toString(),
            )
        }
    }

    fun end() {
        try {
            billingClient?.endConnection()
        } catch (e: Exception) {
            analytics.recordException(e, screen = "billing", feature = "end")
        } finally {
            billingClient = null
        }
    }

    private suspend fun connect(client: BillingClient) {
        suspendCancellableCoroutine { cont ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (cont.isActive) cont.resume(Unit)
                }

                override fun onBillingServiceDisconnected() = Unit
            })
        }
    }

    private suspend fun queryProducts(client: BillingClient) {
        val products = BillingProducts.ALL.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        suspendCancellableCoroutine { cont ->
            client.queryProductDetailsAsync(params) { result, detailsList ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK && detailsList.isNotEmpty()) {
                    _offers.value = detailsList.map { details ->
                        val price = details.subscriptionOfferDetails
                            ?.firstOrNull()
                            ?.pricingPhases
                            ?.pricingPhaseList
                            ?.firstOrNull()
                            ?.formattedPrice
                            ?: fallbackPrice(details.productId)
                        ProOffer(
                            productId = details.productId,
                            title = details.title,
                            priceLabel = price,
                            productDetails = details,
                        )
                    }
                } else {
                    _offers.value = placeholderOffers()
                }
                if (cont.isActive) cont.resume(Unit)
            }
        }
    }

    private suspend fun restorePurchasesInternal(client: BillingClient): Boolean {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        return suspendCancellableCoroutine { cont ->
            client.queryPurchasesAsync(params) { result, purchases ->
                val entitled = result.responseCode == BillingClient.BillingResponseCode.OK &&
                    purchases.any { purchase ->
                        purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                            purchase.products.any { it in BillingProducts.ALL }
                    }
                purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                    .forEach { handlePurchase(it) }
                scope.launch { entitlements.update(entitled) }
                if (cont.isActive) cont.resume(entitled)
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        val client = billingClient ?: return
        if (!purchase.isAcknowledged) {
            val params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            client.acknowledgePurchase(params) { result ->
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    analytics.recordException(
                        IllegalStateException(result.debugMessage),
                        screen = "billing",
                        feature = "acknowledge",
                        billingCode = result.responseCode.toString(),
                    )
                }
            }
        }
        if (purchase.products.any { it in BillingProducts.ALL }) {
            scope.launch { entitlements.update(true) }
        }
    }

    private fun fallbackPrice(productId: String): String {
        return if (productId == BillingProducts.PRO_YEARLY) {
            BillingProducts.YEARLY_ANCHOR_PRICE
        } else {
            BillingProducts.MONTHLY_PLACEHOLDER_PRICE
        }
    }

    private fun placeholderOffers(): List<ProOffer> = listOf(
        ProOffer(
            productId = BillingProducts.PRO_YEARLY,
            title = "PrintCost Pro Yearly",
            priceLabel = BillingProducts.YEARLY_ANCHOR_PRICE,
            productDetails = null,
        ),
        ProOffer(
            productId = BillingProducts.PRO_MONTHLY,
            title = "PrintCost Pro Monthly",
            priceLabel = BillingProducts.MONTHLY_PLACEHOLDER_PRICE,
            productDetails = null,
        ),
    )
}
