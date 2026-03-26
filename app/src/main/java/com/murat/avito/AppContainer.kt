package com.murat.avito

import android.content.Context
import androidx.room.Room
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import com.murat.avito.data.local.AppDatabase
import com.murat.avito.data.remote.GigaChatApi
import com.murat.avito.data.repository.ChatRepository
import com.murat.avito.data.repository.GigaChatRepository
import com.murat.avito.data.repository.SettingsRepository
import com.murat.avito.util.NetworkMonitor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val database: AppDatabase = Room.databaseBuilder(
        appContext,
        AppDatabase::class.java,
        "avito_ai.db"
    ).build()

    private val httpClient: OkHttpClient = createHttpClient()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl("https://gigachat.devices.sberbank.ru/")
        .addConverterFactory(GsonConverterFactory.create())
        .client(httpClient)
        .build()

    private val gigaChatApi: GigaChatApi = retrofit.create(GigaChatApi::class.java)

    val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()
    val firebaseStorage: FirebaseStorage = FirebaseStorage.getInstance()

    val chatRepository: ChatRepository = ChatRepository(
        chatDao = database.chatDao(),
        messageDao = database.messageDao()
    )

    val gigaChatRepository: GigaChatRepository = GigaChatRepository(gigaChatApi)

    val settingsRepository: SettingsRepository = SettingsRepository(appContext)

    val networkMonitor: NetworkMonitor = NetworkMonitor(appContext)

    private fun createHttpClient(): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                }
            )

        // Debug-only escape hatch for local TLS trust issues on dev machines.
        if (BuildConfig.DEBUG && BuildConfig.GIGACHAT_ALLOW_INSECURE_TLS) {
            val trustAll = object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }
            val sslContext = SSLContext.getInstance("TLS").apply {
                init(null, arrayOf<TrustManager>(trustAll), SecureRandom())
            }
            builder.sslSocketFactory(sslContext.socketFactory, trustAll)
            builder.hostnameVerifier(HostnameVerifier { _, _ -> true })
        }

        return builder.build()
    }
}
