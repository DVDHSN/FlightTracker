package com.example.data.remote

import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface OpenSkyApiService {
    @GET("states/all")
    suspend fun getStates(
        @Query("lamin") laMin: Double? = null,
        @Query("lomin") loMin: Double? = null,
        @Query("lamax") laMax: Double? = null,
        @Query("lomax") loMax: Double? = null
    ): Response<ResponseBody>

    @GET("tracks/all")
    suspend fun getTrack(
        @Query("icao24") icao24: String,
        @Query("time") time: Long = 0L
    ): Response<ResponseBody>

    @GET("flights/arrival")
    suspend fun getArrivals(
        @Query("airport") airportIcao: String,
        @Query("begin") beginSec: Long,
        @Query("end") endSec: Long
    ): Response<ResponseBody>

    @GET("flights/departure")
    suspend fun getDepartures(
        @Query("airport") airportIcao: String,
        @Query("begin") beginSec: Long,
        @Query("end") endSec: Long
    ): Response<ResponseBody>

    @GET("flights/aircraft")
    suspend fun getAircraftFlights(
        @Query("icao24") icao24: String,
        @Query("begin") beginSec: Long,
        @Query("end") endSec: Long
    ): Response<ResponseBody>

    companion object {
        private const val BASE_URL = "https://opensky-network.org/api/"

        fun create(): OpenSkyApiService {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "FlightTracker-Android/2.5")
                        .build()
                    chain.proceed(request)
                }
                .addInterceptor(logging)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .build()
                .create(OpenSkyApiService::class.java)
        }
    }
}
