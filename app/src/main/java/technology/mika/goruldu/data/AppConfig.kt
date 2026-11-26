package technology.mika.goruldu.data

/** Fixed values of the app. Change them here, nowhere else. */
object AppConfig {
    /** Placeholder until the real privacy policy page exists. */
    const val PRIVACY_POLICY_URL_PLACEHOLDER = "https://example.com/"

    /** Placeholder until the real terms of use page exists. */
    const val TERMS_OF_USE_URL_PLACEHOLDER = "https://example.com/"

    const val MAX_IMPORT_BYTES = 50L * 1024 * 1024
    const val MAX_IMPORT_MEGABYTES = 50

    const val SAMPLE_CHAT_ASSET = "lise-tayfa.txt"
    const val SAMPLE_CHAT_TITLE = "Lise Tayfa"
    const val STOPWORDS_ASSET = "stopwords.txt"

    const val FILE_PROVIDER_SUFFIX = ".fileprovider"
}

/** Google Play product and base plan ids of the subscription. */
object BillingProducts {
    const val PREMIUM_SUBSCRIPTION = "goruldu_premium"
    const val BASE_PLAN_YEARLY = "yearly"
    const val BASE_PLAN_WEEKLY = "weekly"
}

/** Roast backend address and key, filled from BuildConfig. An empty base URL means "not configured". */
data class ApiConfig(val baseUrl: String, val appKey: String) {
    val isConfigured: Boolean get() = baseUrl.isNotBlank()
}
