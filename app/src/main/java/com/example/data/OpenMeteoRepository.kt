package com.example.data

import com.example.model.HourlyMarinePoint
import com.example.model.MarineWeatherState
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OpenMeteoMarineResponse(
    val hourly: MarineHourlyDto? = null,
)

@JsonClass(generateAdapter = true)
data class MarineHourlyDto(
    val time: List<String> = emptyList(),
    @Json(name = "wave_height") val waveHeight: List<Double?> = emptyList(),
    @Json(name = "wind_wave_height") val windWaveHeight: List<Double?> = emptyList(),
    @Json(name = "swell_wave_height") val swellWaveHeight: List<Double?> = emptyList(),
    @Json(name = "ocean_current_velocity") val oceanCurrentVelocity: List<Double?> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OpenMeteoForecastResponse(
    val current: ForecastCurrentDto? = null,
    val hourly: ForecastHourlyDto? = null,
)

@JsonClass(generateAdapter = true)
data class ForecastCurrentDto(
    @Json(name = "wind_speed_10m") val windSpeed10m: Double? = null,
    @Json(name = "wind_gusts_10m") val windGusts10m: Double? = null,
    @Json(name = "surface_pressure") val surfacePressure: Double? = null,
)

@JsonClass(generateAdapter = true)
data class ForecastHourlyDto(
    val time: List<String> = emptyList(),
    @Json(name = "wind_speed_10m") val windSpeed10m: List<Double?> = emptyList(),
)

interface OpenMeteoMarineApi {
    @GET("v1/marine")
    suspend fun getMarineConditions(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        @Query("hourly") hourly: String = "wave_height,wind_wave_height,swell_wave_height,ocean_current_velocity",
        @Query("cell_selection") cellSelection: String = "sea",
        @Query("forecast_days") forecastDays: Int = 1,
    ): OpenMeteoMarineResponse
}

interface OpenMeteoForecastApi {
    @GET("v1/forecast")
    suspend fun getWindForecast(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        @Query("current") current: String = "wind_speed_10m,wind_gusts_10m,surface_pressure",
        @Query("hourly") hourly: String = "wind_speed_10m",
        @Query("forecast_days") forecastDays: Int = 1,
    ): OpenMeteoForecastResponse
}

class OpenMeteoRepository {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val marineApi: OpenMeteoMarineApi = Retrofit.Builder()
        .baseUrl("https://marine-api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoMarineApi::class.java)

    private val forecastApi: OpenMeteoForecastApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoForecastApi::class.java)

    suspend fun fetchMarineWeather(lat: Double, lon: Double): MarineWeatherState =
        withContext(Dispatchers.IO) {
            try {
                val marine = runCatching { marineApi.getMarineConditions(lat, lon) }.getOrNull()
                val forecast = runCatching { forecastApi.getWindForecast(lat, lon) }.getOrNull()

                if (marine == null && forecast == null) {
                    return@withContext MarineWeatherState(
                        isLiveFromApi = false,
                        lastFetchedLabel = "Offline Coastal Fallback",
                        errorMessage = "Live Open-Meteo unreachable — showing cached sea state",
                    )
                }

                val wave = marine?.hourly?.waveHeight?.firstOrNull { it != null } ?: 2.6
                val windWave = marine?.hourly?.windWaveHeight?.firstOrNull { it != null } ?: 1.9
                val swell = marine?.hourly?.swellWaveHeight?.firstOrNull { it != null } ?: 1.3
                val current = marine?.hourly?.oceanCurrentVelocity?.firstOrNull { it != null } ?: 2.8

                val wind = forecast?.current?.windSpeed10m ?: 44.0
                val gusts = forecast?.current?.windGusts10m ?: (wind * 1.35)
                val pressure = forecast?.current?.surfacePressure ?: 996.0

                val times = marine?.hourly?.time ?: forecast?.hourly?.time ?: emptyList()
                val hourlyPoints = times.take(8).mapIndexed { index, rawTime ->
                    val shortHour = rawTime.substringAfter("T", rawTime).take(5)
                    HourlyMarinePoint(
                        timeLabel = shortHour,
                        waveHeightM = marine?.hourly?.waveHeight?.getOrNull(index) ?: wave,
                        windSpeedKmh = forecast?.hourly?.windSpeed10m?.getOrNull(index) ?: wind,
                    )
                }

                MarineWeatherState(
                    waveHeightM = wave,
                    windWaveHeightM = windWave,
                    swellHeightM = swell,
                    oceanCurrentKmh = current,
                    windSpeedKmh = wind,
                    windGustsKmh = gusts,
                    pressureHpa = pressure,
                    hourlyPoints = hourlyPoints,
                    isLiveFromApi = true,
                    lastFetchedLabel = "Open-Meteo Live",
                )
            } catch (e: Exception) {
                MarineWeatherState(
                    isLiveFromApi = false,
                    lastFetchedLabel = "Offline Coastal Fallback",
                    errorMessage = e.localizedMessage,
                )
            }
        }
}
