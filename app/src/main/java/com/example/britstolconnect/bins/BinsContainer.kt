package com.example.britstolconnect.bins

import android.content.Context
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.example.britstolconnect.bins.data.BinRepository
import com.example.britstolconnect.bins.data.HouseholdStore
import com.example.britstolconnect.bins.data.PostcodeRepository
import com.example.britstolconnect.bins.data.ReportRepository
import com.example.britstolconnect.bins.data.SimulatedBinRepository
import com.example.britstolconnect.bins.data.local.BinsDatabase
import com.example.britstolconnect.bins.data.remote.OpenFoodFactsApi
import com.example.britstolconnect.bins.data.remote.OpenMeteoApi
import com.example.britstolconnect.bins.data.remote.PostcodesApi
import com.example.britstolconnect.bins.reminders.ReminderNotifier
import com.example.britstolconnect.bins.reminders.ReminderScheduler
import com.example.britstolconnect.bins.reports.DeviceLocationProvider
import com.example.britstolconnect.bins.weather.WeatherRepository
import com.example.britstolconnect.bins.whichbin.ProductRepository
import com.example.britstolconnect.bins.widget.WidgetRefresher

/**
 * Builds the bins feature's shared objects once and hands them out (manual dependency injection).
 *
 * Get it with [BinsContainer.from]. The bins feature owns its container, so the group app
 * doesn't need a custom Application class for it.
 */
class BinsContainer private constructor(context: Context) {

    private val appContext = context.applicationContext

    /**
     * ignoreUnknownKeys: the APIs send far more fields than we declare.
     * coerceInputValues: if an API sends null where we expect a list, use our default (empty list).
     */
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }
    private val jsonConverter = json.asConverterFactory("application/json".toMediaType())

    /** Open Food Facts asks apps to identify themselves with a User-Agent. */
    private val httpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", "BristolBins/1.0 (UWE Bristol student project; Android)")
                    .build()
            )
        }
        .build()

    private fun retrofitFor(baseUrl: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(httpClient)
            .addConverterFactory(jsonConverter)
            .build()

    // ---- Storage ----
    val householdStore = HouseholdStore(appContext)
    private val database = BinsDatabase.create(appContext)

    // ---- Repositories ----
    val binRepository: BinRepository = SimulatedBinRepository()
    val postcodeRepository = PostcodeRepository(retrofitFor("https://api.postcodes.io/").create(PostcodesApi::class.java))
    val reportRepository = ReportRepository(database.missedReportDao())
    val productRepository = ProductRepository(retrofitFor("https://world.openfoodfacts.org/").create(OpenFoodFactsApi::class.java))
    val weatherRepository = WeatherRepository(retrofitFor("https://api.open-meteo.com/").create(OpenMeteoApi::class.java))

    // ---- Device features ----
    val locationProvider = DeviceLocationProvider(appContext)
    val reminderNotifier = ReminderNotifier(appContext)
    val reminderScheduler = ReminderScheduler(appContext, householdStore, binRepository)
    val widgetRefresher = WidgetRefresher(appContext)

    companion object {
        @Volatile
        private var instance: BinsContainer? = null

        /** The one shared container for the whole app. Safe to call from any screen, worker or widget. */
        fun from(context: Context): BinsContainer =
            instance ?: synchronized(this) {
                instance ?: BinsContainer(context.applicationContext).also { container ->
                    // Safe to call every launch – Android ignores it if the channel already exists.
                    container.reminderNotifier.createChannel()
                    instance = container
                }
            }
    }
}
