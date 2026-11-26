package technology.mika.goruldu.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import technology.mika.goruldu.data.BillingProducts
import technology.mika.goruldu.di.ApplicationScope

/** Google Play Billing behind [BillingRepository]. Entitlement is an acknowledged, purchased subscription. */
@Singleton
class PlayBillingRepository @Inject constructor(
    @ApplicationContext context: Context,
    @ApplicationScope private val scope: CoroutineScope,
) : BillingRepository, PurchasesUpdatedListener {

    private val _subscriptionActive = MutableStateFlow(false)
    override val subscriptionActive: StateFlow<Boolean> = _subscriptionActive.asStateFlow()

    private val _purchaseEvents = MutableSharedFlow<PurchaseEvent>(extraBufferCapacity = 8)
    override val purchaseEvents: Flow<PurchaseEvent> = _purchaseEvents.asSharedFlow()

    private val connectMutex = Mutex()
    private var productDetails: ProductDetails? = null
    private var offerTokens: Map<String, String> = emptyMap()

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    init {
        scope.launch { refreshPurchases() }
    }

    override suspend fun loadPlans(): PlansResult {
        val setup = connect()
        if (setup.responseCode != BillingResponseCode.OK) return PlansResult.Unavailable(reasonFor(setup))

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(BillingProducts.PREMIUM_SUBSCRIPTION)
                        .setProductType(ProductType.SUBS)
                        .build(),
                ),
            )
            .build()
        val result = client.queryProductDetails(params)
        if (result.billingResult.responseCode != BillingResponseCode.OK) {
            return PlansResult.Unavailable(reasonFor(result.billingResult))
        }
        val details = result.productDetailsList.orEmpty()
            .firstOrNull { it.productId == BillingProducts.PREMIUM_SUBSCRIPTION }
            ?: return PlansResult.Unavailable(PlansUnavailableReason.PRODUCT_NOT_FOUND)

        val offers = details.subscriptionOfferDetails.orEmpty()
        val tokens = HashMap<String, String>()
        val plans = listOf(BillingProducts.BASE_PLAN_YEARLY, BillingProducts.BASE_PLAN_WEEKLY).mapNotNull { basePlanId ->
            val candidates = offers.filter { it.basePlanId == basePlanId }
            val offer = candidates.firstOrNull { it.offerId == null } ?: candidates.firstOrNull()
            val price = offer?.pricingPhases?.pricingPhaseList?.lastOrNull()
            if (offer == null || price == null) {
                null
            } else {
                tokens[basePlanId] = offer.offerToken
                SubscriptionPlan(basePlanId, price.formattedPrice, price.priceAmountMicros, price.priceCurrencyCode)
            }
        }
        if (plans.isEmpty()) return PlansResult.Unavailable(PlansUnavailableReason.PRODUCT_NOT_FOUND)
        productDetails = details
        offerTokens = tokens
        return PlansResult.Available(plans)
    }

    override suspend fun launchPurchase(activity: Activity, basePlanId: String): Boolean {
        val details = productDetails ?: return false
        val offerToken = offerTokens[basePlanId] ?: return false
        if (connect().responseCode != BillingResponseCode.OK) return false
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .setOfferToken(offerToken)
                        .build(),
                ),
            )
            .build()
        return client.launchBillingFlow(activity, params).responseCode == BillingResponseCode.OK
    }

    override suspend fun restore(): RestoreResult = when (refreshPurchases()) {
        null -> RestoreResult.FAILED
        true -> RestoreResult.ACTIVE
        false -> RestoreResult.NOTHING_TO_RESTORE
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingResponseCode.OK -> scope.launch {
                val active = settle(purchases.orEmpty())
                _subscriptionActive.value = active
                val pending = purchases.orEmpty().any { it.isPremium() && it.purchaseState == Purchase.PurchaseState.PENDING }
                _purchaseEvents.emit(
                    when {
                        active -> PurchaseEvent.Completed
                        pending -> PurchaseEvent.Pending
                        else -> PurchaseEvent.Failed
                    },
                )
            }
            BillingResponseCode.USER_CANCELED -> _purchaseEvents.tryEmit(PurchaseEvent.Cancelled)
            BillingResponseCode.ITEM_ALREADY_OWNED -> scope.launch {
                val active = refreshPurchases() == true
                _purchaseEvents.emit(if (active) PurchaseEvent.Completed else PurchaseEvent.Failed)
            }
            else -> _purchaseEvents.tryEmit(PurchaseEvent.Failed)
        }
    }

    /** Asks Google Play for current purchases. Null when Play could not be asked. */
    private suspend fun refreshPurchases(): Boolean? {
        if (connect().responseCode != BillingResponseCode.OK) return null
        val result = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(ProductType.SUBS).build(),
        )
        if (result.billingResult.responseCode != BillingResponseCode.OK) return null
        val active = settle(result.purchasesList)
        _subscriptionActive.value = active
        return active
    }

    /** Acknowledges new purchases and tells whether an acknowledged subscription exists. */
    private suspend fun settle(purchases: List<Purchase>): Boolean {
        var active = false
        for (purchase in purchases) {
            if (!purchase.isPremium() || purchase.purchaseState != Purchase.PurchaseState.PURCHASED) continue
            if (purchase.isAcknowledged) {
                active = true
                continue
            }
            val acknowledged = client.acknowledgePurchase(
                AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build(),
            )
            if (acknowledged.responseCode == BillingResponseCode.OK) active = true
        }
        return active
    }

    private fun Purchase.isPremium(): Boolean = BillingProducts.PREMIUM_SUBSCRIPTION in products

    private suspend fun connect(): BillingResult = connectMutex.withLock {
        if (client.isReady) {
            return@withLock BillingResult.newBuilder().setResponseCode(BillingResponseCode.OK).build()
        }
        suspendCancellableCoroutine { continuation ->
            val answered = AtomicBoolean(false)
            client.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(result: BillingResult) {
                        if (answered.compareAndSet(false, true)) continuation.resume(result)
                    }

                    override fun onBillingServiceDisconnected() = Unit
                },
            )
        }
    }

    private fun reasonFor(result: BillingResult): PlansUnavailableReason = when (result.responseCode) {
        BillingResponseCode.SERVICE_UNAVAILABLE,
        BillingResponseCode.SERVICE_DISCONNECTED,
        BillingResponseCode.NETWORK_ERROR,
        -> PlansUnavailableReason.PLAY_UNREACHABLE
        BillingResponseCode.ITEM_UNAVAILABLE -> PlansUnavailableReason.PRODUCT_NOT_FOUND
        else -> PlansUnavailableReason.BILLING_UNAVAILABLE
    }
}
