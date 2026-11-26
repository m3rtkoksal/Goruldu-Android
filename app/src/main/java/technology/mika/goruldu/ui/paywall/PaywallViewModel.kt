package technology.mika.goruldu.ui.paywall

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Currency
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import technology.mika.goruldu.data.BillingProducts
import technology.mika.goruldu.data.billing.BillingRepository
import technology.mika.goruldu.data.billing.EntitlementRepository
import technology.mika.goruldu.data.billing.PlansResult
import technology.mika.goruldu.data.billing.PlansUnavailableReason
import technology.mika.goruldu.data.billing.PurchaseEvent
import technology.mika.goruldu.data.billing.SubscriptionPlan

enum class PaywallNotice { PURCHASE_FAILED, PURCHASE_PENDING, LINK_FAILED }

sealed interface PaywallContent {
    data object Loading : PaywallContent
    data object Premium : PaywallContent
    data class Unavailable(val reason: PlansUnavailableReason) : PaywallContent
    data class Plans(
        val yearly: SubscriptionPlan?,
        val weekly: SubscriptionPlan?,
        val selectedBasePlanId: String,
    ) : PaywallContent
}

data class PaywallUiState(
    val content: PaywallContent = PaywallContent.Loading,
    val purchasing: Boolean = false,
    val notice: PaywallNotice? = null,
)

private data class Transient(val purchasing: Boolean = false, val notice: PaywallNotice? = null, val unlocked: Boolean = false)

@HiltViewModel
class PaywallViewModel @Inject constructor(
    private val billing: BillingRepository,
    entitlement: EntitlementRepository,
) : ViewModel() {

    private val transient = MutableStateFlow(Transient())
    private val plans = MutableStateFlow<PaywallContent>(PaywallContent.Loading)

    val state: StateFlow<PaywallUiState> = combine(
        entitlement.isPremium,
        plans,
        transient,
    ) { premium, loaded, transient ->
        PaywallUiState(
            content = if (premium || transient.unlocked) PaywallContent.Premium else loaded,
            purchasing = transient.purchasing,
            notice = transient.notice,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PaywallUiState())

    init {
        viewModelScope.launch {
            billing.purchaseEvents.collect { event ->
                transient.value = transient.value.copy(purchasing = false)
                when (event) {
                    PurchaseEvent.Completed -> transient.value = transient.value.copy(unlocked = true)
                    PurchaseEvent.Pending -> notify(PaywallNotice.PURCHASE_PENDING)
                    PurchaseEvent.Cancelled -> Unit
                    PurchaseEvent.Failed -> notify(PaywallNotice.PURCHASE_FAILED)
                }
            }
        }
        reload()
    }

    fun reload() {
        viewModelScope.launch {
            plans.value = PaywallContent.Loading
            plans.value = when (val result = billing.loadPlans()) {
                is PlansResult.Unavailable -> PaywallContent.Unavailable(result.reason)
                is PlansResult.Available -> {
                    val yearly = result.plans.firstOrNull { it.basePlanId == BillingProducts.BASE_PLAN_YEARLY }
                    val weekly = result.plans.firstOrNull { it.basePlanId == BillingProducts.BASE_PLAN_WEEKLY }
                    val selected = yearly?.basePlanId ?: weekly?.basePlanId
                    if (selected == null) {
                        PaywallContent.Unavailable(PlansUnavailableReason.PRODUCT_NOT_FOUND)
                    } else {
                        PaywallContent.Plans(yearly, weekly, selected)
                    }
                }
            }
        }
    }

    fun select(basePlanId: String) {
        val current = plans.value as? PaywallContent.Plans ?: return
        plans.value = current.copy(selectedBasePlanId = basePlanId)
    }

    fun buy(activity: Activity) {
        val selected = plans.value as? PaywallContent.Plans ?: return
        if (transient.value.purchasing) return
        viewModelScope.launch {
            transient.value = transient.value.copy(purchasing = true, notice = null)
            val opened = billing.launchPurchase(activity, selected.selectedBasePlanId)
            if (!opened) {
                transient.value = transient.value.copy(purchasing = false, notice = PaywallNotice.PURCHASE_FAILED)
            }
        }
    }

    fun reportLinkFailed() = notify(PaywallNotice.LINK_FAILED)

    fun noticeShown() {
        transient.value = transient.value.copy(notice = null)
    }

    private fun notify(notice: PaywallNotice) {
        transient.value = transient.value.copy(notice = notice)
    }

    companion object {
        /** Yearly price divided by 52, formatted in the plan's currency. Null when the currency code is unknown. */
        fun weeklyEquivalent(plan: SubscriptionPlan, locale: Locale): String? = try {
            val format = java.text.NumberFormat.getCurrencyInstance(locale)
            format.currency = Currency.getInstance(plan.currencyCode)
            format.format(plan.priceAmountMicros / MICROS_PER_UNIT / WEEKS_PER_YEAR)
        } catch (_: IllegalArgumentException) {
            null
        }

        private const val MICROS_PER_UNIT = 1_000_000.0
        private const val WEEKS_PER_YEAR = 52.0
    }
}
