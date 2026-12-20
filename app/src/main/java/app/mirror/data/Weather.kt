package app.mirror.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import app.mirror.domain.Now
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Today's temperature and sky from Open-Meteo, by a coarse position rounded to 0.1°. Offline it falls back to the climate. */
object Weather {
    fun hasLocation(ctx: Context) = ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @Suppress("MissingPermission")
    fun place(ctx: Context): Pair<Double, Double>? {
        if (!hasLocation(ctx)) return null
        val lm = ctx.getSystemService(LocationManager::class.java) ?: return null
        val loc = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time } ?: return null
        return Math.round(loc.latitude * 10) / 10.0 to Math.round(loc.longitude * 10) / 10.0
    }

    private fun sky(code: Int) = when {
        code <= 1 -> Sky.CLEAR; code <= 3 -> Sky.CLOUD; code <= 48 -> Sky.FOG
        code <= 67 || code in 80..82 -> Sky.RAIN; code <= 77 || code == 85 || code == 86 -> Sky.SNOW; else -> Sky.STORM
    }

    /** Fills Now.t / Now.sky; returns false when the network or the place is missing. */
    suspend fun load(lat: Double, lon: Double): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val c = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&timezone=auto").openConnection() as HttpURLConnection
            c.connectTimeout = 8000; c.readTimeout = 8000
            val j = JSONObject(c.inputStream.bufferedReader().readText()).getJSONObject("current")
            Now.t = Math.round(j.getDouble("temperature_2m")).toInt(); Now.sky = sky(j.getInt("weather_code")); Now.live = true
            true
        }.getOrDefault(false)
    }
}
