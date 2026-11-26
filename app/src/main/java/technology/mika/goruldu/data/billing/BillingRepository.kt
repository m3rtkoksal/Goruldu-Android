package technology.mika.goruldu.data.billing

import android.app.Activity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** One base plan of the subscription with the price Google Play formatted for this user. */
data class SubscriptionPlan(
    val basePlanId: String,
    val formattedPrice: String,
    val priceAmountMicros: Long,
    val currencyCode: String,
)

enum class PlansUnavailableReason { BILLING_UNAVAILABLE, PRODUCT_NOT_FOUND, PLAY_UNREACHABLE }

sealed interface PlansResult {
    data class Available(val plans: List<SubscriptionPlan>) : PlansResult
    data class Unavailable(val reason: PlansUnavailableReason) : PlansResult
}

sealed interface PurchaseEvent {
    data object Completed : PurchaseEvent
    data object Pending : PurchaseEvent
    data object Cancelled : PurchaseEvent
    data object Failed : PurchaseEvent
}

enum class RestoreResult { ACTIVE, NOTHING_TO_RESTORE, FAILED }

interface BillingRepository {
    /** True while Google Play reports an acknowledged, purchased subscription. */
    val subscriptionActive: StateFlow<Boolean>

    /** Outcomes of purchase flows started with [launchPurchase]. */
    val purchaseEvents: Flow<PurchaseEvent>

    suspend fun loadPlans(): PlansResult

    /** Opens the Google Play purchase sheet. Returns false when it could not be opened. */
    suspend fun launchPurchase(activity: Activity, basePlanId: String): Boolean

    suspend fun restore(): RestoreResult
}
