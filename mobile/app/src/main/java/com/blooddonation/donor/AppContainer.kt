package com.blooddonation.donor

import android.app.Application
import android.content.Context
import com.blooddonation.donor.data.local.LocalStore
import com.blooddonation.donor.data.local.SessionStore
import com.blooddonation.donor.reminder.ReminderCoordinator
import com.blooddonation.donor.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.blooddonation.donor.data.remote.AuthInterceptor
import com.blooddonation.donor.data.remote.DonApi
import com.blooddonation.donor.data.remote.TokenAuthenticator
import com.blooddonation.donor.data.repository.*
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** Minimal manual dependency injection (swap for Hilt later if the project grows). */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val sessionStore = SessionStore(appContext)
    val localStore = LocalStore(appContext)
    val reminders = ReminderCoordinator(appContext, localStore)
    val authRepository: AuthRepository
    val donorRepository: DonorRepository
    val accountRepository: AccountRepository
    val requestsRepository: RequestsRepository

    val offersRepository: OffersRepository
    val donationHistoryRepository: DonationHistoryRepository

    init {
        if (BuildConfig.USE_FAKE_BACKEND) {
            val db = FakeDatabase(sessionStore)
            val donor = FakeDonorRepository(sessionStore)
            val auth = FakeAuthRepository(db) { email -> donor.remove(email) }
            authRepository = auth
            accountRepository = auth
            donorRepository = donor
            requestsRepository = FakeRequestsRepository(donor)
            offersRepository = FakeOffersRepository()
            donationHistoryRepository = FakeDonationHistoryRepository()
        } else {
            val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
            val converter = json.asConverterFactory("application/json".toMediaType())
            // Plain client (no token, no authenticator) used only to call /api/auth/refresh, so it can never loop.
            val bareApi by lazy {
                Retrofit.Builder().baseUrl(BuildConfig.BASE_URL).client(OkHttpClient())
                    .addConverterFactory(converter).build().create(DonApi::class.java)
            }
            val client = OkHttpClient.Builder()
                .addInterceptor(AuthInterceptor(sessionStore))
                .authenticator(TokenAuthenticator(sessionStore) { bareApi })
                // BASIC only: BODY would log passwords and tokens.
                .addInterceptor(HttpLoggingInterceptor().apply {
                    level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
                })
                .build()
            val api = Retrofit.Builder()
                .baseUrl(BuildConfig.BASE_URL)
                .client(client)
                .addConverterFactory(converter)
                .build()
                .create(DonApi::class.java)
            authRepository = RemoteAuthRepository(api, sessionStore, json)
            donorRepository = RemoteDonorRepository(api, json)
            accountRepository = RemoteAccountRepository(api, sessionStore, json)
            requestsRepository = RemoteRequestsRepository(api, json)
            offersRepository = RemoteOffersRepository(api, json)
            donationHistoryRepository = RemoteDonationHistoryRepository(api, json)
        }
    }

    /** Forgets everything stored on the phone for [email] (used when the account is deleted). */
    fun clearLocalData(email: String) {
        appScope.launch {
            localStore.clearUser(email)
            ReminderScheduler.cancel(appContext)
        }
    }
}

class DonApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        com.blooddonation.donor.util.AppStrings.init(this)
        container = AppContainer(this)
    }
}

fun Context.appContainer(): AppContainer = (applicationContext as DonApp).container
