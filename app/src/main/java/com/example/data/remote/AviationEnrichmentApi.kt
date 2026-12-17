package com.example.data.remote

import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface AviationEnrichmentApi {
    @GET("https://hexdb.io/api/v1/aircraft/{icao24}")
    suspend fun getHexDbAircraft(@Path("icao24") icao24: String): Response<ResponseBody>

    @GET("https://api.adsbdb.com/v0/callsign/{callsign}")
    suspend fun getAdsbdbRoute(@Path("callsign") callsign: String): Response<ResponseBody>

    @GET("https://hexdb.io/api/v1/route/icao/{callsign}")
    suspend fun getHexDbRoute(@Path("callsign") callsign: String): Response<ResponseBody>

    @GET("https://api.planespotters.net/pub/photos/hex/{icao24}")
    suspend fun getPlanespottersPhoto(@Path("icao24") icao24: String): Response<ResponseBody>

    @GET("https://aviationweather.gov/api/data/metar")
    suspend fun getMetar(
        @Query("ids") icaoIds: String,
        @Query("format") format: String = "json"
    ): Response<ResponseBody>

    @GET("https://aviationweather.gov/api/data/taf")
    suspend fun getTaf(
        @Query("ids") icaoIds: String,
        @Query("format") format: String = "json"
    ): Response<ResponseBody>

    @GET("https://aviationweather.gov/api/data/airsigmet")
    suspend fun getSigmets(
        @Query("format") format: String = "json"
    ): Response<ResponseBody>

    @GET("https://api.rainviewer.com/public/weather-maps.json")
    suspend fun getRainViewerMaps(): Response<ResponseBody>

    companion object {
        fun create(): AviationEnrichmentApi {
            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "FlightTracker-Android/2.5")
                        .build()
                    chain.proceed(request)
                }
                .build()

            return Retrofit.Builder()
                .baseUrl("https://aviationweather.gov/")
                .client(client)
                .build()
                .create(AviationEnrichmentApi::class.java)
        }
    }
}
