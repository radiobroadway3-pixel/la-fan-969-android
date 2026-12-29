package ar.comunicarte.lafan969.data.remote

import android.content.Context
import ar.comunicarte.lafan969.data.model.RemoteConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class ConfigRepository(private val context: Context) {

    companion object {
        private const val REMOTE_CONFIG_URL = "https://radiobroadway3-pixel.github.io/la-fan-969-android/config.json"
        private const val PREFS_NAME = "lafan_remote_config_prefs"
        private const val KEY_CACHED_JSON = "cached_config_json"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    suspend fun fetchConfig(): RemoteConfig = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        try {
            val request = Request.Builder()
                .url(REMOTE_CONFIG_URL)
                .header("Cache-Control", "no-cache")
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string()
                if (response.isSuccessful && !body.isNullOrBlank()) {
                    val parsed = json.decodeFromString<RemoteConfig>(body)
                    prefs.edit().putString(KEY_CACHED_JSON, json.encodeToString(parsed)).apply()
                    return@withContext parsed
                }
            }
        } catch (_: Exception) {
            // Si no hay red o falla el endpoint, usa caché local o fallback seguro
        }

        val cached = prefs.getString(KEY_CACHED_JSON, null)
        if (!cached.isNullOrBlank()) {
            try {
                return@withContext json.decodeFromString<RemoteConfig>(cached)
            } catch (_: Exception) { }
        }
        RemoteConfig.safeFallback()
    }
}
