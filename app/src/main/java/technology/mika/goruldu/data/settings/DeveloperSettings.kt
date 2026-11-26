package technology.mika.goruldu.data.settings

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import technology.mika.goruldu.BuildConfig

/** Debug-only switches. In a release build the override is always off and cannot be turned on. */
@Singleton
class DeveloperSettings @Inject constructor(@ApplicationContext context: Context) {

    val available: Boolean = BuildConfig.DEBUG

    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val _premiumOverride = MutableStateFlow(available && preferences.getBoolean(KEY_PREMIUM, false))
    val premiumOverride: StateFlow<Boolean> = _premiumOverride.asStateFlow()

    fun setPremiumOverride(enabled: Boolean) {
        if (!available) return
        preferences.edit { putBoolean(KEY_PREMIUM, enabled) }
        _premiumOverride.value = enabled
    }

    private companion object {
        const val FILE = "developer"
        const val KEY_PREMIUM = "premium_override"
    }
}
