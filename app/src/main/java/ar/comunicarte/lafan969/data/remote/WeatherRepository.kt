package ar.comunicarte.lafan969.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@Serializable
private data class OpenMeteoResponse(val current: OpenMeteoCurrent? = null)

@Serializable
private data class OpenMeteoCurrent(
    @SerialName("temperature_2m") val temperature2m: Double? = null
)

class WeatherRepository {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    private var cachedTemp: String? = null
    private var lastFetchMs: Long = 0L

    suspend fun fetchTemperature(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (cachedTemp != null && now - lastFetchMs < 30 * 60 * 1000L) {
            return@withContext cachedTemp!!
        }

        try {
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m&timezone=America/Argentina/Buenos_Aires"
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { res ->
                if (res.isSuccessful) {
                    val parsed = json.decodeFromString<OpenMeteoResponse>(res.body?.string().orEmpty())
                    val temp = parsed.current?.temperature2m
                    if (temp != null) {
                        val formatted = "${temp.roundToInt()}°C"
                        cachedTemp = formatted
                        lastFetchMs = now
                        return@withContext formatted
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback limpio
        }
        cachedTemp ?: "--°C"
    }
}
