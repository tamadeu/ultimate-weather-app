package dev.tamadeu.clima.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

val json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
}

@Serializable
data class Place(
    val id: String,
    val name: String,
    val region: String = "",
    val lat: Double,
    val lon: Double,
    val isCurrent: Boolean = false,
)

@Serializable
data class Forecast(
    val current: Current,
    val hourly: Hourly,
    val daily: Daily,
    val timezone: String = "",
)

@Serializable
data class Current(
    val time: String,
    @SerialName("temperature_2m") val temp: Double = 0.0,
    @SerialName("apparent_temperature") val feels: Double = 0.0,
    @SerialName("relative_humidity_2m") val humidity: Int = 0,
    @SerialName("is_day") val isDay: Int = 1,
    @SerialName("weather_code") val code: Int = 0,
    @SerialName("wind_speed_10m") val wind: Double = 0.0,
    @SerialName("wind_direction_10m") val windDir: Double = 0.0,
    @SerialName("wind_gusts_10m") val gusts: Double = 0.0,
    @SerialName("pressure_msl") val pressure: Double = 0.0,
    val precipitation: Double = 0.0,
)

@Serializable
data class Hourly(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m") val temp: List<Double?> = emptyList(),
    @SerialName("weather_code") val code: List<Int?> = emptyList(),
    @SerialName("precipitation_probability") val prob: List<Int?> = emptyList(),
    @SerialName("is_day") val isDay: List<Int?> = emptyList(),
)

@Serializable
data class Daily(
    val time: List<String> = emptyList(),
    @SerialName("weather_code") val code: List<Int?> = emptyList(),
    @SerialName("temperature_2m_max") val max: List<Double?> = emptyList(),
    @SerialName("temperature_2m_min") val min: List<Double?> = emptyList(),
    @SerialName("precipitation_probability_max") val prob: List<Int?> = emptyList(),
    val sunrise: List<String> = emptyList(),
    val sunset: List<String> = emptyList(),
    @SerialName("uv_index_max") val uv: List<Double?> = emptyList(),
)

@Serializable
private data class GeoResponse(val results: List<GeoItem> = emptyList())

@Serializable
private data class GeoItem(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val admin1: String? = null,
)

object Api {
    private fun fmt(v: Double) = String.format(Locale.US, "%.4f", v)

    fun placeId(lat: Double, lon: Double) =
        String.format(Locale.US, "%.3f,%.3f", lat, lon)

    suspend fun forecastRaw(lat: Double, lon: Double): String = get(
        "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${fmt(lat)}&longitude=${fmt(lon)}" +
            "&current=temperature_2m,apparent_temperature,relative_humidity_2m,is_day," +
            "weather_code,wind_speed_10m,wind_direction_10m,wind_gusts_10m,pressure_msl,precipitation" +
            "&hourly=temperature_2m,weather_code,precipitation_probability,is_day" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min," +
            "precipitation_probability_max,sunrise,sunset,uv_index_max" +
            "&timezone=auto&forecast_days=10"
    )

    fun parse(raw: String): Forecast = json.decodeFromString(Forecast.serializer(), raw)

    suspend fun search(query: String): List<Place> {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val raw = get("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=8&language=pt&format=json")
        return json.decodeFromString(GeoResponse.serializer(), raw).results.map {
            Place(
                id = placeId(it.latitude, it.longitude),
                name = it.name,
                region = listOfNotNull(it.admin1, it.country).joinToString(", "),
                lat = it.latitude,
                lon = it.longitude,
            )
        }
    }

    private suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("User-Agent", "Clima-pessoal/1.0")
            if (conn.responseCode != 200) throw IOException("HTTP ${conn.responseCode}")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
