package com.up.android.data.remote

import android.content.Context
import com.up.android.BuildConfig
import com.up.android.data.session.InMemorySessionStorage
import com.up.android.data.session.KeystoreSessionStorage
import com.up.android.data.session.SessionManager
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    @Volatile
    private var _sessionManager: SessionManager? = null

    val sessionManager: SessionManager
        get() = _sessionManager ?: synchronized(this) {
            _sessionManager ?: SessionManager(InMemorySessionStorage()).also {
                _sessionManager = it
            }
        }

    fun init(context: Context) {
        if (_sessionManager == null) {
            synchronized(this) {
                if (_sessionManager == null) {
                    _sessionManager = SessionManager(
                        KeystoreSessionStorage(context.applicationContext)
                    )
                }
            }
        }
    }

    internal fun createOkHttpClient(manager: SessionManager): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(BearerInterceptor(manager))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()

    private val okHttpClient: OkHttpClient by lazy {
        createOkHttpClient(sessionManager)
    }

    val api: ParkingApi by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ParkingApi::class.java)
    }
}
