package ar.comunicarte.lafan969.data.remote

import android.content.Context
import ar.comunicarte.lafan969.data.model.RemoteConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class ConfigRepository(
    private val context: Context,
    private val configUrl: String = DEFAULT_CONFIG_URL
) {
    companion object {
        const val DEFAULT_CONFIG_URL = "https://comunicarteargentina.github.io/la-fan-969-android/config.json"
    }

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    private val cacheFile: File
        get() = File(context.filesDir, "remote_config_cache.json")

    suspend fun fetchConfig(): RemoteConfig = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("$configUrl?t=${System.currentTimeMillis()}")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    if (body.isNotBlank()) {
                        val parsed = json.decodeFromString<RemoteConfig>(body)
                        cacheFile.writeText(json.encodeToString(parsed))
                        return@withContext parsed
                    }
                }
            }
        } catch (_: Exception) {
            // Falla silenciosa -> usa caché local o fallback seguro
        }

        readCachedConfig() ?: RemoteConfig.safeFallback()
    }

    private fun readCachedConfig(): RemoteConfig? {
        return try {
            if (cacheFile.exists()) {
                json.decodeFromString<RemoteConfig>(cacheFile.readText())
            } else null
        } catch (_: Exception) {
            null
        }
    }
}
