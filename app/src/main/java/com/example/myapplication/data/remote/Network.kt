package com.example.myapplication.data.remote

import com.example.myapplication.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class Network(private val tokenProvider: () -> String?) {
    private val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }

    /** Cliente SIN token: se usa para S3 (la URL prefirmada ya trae su firma) y la API externa. */
    val plainClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS).readTimeout(120, TimeUnit.SECONDS).writeTimeout(300, TimeUnit.SECONDS)
        .addInterceptor(logging).build()

    /** Cliente que agrega "Authorization: Bearer <jwt>" a las llamadas a nuestros microservicios. */
    private val authClient: OkHttpClient = plainClient.newBuilder().addInterceptor { chain ->
        val token = tokenProvider()
        val req = if (token != null) chain.request().newBuilder().header("Authorization", "Bearer $token").build() else chain.request()
        chain.proceed(req)
    }.build()

    private fun retrofit(base: String, client: OkHttpClient) =
        Retrofit.Builder().baseUrl(base).client(client).addConverterFactory(GsonConverterFactory.create()).build()

    val auth: AuthApi = retrofit(BuildConfig.AUTH_URL, authClient).create(AuthApi::class.java)
    val workshops: WorkshopApi = retrofit(BuildConfig.WORKSHOP_URL, authClient).create(WorkshopApi::class.java)
    val catalog: CatalogApi = retrofit(BuildConfig.CATALOG_URL, authClient).create(CatalogApi::class.java)
    val meals: MealApi = retrofit("https://www.themealdb.com/", plainClient).create(MealApi::class.java)
}
