package com.example.data.remote

import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class FrankfurterResponse(
    val amount: Double,
    val base: String,
    val date: String,
    val rates: Map<String, Double>,
)

interface FrankfurterApi {
    @GET("latest")
    suspend fun getLatestRates(
        @Query("from") base: String = "USD",
        @Query("to") symbols: String = "EUR,GBP,JPY,CHF,AUD,CAD,NZD",
    ): FrankfurterResponse

    companion object {
        private const val BASE_URL = "https://api.frankfurter.app/"

        fun create(): FrankfurterApi {
            val client = OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(FrankfurterApi::class.java)
        }
    }
}
