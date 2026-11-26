package technology.mika.goruldu.di

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import technology.mika.goruldu.BuildConfig
import technology.mika.goruldu.data.ApiConfig
import technology.mika.goruldu.data.billing.BillingRepository
import technology.mika.goruldu.data.billing.PlayBillingRepository
import technology.mika.goruldu.data.report.ReportFileStore

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    private const val REPORTS_DIRECTORY = "reports"

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @DefaultDispatcher
    fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Provides
    @Singleton
    fun provideApiConfig(): ApiConfig = ApiConfig(BuildConfig.API_BASE_URL, BuildConfig.APP_KEY)

    @Provides
    @Singleton
    fun provideReportFileStore(@ApplicationContext context: Context): ReportFileStore =
        ReportFileStore(File(context.filesDir, REPORTS_DIRECTORY))
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BillingModule {

    @Binds
    @Singleton
    abstract fun bindBillingRepository(repository: PlayBillingRepository): BillingRepository
}
