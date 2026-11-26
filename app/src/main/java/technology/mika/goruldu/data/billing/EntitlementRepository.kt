package technology.mika.goruldu.data.billing

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import technology.mika.goruldu.data.settings.DeveloperSettings
import technology.mika.goruldu.di.ApplicationScope

/** Whether the locked cards are open: an active subscription, or the debug-only developer switch. */
@Singleton
class EntitlementRepository @Inject constructor(
    billing: BillingRepository,
    developerSettings: DeveloperSettings,
    @ApplicationScope scope: CoroutineScope,
) {
    val isPremium: StateFlow<Boolean> =
        combine(billing.subscriptionActive, developerSettings.premiumOverride) { subscribed, overridden ->
            subscribed || overridden
        }.stateIn(
            scope,
            SharingStarted.Eagerly,
            billing.subscriptionActive.value || developerSettings.premiumOverride.value,
        )
}
