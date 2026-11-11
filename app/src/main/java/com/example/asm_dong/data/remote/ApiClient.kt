package com.example.asm_dong.data.remote

import android.content.Context
import com.example.asm_dong.BuildConfig
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Single Retrofit/OkHttp entry point. Base URL comes from
 * `BuildConfig.BASE_URL` (`http://10.0.2.2:3000/api/` by default, which reaches
 * the host machine from the Android emulator).
 */
object ApiClient {

    val gson: Gson = GsonBuilder().create()

    @Volatile
    private var retrofit: Retrofit? = null

    fun init(context: Context) {
        TokenStore.init(context)
        retrofitInstance()
    }

    fun <T> create(service: Class<T>): T = retrofitInstance().create(service)

    private fun retrofitInstance(): Retrofit {
        retrofit?.let { return it }
        return synchronized(this) {
            retrofit ?: build().also { retrofit = it }
        }
    }

    private fun build(): Retrofit {
        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val token = TokenStore.currentToken()
                val request = if (token.isNullOrBlank()) {
                    chain.request()
                } else {
                    chain.request().newBuilder()
                        .header("Authorization", "Bearer $token")
                        .build()
                }
                chain.proceed(request)
            }
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(
                        HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BODY
                        }
                    )
                }
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }
}
