package com.example.di

import android.content.Context
import com.example.data.local.InstaSaveDatabase
import com.example.data.local.SettingsStore
import com.example.data.media.DownloadNotifications
import com.example.data.media.MediaStoreDownloadEngine
import com.example.data.remote.InstagramApiService
import com.example.data.remote.InstagramOAuthManager
import com.example.data.repository.InstaSaveRepository
import com.example.data.security.SecureAuthStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val instagramApi: InstagramApiService by lazy {
        Retrofit.Builder()
            .baseUrl(InstagramApiService.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(InstagramApiService::class.java)
    }

    val secureAuthStore: SecureAuthStore by lazy { SecureAuthStore(appContext) }
    val settingsStore: SettingsStore by lazy { SettingsStore(appContext) }
    val notifications: DownloadNotifications by lazy { DownloadNotifications(appContext) }
    val mediaEngine: MediaStoreDownloadEngine by lazy { MediaStoreDownloadEngine(appContext, okHttpClient) }
    val oauthManager: InstagramOAuthManager by lazy {
        InstagramOAuthManager(secureAuthStore, okHttpClient, moshi)
    }

    private val database: InstaSaveDatabase by lazy { InstaSaveDatabase.getInstance(appContext) }

    val repository: InstaSaveRepository by lazy {
        InstaSaveRepository(
            downloadDao = database.downloadDao(),
            settingsStore = settingsStore,
            secureAuthStore = secureAuthStore,
            instagramApi = instagramApi,
            oauthManager = oauthManager,
            mediaEngine = mediaEngine,
            notifications = notifications
        )
    }
}
